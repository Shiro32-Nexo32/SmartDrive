package org.opencarproject.launcher.core.pure

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class RestModePolicyTest {

    @Test
    fun schedulesAutoRestOnlyWhenIdleAndNotNavigating() {
        assertTrue(
            RestModePolicy.shouldScheduleAutoRest(
                autoRestEnabled = true,
                isRestModeActive = false,
                isNavigating = false,
                isEditing = false,
                hasModalOpen = false,
                isVoiceBusy = false,
            ),
        )
        assertFalse(
            RestModePolicy.shouldScheduleAutoRest(
                autoRestEnabled = true,
                isRestModeActive = false,
                isNavigating = true,
                isEditing = false,
                hasModalOpen = false,
                isVoiceBusy = false,
            ),
        )
        assertFalse(
            RestModePolicy.shouldScheduleAutoRest(
                autoRestEnabled = false,
                isRestModeActive = false,
                isNavigating = false,
                isEditing = false,
                hasModalOpen = false,
                isVoiceBusy = false,
            ),
        )
    }

    @Test
    fun remainingDelayClampsAndSubtractsElapsedTime() {
        assertEquals(90_000L, RestModePolicy.remainingDelayMs(lastInteractionMs = 10_000L, nowMs = 40_000L, timeoutMinutes = 2))
        assertEquals(0L, RestModePolicy.remainingDelayMs(lastInteractionMs = 10_000L, nowMs = 200_000L, timeoutMinutes = 2))
    }

    @Test
    fun formatsDateInSpanishWithCapitalizedLeadingLetter() {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(2026, Calendar.DECEMBER, 16, 12, 0, 0)
        }
        val formatted = RestModePolicy.formatSpanishDate(cal.time)
        assertTrue(formatted.first().isUpperCase())
        assertTrue(formatted.contains("diciembre", ignoreCase = true))
    }
}
