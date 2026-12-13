package vn.ab.dashnative.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import vn.ab.dashnative.ui.components.SemicircularArcGauge
import vn.ab.dashnative.ui.components.ShiftFlashOverlay
import vn.ab.dashnative.ui.components.SpeedLimitBadge
import vn.ab.dashnative.ui.theme.Orbitron
import vn.ab.dashnative.ui.theme.ShareTechMono
import vn.ab.dashnative.ui.theme.textGlow

private val NitroPink = Color(0xFFF72585)
private val NitroPurple = Color(0xFF7209B7)
private val NitroGold = Color(0xFFFFD166)
private val NitroCyan = Color(0xFF4CC9F0)

@Composable
fun CrazyDashboardScreen(
    state: DashboardUiState,
    mediaSessionReader: MediaSessionReader,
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
    val rpmRatio = ((r.rpm ?: 0) / 12000f).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.radialGradient(listOf(Color(0xFF240046), Color(0xFF10002B), Color(0xFF05010A))))
            .padding(14.dp),
    ) {
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    vn.ab.dashnative.ui.components.BrandLogoImage(brandLogo = state.settings.brandLogo, height = 22.dp, showName = false)
                    Text(
                        text = "⚡ NITRO ARCADE // OVERDRIVE",
                        color = NitroGold,
                        fontFamily = Orbitron,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        style = TextStyle(shadow = textGlow(NitroPink, 12f)),
                        modifier = Modifier.clickable(onClick = onConnectClick),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (state.isTripRecording) "⏹ DỪNG TRIP" else "▶ BẮT ĐẦU TRIP",
                        color = if (state.isTripRecording) Color.White else NitroPink,
                        fontFamily = ShareTechMono,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .background(if (state.isTripRecording) NitroPink else NitroPink.copy(alpha = 0.16f), RoundedCornerShape(6.dp))
                            .clickable { if (!state.isTripRecording) onTripShortClick() else onTripLongPress() }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                    Text(
                        text = "📟 LOG",
                        color = NitroCyan,
                        fontFamily = ShareTechMono,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable(onClick = onLogsClick),
                    )
                    Text(
                        text = "⚙ CÀI ĐẶT",
                        color = NitroGold,
                        fontFamily = ShareTechMono,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable(onClick = onGearClick),
                    )
                }
            }

            if (state.isTripRecording) {
                vn.ab.dashnative.ui.components.TripRecordingBar(stats = state.liveTripStats, onStop = onTripLongPress)
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                SemicircularArcGauge(ratio = rpmRatio, modifier = Modifier.fillMaxWidth(0.75f))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = UnitConversions.speedText(r.speed, state.settings.unitSpeed),
                        color = Color.White,
                        fontFamily = Orbitron,
                        fontSize = 72.sp,
                        fontWeight = FontWeight.Bold,
                        style = TextStyle(shadow = textGlow(NitroPink, 22f)),
                    )
                    Text(
                        text = "${UnitConversions.speedUnitLabel(state.settings.unitSpeed)} · ${r.rpm ?: 0} RPM",
                        color = NitroGold,
                        fontFamily = ShareTechMono,
                        fontSize = 14.sp,
                    )
                    Text(
                        text = "BOOST TPS ${r.tps ?: 0}% · Ti ${r.injectorTi ?: 0}us · IGN ${r.ignitionTiming ?: 0}°",
                        color = NitroCyan,
                        fontFamily = ShareTechMono,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(NitroPurple.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
                    .border(1.dp, NitroPink.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(text = "ECT: ${r.ect ?: "--"}°C", color = NitroGold, fontFamily = ShareTechMono, fontSize = 12.sp)
                Text(text = "IAT: ${r.iat ?: "--"}°C", color = NitroCyan, fontFamily = ShareTechMono, fontSize = 12.sp)
                Text(text = "BATT: ${r.battery?.let { "%.2fV".format(it) } ?: "--"}", color = Color.White, fontFamily = ShareTechMono, fontSize = 12.sp)
                Text(text = "O2: ${r.o2Voltage?.let { "%.2fV".format(it) } ?: "--"}", color = NitroPink, fontFamily = ShareTechMono, fontSize = 12.sp)
            }
        }

        Box(modifier = Modifier.align(Alignment.BottomStart).padding(bottom = 44.dp)) {
            MusicWidget(reader = mediaSessionReader)
        }

        Box(modifier = Modifier.align(Alignment.TopEnd).padding(top = 40.dp)) {
            SpeedLimitBadge(
                speedLimitKmh = state.speedLimitKmh,
                currentSpeed = r.speed,
                enabled = state.settings.speedWarnEnabled,
            )
        }

        ShiftFlashOverlay(rpm = r.rpm, threshold = state.settings.shiftRpmThreshold)
    }
}
