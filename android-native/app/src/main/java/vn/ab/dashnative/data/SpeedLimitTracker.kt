package vn.ab.dashnative.data

import android.annotation.SuppressLint
import android.content.Context
import android.os.Looper
import android.util.Log
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

// Same endpoint/key and >300m requery threshold as www/js/gps_manager.js.
private const val TOMTOM_KEY = "TNsjEBPR6I6MSu4Lwq1O3YO8udmg5aU3"
private const val REQUERY_METERS = 300.0
private const val LOCATION_INTERVAL_MS = 5000L
private const val EARTH_RADIUS_M = 6371000.0
private const val OVERPASS_RADIUS_M = 200
private const val TAG = "SpeedLimitTracker"

/**
 * Reverse-geocodes the current GPS position to a posted speed limit. Tries
 * TomTom first (matches gps_manager.js), then falls back to OSM Overpass'
 * community-mapped maxspeed tags -- confirmed on real hardware that TomTom's
 * response is valid (200, correct address) but simply has no speedLimit field
 * for most Vietnamese roads outside major highways; Overpass has better odds
 * for secondary roads since it's crowd-sourced rather than commercial-survey data.
 */
class SpeedLimitTracker(private val context: Context, private val scope: CoroutineScope) {
    private val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)
    private var locationCallback: LocationCallback? = null
    private var lastQueryLat: Double? = null
    private var lastQueryLng: Double? = null

    private val _speedLimitKmh = MutableStateFlow(0)
    val speedLimitKmh: StateFlow<Int> = _speedLimitKmh.asStateFlow()

    @SuppressLint("MissingPermission")
    fun start() {
        if (locationCallback != null) return
        Log.d(TAG, "start() - requesting location updates")
        val request = LocationRequest.Builder(Priority.PRIORITY_BALANCED_POWER_ACCURACY, LOCATION_INTERVAL_MS).build()
        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val location = result.lastLocation ?: run {
                    Log.w(TAG, "onLocationResult with null lastLocation")
                    return
                }
                Log.d(TAG, "location fix: lat=${location.latitude} lng=${location.longitude} accuracy=${location.accuracy}")
                maybeQuery(location.latitude, location.longitude)
            }
        }
        locationCallback = callback
        fusedLocationClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
            .addOnFailureListener { e -> Log.e(TAG, "requestLocationUpdates failed", e) }
    }

    fun stop() {
        Log.d(TAG, "stop()")
        locationCallback?.let { fusedLocationClient.removeLocationUpdates(it) }
        locationCallback = null
        lastQueryLat = null
        lastQueryLng = null
        _speedLimitKmh.value = 0
    }

    private fun maybeQuery(lat: Double, lng: Double) {
        val lastLat = lastQueryLat
        val lastLng = lastQueryLng
        val shouldQuery = lastLat == null || lastLng == null || haversineMeters(lastLat, lastLng, lat, lng) > REQUERY_METERS
        if (!shouldQuery) return
        lastQueryLat = lat
        lastQueryLng = lng
        scope.launch(Dispatchers.IO) {
            val fromTomTom = fetchFromTomTom(lat, lng)
            val result = fromTomTom ?: run {
                Log.d(TAG, "TomTom had no speedLimit for this address, trying OSM Overpass")
                fetchFromOverpass(lat, lng)
            }
            _speedLimitKmh.value = result ?: 0
        }
    }

    private fun fetchFromTomTom(lat: Double, lng: Double): Int? {
        return try {
            val url = URL("https://api.tomtom.com/search/2/reverseGeocode/$lat,$lng.json?key=$TOMTOM_KEY&returnSpeedLimit=true")
            val body = httpGet(url) ?: return null
            val addresses = JSONObject(body).optJSONArray("addresses") ?: return null
            if (addresses.length() == 0) return null
            val speedLimitStr = addresses.getJSONObject(0).optJSONObject("address")?.optString("speedLimit")
            val parsed = speedLimitStr?.let { Regex("\\d+").find(it)?.value?.toIntOrNull() }
            Log.d(TAG, "TomTom parsed speedLimit=$parsed (raw=$speedLimitStr)")
            parsed
        } catch (e: Exception) {
            Log.e(TAG, "fetchFromTomTom failed", e)
            null
        }
    }

    private fun fetchFromOverpass(lat: Double, lng: Double): Int? {
        return try {
            val query = "[out:json][timeout:5];way(around:$OVERPASS_RADIUS_M,$lat,$lng)[highway][maxspeed];out tags 1;"
            val encoded = URLEncoder.encode(query, "UTF-8")
            val url = URL("https://overpass-api.de/api/interpreter?data=$encoded")
            val body = httpGet(url) ?: return null
            val elements = JSONObject(body).optJSONArray("elements") ?: return null
            if (elements.length() == 0) {
                Log.d(TAG, "Overpass found no tagged ways within ${OVERPASS_RADIUS_M}m")
                return null
            }
            val maxspeedStr = elements.getJSONObject(0).optJSONObject("tags")?.optString("maxspeed")
            val parsed = maxspeedStr?.let { Regex("\\d+").find(it)?.value?.toIntOrNull() }
            Log.d(TAG, "Overpass parsed speedLimit=$parsed (raw=$maxspeedStr)")
            parsed
        } catch (e: Exception) {
            Log.e(TAG, "fetchFromOverpass failed", e)
            null
        }
    }

    private fun httpGet(url: URL): String? {
        val connection = url.openConnection() as HttpURLConnection
        connection.connectTimeout = 5000
        connection.readTimeout = 5000
        // Works around a known HttpURLConnection bug where a pooled keep-alive
        // socket from a prior request (e.g. the TomTom call just before this)
        // gets reused after it's already been closed, surfacing as
        // "SocketException: socket is closed" -- consistently reproduced here
        // hitting overpass-api.de right after api.tomtom.com.
        connection.setRequestProperty("Connection", "close")
        return try {
            val responseCode = connection.responseCode
            val body = (if (responseCode in 200..299) connection.inputStream else connection.errorStream)
                ?.bufferedReader()?.use { it.readText() } ?: ""
            Log.d(TAG, "GET ${url.host} code=$responseCode body=${body.take(200)}")
            if (responseCode in 200..299) body else null
        } finally {
            connection.disconnect()
        }
    }
}

private fun haversineMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2).pow(2) + cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
    val c = 2 * atan2(sqrt(a), sqrt(1 - a))
    return EARTH_RADIUS_M * c
}
