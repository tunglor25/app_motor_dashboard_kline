package vn.ab.dashnative.data

import android.app.Application
import android.net.Uri
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive as coroutineIsActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import vn.ab.dashnative.ble.EcuBleManager
import java.net.HttpURLConnection
import java.net.URL

private data class LiveExtras(
    val lapElapsedMs: Long,
    val lapRunning: Boolean,
    val isTripRecording: Boolean,
    val liveTripStats: LiveTripStats,
    val settings: AppSettings,
)

class DashboardViewModel(application: Application) : AndroidViewModel(application) {

    val bleManager = EcuBleManager(application, viewModelScope)
    val logs: StateFlow<List<AppLogEntry>> = bleManager.logs
    val logRawPackets: StateFlow<Boolean> = bleManager.logRawPackets

    private val tripOdometer = TripOdometer()
    private val _tripKm = MutableStateFlow(0.0)

    private var lapStartMs: Long? = null
    private var lapTickJob: Job? = null
    private val _lapElapsedMs = MutableStateFlow(0L)
    private val _lapRunning = MutableStateFlow(false)

    private val _resetFlash = MutableStateFlow(false)
    private val _savedTripId = MutableStateFlow<String?>(null)

    val tripRepository = TripRepository(application)
    val settingsRepository = SettingsRepository(application)
    private val gpsTripRecorder = GpsTripRecorder(application, tripRepository)
    private val mockEcuEngine = MockEcuEngine(viewModelScope)
    private val speedLimitTracker = SpeedLimitTracker(application, viewModelScope)

    val dragRepository = DragRepository(application)
    val dragRecorder = DragRecorder(dragRepository)

    private val _bootMusicUploadState = MutableStateFlow<BootMusicUploadState>(BootMusicUploadState.Idle)
    val bootMusicUploadState: StateFlow<BootMusicUploadState> = _bootMusicUploadState.asStateFlow()

    private val _otaUpdateState = MutableStateFlow<OtaUpdateState>(OtaUpdateState.Idle)
    val otaUpdateState: StateFlow<OtaUpdateState> = _otaUpdateState.asStateFlow()

    private val _otaPromptDismissed = MutableStateFlow(false)
    val otaPromptDismissed: StateFlow<Boolean> = _otaPromptDismissed.asStateFlow()

    init {
        dragRecorder.setOnFinishedListener { run -> viewModelScope.launch { dragRepository.save(run) } }
        viewModelScope.launch {
            settingsRepository.setDemoMode(false)
            dragRecorder.loadBest()
        }
        viewModelScope.launch {
            combine(bleManager.ecuReading, settingsRepository.settingsFlow, mockEcuEngine.reading) { real, settings, mock ->
                if (settings.demoMode) mock else real
            }.collect { effectiveReading ->
                effectiveReading.speed?.let { speed -> _tripKm.value = tripOdometer.onSpeedSample(speed) }
                gpsTripRecorder.addEcuSample(effectiveReading.speed, effectiveReading.rpm, effectiveReading.ect)
                dragRecorder.onReading(effectiveReading)
            }
        }
        viewModelScope.launch {
            settingsRepository.settingsFlow.collect { settings ->
                if (settings.speedWarnEnabled && !settings.demoMode) speedLimitTracker.start() else speedLimitTracker.stop()
            }
        }

        viewModelScope.launch {
            combine(bleManager.connectionState, settingsRepository.settingsFlow) { state, settings ->
                state to settings
            }.collect { (state, settings) ->
                if (state is vn.ab.dashnative.ble.BleConnectionState.Connected && !settings.demoMode) {
                    bleManager.syncSoundSettings(settings)
                } else if (state !is vn.ab.dashnative.ble.BleConnectionState.Connected) {
                    _otaPromptDismissed.value = false
                }
            }
        }
    }

    private val liveExtras: StateFlow<LiveExtras> = combine(
        _lapElapsedMs,
        _lapRunning,
        gpsTripRecorder.isRecording,
        gpsTripRecorder.liveStats,
        settingsRepository.settingsFlow,
    ) { lapMs, lapRunning, isTripRecording, liveTripStats, settings ->
        LiveExtras(lapMs, lapRunning, isTripRecording, liveTripStats, settings)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LiveExtras(0L, false, false, LiveTripStats(), AppSettings()))

