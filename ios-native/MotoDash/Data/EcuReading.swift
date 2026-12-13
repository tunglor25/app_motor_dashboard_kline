import Foundation

/// Live ECU values pushed over BLE (supports 20-byte Dual-CRC telemetry packet).
struct EcuReading: Equatable {
    var rpm: Int?
    var speed: Int?
    var ect: Int?
    var tps: Int?
    var battery: Float?
    var iat: Int?
    var o2Voltage: Float?
    var ecuConnected: Bool = false
    var dtcCodes: [String] = []
    /// Goc danh lua som (°BTDC)
    var ignitionTiming: Int?
    /// Thoi gian phun xang (microseconds)
    var injectorTi: Int?
    /// Bitmask cong tac: Bit0 = Chan chong, Bit1 = De, Bit2 = Phanh
    var switches: Int = 0
    /// Thoi gian no may (giay)
    var runTimeSec: Int?
    /// Tai dong co uoc tinh (%)
    var engineLoad: Int?
    /// Chuoi HEX goi tin BLE/K-Line moi nhat
    var rawHex: String = ""
    /// Tong so goi tin da nhan
    var packetCount: Int64 = 0
    /// Tan so cap nhat (Hz)
    var packetHz: Float = 0.0
    /// Phien ban Firmware ESP32-S3 (byte 20, VD: 30 = v3.0)
    var fwVersion: Int = 0
    /// Trang thai Wi-Fi Web OTA AP (HONDA_AB125_OTA)
    var wifiOtaActive: Bool = false

    // Du lieu mo rong v3.0 32-byte Super Telemetry (bytes 21..31)
    var mapKpa: Int?
    var stft: Int?
    var ltft: Int?
    var baroKpa: Int?
    var fuelSysStatus: Int = 0
    var healthFlags: Int = 0
    var tripPeakRpm: Int?
    var tripMaxSpeed: Int?
    var tripMaxEct: Int?

    var sideStandDown: Bool { (switches & 0x01) != 0 }
    var brakePressed: Bool { (switches & 0x02) != 0 }
    var starterPressed: Bool { (switches & 0x04) != 0 }
    var idlingStopActive: Bool { (switches & 0x10) != 0 }

    var stealthMode: Bool { (healthFlags & 0x01) != 0 }
    var lowBattery: Bool { (healthFlags & 0x02) != 0 }
    var chargeFault: Bool { (healthFlags & 0x04) != 0 }
    var coldEngine: Bool { (healthFlags & 0x08) != 0 }
    var warmReady: Bool { (healthFlags & 0x10) != 0 }
    var overheat: Bool { (healthFlags & 0x20) != 0 }
    var honda72Mode: Bool { (healthFlags & 0x40) != 0 }
    var pidDiscoveryDone: Bool { (healthFlags & 0x80) != 0 }
}
