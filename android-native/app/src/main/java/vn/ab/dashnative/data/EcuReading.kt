package vn.ab.dashnative.data

/**
 * Live ECU values pushed over BLE (supports both 12-byte standard packet and
 * 20-byte Dual-CRC Full Motorcycle Telemetry packet from AirBlade_Dashboard.ino).
 */
data class EcuReading(
    val rpm: Int? = null,
    val speed: Int? = null,
    val ect: Int? = null,
    val tps: Int? = null,
    val battery: Float? = null,
    val iat: Int? = null,
    val o2Voltage: Float? = null,
    val ecuConnected: Boolean = false,
    val dtcCodes: List<String> = emptyList(),
    // Du lieu xe may mo rong 20-byte (bytes 12..19)
    val ignitionTiming: Int? = null,    // Goc danh lua som (do BTDC)
    val injectorTi: Int? = null,        // Thoi gian phun xang Ti (us)
    val switches: Int = 0,              // Bitmask cong tac xe may (Chan chong, Phanh, De, Idling Stop)
    val runTimeSec: Int? = null,        // Thoi gian dong co no may (giay)
    val engineLoad: Int? = null,        // Tai dong co (%)
    val rawHex: String = "",            // Chuoi HEX cua goi Telemetry moi nhat
    val packetCount: Long = 0L,         // Tong so goi Telemetry nhan duoc
    val packetHz: Float = 0f,           // Toc do cap nhat (goi/giay)
    val fwVersion: Int = 0,             // Phien ban Firmware ESP32-S3 (byte 20, VD: 30 = v3.0)
    val wifiOtaActive: Boolean = false, // Trang thai Wi-Fi Web OTA AP (HONDA_AB125_OTA)
    // Du lieu mo rong v3.0 32-byte Super Telemetry (bytes 21..31)
    val mapKpa: Int? = null,            // Ap suat duong ong nap MAP (kPa)
    val stft: Int? = null,              // Short Term Fuel Trim (%)
    val ltft: Int? = null,              // Long Term Fuel Trim (%)
    val baroKpa: Int? = null,           // Ap suat khi quyen Baro (kPa)
    val fuelSysStatus: Int = 0,         // Trang thai he thong nhien lieu (PID 0x03)
    val healthFlags: Int = 0,           // Bitmask suc khoe & tinh nang v3.0
    val tripPeakRpm: Int? = null,       // Dinh RPM trong phien chay
    val tripMaxSpeed: Int? = null,      // Dinh toc do trong phien chay
    val tripMaxEct: Int? = null,        // Dinh nhiet do nuoc mat trong phien chay
) {
    val sideStandDown: Boolean get() = (switches and 0x01) != 0
    val brakePressed: Boolean get() = (switches and 0x02) != 0
    val starterPressed: Boolean get() = (switches and 0x04) != 0
    val idlingStopEnabled: Boolean get() = (switches and 0x08) != 0
    val idlingStopActive: Boolean get() = (switches and 0x10) != 0

    val stealthMode: Boolean get() = (healthFlags and 0x01) != 0
    val lowBattery: Boolean get() = (healthFlags and 0x02) != 0
    val chargeFault: Boolean get() = (healthFlags and 0x04) != 0
    val coldEngine: Boolean get() = (healthFlags and 0x08) != 0
    val warmReady: Boolean get() = (healthFlags and 0x10) != 0
    val overheat: Boolean get() = (healthFlags and 0x20) != 0
    val honda72Mode: Boolean get() = (healthFlags and 0x40) != 0
    val pidDiscoveryDone: Boolean get() = (healthFlags and 0x80) != 0
}
