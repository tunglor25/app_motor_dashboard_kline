package vn.ab.dashnative.data

import android.os.SystemClock

/**
 * In-memory-only distance accumulation from speed deltas, mirroring the
 * dist = speed * deltaMs/3600000 logic in ECUController.updateComputed() from
 * www/js/data_engine.js. No persistence in phase 1 (trip screens are out of
 * scope), unlike the web app which saves tripA to localStorage.
 */
class TripOdometer {
    private var distanceKm = 0.0
    private var lastUpdateMs: Long? = null

    fun onSpeedSample(speedKmh: Int): Double {
        val now = SystemClock.elapsedRealtime()
        val previous = lastUpdateMs
        lastUpdateMs = now
        if (previous != null) {
            val deltaMs = now - previous
            distanceKm += speedKmh * deltaMs / 3_600_000.0
        }
        return distanceKm
    }

    fun reset() {
        distanceKm = 0.0
        lastUpdateMs = null
    }
}
