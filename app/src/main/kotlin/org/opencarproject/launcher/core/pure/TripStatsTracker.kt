package org.opencarproject.launcher.core.pure

/** Immutable snapshot of the current driving session metrics. */
data class TripSnapshot(
    val distanceKm: Double = 0.0,
    val elapsedMs: Long = 0L,
    val currentKmh: Float = 0f,
    val averageKmh: Float = 0f,
    val maxKmh: Float = 0f,
)

/**
 * Pure Kotlin trip accumulator fed by speed samples (GPS or sensors).
 * Keeps stats strictly in RAM for the current Smart Drive session.
 */
class TripStatsTracker {

    private var startedAtMs: Long? = null
    private var lastSampleAtMs: Long? = null
    private var totalDistanceMeters: Double = 0.0
    private var maxKmh: Float = 0f
    private var currentKmh: Float = 0f

    fun reset(nowMs: Long? = null) {
        startedAtMs = nowMs
        lastSampleAtMs = nowMs
        totalDistanceMeters = 0.0
        maxKmh = 0f
        currentKmh = 0f
    }

    fun recordSpeed(kmh: Float, nowMs: Long): TripSnapshot {
        val safeKmh = kmh.coerceAtLeast(0f).let { if (it < 1.2f) 0f else it }
        if (startedAtMs == null) startedAtMs = nowMs

        val prevAt = lastSampleAtMs
        if (prevAt != null && nowMs > prevAt) {
            val dtSec = ((nowMs - prevAt).coerceAtMost(10_000L)) / 1000.0
            val speedMs = safeKmh / 3.6
            totalDistanceMeters += speedMs * dtSec
        }
        lastSampleAtMs = nowMs
        currentKmh = safeKmh
        if (safeKmh > maxKmh) maxKmh = safeKmh

        return snapshot(nowMs)
    }

    fun snapshot(nowMs: Long): TripSnapshot {
        val start = startedAtMs ?: return TripSnapshot()
        val elapsedMs = (nowMs - start).coerceAtLeast(0L)
        val distanceKm = totalDistanceMeters / 1000.0
        val avgKmh = if (elapsedMs >= 5_000L) {
            ((distanceKm / (elapsedMs / 3_600_000.0)).toFloat()).coerceAtLeast(0f)
        } else {
            0f
        }
        return TripSnapshot(
            distanceKm = distanceKm,
            elapsedMs = elapsedMs,
            currentKmh = currentKmh,
            averageKmh = avgKmh,
            maxKmh = maxKmh,
        )
    }

    companion object {
        fun formatElapsed(elapsedMs: Long): String {
            val totalSeconds = (elapsedMs / 1000L).coerceAtLeast(0L)
            val hours = totalSeconds / 3600L
            val minutes = (totalSeconds % 3600L) / 60L
            val seconds = totalSeconds % 60L
            return if (hours > 0) {
                String.format(java.util.Locale.ROOT, "%d:%02d:%02d", hours, minutes, seconds)
            } else {
                String.format(java.util.Locale.ROOT, "%02d:%02d", minutes, seconds)
            }
        }
    }
}
