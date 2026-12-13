package vn.ab.dashnative.ble

sealed class BleConnectionState {
    data object Idle : BleConnectionState()
    data object Scanning : BleConnectionState()
    data object Connecting : BleConnectionState()
    data object Connected : BleConnectionState()
    data object Disconnected : BleConnectionState()
    data class Error(val message: String) : BleConnectionState()
}
