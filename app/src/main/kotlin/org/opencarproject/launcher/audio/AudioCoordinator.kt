package org.opencarproject.launcher.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import org.opencarproject.launcher.core.model.LauncherSettings
import org.opencarproject.launcher.core.pure.TtsSpeechRateRange
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

/**
 * Coordinates all spoken announcements (voice command feedback and incoming WhatsApp messages)
 * through a strict FIFO queue using Android [TextToSpeech] (`es-ES`) and [AudioManager] focus.
 *
 * - Requests transient audio focus (`AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK` or
 *   `AUDIOFOCUS_GAIN_TRANSIENT`) before speaking and abandons it as soon as the queue drains,
 *   allowing Spotify or other media apps to duck/pause and restore automatically.
 * - Never persists or logs spoken text (in-memory FIFO queue only).
 */
object AudioCoordinator {

    private const val TAG = "SmartDrive.Audio"
    private const val MAX_QUEUE_SIZE = 20

    private data class QueuedUtterance(
        val id: String,
        val text: String,
        val focusGain: Int,
        val onComplete: (() -> Unit)? = null,
    )

    private val mainHandler = Handler(Looper.getMainLooper())
    private val utteranceCounter = AtomicLong(0L)
    private val queue = ArrayDeque<QueuedUtterance>()

    private var appContext: Context? = null
    private var audioManager: AudioManager? = null
    private var tts: TextToSpeech? = null
    private var ttsInitializing = false
    private var ttsReady = false
    private var speechRate: Float = 1.0f
    private var currentUtteranceId: String? = null
    private var currentOnComplete: (() -> Unit)? = null

    private var speechFocusRequest: AudioFocusRequest? = null
    private var listeningFocusRequest: AudioFocusRequest? = null

    private val speechAttributes: AudioAttributes by lazy {
        AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
    }

    /** Synchronizes TTS playback parameters with the persisted [LauncherSettings]. */
    fun apply(context: Context, settings: LauncherSettings) {
        val rate = settings.ttsSpeechRate.coerceIn(TtsSpeechRateRange)
        runOnMain {
            appContext = context.applicationContext
            if (audioManager == null) {
                audioManager = appContext?.getSystemService(AudioManager::class.java)
            }
            speechRate = rate
            if (ttsReady) {
                tts?.setSpeechRate(rate)
            }
        }
    }

