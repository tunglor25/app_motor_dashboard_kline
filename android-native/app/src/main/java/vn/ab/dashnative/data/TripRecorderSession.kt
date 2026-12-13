package vn.ab.dashnative.data

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

private const val ACCURACY_FILTER_M = 30f
private const val EARTH_RADIUS_KM = 6371.0

/** In-memory accumulator for a single active recording, mirrors trip_tracker.js's live state. */
class TripRecorderSession {
    var startedAt: Long = 0L
        private set
    var totalDistanceKm: Double = 0.0
        private set
    var maxSpeedGpsKmh: Double = 0.0
        private set

    private var lastCoord: RoutePoint? = null
    private val routeCoords = mutableListOf<RoutePoint>()
    private var sumSpeedGps = 0.0
    private var sampleCountGps = 0

    private var maxSpeedEcu = 0.0
    private var sumSpeedEcu = 0.0
    private var sampleCountEcu = 0
    private var maxRpm = 0
    private var sumRpm = 0.0
    private var maxEct = 0
    private var lastEcuSampleMs = 0L

    fun start() {
        startedAt = System.currentTimeMillis()
        lastEcuSampleMs = startedAt
        totalDistanceKm = 0.0
        maxSpeedGpsKmh = 0.0
        lastCoord = null
        routeCoords.clear()
        sumSpeedGps = 0.0
        sampleCountGps = 0
        maxSpeedEcu = 0.0
        sumSpeedEcu = 0.0
        sampleCountEcu = 0
        maxRpm = 0
        sumRpm = 0.0
        maxEct = 0
    }

    // Points with accuracy worse than 30m are dropped entirely, matching trip_tracker.js.
    fun addGpsPoint(lat: Double, lng: Double, speedKmh: Double, timestamp: Long, accuracyM: Float) {
        if (accuracyM > ACCURACY_FILTER_M) return
        val point = RoutePoint(lat, lng, timestamp, speedKmh)
        lastCoord?.let { prev -> totalDistanceKm += haversineKm(prev.lat, prev.lng, lat, lng) }
        lastCoord = point
        routeCoords.add(point)
        if (speedKmh > maxSpeedGpsKmh) maxSpeedGpsKmh = speedKmh
        sumSpeedGps += speedKmh
        sampleCountGps++
    }

    fun addEcuSample(speed: Int?, rpm: Int?, ect: Int?) {
        val nowMs = System.currentTimeMillis()
        if (speed != null) {
            if (speed > maxSpeedEcu) maxSpeedEcu = speed.toDouble()
            if (speed > maxSpeedGpsKmh) maxSpeedGpsKmh = speed.toDouble()
            sumSpeedEcu += speed
            val dtSec = (nowMs - lastEcuSampleMs).coerceIn(0L, 2000L) / 1000.0
            if (sampleCountGps == 0 && speed > 0 && dtSec > 0) {
                totalDistanceKm += (speed / 3600.0) * dtSec
            }
        }
        lastEcuSampleMs = nowMs
        if (rpm != null) {
            if (rpm > maxRpm) maxRpm = rpm
            sumRpm += rpm
        }
        if (ect != null && ect > maxEct) maxEct = ect
        if (speed != null || rpm != null) sampleCountEcu++
    }

    fun stop(): TripRecord {
        val endTime = System.currentTimeMillis()
        return TripRecord(
            id = "trip_$startedAt",
            startTime = startedAt,
            endTime = endTime,
            duration = endTime - startedAt,
            totalDistance = totalDistanceKm,
            maxSpeedECU = maxSpeedEcu,
            maxSpeedGPS = maxSpeedGpsKmh,
            avgSpeedECU = if (sampleCountEcu > 0) sumSpeedEcu / sampleCountEcu else 0.0,
            avgSpeedGPS = if (sampleCountGps > 0) sumSpeedGps / sampleCountGps else 0.0,
            maxRPM = maxRpm,
            avgRPM = if (sampleCountEcu > 0) sumRpm / sampleCountEcu else 0.0,
            maxECT = maxEct,
            routeCoords = routeCoords.toList(),
            sampleCountECU = sampleCountEcu,
            sampleCountGPS = sampleCountGps,
        )
    }
}

// Same formula/constants as trip_tracker.js's deg2rad-based Haversine.
fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2).pow(2) + cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
    val c = 2 * atan2(sqrt(a), sqrt(1 - a))
    return EARTH_RADIUS_KM * c
}
