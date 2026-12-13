package vn.ab.dashnative.ble

import java.util.UUID

/**
 * Ground truth mirrored from www/js/ble_manager.js and
 * firmware/AirBlade_Dashboard/AirBlade_Dashboard.ino in the app_moto repo.
 * Do not change without updating the firmware.
 */
object BleUuids {
    const val DEVICE_NAME = "HONDA AB125 Lor"

    val SERVICE: UUID = UUID.fromString("4fafc201-1fb5-459e-8fcc-c5c9c331914b")

    // Gop 7 characteristic rieng le cu (RPM/Speed/ECT/TPS/Battery/IAT/O2) thanh
    // 1 goi telemetry 12-byte duy nhat -- xem parseTelemetryPacket() trong
    // EcuBleManager.kt de biet cau truc byte chinh xac. Day la thay doi giao
    // thuc so voi ban truoc, khong con tuong thich nguoc.
    val CHAR_TELEMETRY: UUID = UUID.fromString("beb5483e-36e1-4688-b7f5-ea07361b26a8")
    val CHAR_DTC: UUID = UUID.fromString("d7e8f9a0-1b2c-4d3e-8f4a-5b6c7d8e9f0a")
    val CHAR_CONTROL: UUID = UUID.fromString("aab1c2d3-e4f5-4a6b-8c7d-1e2f3a4b5c6d")
    // Kenh rieng nhan du lieu tho cua nhac chao dang upload -- xem uploadBootMusic().
    val CHAR_AUDIO_DATA: UUID = UUID.fromString("b2c3d4e5-f6a7-4b8c-9d0e-1f2a3b4c5d6e")

    val ALL_CHARACTERISTICS: List<UUID> = listOf(CHAR_TELEMETRY, CHAR_DTC)

    val CCCD: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")

    // 'C' -- lenh troll gui tu app, khong lien quan gi den du lieu ECU that.
    const val CMD_C4: Byte = 0x43
    // 'D' -- xoa ma loi ECU that qua Mode 0x04.
    const val CMD_CLEAR_DTC: Byte = 0x44
    // 'S' -- cai dat bat/tat am thanh coi & loa ESP32.
    const val CMD_SET_SOUND: Byte = 0x53
    // 'U' -- bat dau Upload nhac chao tuy chinh, payload [cmd,size0..size3] uint32 LE.
    const val CMD_AUDIO_START: Byte = 0x55
    // 'E' -- End upload, xac nhan tong so byte da nhan khop khai bao.
    const val CMD_AUDIO_END: Byte = 0x45
    // 'X' -- quay ve nhac chao mac dinh (PROGMEM), khong xoa file da upload.
    const val CMD_AUDIO_USE_DEFAULT: Byte = 0x58
    // 'N' -- doi ten Bluetooth ESP32-S3, payload [0x4E, ...utf8Bytes]
    const val CMD_SET_BLE_NAME: Byte = 0x4E

    // --- OTA Firmware Update & v3.0 Controls ---
    const val BUNDLED_FW_VERSION: Int = 30 // v3.0 ADPCM+DSP+Honda72 nhung san trong App
    const val CMD_OTA_START: Byte = 0x4F   // 'O' -- bat dau nhan Firmware OTA qua BLE [0x4F, size0..size3]
    const val CMD_OTA_END: Byte = 0x5A     // 'Z' -- ket thuc & ghi Flash Firmware OTA qua BLE
    const val CMD_OTA_ABORT: Byte = 0x41   // 'A' -- huy BLE OTA
    const val CMD_WIFI_OTA: Byte = 0x59    // 'Y' -- bat/tat Wi-Fi Web OTA (AP: HONDA_AB125_OTA -> http://192.168.4.1)

    const val CMD_SELECT_BOOT_TRACK: Byte = 0x42 // 'B'
    const val CMD_SELECT_WARN_TRACK: Byte = 0x57 // 'W'
    const val CMD_PLAY_TRACK: Byte = 0x50        // 'P'
    const val CMD_SET_VOLUME: Byte = 0x56        // 'V'
    const val CMD_SET_DSP: Byte = 0x46           // 'F' -- doi DSP EQ profile (0..3)
    const val CMD_STEALTH_MODE: Byte = 0x4D      // 'M' -- bat/tat Stealth Mode
    const val CMD_SET_THRESHOLDS: Byte = 0x54    // 'T' -- [0x54, shiftHi, shiftLo, spd, ect, vLo10, vHi10]
    const val CMD_RESET_PEAKS: Byte = 0x52       // 'R' -- reset dinh phien
    const val CMD_REQUEST_CONFIG: Byte = 0x51    // 'Q' -- yeu cau JSON config
    const val CMD_AUDIO_DEL_SLOT: Byte = 0x4B    // 'K' -- xoa slot WAV tuy chinh (0..2)
}
