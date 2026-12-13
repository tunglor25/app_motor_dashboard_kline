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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vn.ab.dashnative.data.DashboardUiState
import vn.ab.dashnative.data.UnitConversions
import vn.ab.dashnative.music.MediaSessionReader
import vn.ab.dashnative.ui.components.AnalogNeedleDial
import vn.ab.dashnative.ui.components.MusicWidget
import vn.ab.dashnative.ui.components.ShiftFlashOverlay
import vn.ab.dashnative.ui.components.SpeedLimitBadge
import vn.ab.dashnative.ui.components.TripRecordingBar
import vn.ab.dashnative.ui.theme.DashDim
import vn.ab.dashnative.ui.theme.ShareTechMono

private const val CLASSIC_MAX_SPEED = 140f
private const val CLASSIC_MAX_RPM = 14000f
private val NeedleColor = Color(0xFFFF8A1E)

// Vintage/brass palette (#c9b98c body / #0a0a0a bg) from classic.html is
// simplified to the shared dark palette here to avoid a second parallel theme
// system this pass -- needle color and twin-dial layout are kept faithful.
@Composable
fun ClassicDashboardScreen(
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

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0A0A0A)),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    vn.ab.dashnative.ui.components.BrandLogoImage(brandLogo = state.settings.brandLogo, height = 22.dp, showName = true)
                    Text(
                        text = if (state.isTripRecording) "⏹ DỪNG & LƯU TRIP" else "▶ BẮT ĐẦU TRIP",
                        color = if (state.isTripRecording) Color.White else Color(0xFFC9B98C),
                        fontFamily = ShareTechMono,
                        fontSize = 12.sp,
                        modifier = Modifier
                            .background(if (state.isTripRecording) Color(0xFFC23B2C) else Color.White.copy(alpha = 0.08f), androidx.compose.foundation.shape.RoundedCornerShape(6.dp))
                            .clickable { if (!state.isTripRecording) onTripShortClick() else onTripLongPress() }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
                Text(text = "⚙", color = DashDim, fontSize = 18.sp, modifier = Modifier.clickable(onClick = onGearClick))
            }

            if (state.isTripRecording) TripRecordingBar(stats = state.liveTripStats, onStop = onTripLongPress)

            Row(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AnalogNeedleDial(
                    ratio = (state.reading.speed ?: 0) / CLASSIC_MAX_SPEED,
                    valueText = UnitConversions.speedText(state.reading.speed, state.settings.unitSpeed),
                    subText = UnitConversions.speedUnitLabel(state.settings.unitSpeed),
                    label = "MOTO · CLASSIC",
                    needleColor = NeedleColor,
                    modifier = Modifier.weight(1f),
                )
                AnalogNeedleDial(
                    ratio = (state.reading.rpm ?: 0) / CLASSIC_MAX_RPM,
                    valueText = "%.1f".format((state.reading.rpm ?: 0) / 1000f),
                    subText = "x1000",
                    label = "TACHOMETER",
                    needleColor = NeedleColor,
                    modifier = Modifier.weight(1f),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                VitalText(label = "BATT", value = state.reading.battery?.let { "%.1fV".format(it) } ?: "--")
                VitalText(label = "TPS", value = state.reading.tps?.let { "$it%" } ?: "--")
                VitalText(
                    label = "TEMP",
                    value = state.reading.ect?.let { UnitConversions.tempText(it, state.settings.unitTemp) + UnitConversions.tempUnitLabel(state.settings.unitTemp) } ?: "--",
                )
            }
        }

        Box(modifier = Modifier.align(Alignment.BottomStart).padding(16.dp)) {
            MusicWidget(reader = mediaSessionReader)
        }

        Box(modifier = Modifier.align(Alignment.TopCenter).padding(top = 8.dp)) {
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
private fun VitalText(label: String, value: String) {
    Column {
        Text(text = value, color = Color(0xFFC9B98C), fontFamily = ShareTechMono, fontSize = 16.sp)
        Text(text = label, color = DashDim, fontFamily = ShareTechMono, fontSize = 10.sp)
    }
}
