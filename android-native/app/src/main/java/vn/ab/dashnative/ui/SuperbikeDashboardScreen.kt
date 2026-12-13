package vn.ab.dashnative.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vn.ab.dashnative.data.DashboardUiState
import vn.ab.dashnative.data.UnitConversions
import vn.ab.dashnative.music.MediaSessionReader
import vn.ab.dashnative.ui.components.MusicWidget
import vn.ab.dashnative.ui.components.ShiftFlashOverlay
import vn.ab.dashnative.ui.components.SpeedLimitBadge
import vn.ab.dashnative.ui.theme.DashAmber
import vn.ab.dashnative.ui.theme.DashCyan
import vn.ab.dashnative.ui.theme.DashGreen
import vn.ab.dashnative.ui.theme.DashRed
import vn.ab.dashnative.ui.theme.Orbitron
import vn.ab.dashnative.ui.theme.ShareTechMono
import vn.ab.dashnative.ui.theme.textGlow

@Composable
fun SuperbikeDashboardScreen(
    state: DashboardUiState,
    mediaSessionReader: MediaSessionReader,
    onSelClick: () -> Unit,
    onConnectClick: () -> Unit,
    onGearClick: () -> Unit,
    onLogsClick: () -> Unit,
    onTripShortClick: () -> Unit,
    onTripLongPress: () -> Unit,
    onTripSaved: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(state.savedTripId) { state.savedTripId?.let(onTripSaved) }

    val r = state.reading
    val rpm = r.rpm ?: 0
    val spd = r.speed ?: 0
    var peakRpm by remember { mutableIntStateOf(0) }
    var peakSpeed by remember { mutableIntStateOf(0) }
    if (rpm > peakRpm) peakRpm = rpm
    if (spd > peakSpeed) peakSpeed = spd

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF050507))
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
            // MotoGP 16-LED Shift Light Array
            Row(
                modifier = Modifier.fillMaxWidth().height(14.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                val leds = 16
                val activeLeds = ((rpm / 11500f).coerceIn(0f, 1f) * leds).toInt()
                for (i in 0 until leds) {
                    val col = when {
                        i >= 12 -> DashRed
                        i >= 7 -> DashAmber
                        else -> DashGreen
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(if (i < activeLeds) col else Color(0xFF181A20), RoundedCornerShape(3.dp)),
                    )
                }
            }

            // Track Header
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    vn.ab.dashnative.ui.components.BrandLogoImage(brandLogo = state.settings.brandLogo, height = 22.dp, showName = false)
                    Text(
                        text = "SUPERBIKE TELEMETRY · LAP ${state.lapText}",
                        color = DashAmber,
                        fontFamily = ShareTechMono,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable(onClick = onSelClick),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TrackButton(
                        if (state.isTripRecording) "⏹ DỪNG TRIP" else "▶ BẮT ĐẦU TRIP",
                        if (state.isTripRecording) DashRed else DashCyan,
                    ) {
                        if (!state.isTripRecording) onTripShortClick() else onTripLongPress()
                    }
                    TrackButton("PEAK RST", DashGreen) { peakRpm = 0; peakSpeed = 0 }
                    TrackButton("📟 LOG", DashAmber, onLogsClick)
                    TrackButton("⚙ SETUP", DashCyan, onGearClick)
                }
            }

            if (state.isTripRecording) {
                vn.ab.dashnative.ui.components.TripRecordingBar(stats = state.liveTripStats, onStop = onTripLongPress)
            }

            // Center 3-Column Track Layout
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f).padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Left: Session Peaks & CVT State
                Column(
                    modifier = Modifier.weight(0.85f).fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
                ) {
                    TrackStatBox("PEAK SPEED", "$peakSpeed km/h", DashCyan)
                    TrackStatBox("PEAK RPM", "$peakRpm", DashRed)
                    TrackStatBox("IGN ADVANCE", "${r.ignitionTiming ?: "--"}° BTDC", DashAmber)
                }

                // Center: Giant Speed + RPM + Throttle/Load Bars
                Column(
                    modifier = Modifier
                        .weight(1.4f)
                        .fillMaxHeight()
                        .background(Color(0xFF0C0E14), RoundedCornerShape(14.dp))
                        .border(1.dp, Color(0xFF282D3A), RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "$rpm RPM",
                        color = if (rpm >= 9500) DashRed else DashAmber,
                        fontFamily = Orbitron,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = UnitConversions.speedText(r.speed, state.settings.unitSpeed),
                        color = Color.White,
                        fontFamily = Orbitron,
                        fontSize = 74.sp,
                        fontWeight = FontWeight.Bold,
                        style = TextStyle(shadow = textGlow(DashRed, 16f)),
                    )
                    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        TelemetryProgressBar("THROTTLE (TPS)", r.tps ?: 0, DashGreen)
                        TelemetryProgressBar("ENGINE LOAD", r.engineLoad ?: 0, DashAmber)
                    }
                }

                // Right: Engine Vitals
                Column(
                    modifier = Modifier.weight(0.85f).fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
                ) {
                    TrackStatBox("WATER (ECT)", "${r.ect ?: "--"}°C", if ((r.ect ?: 0) >= 105) DashRed else DashGreen)
                    TrackStatBox("INJECTOR Ti", r.injectorTi?.let { "${it}us" } ?: "--", DashCyan)
                    TrackStatBox("BATT / O2", "${r.battery?.let { "%.1fV".format(it) } ?: "--"} / ${r.o2Voltage?.let { "%.2fV".format(it) } ?: "--"}", DashAmber)
                }
            }
        }

        Box(modifier = Modifier.align(Alignment.BottomStart).padding(8.dp)) {
            MusicWidget(reader = mediaSessionReader)
        }

        Box(modifier = Modifier.align(Alignment.TopEnd).padding(top = 44.dp)) {
            SpeedLimitBadge(
                speedLimitKmh = state.speedLimitKmh,
                currentSpeed = r.speed,
                enabled = state.settings.speedWarnEnabled,
            )
        }

        ShiftFlashOverlay(rpm = r.rpm, threshold = state.settings.shiftRpmThreshold)
    }
}

@Composable
private fun TrackButton(text: String, color: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .background(color.copy(alpha = 0.14f), RoundedCornerShape(6.dp))
            .border(1.dp, color, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(text = text, color = color, fontFamily = ShareTechMono, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun TrackStatBox(label: String, value: String, color: Color) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0D1017), RoundedCornerShape(8.dp))
            .border(1.dp, color.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 7.dp),
    ) {
        Text(text = label, color = Color.White.copy(alpha = 0.5f), fontFamily = ShareTechMono, fontSize = 9.sp)
        Text(text = value, color = color, fontFamily = Orbitron, fontSize = 17.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun TelemetryProgressBar(label: String, percent: Int, color: Color) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(text = label, color = Color.White.copy(alpha = 0.6f), fontFamily = ShareTechMono, fontSize = 9.sp)
            Text(text = "$percent%", color = color, fontFamily = ShareTechMono, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(4.dp)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth((percent / 100f).coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .background(color, RoundedCornerShape(4.dp)),
            )
        }
    }
}
