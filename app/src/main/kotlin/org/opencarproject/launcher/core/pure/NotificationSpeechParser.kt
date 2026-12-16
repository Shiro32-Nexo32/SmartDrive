package org.opencarproject.launcher.core.pure

/** Transient in-memory snapshot of any system notification. */
data class RawAppNotification(
    val packageName: String,
    val appName: String,
    val isOngoing: Boolean,
    val isGroupSummary: Boolean,
    val category: String?,
    val title: String,
    val text: String,
    val conversationTitle: String? = null,
    val isGroupConversation: Boolean = false,
    val lastMessageSender: String? = null,
    val lastMessageText: String? = null,
    val messageTimestamp: Long = 0L,
)

/** Validated in-memory spoken announcement for any allowed app notification. */
data class SpokenNotification(
    val utterance: String,
    val signature: String,
)

/**
 * Pure in-memory filter and formatter for reading incoming notifications from any user-selected app.
 *
 * - Respects [mutedPackages] so users can enable/disable specific apps in Settings.
 * - Delegates WhatsApp (`com.whatsapp`, `com.whatsapp.w4b`) to [WhatsAppNotificationParser] to
 *   filter summary lines and respect [includeWhatsAppGroups].
 * - Filters out ongoing tasks, calls, navigation guidance, media transport, and system noise.
 */
object NotificationSpeechParser {

    private val BLOCKED_CATEGORIES: Set<String> = setOf(
        "call",
        "service",
        "progress",
        "sys",
        "status",
        "transport",
        "navigation",
    )

    private val IGNORED_PACKAGES: Set<String> = setOf(
        "android",
        "com.android.systemui",
        "com.google.android.apps.maps",
        "com.waze",
    )

    fun extract(
        raw: RawAppNotification,
        mutedPackages: Set<String>,
        includeWhatsAppGroups: Boolean,
        ownPackageName: String,
    ): SpokenNotification? {
        if (raw.packageName == ownPackageName) return null
        if (raw.packageName in mutedPackages) return null
        if (raw.packageName in IGNORED_PACKAGES) return null
        if (raw.isOngoing || raw.isGroupSummary) return null
        if (raw.category?.lowercase() in BLOCKED_CATEGORIES) return null

        if (raw.packageName in WhatsAppNotificationParser.WHATSAPP_PACKAGES) {
            val wa = WhatsAppNotificationParser.extract(
                raw = RawWhatsAppNotification(
                    packageName = raw.packageName,
                    isOngoing = raw.isOngoing,
                    isGroupSummary = raw.isGroupSummary,
                    category = raw.category,
                    title = raw.title,
                    text = raw.text,
                    conversationTitle = raw.conversationTitle,
                    isGroupConversation = raw.isGroupConversation,
                    lastMessageSender = raw.lastMessageSender,
                    lastMessageText = raw.lastMessageText,
                    messageTimestamp = raw.messageTimestamp,
                ),
                includeGroups = includeWhatsAppGroups,
            ) ?: return null
            return SpokenNotification(
                utterance = WhatsAppNotificationParser.formatAnnouncement(wa),
                signature = "${raw.packageName}|${wa.signature}",
            )
        }

        val cleanApp = raw.appName.trim().ifEmpty { raw.packageName }
        val cleanTitle = raw.title.trim()
        val cleanText = (raw.lastMessageText?.takeIf { it.isNotBlank() } ?: raw.text).trim()
        if (cleanTitle.isEmpty() && cleanText.isEmpty()) return null
        if (WhatsAppNotificationParser.isSummaryText(cleanText) && cleanTitle.equals(cleanApp, ignoreCase = true)) {
            return null
        }

        val body = when {
            cleanTitle.isEmpty() -> cleanText
            cleanText.isEmpty() || cleanTitle.equals(cleanText, ignoreCase = true) -> cleanTitle
            cleanTitle.equals(cleanApp, ignoreCase = true) -> cleanText
            else -> "$cleanTitle. $cleanText"
        }

        return SpokenNotification(
            utterance = "Notificación de $cleanApp: $body",
            signature = "${raw.packageName}|$cleanTitle|$cleanText|${raw.messageTimestamp}",
        )
    }
}
