package vn.ab.dashnative.data

data class RoutePoint(
    val lat: Double,
    val lng: Double,
    val timestamp: Long,
    val speedGPS: Double,
)

/** Exact field-for-field mirror of the trip object saved by www/js/trip_tracker.js. */
data class TripRecord(
    val id: String,
    val startTime: Long,
    val endTime: Long,
    val duration: Long,
    val totalDistance: Double,
    val maxSpeedECU: Double,
    val maxSpeedGPS: Double,
    val avgSpeedECU: Double,
    val avgSpeedGPS: Double,
    val maxRPM: Int,
    val avgRPM: Double,
    val maxECT: Int,
    val fuelConsumed: Double = 0.0, // always 0 -- never set natively, matches the web app (dead field, fuel calc is fake there too)
    val routeCoords: List<RoutePoint> = emptyList(),
    val sampleCountECU: Int,
    val sampleCountGPS: Int,
)
