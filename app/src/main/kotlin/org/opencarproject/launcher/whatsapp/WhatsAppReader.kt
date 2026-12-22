package org.opencarproject.launcher.whatsapp

import android.app.Notification
import android.content.Context
import android.os.Build
import android.service.notification.StatusBarNotification
import org.opencarproject.launcher.audio.AudioCoordinator
import org.opencarproject.launcher.core.model.LauncherSettings
import org.opencarproject.launcher.core.pure.NotificationSpeechParser
import org.opencarproject.launcher.core.pure.RawAppNotification
import org.opencarproject.launcher.core.util.appLabel
import org.opencarproject.launcher.presentation.overlay.CarOverlayHud
import org.opencarproject.launcher.presentation.widget.FloatingIsland

/**
 * Transient in-memory bridge between [org.opencarproject.launcher.data.source.LauncherNotificationListener]
 * and [AudioCoordinator] for incoming notifications across user-selected apps.
 *
 * Privacy guarantee:
 * - Processes title/sender/text strictly in RAM to build an immediate TTS utterance.
 * - Keeps only bounded per-notification signatures in RAM to avoid re-reading unchanged items;
 *   wiped on removal or disconnect.
 * - Never persists notifications to disk, logs them, or transmits them over the network.
 */
object WhatsAppReader {

    private const val MAX_TRACKED_KEYS = 48

    @Volatile
    private var autoReadEnabled: Boolean = true

    @Volatile
    private var includeGroups: Boolean = false

    @Volatile
    private var mutedPackages: Set<String> = emptySet()

    private val lock = Any()
    private val lastSignatureByKey = object : LinkedHashMap<String, String>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>?): Boolean =
            size > MAX_TRACKED_KEYS
    }

    /** Updates the in-memory settings mirror from [LauncherSettings]. */
    fun apply(settings: LauncherSettings) {
        autoReadEnabled = settings.whatsappAutoRead
        includeGroups = settings.whatsappIncludeGroups
        mutedPackages = settings.notificationMutedApps
    }

    /** Seeds existing notifications on listener connect so old unread items aren't spoken. */
    fun seedExisting(context: Context, notifications: Collection<StatusBarNotification>) {
        synchronized(lock) {
            lastSignatureByKey.clear()
            for (sbn in notifications) {
                val raw = sbn.toRawAppNotification(context)
                val parsed = NotificationSpeechParser.extract(
                    raw = raw,
                    mutedPackages = emptySet(),
                    includeWhatsAppGroups = true,
                    ownPackageName = context.packageName,
                ) ?: continue
                lastSignatureByKey[sbn.key] = parsed.signature
            }
        }
    }

    /** Clears all in-memory signatures when the notification listener disconnects. */
    fun clear() {
        synchronized(lock) {
            lastSignatureByKey.clear()
        }
    }

    /** Drops the in-memory signature for a dismissed notification. */
    fun onRemoved(key: String) {
        synchronized(lock) {
            lastSignatureByKey.remove(key)
        }
    }

    /**
     * Evaluates a newly posted notification and speaks it via [AudioCoordinator] if notification
     * auto-read is enabled, the app is not muted, and Smart Drive is currently in use.
     */
    fun onPosted(context: Context, sbn: StatusBarNotification) {
        val raw = sbn.toRawAppNotification(context)
        val parsed = NotificationSpeechParser.extract(
            raw = raw,
            mutedPackages = mutedPackages,
            includeWhatsAppGroups = includeGroups,
            ownPackageName = context.packageName,
        ) ?: return

        val isDuplicate = synchronized(lock) {
            val previous = lastSignatureByKey.put(sbn.key, parsed.signature)
            previous == parsed.signature
        }
        if (isDuplicate) return

        if (!autoReadEnabled || (!FloatingIsland.launcherVisible.value && !CarOverlayHud.active.value)) return

        AudioCoordinator.speak(context, parsed.utterance)
    }

    @Suppress("DEPRECATION")
    private fun StatusBarNotification.toRawAppNotification(context: Context): RawAppNotification {
        val notif = notification
        val extras = notif.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
            ?: extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
            .orEmpty()
        val conversationTitle = extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)?.toString()
        val isGroupConv = extras.getBoolean(Notification.EXTRA_IS_GROUP_CONVERSATION, false)

        var lastSender: String? = null
        var lastText: String? = null
        var msgTimestamp: Long = postTime

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val messages = extras.getParcelableArray(Notification.EXTRA_MESSAGES)
                ?.let { Notification.MessagingStyle.Message.getMessagesFromBundleArray(it) }
            val latest = messages?.lastOrNull()
            if (latest != null) {
                lastSender = (latest.senderPerson?.name ?: latest.sender)?.toString()
                lastText = latest.text?.toString()
                if (latest.timestamp > 0L) {
                    msgTimestamp = latest.timestamp
                }
            }
        }

        return RawAppNotification(
            packageName = packageName,
            appName = context.appLabel(packageName),
            isOngoing = isOngoing,
            isGroupSummary = notif.flags and Notification.FLAG_GROUP_SUMMARY != 0,
            category = notif.category,
            title = title,
            text = text,
            conversationTitle = conversationTitle,
            isGroupConversation = isGroupConv,
            lastMessageSender = lastSender,
            lastMessageText = lastText,
            messageTimestamp = msgTimestamp,
        )
    }
}
