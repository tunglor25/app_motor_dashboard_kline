package vn.ab.dashnative.ble

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.os.Build
import android.os.ParcelUuid
import android.os.SystemClock
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import vn.ab.dashnative.data.AppLogEntry
import vn.ab.dashnative.data.AppSettings
import vn.ab.dashnative.data.EcuReading
import vn.ab.dashnative.data.LogCategory
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.ArrayDeque
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicLong

private const val SCAN_TIMEOUT_MS = 10_000L
private const val CONNECT_TIMEOUT_MS = 10_000L
private const val DISCOVER_TIMEOUT_MS = 6_000L
private const val RETRY_DELAY_MS = 3_000L
private const val DESIRED_MTU = 517
private const val WRITE_ACK_TIMEOUT_MS = 5_000L
private const val MAX_LOG_ENTRIES = 250

class EcuBleManager(
    private val context: Context,
    private val scope: CoroutineScope,
) {
    private val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val adapter: BluetoothAdapter? get() = bluetoothManager?.adapter

    private val _connectionState = MutableStateFlow<BleConnectionState>(BleConnectionState.Idle)
    val connectionState: StateFlow<BleConnectionState> = _connectionState.asStateFlow()

    private val _ecuReading = MutableStateFlow(EcuReading())
    val ecuReading: StateFlow<EcuReading> = _ecuReading.asStateFlow()

    private val _logs = MutableStateFlow<List<AppLogEntry>>(emptyList())
    val logs: StateFlow<List<AppLogEntry>> = _logs.asStateFlow()

    private val _logRawPackets = MutableStateFlow(false)
    val logRawPackets: StateFlow<Boolean> = _logRawPackets.asStateFlow()

    private val logIdGen = AtomicLong(1L)
    private val timeFormat = SimpleDateFormat("HH:mm:ss.SSS", Locale.getDefault())

    private var gatt: BluetoothGatt? = null
    private var lastDevice: BluetoothDevice? = null
    private var scanning = false
    private var connecting = false
    private var scanTimeoutJob: Job? = null
    private var connectTimeoutJob: Job? = null
    private var discoverTimeoutJob: Job? = null
    private var retryJob: Job? = null

    private val descriptorQueue = ArrayDeque<BluetoothGattCharacteristic>()
    private var descriptorWriteInFlight = false
    private var controlCharacteristic: BluetoothGattCharacteristic? = null
    private var audioDataCharacteristic: BluetoothGattCharacteristic? = null
    private var negotiatedMtu: Int = 23
    private var pendingWriteAck: CompletableDeferred<Boolean>? = null

    private var packetCounter = 0L
    private var lastPacketTimeMs = 0L
    private var smoothedHz = 0f
    private var lastLoggedEcuConn: Boolean? = null
    private var lastLoggedSideStand: Boolean? = null
    private var lastSampledPacketLogMs = 0L

    init {
        addLog(LogCategory.BLE, "Khởi tạo trình quản lý BLE", "Service UUID: ${BleUuids.SERVICE}")
    }

    fun addLog(category: LogCategory, title: String, detail: String = "", isError: Boolean = false) {
        val entry = AppLogEntry(
            id = logIdGen.getAndIncrement(),
            timestamp = synchronized(timeFormat) { timeFormat.format(Date()) },
            category = category,
            title = title,
            detail = detail,
            isError = isError,
        )
        _logs.update { current ->
            val next = ArrayList<AppLogEntry>( (current.size + 1).coerceAtMost(MAX_LOG_ENTRIES) )
            next.add(entry)
            val limit = (MAX_LOG_ENTRIES - 1).coerceAtMost(current.size)
            for (i in 0 until limit) next.add(current[i])
            next
        }
    }

    fun clearLogs() {
        _logs.value = emptyList()
        addLog(LogCategory.BLE, "Đã xóa nhật ký hệ thống")
    }

    fun setLogRawPackets(enabled: Boolean) {
        _logRawPackets.value = enabled
        addLog(
            LogCategory.PACKET,
            if (enabled) "Đã BẬT ghi log toàn bộ gói Raw HEX" else "Đã TẮT ghi log từng gói Raw HEX (chỉ ghi định kỳ mỗi 3s)",
        )
    }

    fun isBluetoothEnabled(): Boolean = adapter?.isEnabled == true

    @SuppressLint("MissingPermission")
    fun startScanAndConnect() {
        retryJob?.cancel()
        if (scanning || connecting) return
        val scanner = adapter?.bluetoothLeScanner ?: run {
            _connectionState.value = BleConnectionState.Error("Bluetooth khong kha dung")
            addLog(LogCategory.BLE, "Bluetooth không khả dụng", "Kiểm tra công tắc Bluetooth trên điện thoại", isError = true)
            return
        }
        scanning = true
        _connectionState.value = BleConnectionState.Scanning
        addLog(LogCategory.BLE, "Đang quét tìm mạch ESP32-S3...", "Filter UUID: ${BleUuids.SERVICE}")
        val filter = ScanFilter.Builder()
            .setServiceUuid(ParcelUuid(BleUuids.SERVICE))
            .build()
        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()
        scanner.startScan(listOf(filter), settings, scanCallback)

        scanTimeoutJob?.cancel()
        scanTimeoutJob = scope.launch {
            delay(SCAN_TIMEOUT_MS)
            if (scanning) {
                stopScanQuietly()
                _connectionState.value = BleConnectionState.Error("Khong tim thay ECU, dang thu lai...")
                addLog(LogCategory.BLE, "Quét BLE hết thời gian (10s)", "Chưa tìm thấy HONDA AB125 Lor, tự thử lại sau 3s...", isError = true)
                scheduleScanRetry()
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun stopScanQuietly() {
        scanTimeoutJob?.cancel()
        if (scanning) {
            runCatching { adapter?.bluetoothLeScanner?.stopScan(scanCallback) }
        }
        scanning = false
    }

    private fun scheduleScanRetry() {
        retryJob?.cancel()
        retryJob = scope.launch {
            delay(RETRY_DELAY_MS)
            startScanAndConnect()
        }
    }

    @SuppressLint("MissingPermission")
    private val scanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            if (!scanning) return
            stopScanQuietly()
            val devName = runCatching { result.device.name }.getOrNull() ?: "HONDA AB125 Lor"
            addLog(
                LogCategory.BLE,
                "Tìm thấy thiết bị: $devName",
                "MAC: ${result.device.address} · RSSI: ${result.rssi} dBm",
            )
            connectToDevice(result.device)
        }

        override fun onScanFailed(errorCode: Int) {
            scanning = false
            scanTimeoutJob?.cancel()
            _connectionState.value = BleConnectionState.Error("Scan that bai (code=$errorCode), dang thu lai...")
            addLog(LogCategory.BLE, "Lỗi quét BLE (code=$errorCode)", "Đang thử quét lại...", isError = true)
            scheduleScanRetry()
        }
    }

    @SuppressLint("MissingPermission")
    private fun connectToDevice(device: BluetoothDevice) {
        if (connecting) return
        connecting = true
        lastDevice = device
        _connectionState.value = BleConnectionState.Connecting
        addLog(LogCategory.BLE, "Đang mở kết nối GATT...", "Target MAC: ${device.address}")
        gatt = device.connectGatt(context, false, gattCallback, BluetoothDevice.TRANSPORT_LE)

        connectTimeoutJob?.cancel()
        connectTimeoutJob = scope.launch {
            delay(CONNECT_TIMEOUT_MS)
            if (connecting) {
                connecting = false
                _connectionState.value = BleConnectionState.Error("Connect timeout, dang thu lai...")
                addLog(LogCategory.BLE, "Timeout kết nối GATT (10s)", "Đóng phiên và tự kết nối lại...", isError = true)
                gatt?.close()
                gatt = null
                scheduleReconnect()
            }
        }
    }

    @SuppressLint("MissingPermission")
    private val gattCallback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(g: BluetoothGatt, status: Int, newState: Int) {
            when (newState) {
                BluetoothProfile.STATE_CONNECTED -> {
                    connectTimeoutJob?.cancel()
                    addLog(LogCategory.BLE, "Đã kết nối vật lý BLE (STATE_CONNECTED)", "Làm mới GATT cache & xin MTU=$DESIRED_MTU...")
                    gattRefresh(g)
                    g.requestMtu(DESIRED_MTU)
                    discoverTimeoutJob?.cancel()
                    discoverTimeoutJob = scope.launch {
                        delay(DISCOVER_TIMEOUT_MS)
                        if (connecting) {
                            connecting = false
                            _connectionState.value = BleConnectionState.Error("Timeout do tim dich vu, dang thu lai...")
                            addLog(LogCategory.BLE, "Timeout dò tìm dịch vụ GATT", "Đang thử kết nối lại...", isError = true)
                            g.close()
                            gatt = null
                            scheduleReconnect()
                        }
                    }
                    scope.launch {
                        delay(950)
                        if (connecting) {
                            g.discoverServices()
                        }
                    }
                }

                BluetoothProfile.STATE_DISCONNECTED -> {
                    connecting = false
                    connectTimeoutJob?.cancel()
                    discoverTimeoutJob?.cancel()
                    descriptorQueue.clear()
                    descriptorWriteInFlight = false
                    controlCharacteristic = null
                    audioDataCharacteristic = null
                    negotiatedMtu = 23
                    lastLoggedEcuConn = null
                    lastSyncedMask = -1
                    lastSyncedVolIdx = -1
                    pendingWriteAck?.complete(false)
                    pendingWriteAck = null
                    _connectionState.value = BleConnectionState.Disconnected
                    addLog(LogCategory.BLE, "Đã ngắt kết nối BLE (status=$status)", "Tự động kết nối lại sau 3s...", isError = true)
                    scheduleReconnect()
                }
            }
        }

        override fun onMtuChanged(g: BluetoothGatt, mtu: Int, status: Int) {
            if (status == BluetoothGatt.GATT_SUCCESS) {
                negotiatedMtu = mtu
                addLog(LogCategory.BLE, "Thương lượng MTU thành công", "MTU = $mtu bytes (tải tối đa ${mtu - 3} bytes/gói)")
            }
            if (connecting) {
                scope.launch {
                    delay(80)
                    if (connecting) g.discoverServices()
                }
            }
        }

        override fun onCharacteristicWrite(g: BluetoothGatt, characteristic: BluetoothGattCharacteristic, status: Int) {
            pendingWriteAck?.complete(status == BluetoothGatt.GATT_SUCCESS)
            pendingWriteAck = null
        }

        override fun onServicesDiscovered(g: BluetoothGatt, status: Int) {
            if (!connecting && _connectionState.value == BleConnectionState.Connected) return
            connecting = false
            discoverTimeoutJob?.cancel()
            val service = g.getService(BleUuids.SERVICE)
            if (service == null) {
                _connectionState.value = BleConnectionState.Error("Khong tim thay service tren thiet bi, dang thu lai...")
                addLog(LogCategory.BLE, "Không tìm thấy Service chính trên ESP32", "UUID: ${BleUuids.SERVICE}", isError = true)
                g.disconnect()
                g.close()
                gatt = null
                scheduleReconnect()
                return
            }
            controlCharacteristic = service.getCharacteristic(BleUuids.CHAR_CONTROL)
            audioDataCharacteristic = service.getCharacteristic(BleUuids.CHAR_AUDIO_DATA)

            val foundChars = service.characteristics.map { it.uuid.toString().substring(0, 8) }
            addLog(
                LogCategory.BLE,
                "Khám phá dịch vụ GATT hoàn tất ✓",
                "Characteristics (${foundChars.size}): ${foundChars.joinToString(", ")}",
            )

            descriptorQueue.clear()
            for (uuid in BleUuids.ALL_CHARACTERISTICS) {
                val characteristic = service.getCharacteristic(uuid) ?: continue
                runCatching { g.setCharacteristicNotification(characteristic, true) }
                    .onSuccess { descriptorQueue.addLast(characteristic) }
            }
            if (descriptorQueue.isEmpty()) {
                _connectionState.value = BleConnectionState.Connected
            } else {
                processNextDescriptor(g)
            }
        }

        private fun processNextDescriptor(g: BluetoothGatt) {
            if (descriptorWriteInFlight) return
            val characteristic = descriptorQueue.pollFirst()
            if (characteristic == null) {
                _connectionState.value = BleConnectionState.Connected
                return
            }
            val descriptor = characteristic.getDescriptor(BleUuids.CCCD)
            if (descriptor == null) {
                processNextDescriptor(g)
                return
            }
            descriptorWriteInFlight = true
            val written = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                g.writeDescriptor(descriptor, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE) == BluetoothGatt.GATT_SUCCESS
            } else {
                @Suppress("DEPRECATION")
                descriptor.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                @Suppress("DEPRECATION")
                g.writeDescriptor(descriptor)
            }
            if (!written) {
                descriptorWriteInFlight = false
                processNextDescriptor(g)
            }
        }

        override fun onDescriptorWrite(g: BluetoothGatt, descriptor: BluetoothGattDescriptor, status: Int) {
            descriptorWriteInFlight = false
            val charShort = descriptor.characteristic.uuid.toString().substring(0, 8)
            addLog(LogCategory.BLE, "Đăng ký nhận Notify CCCD ($charShort)", "Status = $status (OK)")
            processNextDescriptor(g)
        }

        @Deprecated("Deprecated in Java")
        @Suppress("DEPRECATION")
        override fun onCharacteristicChanged(g: BluetoothGatt, characteristic: BluetoothGattCharacteristic) {
            handleCharacteristicUpdate(characteristic.uuid, characteristic.value ?: return)
        }

        override fun onCharacteristicChanged(
            g: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray,
        ) {
            handleCharacteristicUpdate(characteristic.uuid, value)
        }
    }

    private fun handleCharacteristicUpdate(uuid: UUID, value: ByteArray) {
        when (uuid) {
            BleUuids.CHAR_TELEMETRY -> parseTelemetryPacket(value)
            BleUuids.CHAR_DTC -> parseDtcPacket(value)
            else -> Unit
        }
    }

    private fun parseTelemetryPacket(value: ByteArray) {
        if (value.size < 12) {
            addLog(LogCategory.PACKET, "Gói Telemetry quá ngắn (${value.size}B)", value.toHexString(), isError = true)
            return
        }
        var crc12 = 0
        for (i in 0 until 11) crc12 = crc12 xor (value[i].toInt() and 0xFF)
        if ((crc12 and 0xFF) != (value[11].toInt() and 0xFF)) {
            addLog(LogCategory.PACKET, "Lỗi CRC12 gói Telemetry", "Expected 0x%02X != 0x%02X".format(crc12 and 0xFF, value[11].toInt() and 0xFF), isError = true)
            return
        }

        val rpm = ((value[0].toInt() and 0xFF) shl 8) or (value[1].toInt() and 0xFF)
        val speed = value[2].toInt() and 0xFF
        val ect = value[3].toInt()
        val tps = value[4].toInt() and 0xFF
        val voltScaled = ((value[5].toInt() and 0xFF) shl 8) or (value[6].toInt() and 0xFF)
        val iat = value[7].toInt()
        val o2Scaled = ((value[8].toInt() and 0xFF) shl 8) or (value[9].toInt() and 0xFF)
        val flags = value[10].toInt() and 0xFF
        val ecuConnected = (flags and 0x01) != 0
        val wifiOtaActive = (flags and 0x04) != 0

        // Giai ma them bytes 12..19 neu goi 20-byte Dual-CRC (+ byte 20 FW_VERSION)
        var ignTiming: Int? = null
        var injTi: Int? = null
        var switches = 0
        var runTimeSec: Int? = null
        var engineLoad: Int? = null
        var fwVersion = 10 // Mac dinh v1.0 neu mach chua nang cap len goi 21-byte

        var mapKpa: Int? = null
        var stft: Int? = null
        var ltft: Int? = null
        var baroKpa: Int? = null
        var fuelSysStatus = 0
        var healthFlags = 0
        var tripPeakRpm: Int? = null
        var tripMaxSpeed: Int? = null
        var tripMaxEct: Int? = null

        if (value.size >= 20) {
            var crc20 = 0
            for (i in 0 until 19) crc20 = crc20 xor (value[i].toInt() and 0xFF)
            if ((crc20 and 0xFF) == (value[19].toInt() and 0xFF)) {
                ignTiming = value[12].toInt() // signed int8
                injTi = ((value[13].toInt() and 0xFF) shl 8) or (value[14].toInt() and 0xFF)
                switches = value[15].toInt() and 0xFF
                runTimeSec = ((value[16].toInt() and 0xFF) shl 8) or (value[17].toInt() and 0xFF)
                engineLoad = value[18].toInt() and 0xFF
                if (value.size >= 21) {
                    val v = value[20].toInt() and 0xFF
                    if (v > 0) fwVersion = v
                }
            }
        }

        if (value.size >= 32) {
            var crc32 = 0
            for (i in 0 until 31) crc32 = crc32 xor (value[i].toInt() and 0xFF)
            if ((crc32 and 0xFF) == (value[31].toInt() and 0xFF)) {
                mapKpa = value[21].toInt() and 0xFF
                stft = value[22].toInt()
                ltft = value[23].toInt()
                baroKpa = value[24].toInt() and 0xFF
                fuelSysStatus = value[25].toInt() and 0xFF
                healthFlags = value[26].toInt() and 0xFF
                tripPeakRpm = ((value[27].toInt() and 0xFF) shl 8) or (value[28].toInt() and 0xFF)
                tripMaxSpeed = value[29].toInt() and 0xFF
                tripMaxEct = value[30].toInt()
            }
        }

        val nowMs = SystemClock.elapsedRealtime()
        packetCounter++
        if (lastPacketTimeMs > 0L) {
            val dt = (nowMs - lastPacketTimeMs).coerceAtLeast(1L)
            val instHz = 1000f / dt
            smoothedHz = if (smoothedHz == 0f) instHz else (smoothedHz * 0.8f + instHz * 0.2f)
        }
        lastPacketTimeMs = nowMs

        val hexStr = value.toHexString()
        val batteryV = voltScaled / 100f
        val o2V = o2Scaled / 100f

        // Ghi log khi trang thai K-Line ECU thay doi
        if (lastLoggedEcuConn != ecuConnected) {
            lastLoggedEcuConn = ecuConnected
            if (ecuConnected) {
                addLog(
                    LogCategory.KLINE,
                    "ECU Honda K-Line ĐÃ KẾT NỐI ✓",
                    "ISO 14230-4 Fast Init (10400 baud) · RPM=$rpm · Volt=${"%.2f".format(batteryV)}V",
                )
            } else {
                addLog(
                    LogCategory.KLINE,
                    "K-Line chờ phản hồi từ ECU...",
                    "ESP32 đang gửi xung Fast Init (Kiểm tra khóa điện xe ON & dây K-Line chân 16/17)",
                )
            }
        }

        // Ghi log khi chan chong thay doi
        val sideStand = (switches and 0x01) != 0
        if (lastLoggedSideStand != null && lastLoggedSideStand != sideStand) {
            if (sideStand) {
                addLog(LogCategory.WARN, "Phát hiện HẠ CHÂN CHỐNG BÊN", "Bit0 Switch = 1 (Ngắt đề an toàn)", isError = true)
            } else {
                addLog(LogCategory.KLINE, "Đã gạt chân chống lên ✓", "Sẵn sàng khởi động")
            }
        }
        lastLoggedSideStand = sideStand

        // Ghi log goi Raw HEX (neu bat che do Live Stream hoac dinh ky moi 3 giay)
        if (_logRawPackets.value || (nowMs - lastSampledPacketLogMs >= 3000L)) {
            lastSampledPacketLogMs = nowMs
            val extraStr = if (injTi != null) " · Ti=${injTi}us · Ign=${ignTiming}° · Load=${engineLoad}%" else ""
            addLog(
                LogCategory.PACKET,
                "RX #${packetCounter} (${value.size}B) · RPM=$rpm · ${speed}km/h · ECT=${ect}°C",
                "HEX: $hexStr\nTPS=${tps}% · Batt=${"%.2f".format(batteryV)}V · IAT=${iat}°C · O2=${"%.2f".format(o2V)}V$extraStr",
            )
        }

        _ecuReading.update { current ->
            current.copy(
                rpm = rpm,
                speed = speed,
                ect = ect,
                tps = tps,
                battery = batteryV,
                iat = iat,
                o2Voltage = o2V,
                ecuConnected = ecuConnected,
                ignitionTiming = ignTiming,
                injectorTi = injTi,
                switches = switches,
                runTimeSec = runTimeSec,
                engineLoad = engineLoad,
                rawHex = hexStr,
                packetCount = packetCounter,
                packetHz = smoothedHz,
                fwVersion = fwVersion,
                wifiOtaActive = wifiOtaActive,
                mapKpa = mapKpa,
                stft = stft,
                ltft = ltft,
                baroKpa = baroKpa,
                fuelSysStatus = fuelSysStatus,
                healthFlags = healthFlags,
                tripPeakRpm = tripPeakRpm,
                tripMaxSpeed = tripMaxSpeed,
                tripMaxEct = tripMaxEct,
            )
        }
    }

    private fun parseDtcPacket(value: ByteArray) {
        val text = String(value, Charsets.UTF_8).trim()
        val codes = if (text.isEmpty()) emptyList() else text.split(",")
        if (codes.isNotEmpty()) {
            addLog(LogCategory.WARN, "Phát hiện ${codes.size} mã lỗi DTC!", "Mã lỗi: ${codes.joinToString(", ")}", isError = true)
        } else {
            addLog(LogCategory.KLINE, "Kiểm tra DTC Mode 03: Không có mã lỗi")
        }
        _ecuReading.update { it.copy(dtcCodes = codes) }
    }

    private fun ByteArray.toHexString(): String = joinToString(" ") { "%02X".format(it.toInt() and 0xFF) }

    private fun gattRefresh(g: BluetoothGatt): Boolean = runCatching {
        val method = g.javaClass.getMethod("refresh")
        method.invoke(g) as Boolean
    }.getOrDefault(false)

    @SuppressLint("MissingPermission")
    private fun scheduleReconnect() {
        val device = lastDevice ?: run {
            scheduleScanRetry()
            return
        }
        retryJob?.cancel()
        retryJob = scope.launch {
            delay(RETRY_DELAY_MS)
            connectToDevice(device)
        }
    }

    @SuppressLint("MissingPermission")
    fun triggerC4Mode() {
        addLog(LogCategory.AUDIO, "Gửi lệnh Troll C4 (0x43)", "Kích hoạt còi + loa I2S MAX98357A")
        writeControlCommand(BleUuids.CMD_C4)
    }

    fun clearDtc() {
        addLog(LogCategory.KLINE, "Gửi lệnh xóa mã lỗi DTC (Mode 04 - 0x44)", "Đang yêu cầu ECU xóa đèn báo lỗi MIL...")
        writeControlCommand(BleUuids.CMD_CLEAR_DTC)
    }

    private var lastSyncedMask: Int = -1
    private var lastSyncedVolIdx: Int = -1

    fun syncSoundSettings(settings: AppSettings) {
        val mask = settings.soundBitmask.toInt() and 0xFF
        val vol = settings.speakerVolIdx
        if (mask != lastSyncedMask) {
            lastSyncedMask = mask
            addLog(LogCategory.AUDIO, "Đồng bộ cấu hình âm thanh xuống ESP32", "Bitmask: 0x%02X".format(mask))
            writeControlPayload(byteArrayOf(BleUuids.CMD_SET_SOUND, mask.toByte()))
            if (vol != lastSyncedVolIdx) {
                lastSyncedVolIdx = vol
                scope.launch {
                    delay(180)
                    writeControlPayload(byteArrayOf(0x56.toByte(), vol.toByte()))
                }
            }
        } else if (vol != lastSyncedVolIdx) {
            lastSyncedVolIdx = vol
            writeControlPayload(byteArrayOf(0x56.toByte(), vol.toByte()))
        }
    }

    fun useDefaultBootMusic() {
        addLog(LogCategory.AUDIO, "Chuyển về nhạc chào mặc định (0x58)", "Đọc từ bộ nhớ PROGMEM trên ESP32-S3")
        writeControlCommand(BleUuids.CMD_AUDIO_USE_DEFAULT)
    }

    fun selectBootTrack(trackId: Int, label: String) {
        addLog(LogCategory.AUDIO, "Chọn & Phát thử nhạc khởi động: $label", "CMD 0x42 ('B') · Track ID=$trackId (24kHz/16kHz Lossless)")
        writeControlPayload(byteArrayOf(0x42.toByte(), trackId.toByte()))
    }

    fun selectWarnTrack(trackId: Int, label: String) {
        addLog(LogCategory.AUDIO, "Chọn & Phát thử cảnh báo quên tắt khóa: $label", "CMD 0x57 ('W') · Track ID=$trackId + Còi HXD")
        writeControlPayload(byteArrayOf(0x57.toByte(), trackId.toByte()))
    }

    fun setSpeakerVolume(volIdx: Int, label: String) {
        lastSyncedVolIdx = volIdx
        addLog(LogCategory.AUDIO, "Đổi âm lượng loa MAX98357A: $label", "CMD 0x56 ('V') · VolIdx=$volIdx")
        writeControlPayload(byteArrayOf(0x56.toByte(), volIdx.toByte()))
    }

    fun setStealthMode(enabled: Boolean) {
        addLog(LogCategory.AUDIO, if (enabled) "Bật Stealth Mode (Im lặng đêm)" else "Tắt Stealth Mode", "CMD 0x4D ('M')")
        writeControlPayload(byteArrayOf(BleUuids.CMD_STEALTH_MODE, if (enabled) 1 else 0))
    }

    fun setDspProfile(profileIdx: Int) {
        addLog(LogCategory.AUDIO, "Đổi cấu hình DSP EQ #$profileIdx", "CMD 0x46 ('F')")
        writeControlPayload(byteArrayOf(BleUuids.CMD_SET_DSP, (profileIdx and 0xFF).toByte()))
    }

    fun setThresholds(shiftRpm: Int, speedKmh: Int, ectC: Int, voltLow10: Int, voltHigh10: Int) {
        val s = shiftRpm.coerceIn(5000, 14000)
        writeControlPayload(
            byteArrayOf(
                BleUuids.CMD_SET_THRESHOLDS,
                ((s shr 8) and 0xFF).toByte(),
                (s and 0xFF).toByte(),
                speedKmh.coerceIn(40, 160).toByte(),
                ectC.coerceIn(85, 125).toByte(),
                voltLow10.coerceIn(105, 124).toByte(),
                voltHigh10.coerceIn(145, 165).toByte(),
            ),
        )
    }

    fun resetTripPeaks() {
        addLog(LogCategory.KLINE, "Reset đỉnh phiên (Peak RPM / Speed / ECT)", "CMD 0x52 ('R')")
        writeControlCommand(BleUuids.CMD_RESET_PEAKS)
    }

    fun setBleDeviceName(newName: String) {
        val rawBytes = newName.trim().toByteArray(Charsets.UTF_8)
        if (rawBytes.isEmpty()) return
        val nameBytes = if (rawBytes.size > 24) rawBytes.copyOfRange(0, 24) else rawBytes
        val payload = ByteArray(1 + nameBytes.size)
        payload[0] = BleUuids.CMD_SET_BLE_NAME
        System.arraycopy(nameBytes, 0, payload, 1, nameBytes.size)
        addLog(LogCategory.BLE, "Đổi tên Bluetooth ESP32-S3: $newName", "CMD 0x4E ('N') · Lưu vĩnh viễn vào NVS Flash")
        writeControlPayload(payload)
    }

    suspend fun uploadBootMusic(data: ByteArray, onProgress: (Float) -> Unit): Result<Unit> {
        if (gatt == null) return Result.failure(IOException("Chua ket noi BLE"))
        val ctrlChar = controlCharacteristic ?: return Result.failure(IOException("Khong tim thay CONTROL characteristic"))
        val audioChar = audioDataCharacteristic ?: return Result.failure(IOException("Khong tim thay AUDIO_DATA characteristic (firmware cu?)"))

        val total = data.size
        addLog(LogCategory.AUDIO, "Bắt đầu upload nhạc WAV tùy chỉnh", "Kích thước: $total bytes · MTU: $negotiatedMtu")
        val sizePayload = byteArrayOf(
            BleUuids.CMD_AUDIO_START,
            (total and 0xFF).toByte(),
            ((total shr 8) and 0xFF).toByte(),
            ((total shr 16) and 0xFF).toByte(),
            ((total shr 24) and 0xFF).toByte(),
        )
        if (!writeAndAwait(ctrlChar, sizePayload)) {
            addLog(LogCategory.AUDIO, "Lỗi gửi lệnh CMD_AUDIO_START", isError = true)
            return Result.failure(IOException("Khong gui duoc lenh bat dau upload"))
        }

        val chunkSize = (negotiatedMtu - 3).coerceIn(20, 500)
        var offset = 0
        while (offset < total) {
            val end = (offset + chunkSize).coerceAtMost(total)
            if (!writeAndAwait(audioChar, data.copyOfRange(offset, end))) {
                addLog(LogCategory.AUDIO, "Lỗi truyền dữ liệu âm thanh", "Tại byte $offset / $total", isError = true)
                return Result.failure(IOException("Loi truyen du lieu tai byte $offset/$total"))
            }
            offset = end
            onProgress(offset.toFloat() / total)
        }

        if (!writeAndAwait(ctrlChar, byteArrayOf(BleUuids.CMD_AUDIO_END))) {
            addLog(LogCategory.AUDIO, "Lỗi gửi lệnh CMD_AUDIO_END", isError = true)
            return Result.failure(IOException("Khong gui duoc lenh ket thuc upload"))
        }
        addLog(LogCategory.AUDIO, "Hoàn tất upload nhạc chào ✓", "Đã lưu $total bytes vào FFat Flash (/boot.wav)")
        return Result.success(Unit)
    }

    fun toggleWifiOta(enable: Boolean? = null) {
        val payload = when (enable) {
            true -> byteArrayOf(BleUuids.CMD_WIFI_OTA, 1)
            false -> byteArrayOf(BleUuids.CMD_WIFI_OTA, 0)
            null -> byteArrayOf(BleUuids.CMD_WIFI_OTA)
        }
        addLog(LogCategory.BLE, "Gửi lệnh bật/tắt Wi-Fi Web OTA (0x59)", "SSID: HONDA_AB125_OTA -> http://192.168.4.1")
        writeControlPayload(payload)
    }

    suspend fun uploadOtaFirmware(data: ByteArray, onProgress: (Float) -> Unit): Result<Unit> {
        if (gatt == null) return Result.failure(IOException("Chưa kết nối Bluetooth với mạch ESP32"))
        val ctrlChar = controlCharacteristic ?: return Result.failure(IOException("Không tìm thấy CONTROL characteristic"))
        val dataChar = audioDataCharacteristic ?: return Result.failure(IOException("Không tìm thấy DATA characteristic"))

        if (data.size < 65536 || (data[0].toInt() and 0xFF) != 0xE9) {
            return Result.failure(IOException("File .bin không hợp lệ (Thiếu magic byte 0xE9 của ESP32)"))
        }

        val total = data.size
        addLog(LogCategory.BLE, "Bắt đầu cập nhật Firmware BLE OTA", "Kích thước: $total bytes · MTU: $negotiatedMtu")
        val sizePayload = byteArrayOf(
            BleUuids.CMD_OTA_START,
            (total and 0xFF).toByte(),
            ((total shr 8) and 0xFF).toByte(),
            ((total shr 16) and 0xFF).toByte(),
            ((total shr 24) and 0xFF).toByte(),
        )
        if (!writeAndAwait(ctrlChar, sizePayload)) {
            addLog(LogCategory.BLE, "Lỗi gửi lệnh CMD_OTA_START (0x4F)", isError = true)
            return Result.failure(IOException("Mạch chưa hỗ trợ OTA không dây (Cần nạp bản v2.0 qua cáp USB 1 lần đầu)"))
        }
        delay(80)

        val chunkSize = (negotiatedMtu - 3).coerceIn(20, 500)
        var offset = 0
        var chunkIdx = 0
        while (offset < total) {
            val end = (offset + chunkSize).coerceAtMost(total)
            val slice = data.copyOfRange(offset, end)
            val isLastOrSync = (end == total) || (chunkIdx % 8 == 7)
            val ok = if (isLastOrSync) {
                writeAndAwait(dataChar, slice)
            } else {
                writeNoResponseWithRetry(dataChar, slice)
            }
            if (!ok) {
                writeControlPayload(byteArrayOf(BleUuids.CMD_OTA_ABORT))
                addLog(LogCategory.BLE, "Lỗi truyền Firmware BLE OTA", "Tại byte $offset / $total", isError = true)
                return Result.failure(IOException("Lỗi truyền dữ liệu tại ${(offset * 100) / total}%"))
            }
            offset = end
            chunkIdx++
            onProgress(offset.toFloat() / total)
        }

        delay(40)
        if (!writeAndAwait(ctrlChar, byteArrayOf(BleUuids.CMD_OTA_END))) {
            addLog(LogCategory.BLE, "Lỗi gửi lệnh CMD_OTA_END (0x5A)", isError = true)
            return Result.failure(IOException("Không gửi được lệnh hoàn tất Flash"))
        }
        addLog(LogCategory.BLE, "Cập nhật Firmware OTA hoàn tất 100% ✓", "ESP32-S3 đang ghi Flash và tự khởi động lại...")
        return Result.success(Unit)
    }

    private suspend fun writeNoResponseWithRetry(characteristic: BluetoothGattCharacteristic, payload: ByteArray): Boolean {
        val g = gatt ?: return false
        repeat(4) { attempt ->
            val issued = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                g.writeCharacteristic(characteristic, payload, BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE) == BluetoothGatt.GATT_SUCCESS
            } else {
                @Suppress("DEPRECATION")
                characteristic.value = payload
                @Suppress("DEPRECATION")
                characteristic.writeType = BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
                @Suppress("DEPRECATION")
                g.writeCharacteristic(characteristic)
            }
            if (issued) {
                delay(5)
                return true
            }
            delay(20L * (attempt + 1))
        }
        return writeAndAwait(characteristic, payload)
    }

    private suspend fun writeAndAwait(characteristic: BluetoothGattCharacteristic, payload: ByteArray): Boolean {
        for (attempt in 0 until 4) {
            val g = gatt ?: return false
            if (pendingWriteAck != null || descriptorWriteInFlight) {
                delay(50)
                continue
            }
            val deferred = CompletableDeferred<Boolean>()
            pendingWriteAck = deferred
            val issued = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                g.writeCharacteristic(characteristic, payload, BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT) == BluetoothGatt.GATT_SUCCESS
            } else {
                @Suppress("DEPRECATION")
                characteristic.value = payload
                @Suppress("DEPRECATION")
                characteristic.writeType = BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
                @Suppress("DEPRECATION")
                g.writeCharacteristic(characteristic)
            }
            if (!issued) {
                pendingWriteAck = null
                delay(50L * (attempt + 1))
                continue
            }
            val ack = withTimeoutOrNull(WRITE_ACK_TIMEOUT_MS) { deferred.await() } ?: false
            if (ack) return true
            pendingWriteAck = null
            delay(50L * (attempt + 1))
        }
        return false
    }

    private fun writeControlCommand(cmd: Byte) = writeControlPayload(byteArrayOf(cmd))

    private fun writeControlPayload(payload: ByteArray) {
        val g = gatt ?: return
        val characteristic = controlCharacteristic ?: return
        if (pendingWriteAck != null) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            g.writeCharacteristic(characteristic, payload, BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT)
        } else {
            @Suppress("DEPRECATION")
            characteristic.value = payload
            @Suppress("DEPRECATION")
            characteristic.writeType = BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
            @Suppress("DEPRECATION")
            g.writeCharacteristic(characteristic)
        }
    }

    @SuppressLint("MissingPermission")
    fun disconnect() {
        retryJob?.cancel()
        scanTimeoutJob?.cancel()
        connectTimeoutJob?.cancel()
        discoverTimeoutJob?.cancel()
        stopScanQuietly()
        lastDevice = null
        connecting = false
        gatt?.disconnect()
        gatt?.close()
        gatt = null
        _connectionState.value = BleConnectionState.Idle
        addLog(LogCategory.BLE, "Người dùng ngắt kết nối BLE")
    }
}