    /**
     * Enqueues [text] to be spoken in FIFO order without overlapping any active utterance.
     * Uses [AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK] by default so background music ducks
     * cleanly and restores volume once the queue finishes.
     */
    fun speak(
        context: Context,
        text: String,
        focusGain: Int = AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK,
        onComplete: (() -> Unit)? = null,
    ) {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) {
            onComplete?.let { runOnMain(it) }
            return
        }
        val app = context.applicationContext
        runOnMain {
            appContext = app
            if (audioManager == null) {
                audioManager = app.getSystemService(AudioManager::class.java)
            }
            while (queue.size >= MAX_QUEUE_SIZE) {
                queue.removeFirst()
            }
            val id = "sd-utt-${utteranceCounter.incrementAndGet()}"
            queue.addLast(
                QueuedUtterance(
                    id = id,
                    text = cleaned,
                    focusGain = focusGain,
                    onComplete = onComplete,
                ),
            )
            ensureTtsInitialized(app)
            if (ttsReady && currentUtteranceId == null) {
                drainNext()
            }
        }
    }

    /** Stops any active utterance immediately, clears pending utterances, and releases speech focus. */
    fun stopSpeaking() {
        runOnMain {
            queue.clear()
            currentUtteranceId = null
            currentOnComplete = null
            runCatching { tts?.stop() }
            abandonSpeechFocus()
        }
    }

    /**
     * Acquires exclusive transient focus ([AudioManager.AUDIOFOCUS_GAIN_TRANSIENT]) while the
     * microphone is listening for a voice command, pausing background music so it doesn't interfere.
     */
    fun acquireListeningFocus(context: Context) {
        val app = context.applicationContext
        runOnMain {
            appContext = app
            val manager = audioManager ?: app.getSystemService(AudioManager::class.java).also { audioManager = it }
            if (manager == null) return@runOnMain
            abandonListeningFocus()
            val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                .setAudioAttributes(speechAttributes)
                .setAcceptsDelayedFocusGain(false)
                .setOnAudioFocusChangeListener({ }, mainHandler)
                .build()
            listeningFocusRequest = request
            runCatching { manager.requestAudioFocus(request) }
        }
    }

    /** Releases the microphone listening focus so paused media resumes. */
    fun releaseListeningFocus() {
        runOnMain { abandonListeningFocus() }
    }

    private fun ensureTtsInitialized(context: Context) {
        if (tts != null || ttsInitializing) return
        ttsInitializing = true
        tts = TextToSpeech(context) { status ->
            runOnMain {
                ttsInitializing = false
                if (status == TextToSpeech.SUCCESS) {
                    val engine = tts ?: return@runOnMain
                    configureEngine(engine)
                    ttsReady = true
                    if (currentUtteranceId == null) {
                        drainNext()
                    }
                } else {
                    Log.w(TAG, "TextToSpeech initialization failed with status=$status")
                    ttsReady = false
                    val callbacks = buildList {
                        currentOnComplete?.let(::add)
                        queue.mapNotNullTo(this) { it.onComplete }
                    }
                    currentUtteranceId = null
                    currentOnComplete = null
                    queue.clear()
                    abandonSpeechFocus()
                    callbacks.forEach { it.invoke() }
                }
            }
        }
    }

    private fun configureEngine(engine: TextToSpeech) {
        val esEs = Locale.forLanguageTag("es-ES")
        val langResult = engine.setLanguage(esEs)
        if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
            engine.setLanguage(Locale.forLanguageTag("es"))
        }
        engine.setAudioAttributes(speechAttributes)
        engine.setSpeechRate(speechRate)
        engine.setOnUtteranceProgressListener(
            object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) = Unit

                override fun onDone(utteranceId: String?) {
                    onUtteranceFinished(utteranceId)
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    onUtteranceFinished(utteranceId)
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    Log.w(TAG, "TTS utterance error code=$errorCode")
                    onUtteranceFinished(utteranceId)
                }

                override fun onStop(utteranceId: String?, interrupted: Boolean) {
                    onUtteranceFinished(utteranceId)
                }
            },
        )
    }

    private fun onUtteranceFinished(utteranceId: String?) {
        runOnMain {
            if (utteranceId == null || currentUtteranceId == utteranceId) {
                val callback = currentOnComplete
                currentUtteranceId = null
                currentOnComplete = null
                callback?.invoke()
                drainNext()
            }
        }
    }

    private fun drainNext() {
        val engine = tts
        if (!ttsReady || engine == null) return
        val next = queue.removeFirstOrNull()
        if (next == null) {
            currentUtteranceId = null
            currentOnComplete = null
            abandonSpeechFocus()
            return
        }
        requestSpeechFocus(next.focusGain)
        currentUtteranceId = next.id
        currentOnComplete = next.onComplete
        engine.setSpeechRate(speechRate)
        val result = runCatching {
            engine.speak(next.text, TextToSpeech.QUEUE_FLUSH, null, next.id)
        }.getOrDefault(TextToSpeech.ERROR)
        if (result == TextToSpeech.ERROR) {
            Log.w(TAG, "TTS speak call returned ERROR")
            val callback = currentOnComplete
            currentUtteranceId = null
            currentOnComplete = null
            callback?.invoke()
            drainNext()
        }
    }

    private fun requestSpeechFocus(focusGain: Int) {
        val manager = audioManager ?: return
        if (speechFocusRequest == null) {
            val request = AudioFocusRequest.Builder(focusGain)
                .setAudioAttributes(speechAttributes)
                .setAcceptsDelayedFocusGain(false)
                .setWillPauseWhenDucked(focusGain == AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                .setOnAudioFocusChangeListener({ }, mainHandler)
                .build()
            speechFocusRequest = request
            runCatching { manager.requestAudioFocus(request) }
        }
    }

    private fun abandonSpeechFocus() {
        val request = speechFocusRequest ?: return
        speechFocusRequest = null
        runCatching { audioManager?.abandonAudioFocusRequest(request) }
    }

    private fun abandonListeningFocus() {
        val request = listeningFocusRequest ?: return
        listeningFocusRequest = null
        runCatching { audioManager?.abandonAudioFocusRequest(request) }
    }

    private fun runOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) block() else mainHandler.post(block)
    }
}
