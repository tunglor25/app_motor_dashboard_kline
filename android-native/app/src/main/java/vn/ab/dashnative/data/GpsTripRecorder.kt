package vn.ab.dashnative.data

import android.annotation.SuppressLint
import android.content.Context
import android.os.Looper
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class LiveTripStats(
    val distanceKm: Double = 0.0,
    val elapsedMs: Long = 0L,
    val maxSpeedGpsKmh: Double = 0.0,
)

private const val LOCATION_INTERVAL_MS = 1000L

/**
 * Combines GPS updates (matching gps_manager.js's watchPosition options) with an
 * in-memory TripRecorderSession, persisting the finished trip via TripRepository.
 * Mirrors trip_tracker.js's start()/stop()/addGPSPoint()/addECUData() flow.
 */
class GpsTripRecorder(context: Context, private val tripRepository: TripRepository) {
    private val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var session: TripRecorderSession? = null
    private var locationCallback: LocationCallback? = null
    private var tickJob: Job? = null

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _liveStats = MutableStateFlow(LiveTripStats())
    val liveStats: StateFlow<LiveTripStats> = _liveStats.asStateFlow()

    @SuppressLint("MissingPermission")
    fun start() {
        if (_isRecording.value) return
        val activeSession = TripRecorderSession().also { it.start() }
        session = activeSession
        _isRecording.value = true
        _liveStats.value = LiveTripStats()

        tickJob?.cancel()
        tickJob = scope.launch {
            while (isActive) {
                refreshLiveStats()
                delay(1000L)
            }
        }

        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, LOCATION_INTERVAL_MS).build()
        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val location = result.lastLocation ?: return
                val speedKmh = (location.speed * 3.6).toDouble()
                activeSession.addGpsPoint(location.latitude, location.longitude, speedKmh, location.time, location.accuracy)
                refreshLiveStats()
            }
        }
        locationCallback = callback
        runCatching {
            fusedLocationClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
        }
    }

    private fun refreshLiveStats() {
        val activeSession = session ?: return
        _liveStats.value = LiveTripStats(
            distanceKm = activeSession.totalDistanceKm,
            elapsedMs = maxOf(0L, System.currentTimeMillis() - activeSession.startedAt),
            maxSpeedGpsKmh = activeSession.maxSpeedGpsKmh,
        )
    }

    fun addEcuSample(speed: Int?, rpm: Int?, ect: Int?) {
        session?.addEcuSample(speed, rpm, ect)
        if (_isRecording.value) {
            refreshLiveStats()
        }
    }

    suspend fun stopAndSave(): String? {
        val activeSession = session ?: return null
        tickJob?.cancel()
        tickJob = null
        runCatching {
            locationCallback?.let { fusedLocationClient.removeLocationUpdates(it) }
        }
        locationCallback = null
        session = null
        _isRecording.value = false
        _liveStats.value = LiveTripStats()
        val trip = activeSession.stop()
        tripRepository.save(trip)
        return trip.id
    }

    fun cancel() {
        tickJob?.cancel()
        tickJob = null
        runCatching {
            locationCallback?.let { fusedLocationClient.removeLocationUpdates(it) }
        }
        locationCallback = null
        session = null
        _isRecording.value = false
        _liveStats.value = LiveTripStats()
    }
}
