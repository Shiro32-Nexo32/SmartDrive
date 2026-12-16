package org.opencarproject.launcher.core.pure

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Pure policy rules for Smart Drive's Rest Mode (inactivity gating, remaining delay, and Spanish
 * date formatting).
 */
object RestModePolicy {

    private val LOCALE_ES: Locale = Locale.forLanguageTag("es-ES")

    /**
     * Returns `true` only when automatic Rest Mode should count down toward activation.
     * Suppressed whenever turn-by-turn navigation is active, layout editing or sheets are open,
     * or a voice session is active.
     */
    fun shouldScheduleAutoRest(
        autoRestEnabled: Boolean,
        isRestModeActive: Boolean,
        isNavigating: Boolean,
        isEditing: Boolean,
        hasModalOpen: Boolean,
        isVoiceBusy: Boolean,
    ): Boolean = autoRestEnabled &&
        !isRestModeActive &&
        !isNavigating &&
        !isEditing &&
        !hasModalOpen &&
        !isVoiceBusy

    /** Remaining milliseconds until Rest Mode should activate (0 if the timeout has elapsed). */
    fun remainingDelayMs(
        lastInteractionMs: Long,
        nowMs: Long,
        timeoutMinutes: Int,
    ): Long {
        val clampedMinutes = timeoutMinutes.coerceIn(RestModeTimeoutMinutesRange)
        val timeoutMs = clampedMinutes * 60_000L
        val elapsed = (nowMs - lastInteractionMs).coerceAtLeast(0L)
        return (timeoutMs - elapsed).coerceAtLeast(0L)
    }

    /** Formats [date] in Spanish (`es-ES`), e.g. `"Miércoles, 16 de diciembre"`. */
    fun formatSpanishDate(date: Date): String {
        val raw = SimpleDateFormat("EEEE, d 'de' MMMM", LOCALE_ES).format(date)
        return raw.replaceFirstChar { if (it.isLowerCase()) it.titlecase(LOCALE_ES) else it.toString() }
    }
}
