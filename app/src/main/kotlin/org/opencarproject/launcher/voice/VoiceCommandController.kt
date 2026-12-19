package org.opencarproject.launcher.voice

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.opencarproject.launcher.R
import org.opencarproject.launcher.audio.AudioCoordinator
import org.opencarproject.launcher.core.model.LauncherSettings
import org.opencarproject.launcher.core.pure.VoiceCommand
import org.opencarproject.launcher.core.pure.VoiceCommandParser
import org.opencarproject.launcher.data.source.MediaSessionSource
import org.opencarproject.launcher.presentation.widget.navigateToDestination
import org.opencarproject.launcher.presentation.widget.searchInMaps

/** Visual lifecycle phase of a single push-to-talk voice command session. */
enum class VoicePhase {
    IDLE,
    LISTENING,
    PROCESSING,
    FEEDBACK,
    ERROR,
}

/** UI state observed by the dock microphone button and status overlay. */
data class VoiceUiState(
    val phase: VoicePhase = VoicePhase.IDLE,
    val statusText: String = "",
    val transcript: String = "",
    val rmsDb: Float = 0f,
)

/**
 * Push-to-talk voice command controller backed by Android [SpeechRecognizer] (`es-ES`).
 *
 * - Activated exclusively by user button tap (never continuous/hotword listening).
 * - Coordinates audio focus with [AudioCoordinator] so music pauses while listening and spoken
 *   confirmations never overlap.
 * - Executes parsed [VoiceCommand] rules locally without external AI/LLM calls.
 */
