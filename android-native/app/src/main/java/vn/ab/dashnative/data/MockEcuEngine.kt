package vn.ab.dashnative.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.math.sin
import kotlin.random.Random

private const val TICK_MS = 350L

class MockEcuEngine(scope: CoroutineScope) {
    private val _reading = MutableStateFlow(EcuReading())
    val reading: StateFlow<EcuReading> = _reading.asStateFlow()

    private var phase = 0.0
    private var ect = 36
    private var tickCount = 0
    private var launchTick = -1

    init {
        scope.launch {
            while (true) {
                tickCount++
                if (launchTick < 0 && tickCount % 112 == 0) launchTick = tickCount
                val t = if (launchTick >= 0) tickCount - launchTick else -1
                val runSec = (tickCount * TICK_MS / 1000L).toInt()

                val effectiveReading = if (t in 0..3) {
                    EcuReading(
                        rpm = 1350,
                        speed = 0,
                        ect = ect,
                        tps = 4,
                        battery = 13.6f,
                        iat = 29,
                        o2Voltage = 0.35f,
                        ecuConnected = true,
                        ignitionTiming = 12,
                        injectorTi = 1850,
                        switches = 0x08, // Idling stop enabled
                        runTimeSec = runSec,
                        engineLoad = 14,
                        rawHex = "05 46 00 24 04 05 50 1D 00 23 01 4A 0C 07 3A 08 00 1E 0E 71",
                        packetCount = tickCount.toLong(),
                        packetHz = 3.0f,
                    )
                } else if (t in 4..23) {
                    val launchT = (t - 4).toFloat() / 19f
                    val rpm = (1400 + launchT * 9400).toInt().coerceIn(1400, 12600)
                    val speed = (launchT * launchT * 94).toInt().coerceIn(0, 96)
                    val ti = (2100 + launchT * 3800).toInt()
                    val ign = (14 + launchT * 24).toInt()
                    EcuReading(
                        rpm = rpm,
                        speed = speed,
                        ect = ect,
                        tps = 96,
                        battery = 14.2f,
                        iat = 28,
                        o2Voltage = 0.72f,
                        ecuConnected = true,
                        ignitionTiming = ign,
                        injectorTi = ti,
                        switches = 0x08,
                        runTimeSec = runSec,
                        engineLoad = 92,
                        rawHex = "22 C4 48 52 60 05 8C 1C 00 48 01 1F 22 14 B4 08 00 42 5C 33",
                        packetCount = tickCount.toLong(),
                        packetHz = 3.0f,
                    )
                } else {
                    if (t >= 24) launchTick = -1
                    phase += 0.16
                    val rpmBase = 2800 + (sin(phase * 0.35) * 2100).toInt()
                    val rev = if (Random.nextFloat() < 0.06f) Random.nextInt(1500, 3800) else 0
                    val rpm = (rpmBase + rev).coerceIn(1400, 12200)
                    val speed = (rpm / 128).coerceIn(0, 96)
                    val tps = ((rpm - 1300) * 100 / 10900).coerceIn(0, 100)
                    if (ect < 88) ect += if (Random.nextFloat() < 0.3f) 1 else 0
                    val battery = 13.5f + (if (rpm > 2200) 0.5f else 0f) + Random.nextFloat() * 0.15f
                    val o2 = (0.15 + (sin(phase * 1.6) * 0.35 + 0.35)).toFloat()
                    val iat = 28 + (sin(phase * 0.05) * 3).toInt()
                    val load = (15 + tps * 0.8f).toInt().coerceIn(10, 98)
                    val ti = (1750 + tps * 35).coerceIn(1600, 5600)
                    val ign = (10 + (rpm / 450)).coerceIn(8, 38)
                    EcuReading(
                        rpm = rpm,
                        speed = speed,
                        ect = ect,
                        tps = tps,
                        battery = battery,
                        iat = iat,
                        o2Voltage = o2,
                        ecuConnected = true,
                        ignitionTiming = ign,
                        injectorTi = ti,
                        switches = 0x08,
                        runTimeSec = runSec,
                        engineLoad = load,
                        rawHex = "%02X %02X %02X %02X %02X 05 64 %02X 00 2D 01 AA %02X %02X %02X 08 00 %02X %02X 55".format(
                            (rpm shr 8) and 0xFF, rpm and 0xFF, speed, ect, tps, iat, ign, (ti shr 8) and 0xFF, ti and 0xFF, runSec and 0xFF, load
                        ),
                        packetCount = tickCount.toLong(),
                        packetHz = 3.0f,
                    )
                }

                _reading.value = effectiveReading
                delay(TICK_MS)
            }
        }
    }
}
