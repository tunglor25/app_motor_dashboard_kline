package vn.ab.dashnative.data

import vn.ab.dashnative.ble.BleConnectionState

data class DashboardUiState(
    val connectionState: BleConnectionState = BleConnectionState.Idle,
    val reading: EcuReading = EcuReading(),
    val tripKm: Double = 0.0,
    val lapText: String = "00:00.0",
    val lapRunning: Boolean = false,
    val isTripRecording: Boolean = false,
    val liveTripStats: LiveTripStats = LiveTripStats(),
    val speedLimitKmh: Int = 0,
    val settings: AppSettings = AppSettings(),
    val resetFlash: Boolean = false,
    val savedTripId: String? = null,
)
