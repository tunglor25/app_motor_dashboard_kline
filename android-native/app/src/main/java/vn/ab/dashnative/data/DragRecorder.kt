package vn.ab.dashnative.data

import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class DragState { IDLE, STAGED, RUNNING, FINISHED }

private const val ARM_SPEED_THRESHOLD_KMH = 3   // "dung han" - cho phep it rung sai so thay vi doi dung 0 tuyet doi
private const val LAUNCH_TPS_THRESHOLD = 80     // vot ga het co
private const val MAX_RUN_MS = 20_000L          // ngat an toan neu khong bao gio toi 60km/h
private const val ABORT_AFTER_MS = 800L         // xe dung lai giua chung (nha ga som) sau khi da chay duoc 1 chut
private const val LET_OFF_DELTA_KMH = 15        // toc do tut bao nhieu duoi dinh la coi nhu da nha ga

/**
 * Bam gio 0-40/0-60/100m tu chinh du lieu Speed/TPS/RPM da co san qua BLE --
 * khong can GPS. Goi onReading() lien tuc tu vong lap doc ECU (bao gom ca
 * demo mode); tu phat hien luc nao nen bat dau/ket thuc.
 */
class DragRecorder(private val repository: DragRepository) {
    private val _state = MutableStateFlow(DragState.IDLE)
    val state: StateFlow<DragState> = _state.asStateFlow()

    private val _elapsedMs = MutableStateFlow(0L)
    val elapsedMs: StateFlow<Long> = _elapsedMs.asStateFlow()

    private val _to40Ms = MutableStateFlow<Long?>(null)
    val to40Ms: StateFlow<Long?> = _to40Ms.asStateFlow()
    private val _to60Ms = MutableStateFlow<Long?>(null)
    val to60Ms: StateFlow<Long?> = _to60Ms.asStateFlow()
    private val _to100mMs = MutableStateFlow<Long?>(null)
    val to100mMs: StateFlow<Long?> = _to100mMs.asStateFlow()

    private val _lastRun = MutableStateFlow<DragRun?>(null)
    val lastRun: StateFlow<DragRun?> = _lastRun.asStateFlow()

    private val _bestRun = MutableStateFlow<DragRun?>(null)
    val bestRun: StateFlow<DragRun?> = _bestRun.asStateFlow()

    private val _isNewRecord = MutableStateFlow(false)
    val isNewRecord: StateFlow<Boolean> = _isNewRecord.asStateFlow()

    private var startTimeMs = 0L
    private var lastSampleTimeMs = 0L
    private var distanceM = 0.0
    private var lastSpeedKmh = 0
    private var peakSpeedKmh = 0
    private val samples = mutableListOf<DragSample>()
    private var onFinished: ((DragRun) -> Unit)? = null

    suspend fun loadBest() {
        _bestRun.value = repository.getBest()
    }

    /** Nguoi dung mo man hinh Drag -- bat dau doi xe dung han de "san sang". */
    fun arm() {
        if (_state.value == DragState.IDLE || _state.value == DragState.FINISHED) {
            reset()
            _state.value = DragState.STAGED
        }
    }

    fun cancel() {
        reset()
        _state.value = DragState.IDLE
    }

    fun onReading(reading: EcuReading, nowMs: Long = System.currentTimeMillis()) {
        val speed = reading.speed ?: return
        val rpm = reading.rpm ?: 0
        val tps = reading.tps ?: 0

        when (_state.value) {
            DragState.STAGED -> {
                if (speed <= ARM_SPEED_THRESHOLD_KMH && tps >= LAUNCH_TPS_THRESHOLD) {
                    startTimeMs = nowMs
                    lastSampleTimeMs = nowMs
                    distanceM = 0.0
                    lastSpeedKmh = 0
                    peakSpeedKmh = 0
                    samples.clear()
                    samples.add(DragSample(0, 0, rpm))
                    _to40Ms.value = null
                    _to60Ms.value = null
                    _to100mMs.value = null
                    _elapsedMs.value = 0
                    _state.value = DragState.RUNNING
                }
            }

            DragState.RUNNING -> {
                val dtMs = (nowMs - lastSampleTimeMs).coerceAtLeast(0L)
                // Tich phan quang duong bang toc do trung binh giua 2 mau (hinh thang).
                val avgSpeedKmh = (lastSpeedKmh + speed) / 2.0
                distanceM += avgSpeedKmh * (dtMs / 3_600_000.0) * 1000.0
                lastSampleTimeMs = nowMs
                lastSpeedKmh = speed
                if (speed > peakSpeedKmh) peakSpeedKmh = speed

                val elapsed = nowMs - startTimeMs
                _elapsedMs.value = elapsed
                samples.add(DragSample(elapsed, speed, rpm))

                if (_to40Ms.value == null && speed >= 40) _to40Ms.value = elapsed
                if (_to60Ms.value == null && speed >= 60) _to60Ms.value = elapsed
                if (_to100mMs.value == null && distanceM >= 100.0) _to100mMs.value = elapsed

                val gotBothTargets = _to60Ms.value != null && _to100mMs.value != null
                val timedOut = elapsed >= MAX_RUN_MS
                val aborted = speed == 0 && elapsed >= ABORT_AFTER_MS
                // Nguoi lai da nha ga ro ret (toc do tut xa duoi dinh) sau khi da dat
                // toc do 60 -- ket thuc luon thay vi cho mai toi khi du 100m, tranh
                // phien chay keo dai vo ly (100m co the mai khong toi neu chi cruising).
                val throttleLetOff = _to60Ms.value != null && peakSpeedKmh > 0 && speed <= peakSpeedKmh - LET_OFF_DELTA_KMH
                if (gotBothTargets || timedOut || aborted || throttleLetOff) {
                    finish()
                }
            }

            else -> Unit
        }
    }

    private fun finish() {
        val run = DragRun(
            id = UUID.randomUUID().toString(),
            timestamp = System.currentTimeMillis(),
            to40Ms = _to40Ms.value,
            to60Ms = _to60Ms.value,
            to100mMs = _to100mMs.value,
            samples = samples.toList(),
        )
        _lastRun.value = run
        _state.value = DragState.FINISHED

        val currentBest = _bestRun.value
        val newTo60 = run.to60Ms
        val beatsRecord = newTo60 != null && (currentBest?.to60Ms == null || newTo60 < currentBest.to60Ms)
        _isNewRecord.value = beatsRecord
        if (beatsRecord) _bestRun.value = run

        onFinished?.invoke(run)
    }

    /** Goi tu ben ngoai (ViewModel) de luu run vao repository sau khi finish(). */
    fun setOnFinishedListener(listener: (DragRun) -> Unit) {
        onFinished = listener
    }

    private fun reset() {
        startTimeMs = 0L
        lastSampleTimeMs = 0L
        distanceM = 0.0
        lastSpeedKmh = 0
        peakSpeedKmh = 0
        samples.clear()
        _elapsedMs.value = 0
        _to40Ms.value = null
        _to60Ms.value = null
        _to100mMs.value = null
        _isNewRecord.value = false
    }
}
