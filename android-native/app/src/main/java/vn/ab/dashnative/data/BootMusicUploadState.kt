package vn.ab.dashnative.data

// Trang thai upload nhac chao tuy chinh len ESP32 -- xem
// DashboardViewModel.uploadBootMusic() va SettingsScreen's SoundTab.
sealed class BootMusicUploadState {
    data object Idle : BootMusicUploadState()
    data object Converting : BootMusicUploadState()
    data class Uploading(val progress: Float) : BootMusicUploadState()
    data object Success : BootMusicUploadState()
    data class Error(val message: String) : BootMusicUploadState()
}

sealed class OtaUpdateState {
    data object Idle : OtaUpdateState()
    data class Uploading(val progress: Float, val method: String = "BLE") : OtaUpdateState()
    data object Success : OtaUpdateState()
    data class Error(val message: String) : OtaUpdateState()
}