class VoiceCommandController(
    context: Context,
    private val settingsProvider: () -> LauncherSettings,
    private val onEnterRestMode: () -> Unit,
    private val onExitRestMode: () -> Unit,
    private val onUserActivity: () -> Unit = {},
) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null

    private val _state = MutableStateFlow(VoiceUiState())
    val state: StateFlow<VoiceUiState> = _state.asStateFlow()

    private val clearBannerRunnable = Runnable {
        if (_state.value.phase == VoicePhase.FEEDBACK || _state.value.phase == VoicePhase.ERROR) {
            _state.value = VoiceUiState()
        }
    }

    fun hasAudioPermission(): Boolean =
        ContextCompat.checkSelfPermission(appContext, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED

    /** Toggles recognition: starts listening when idle, or cancels if already listening. */
    fun toggleListening() {
        onUserActivity()
        val current = _state.value.phase
        if (current == VoicePhase.LISTENING || current == VoicePhase.PROCESSING) {
            cancelListening()
        } else {
            startListening()
        }
    }

    /** Starts a single push-to-talk recognition session in Spanish (`es-ES`). */
    fun startListening() {
        runOnMain {
            onUserActivity()
            mainHandler.removeCallbacks(clearBannerRunnable)
            if (!hasAudioPermission()) {
                val msg = appContext.getString(R.string.voice_permission_required)
                showTerminalState(VoicePhase.ERROR, msg, speakText = null)
                return@runOnMain
            }
            if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
                val msg = appContext.getString(R.string.voice_unavailable)
                showTerminalState(VoicePhase.ERROR, msg, speakText = null)
                return@runOnMain
            }

            AudioCoordinator.stopSpeaking()
            AudioCoordinator.acquireListeningFocus(appContext)

            val instance = ensureRecognizer()
            if (instance == null) {
                AudioCoordinator.releaseListeningFocus()
                val msg = appContext.getString(R.string.voice_unavailable)
                showTerminalState(VoicePhase.ERROR, msg, speakText = null)
                return@runOnMain
            }

            _state.value = VoiceUiState(
                phase = VoicePhase.LISTENING,
                statusText = appContext.getString(R.string.voice_listening),
            )

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, LOCALE_ES)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, LOCALE_ES)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
            }
            runCatching { instance.startListening(intent) }
                .onFailure {
                    AudioCoordinator.releaseListeningFocus()
                    showTerminalState(
                        phase = VoicePhase.ERROR,
                        statusText = appContext.getString(R.string.voice_error_generic),
                        speakText = null,
                    )
                }
        }
    }

    /** Reports missing microphone permission after the runtime prompt is denied. */
    fun onPermissionDenied() {
        runOnMain {
            showTerminalState(
                phase = VoicePhase.ERROR,
                statusText = appContext.getString(R.string.voice_permission_required),
                speakText = null,
            )
        }
    }

    /** Cancels an active recognition session and resets the UI banner. */
    fun cancelListening() {
        runOnMain {
            mainHandler.removeCallbacks(clearBannerRunnable)
            runCatching { recognizer?.cancel() }
            AudioCoordinator.releaseListeningFocus()
            _state.value = VoiceUiState()
        }
    }

    /** Dismisses a feedback or error banner immediately. */
    fun dismissBanner() {
        runOnMain {
            if (_state.value.phase == VoicePhase.LISTENING || _state.value.phase == VoicePhase.PROCESSING) {
                cancelListening()
            } else {
                mainHandler.removeCallbacks(clearBannerRunnable)
                _state.value = VoiceUiState()
            }
        }
    }

    /** Releases the underlying [SpeechRecognizer] when the host UI disposes. */
    fun destroy() {
        runOnMain {
            mainHandler.removeCallbacks(clearBannerRunnable)
            AudioCoordinator.releaseListeningFocus()
            runCatching { recognizer?.destroy() }
            recognizer = null
            _state.value = VoiceUiState()
        }
    }

    private fun ensureRecognizer(): SpeechRecognizer? {
        recognizer?.let { return it }
        return runCatching {
            SpeechRecognizer.createSpeechRecognizer(appContext).also { sr ->
                sr.setRecognitionListener(listener)
                recognizer = sr
            }
        }.getOrNull()
    }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            _state.value = _state.value.copy(
                phase = VoicePhase.LISTENING,
                statusText = appContext.getString(R.string.voice_listening),
            )
        }

        override fun onBeginningOfSpeech() = Unit

        override fun onRmsChanged(rmsdB: Float) {
            if (_state.value.phase == VoicePhase.LISTENING) {
                _state.value = _state.value.copy(rmsDb = rmsdB)
            }
        }

        override fun onBufferReceived(buffer: ByteArray?) = Unit

        override fun onEndOfSpeech() {
            if (_state.value.phase == VoicePhase.LISTENING) {
                _state.value = _state.value.copy(
                    phase = VoicePhase.PROCESSING,
                    statusText = appContext.getString(R.string.voice_processing),
                    rmsDb = 0f,
                )
            }
        }

        override fun onError(error: Int) {
            AudioCoordinator.releaseListeningFocus()
            // Recreate on client/busy errors so the next tap starts fresh.
            if (error == SpeechRecognizer.ERROR_CLIENT || error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY) {
                runCatching { recognizer?.destroy() }
                recognizer = null
            }
            val messageRes = when (error) {
                SpeechRecognizer.ERROR_NO_MATCH,
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> R.string.voice_no_match
                SpeechRecognizer.ERROR_NETWORK,
                SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> R.string.voice_error_network
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> R.string.voice_permission_required
                else -> R.string.voice_error_generic
            }
            showTerminalState(
                phase = VoicePhase.ERROR,
                statusText = appContext.getString(messageRes),
                speakText = null,
            )
        }

        override fun onResults(results: Bundle?) {
            AudioCoordinator.releaseListeningFocus()
            val candidates = results
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                .orEmpty()
                .filter { it.isNotBlank() }
            if (candidates.isEmpty()) {
                showTerminalState(
                    phase = VoicePhase.ERROR,
                    statusText = appContext.getString(R.string.voice_no_match),
                    speakText = null,
                )
                return
            }
            handleCommand(candidates)
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val partial = partialResults
                ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (partial.isNotEmpty() && _state.value.phase == VoicePhase.LISTENING) {
                _state.value = _state.value.copy(transcript = partial)
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }

    private fun handleCommand(candidates: List<String>) {
        onUserActivity()
        val topTranscript = candidates.first()
        when (val cmd = VoiceCommandParser.parseBest(candidates)) {
            VoiceCommand.PlayMusic -> {
                MediaSessionSource.play(appContext)
                val msg = appContext.getString(R.string.voice_confirm_play)
                showTerminalState(VoicePhase.FEEDBACK, msg, speakText = msg, transcript = topTranscript)
            }
            VoiceCommand.PauseMusic -> {
                MediaSessionSource.pause()
                val msg = appContext.getString(R.string.voice_confirm_pause)
                showTerminalState(VoicePhase.FEEDBACK, msg, speakText = msg, transcript = topTranscript)
            }
            VoiceCommand.NextTrack -> {
                MediaSessionSource.skipToNext()
                val msg = appContext.getString(R.string.voice_confirm_next)
                showTerminalState(VoicePhase.FEEDBACK, msg, speakText = msg, transcript = topTranscript)
            }
            VoiceCommand.PreviousTrack -> {
                MediaSessionSource.skipToPrevious()
                val msg = appContext.getString(R.string.voice_confirm_previous)
                showTerminalState(VoicePhase.FEEDBACK, msg, speakText = msg, transcript = topTranscript)
            }
            VoiceCommand.NavigateHome -> {
                val currentSettings = settingsProvider()
                val home = currentSettings.homeAddress.trim()
                if (home.isEmpty()) {
                    val msg = appContext.getString(R.string.voice_home_not_set)
                    showTerminalState(VoicePhase.ERROR, msg, speakText = msg, transcript = topTranscript)
                } else {
                    onExitRestMode()
                    val msg = appContext.getString(R.string.voice_confirm_nav_home)
                    showTerminalState(VoicePhase.FEEDBACK, msg, speakText = msg, transcript = topTranscript)
                    appContext.navigateToDestination(home, currentSettings.splitScreenMode)
                }
            }
            is VoiceCommand.NavigateTo -> {
                onExitRestMode()
                val msg = appContext.getString(R.string.voice_confirm_nav_to, cmd.destination)
                showTerminalState(VoicePhase.FEEDBACK, msg, speakText = msg, transcript = topTranscript)
                appContext.navigateToDestination(cmd.destination, settingsProvider().splitScreenMode)
            }
            is VoiceCommand.SearchPlace -> {
                onExitRestMode()
                val msg = appContext.getString(R.string.voice_confirm_search, cmd.query)
                showTerminalState(VoicePhase.FEEDBACK, msg, speakText = msg, transcript = topTranscript)
                appContext.searchInMaps(cmd.query, settingsProvider().splitScreenMode)
            }
            VoiceCommand.EnterRestMode -> {
                onEnterRestMode()
                val msg = appContext.getString(R.string.voice_confirm_rest_on)
                showTerminalState(VoicePhase.FEEDBACK, msg, speakText = msg, transcript = topTranscript)
            }
            VoiceCommand.ExitRestMode -> {
                onExitRestMode()
                val msg = appContext.getString(R.string.voice_confirm_rest_off)
                showTerminalState(VoicePhase.FEEDBACK, msg, speakText = msg, transcript = topTranscript)
            }
            is VoiceCommand.Unknown -> {
                val status = appContext.getString(R.string.voice_not_understood, cmd.rawText)
                val ttsNotice = appContext.getString(R.string.voice_not_understood_tts)
                showTerminalState(VoicePhase.ERROR, status, speakText = ttsNotice, transcript = cmd.rawText)
            }
        }
    }

    private fun showTerminalState(
        phase: VoicePhase,
        statusText: String,
        speakText: String?,
        transcript: String = "",
    ) {
        _state.value = VoiceUiState(
            phase = phase,
            statusText = statusText,
            transcript = transcript,
            rmsDb = 0f,
        )
        if (!speakText.isNullOrBlank()) {
            AudioCoordinator.speak(appContext, speakText)
        }
        mainHandler.removeCallbacks(clearBannerRunnable)
        mainHandler.postDelayed(clearBannerRunnable, BANNER_DURATION_MS)
    }

    private fun runOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) block() else mainHandler.post(block)
    }

    companion object {
        private const val LOCALE_ES = "es-ES"
        private const val BANNER_DURATION_MS = 3_500L
    }
}
