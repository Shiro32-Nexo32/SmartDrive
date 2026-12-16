package org.opencarproject.launcher.core.pure

/** Snapshot of WhatsApp notification fields extracted transiently in memory. */
data class RawWhatsAppNotification(
    val packageName: String,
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

/** Validated in-memory WhatsApp message ready for transient TTS announcement. */
data class WhatsAppSpokenMessage(
    val sender: String,
    val text: String,
    val isGroup: Boolean,
    val signature: String,
)

/**
 * Pure filter and extractor for incoming WhatsApp notifications (`com.whatsapp` and
 * `com.whatsapp.w4b`).
 *
 * - Filters out ongoing calls/uploads, Android group summaries, and textual summary lines such as
 *   "3 mensajes nuevos" or "4 mensajes de 2 chats".
 * - Respects [includeGroups] (disabled by default in Smart Drive).
 * - Never stores or logs any message history.
 */
object WhatsAppNotificationParser {

    val WHATSAPP_PACKAGES: Set<String> = setOf(
        "com.whatsapp",
        "com.whatsapp.w4b",
    )

    private val BLOCKED_CATEGORIES: Set<String> = setOf(
        "call",
        "service",
        "progress",
        "sys",
        "status",
    )

    private val APP_TITLES: Set<String> = setOf(
        "whatsapp",
        "whatsapp business",
    )

    private val SUMMARY_PATTERNS: List<Regex> = listOf(
        Regex("^\\d+\\s+mensajes?\\s+nuevos?$", RegexOption.IGNORE_CASE),
        Regex("^\\d+\\s+mensajes?\\s+de\\s+\\d+\\s+chats?$", RegexOption.IGNORE_CASE),
        Regex("^\\d+\\s+new\\s+messages?$", RegexOption.IGNORE_CASE),
        Regex("^\\d+\\s+messages?\\s+from\\s+\\d+\\s+chats?$", RegexOption.IGNORE_CASE),
        Regex("^mensajes?\\s+nuevos?$", RegexOption.IGNORE_CASE),
        Regex("^new\\s+messages?$", RegexOption.IGNORE_CASE),
        Regex("^buscando\\s+mensajes\\s+nuevos.*$", RegexOption.IGNORE_CASE),
        Regex("^checking\\s+for\\s+new\\s+messages.*$", RegexOption.IGNORE_CASE),
        Regex("^whatsapp\\s+web.*$", RegexOption.IGNORE_CASE),
        Regex("^copia\\s+de\\s+seguridad.*$", RegexOption.IGNORE_CASE),
    )

    /** Matches titles like "Familia (3 mensajes): Mamá" or "Work (2 messages): Ana". */
    private val GROUP_COUNT_COLON_TITLE = Regex(
        "^(.+?)\\s*\\(\\d+\\s+(?:mensajes?|messages?)\\)\\s*:\\s*(.+)$",
        RegexOption.IGNORE_CASE,
    )

    /** Matches titles with unread suffix like "Carlos (2 mensajes)". */
    private val TRAILING_COUNT_SUFFIX = Regex(
        "\\s*\\(\\d+\\s+(?:mensajes?|messages?)\\)\\s*$",
        RegexOption.IGNORE_CASE,
    )

    /**
     * Extracts a speakable [WhatsAppSpokenMessage] or returns `null` if the notification is not a
     * speakable WhatsApp message (wrong package, summary, call, or filtered group chat).
     */
    fun extract(
        raw: RawWhatsAppNotification,
        includeGroups: Boolean,
    ): WhatsAppSpokenMessage? {
        if (raw.packageName !in WHATSAPP_PACKAGES) return null
        if (raw.isOngoing || raw.isGroupSummary) return null
        if (raw.category?.lowercase() in BLOCKED_CATEGORIES) return null

        val rawBody = (raw.lastMessageText?.takeIf { it.isNotBlank() } ?: raw.text).trim()
        if (rawBody.isEmpty() || isSummaryText(rawBody)) return null

        val cleanTitle = raw.title.trim()
        val cleanConvTitle = raw.conversationTitle?.trim()?.takeIf { it.isNotEmpty() }
        val cleanMsgSender = raw.lastMessageSender?.trim()?.takeIf { it.isNotEmpty() }

        val groupTitleMatch = GROUP_COUNT_COLON_TITLE.matchEntire(cleanTitle)
        val isGroup = raw.isGroupConversation ||
            groupTitleMatch != null ||
            (cleanConvTitle != null && cleanMsgSender != null && !cleanConvTitle.equals(cleanMsgSender, ignoreCase = true)) ||
            (cleanConvTitle != null && !cleanConvTitle.equals(cleanTitle.replace(TRAILING_COUNT_SUFFIX, ""), ignoreCase = false) && ':' in cleanTitle)

        if (isGroup && !includeGroups) return null

        val resolvedSender: String
        val resolvedBody: String

        when {
            cleanMsgSender != null -> {
                resolvedSender = cleanMsgSender.replace(TRAILING_COUNT_SUFFIX, "").trim()
                resolvedBody = rawBody
            }
            groupTitleMatch != null -> {
                resolvedSender = groupTitleMatch.groupValues[2].trim()
                resolvedBody = rawBody
            }
            isGroup && ':' in cleanTitle -> {
                resolvedSender = cleanTitle.substringAfterLast(':').trim()
                resolvedBody = rawBody
            }
            isGroup && ':' in rawBody -> {
                resolvedSender = rawBody.substringBefore(':').trim()
                resolvedBody = rawBody.substringAfter(':').trim()
            }
            else -> {
                resolvedSender = cleanTitle.replace(TRAILING_COUNT_SUFFIX, "").trim()
                resolvedBody = rawBody
            }
        }

        if (resolvedSender.isEmpty() || resolvedBody.isEmpty()) return null
        if (resolvedSender.lowercase() in APP_TITLES) return null
        if (isSummaryText(resolvedSender) || isSummaryText(resolvedBody)) return null

        val signature = "$resolvedSender|$resolvedBody|${raw.messageTimestamp}"
        return WhatsAppSpokenMessage(
            sender = resolvedSender,
            text = resolvedBody,
            isGroup = isGroup,
            signature = signature,
        )
    }

    /** Formats the Spanish TTS utterance for [AudioCoordinator]. */
    fun formatAnnouncement(message: WhatsAppSpokenMessage): String =
        "Mensaje de ${message.sender}: ${message.text}"

    internal fun isSummaryText(text: String): Boolean {
        val normalized = text.trim()
        if (normalized.isEmpty()) return true
        return SUMMARY_PATTERNS.any { it.matches(normalized) }
    }
}