    private val bleFlow: StateFlow<Pair<vn.ab.dashnative.ble.BleConnectionState, EcuReading>> = combine(
        bleManager.connectionState,
        bleManager.ecuReading,
        settingsRepository.settingsFlow,
        mockEcuEngine.reading,
    ) { connectionState, reading, settings, mockReading ->
        if (settings.demoMode) vn.ab.dashnative.ble.BleConnectionState.Connected to mockReading else connectionState to reading
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), bleManager.connectionState.value to bleManager.ecuReading.value)

    private val flashAndSavedFlow: StateFlow<Pair<Boolean, String?>> = combine(
        _resetFlash,
        _savedTripId,
    ) { resetFlash, savedTripId -> resetFlash to savedTripId }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false to null)

    val uiState: StateFlow<DashboardUiState> = combine(
        bleFlow,
        _tripKm,
        liveExtras,
        flashAndSavedFlow,
        speedLimitTracker.speedLimitKmh,
    ) { (connectionState, reading), tripKm, extras, (resetFlash, savedTripId), speedLimitKmh ->
        DashboardUiState(
            connectionState = connectionState,
            reading = reading,
            tripKm = tripKm,
            lapText = formatLap(extras.lapElapsedMs),
            lapRunning = extras.lapRunning,
            isTripRecording = extras.isTripRecording,
            liveTripStats = extras.liveTripStats,
            speedLimitKmh = speedLimitKmh,
            settings = extras.settings,
            resetFlash = resetFlash,
            savedTripId = savedTripId,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DashboardUiState())

    fun connect() {
        if (bleManager.isBluetoothEnabled()) {
            bleManager.startScanAndConnect()
        }
    }

    fun toggleLapTimer() {
        val runningNow = lapStartMs != null
        if (!runningNow) {
            lapStartMs = SystemClock.elapsedRealtime()
            _lapRunning.value = true
            lapTickJob?.cancel()
            lapTickJob = viewModelScope.launch {
                while (coroutineIsActive) {
                    lapStartMs?.let { start -> _lapElapsedMs.value = SystemClock.elapsedRealtime() - start }
                    delay(100)
                }
            }
        } else {
            lapTickJob?.cancel()
            lapStartMs = null
            _lapRunning.value = false
        }
    }

    fun resetAll() {
        lapTickJob?.cancel()
        lapStartMs = null
        _lapRunning.value = false
        _lapElapsedMs.value = 0L
        tripOdometer.reset()
        _tripKm.value = 0.0
        viewModelScope.launch {
            _resetFlash.value = true
            delay(200)
            _resetFlash.value = false
        }
    }

    fun startTripRecording() = gpsTripRecorder.start()

    fun stopTripRecordingAndSave() {
        viewModelScope.launch {
            _savedTripId.value = gpsTripRecorder.stopAndSave()
        }
    }

    fun toggleTripRecording() {
        if (gpsTripRecorder.isRecording.value) {
            stopTripRecordingAndSave()
        } else {
            startTripRecording()
        }
    }

    fun cancelTripRecording() = gpsTripRecorder.cancel()

    fun consumeSavedTripId() {
        _savedTripId.value = null
    }

    fun disconnectBle() = bleManager.disconnect()
    fun triggerC4Mode() = bleManager.triggerC4Mode()
    fun clearDtc() = bleManager.clearDtc()
    fun setStealthMode(enabled: Boolean) = bleManager.setStealthMode(enabled)
    fun setDspProfile(profileIdx: Int) = bleManager.setDspProfile(profileIdx)
    fun resetTripPeaks() = bleManager.resetTripPeaks()
    fun reconnectBle() = connect()
    fun useDefaultBootMusic() = bleManager.useDefaultBootMusic()
    fun setLogRawPackets(enabled: Boolean) = bleManager.setLogRawPackets(enabled)
    fun clearLogs() = bleManager.clearLogs()

    fun uploadBootMusic(uri: Uri) {
        if (_bootMusicUploadState.value is BootMusicUploadState.Converting ||
            _bootMusicUploadState.value is BootMusicUploadState.Uploading
        ) {
            return
        }
        viewModelScope.launch {
            _bootMusicUploadState.value = BootMusicUploadState.Converting
            val wavBytes = try {
                AudioConverter.convertToBootWav(getApplication(), uri)
            } catch (e: Exception) {
                _bootMusicUploadState.value = BootMusicUploadState.Error(e.message ?: "Loi convert file nhac")
                return@launch
            }
            _bootMusicUploadState.value = BootMusicUploadState.Uploading(0f)
            val result = bleManager.uploadBootMusic(wavBytes) { progress ->
                _bootMusicUploadState.value = BootMusicUploadState.Uploading(progress)
            }
            _bootMusicUploadState.value = result.fold(
                onSuccess = { BootMusicUploadState.Success },
                onFailure = { e -> BootMusicUploadState.Error(e.message ?: "Loi truyen du lieu qua BLE") },
            )
        }
    }

    fun consumeBootMusicUploadState() {
        _bootMusicUploadState.value = BootMusicUploadState.Idle
    }

    fun dismissOtaPrompt() {
        _otaPromptDismissed.value = true
    }

    fun consumeOtaUpdateState() {
        _otaUpdateState.value = OtaUpdateState.Idle
    }

    fun toggleWifiOta(enable: Boolean? = null) = bleManager.toggleWifiOta(enable)

    fun startBundledBleOta() {
        if (_otaUpdateState.value is OtaUpdateState.Uploading) return
        viewModelScope.launch {
            val fwBytes = try {
                withContext(Dispatchers.IO) {
                    getApplication<Application>().assets.open("firmware.bin").use { it.readBytes() }
                }
            } catch (e: Exception) {
                _otaUpdateState.value = OtaUpdateState.Error("Không đọc được firmware.bin trong App: ${e.message}")
                return@launch
            }
            _otaUpdateState.value = OtaUpdateState.Uploading(0f, "BLE")
            val result = bleManager.uploadOtaFirmware(fwBytes) { progress ->
                _otaUpdateState.value = OtaUpdateState.Uploading(progress, "BLE")
            }
            _otaUpdateState.value = result.fold(
                onSuccess = {
                    _otaPromptDismissed.value = true
                    OtaUpdateState.Success
                },
                onFailure = { e -> OtaUpdateState.Error(e.message ?: "Lỗi cập nhật BLE OTA") },
            )
        }
    }

    fun uploadCustomOtaFirmware(uri: Uri) {
        if (_otaUpdateState.value is OtaUpdateState.Uploading) return
        viewModelScope.launch {
            val fwBytes = try {
                withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: throw IllegalStateException("Không mở được file .bin đã chọn")
                }
            } catch (e: Exception) {
                _otaUpdateState.value = OtaUpdateState.Error(e.message ?: "Lỗi đọc file .bin")
                return@launch
            }
            _otaUpdateState.value = OtaUpdateState.Uploading(0f, "BLE")
            val result = bleManager.uploadOtaFirmware(fwBytes) { progress ->
                _otaUpdateState.value = OtaUpdateState.Uploading(progress, "BLE")
            }
            _otaUpdateState.value = result.fold(
                onSuccess = {
                    _otaPromptDismissed.value = true
                    OtaUpdateState.Success
                },
                onFailure = { e -> OtaUpdateState.Error(e.message ?: "Lỗi cập nhật BLE OTA") },
            )
        }
    }

    fun startBundledWifiOta() {
        if (_otaUpdateState.value is OtaUpdateState.Uploading) return
        viewModelScope.launch {
            _otaUpdateState.value = OtaUpdateState.Uploading(0f, "WIFI")
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val fwBytes = getApplication<Application>().assets.open("firmware.bin").use { it.readBytes() }
                    val boundary = "----MotoDashOtaBoundary" + System.currentTimeMillis()
                    val url = URL("http://192.168.4.1/update")
                    val conn = (url.openConnection() as HttpURLConnection).apply {
                        connectTimeout = 5000
                        readTimeout = 20000
                        doOutput = true
                        requestMethod = "POST"
                        setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
                    }
                    val header = "--$boundary\r\nContent-Disposition: form-data; name=\"update\"; filename=\"firmware.bin\"\r\nContent-Type: application/octet-stream\r\n\r\n".toByteArray()
                    val footer = "\r\n--$boundary--\r\n".toByteArray()
                    val totalLen = header.size + fwBytes.size + footer.size
                    conn.setFixedLengthStreamingMode(totalLen)
                    conn.outputStream.use { out ->
                        out.write(header)
                        var offset = 0
                        val chunk = 8192
                        while (offset < fwBytes.size) {
                            val len = minOf(chunk, fwBytes.size - offset)
                            out.write(fwBytes, offset, len)
                            offset += len
                            _otaUpdateState.value = OtaUpdateState.Uploading(offset.toFloat() / fwBytes.size, "WIFI")
                        }
                        out.write(footer)
                        out.flush()
                    }
                    val code = conn.responseCode
                    if (code != 200) throw IllegalStateException("HTTP $code từ mạch ESP32")
                }
            }
            _otaUpdateState.value = result.fold(
                onSuccess = {
                    _otaPromptDismissed.value = true
                    bleManager.addLog(LogCategory.BLE, "Cập nhật Wi-Fi OTA siêu tốc hoàn tất ✓", "Đã nạp firmware.bin qua 192.168.4.1")
                    OtaUpdateState.Success
                },
                onFailure = { e ->
                    OtaUpdateState.Error("Hãy kết nối điện thoại vào Wi-Fi 'HONDA_AB125_OTA' trước (${e.message})")
                },
            )
        }
    }

    fun setTheme(theme: String) = viewModelScope.launch { settingsRepository.setTheme(theme) }
    fun setBrandLogo(brand: String) = viewModelScope.launch { settingsRepository.setBrandLogo(brand) }
    fun setUnitSpeed(value: String) = viewModelScope.launch { settingsRepository.setUnitSpeed(value) }
    fun setUnitTemp(value: String) = viewModelScope.launch { settingsRepository.setUnitTemp(value) }
    fun setSpeedWarnEnabled(enabled: Boolean) = viewModelScope.launch { settingsRepository.setSpeedWarnEnabled(enabled) }
    fun setShiftWarnEnabled(enabled: Boolean) = viewModelScope.launch { settingsRepository.setShiftWarnEnabled(enabled) }
    fun setRpmWarnVal(value: Int) = viewModelScope.launch { settingsRepository.setRpmWarnVal(value) }
    fun setAutoConnect(enabled: Boolean) = viewModelScope.launch { settingsRepository.setAutoConnect(enabled) }
    fun setWakeLock(enabled: Boolean) = viewModelScope.launch { settingsRepository.setWakeLock(enabled) }
    fun setFullscreen(enabled: Boolean) = viewModelScope.launch { settingsRepository.setFullscreen(enabled) }
    fun setDemoMode(enabled: Boolean) = viewModelScope.launch { settingsRepository.setDemoMode(enabled) }
    fun setAutoHideMusic(enabled: Boolean) = viewModelScope.launch { settingsRepository.setAutoHideMusic(enabled) }
    fun setSoundBootMusic(enabled: Boolean) = viewModelScope.launch { settingsRepository.setSoundBootMusic(enabled) }
    fun setSoundConnection(enabled: Boolean) = viewModelScope.launch { settingsRepository.setSoundConnection(enabled) }
    fun setSoundShiftWarn(enabled: Boolean) = viewModelScope.launch { settingsRepository.setSoundShiftWarn(enabled) }
    fun setSoundSpeedWarn(enabled: Boolean) = viewModelScope.launch { settingsRepository.setSoundSpeedWarn(enabled) }
    fun setSoundEctWarn(enabled: Boolean) = viewModelScope.launch { settingsRepository.setSoundEctWarn(enabled) }
    fun setSoundIgnitionWarn(enabled: Boolean) = viewModelScope.launch { settingsRepository.setSoundIgnitionWarn(enabled) }

    fun selectBootTrack(trackId: Int, label: String) {
        viewModelScope.launch {
            settingsRepository.setBootTrackId(trackId)
            settingsRepository.setSoundBootMusic(trackId != 255)
        }
        bleManager.selectBootTrack(trackId, label)
    }

    fun selectWarnTrack(trackId: Int, label: String) {
        viewModelScope.launch {
            settingsRepository.setWarnTrackId(trackId)
            settingsRepository.setSoundIgnitionWarn(trackId != 255)
        }
        bleManager.selectWarnTrack(trackId, label)
    }

    fun setSpeakerVolume(volIdx: Int, label: String) {
        viewModelScope.launch { settingsRepository.setSpeakerVolIdx(volIdx) }
        bleManager.setSpeakerVolume(volIdx, label)
    }

    fun setBleDeviceName(newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        val safeName = if (trimmed.length > 24) trimmed.substring(0, 24) else trimmed
        viewModelScope.launch { settingsRepository.setBleDeviceName(safeName) }
        bleManager.setBleDeviceName(safeName)
    }

    fun clearAllTrips() = viewModelScope.launch { tripRepository.clearAllTrips() }

    private fun formatLap(elapsedMs: Long): String {
        val totalTenths = elapsedMs / 100
        val minutes = totalTenths / 600
        val seconds = (totalTenths / 10) % 60
        val tenths = totalTenths % 10
        return "%02d:%02d.%d".format(minutes, seconds, tenths)
    }

    override fun onCleared() {
        bleManager.disconnect()
        lapTickJob?.cancel()
        gpsTripRecorder.cancel()
        speedLimitTracker.stop()
    }
}
