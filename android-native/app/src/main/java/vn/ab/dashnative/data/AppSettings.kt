package vn.ab.dashnative.data

/**
 * Mirrors the exact keys/defaults read by www/settings.html via localStorage
 * (theme, unit_speed, unit_temp, speed_warn_enabled, shift_warn_enabled,
 * rpm_warn_val, auto_connect, wake_lock, fullscreen, light_mode, auto_hide_music,
 * demo_mode, brand_logo). map_style/map_icon are skipped -- no native map yet.
 */
data class AppSettings(
    val theme: String = "portrait", // portrait|sport|cyber|airblade|superbike|daily|classic|crazy
    val unitSpeed: String = "kmh", // kmh|mph
    val unitTemp: String = "c", // c|f
    val speedWarnEnabled: Boolean = false,
    val shiftWarnEnabled: Boolean = true,
    val rpmWarnVal: Int = 11, // x1000, range 4..16
    val autoConnect: Boolean = true,
    val wakeLock: Boolean = true,
    val fullscreen: Boolean = true,
    val lightMode: Boolean = false,
    val autoHideMusic: Boolean = true,
    val demoMode: Boolean = false,
    val brandLogo: String = "honda",
    // Cai dat am thanh coi & loa ESP32 (dong bo qua BLE)
    val soundBootMusic: Boolean = true,
    val soundConnection: Boolean = true,
    val soundShiftWarn: Boolean = true,
    val soundSpeedWarn: Boolean = true,
    val soundEctWarn: Boolean = true,
    val soundIgnitionWarn: Boolean = true,
    val bootTrackId: Int = 0, // 0=#6 Okaerinasai, 1=#7 Gundam, 2=#12 Do Mixi
    val warnTrackId: Int = 3, // 3=#9 Tieng Viet, 4=#11 Tieng Nhat
    val speakerVolIdx: Int = 0, // 0=135% Ro, 1=200% Xuyen Cop, 2=100% Vua, 3=50% Nho
    val bleDeviceName: String = "HONDA AB125 Lor",
) {
    val shiftRpmThreshold: Int get() = if (shiftWarnEnabled) rpmWarnVal * 1000 else Int.MAX_VALUE

    val soundBitmask: Byte get() {
        var mask = 0
        if (soundBootMusic) mask = mask or 0x01
        if (soundConnection) mask = mask or 0x02
        if (soundShiftWarn) mask = mask or 0x04
        if (soundSpeedWarn) mask = mask or 0x08
        if (soundEctWarn) mask = mask or 0x10
        if (soundIgnitionWarn) mask = mask or 0x20
        return mask.toByte()
    }
}
