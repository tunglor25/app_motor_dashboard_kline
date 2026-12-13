package vn.ab.dashnative.ui

import androidx.compose.foundation.background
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vn.ab.dashnative.data.DashboardUiState
import vn.ab.dashnative.data.UnitConversions
import vn.ab.dashnative.music.MediaSessionReader
import vn.ab.dashnative.ui.components.MusicWidget
import vn.ab.dashnative.ui.components.SemicircularArcGauge
import vn.ab.dashnative.ui.components.SpeedLimitBadge
import vn.ab.dashnative.ui.components.ShiftFlashOverlay
import vn.ab.dashnative.ui.components.TripRecordingBar
import vn.ab.dashnative.ui.theme.DashDim
import vn.ab.dashnative.ui.theme.Rajdhani
import vn.ab.dashnative.ui.theme.ShareTechMono
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val DAILY_MAX_RPM = 12000

@Composable
fun DailyDashboardScreen(
    state: DashboardUiState,
    mediaSessionReader: MediaSessionReader,
    onConnectClick: () -> Unit,
    onGearClick: () -> Unit,
    onTripShortClick: () -> Unit,
    onTripLongPress: () -> Unit,
    onTripSaved: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(state.savedTripId) { state.savedTripId?.let(onTripSaved) }

    val rpmRatio = (state.reading.rpm ?: 0).toFloat() / DAILY_MAX_RPM

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.radialGradient(listOf(Color(0xFF061924), Color(0xFF02080D)))),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                vn.ab.dashnative.ui.components.BrandLogoImage(brandLogo = state.settings.brandLogo, height = 24.dp, showName = true)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = currentClock(), color = Color.White, fontFamily = ShareTechMono, fontSize = 16.sp)
                    Text(
                        text = "⚙",
                        color = DashDim,
                        fontSize = 18.sp,
                        modifier = Modifier.padding(start = 12.dp).clickable(onClick = onGearClick),
                    )
                }
            }

            if (state.isTripRecording) TripRecordingBar(stats = state.liveTripStats, onStop = onTripLongPress)

            Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                Box(contentAlignment = Alignment.Center) {
                    SemicircularArcGauge(ratio = rpmRatio, modifier = Modifier.fillMaxWidth())
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = UnitConversions.speedText(state.reading.speed, state.settings.unitSpeed), color = Color.White, fontFamily = Rajdhani, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold, fontSize = 56.sp)
                        Text(text = UnitConversions.speedUnitLabel(state.settings.unitSpeed), color = DashDim, fontFamily = ShareTechMono, fontSize = 12.sp)
                        Text(
                            text = "${state.reading.rpm ?: 0} RPM",
                            color = DashDim,
                            fontFamily = ShareTechMono,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LcdCell(
                    label = "HÀNH TRÌNH",
                    value = if (state.isTripRecording) "⏹ DỪNG TRIP" else "▶ BẮT ĐẦU",
                    modifier = Modifier.weight(1f).clickable { if (!state.isTripRecording) onTripShortClick() else onTripLongPress() },
                )
                LcdCell(label = "TPS", value = state.reading.tps?.let { "$it%" } ?: "--", modifier = Modifier.weight(1f))
                LcdCell(label = "BATT", value = state.reading.battery?.let { "%.1fV".format(it) } ?: "--", modifier = Modifier.weight(1f))
                LcdCell(
                    label = "TEMP",
                    value = state.reading.ect?.let { UnitConversions.tempText(it, state.settings.unitTemp) + UnitConversions.tempUnitLabel(state.settings.unitTemp) } ?: "--",
                    modifier = Modifier.weight(1f),
                )
            }
        }

        Box(modifier = Modifier.align(Alignment.BottomStart).padding(16.dp)) {
            MusicWidget(reader = mediaSessionReader)
        }

        Box(modifier = Modifier.align(Alignment.TopEnd).padding(top = 60.dp, end = 16.dp)) {
            SpeedLimitBadge(
                speedLimitKmh = state.speedLimitKmh,
                currentSpeed = state.reading.speed,
                enabled = state.settings.speedWarnEnabled,
            )
        }

        ShiftFlashOverlay(rpm = state.reading.rpm, threshold = state.settings.shiftRpmThreshold)
    }
}

@Composable
private fun LcdCell(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(Color.White.copy(alpha = 0.04f), RoundedCornerShape(6.dp))
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = value, color = Color.White, fontFamily = ShareTechMono, fontSize = 14.sp)
        Text(text = label, color = DashDim, fontFamily = ShareTechMono, fontSize = 9.sp)
    }
}

private fun currentClock(): String = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
