package org.opencarproject.launcher.core.pure

import org.junit.Assert.assertEquals
import org.junit.Test

class TripStatsTrackerTest {

    @Test
    fun accumulatesDistanceAverageAndMaxSpeed() {
        val tracker = TripStatsTracker()
        // Start at t = 0
        tracker.recordSpeed(0f, 0L)
        // Drive at 72 km/h (20 m/s) for 10 seconds -> 200 m (0.2 km)
        val snap1 = tracker.recordSpeed(72f, 10_000L)
        assertEquals(0.2, snap1.distanceKm, 0.001)
        assertEquals(10_000L, snap1.elapsedMs)
        assertEquals(72f, snap1.currentKmh, 0.01f)
        assertEquals(72f, snap1.maxKmh, 0.01f)
        assertEquals(72f, snap1.averageKmh, 0.5f)

        // Slow down to 36 km/h (10 m/s) for 10 seconds -> +100 m (0.3 km total)
        val snap2 = tracker.recordSpeed(36f, 20_000L)
        assertEquals(0.3, snap2.distanceKm, 0.001)
        assertEquals(72f, snap2.maxKmh, 0.01f)
        assertEquals(54f, snap2.averageKmh, 0.5f)
    }

    @Test
    fun ignoresLowSpeedNoiseAndCapsHugeGaps() {
        val tracker = TripStatsTracker()
        tracker.recordSpeed(0f, 0L)
        val jitter = tracker.recordSpeed(0.8f, 5_000L)
        assertEquals(0f, jitter.currentKmh, 0.001f)
        assertEquals(0.0, jitter.distanceKm, 0.0001)

        // Gap of 60 s is clamped to 10 s at 36 km/h (10 m/s) -> 100 m
        val gap = tracker.recordSpeed(36f, 65_000L)
        assertEquals(0.1, gap.distanceKm, 0.001)
    }

    @Test
    fun resetClearsAccumulatedValuesAndFormatsElapsed() {
        val tracker = TripStatsTracker()
        tracker.recordSpeed(60f, 0L)
        tracker.recordSpeed(60f, 10_000L)
        tracker.reset(20_000L)
        val after = tracker.snapshot(25_000L)
        assertEquals(0.0, after.distanceKm, 0.0001)
        assertEquals(0f, after.maxKmh, 0.001f)
        assertEquals(5_000L, after.elapsedMs)

        assertEquals("00:05", TripStatsTracker.formatElapsed(5_000L))
        assertEquals("02:15", TripStatsTracker.formatElapsed(135_000L))
        assertEquals("1:05:03", TripStatsTracker.formatElapsed(3_903_000L))
    }
}
