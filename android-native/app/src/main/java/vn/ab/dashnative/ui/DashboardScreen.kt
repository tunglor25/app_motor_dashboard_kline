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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vn.ab.dashnative.ble.BleConnectionState
import vn.ab.dashnative.data.DashboardUiState
import vn.ab.dashnative.music.MediaSessionReader
import vn.ab.dashnative.ui.components.ButtonRow
import vn.ab.dashnative.ui.components.MusicWidget
import vn.ab.dashnative.ui.components.ShiftFlashOverlay
import vn.ab.dashnative.ui.components.SpeedLimitBadge
import vn.ab.dashnative.ui.components.SpeedReadout
import vn.ab.dashnative.ui.components.TachometerGauge
import vn.ab.dashnative.ui.components.TopBar
import vn.ab.dashnative.ui.components.TripRecordingBar
import vn.ab.dashnative.ui.components.VitalsRow
import vn.ab.dashnative.ui.components.dashboardBackground
import vn.ab.dashnative.ui.theme.DashAmber
import vn.ab.dashnative.ui.theme.DashCyan
import vn.ab.dashnative.ui.theme.DashDim
import vn.ab.dashnative.ui.theme.DashGreen
import vn.ab.dashnative.ui.theme.DashRed
import vn.ab.dashnative.ui.theme.ShareTechMono
import vn.ab.dashnative.ui.theme.textGlow

@Composable
fun DashboardScreen(
    state: DashboardUiState,
    mediaSessionReader: MediaSessionReader,
    onSelClick: () -> Unit,
    onConnectClick: () -> Unit,
    onGearClick: () -> Unit,
    onLogsClick: () -> Unit = {},
    onTripShortClick: () -> Unit,
    onTripLongPress: () -> Unit,
    onSetShortClick: () -> Unit,
    onSetLongPress: () -> Unit,
    onTripSaved: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(state.savedTripId) {
        state.savedTripId?.let(onTripSaved)
    }

    Box(modifier = modifier.dashboardBackground()) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopBar(
                lapText = state.lapText,
                tripKm = if (state.isTripRecording) state.liveTripStats.distanceKm else state.tripKm,
                brandLogo = state.settings.brandLogo,
                onGearClick = onGearClick,
            )
            TachometerGauge(rpm = state.reading.rpm, modifier = Modifier.padding(horizontal = 12.dp))
            ConnectionStatusRow(
                connectionState = state.connectionState,
                ecuConnected = state.reading.ecuConnected,
                sideStandDown = state.reading.sideStandDown,
                onConnectClick = onConnectClick,
                onLogsClick = onLogsClick,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp),
            )
            if (state.isTripRecording) {
                TripRecordingBar(stats = state.liveTripStats, onStop = onTripLongPress)
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                SpeedReadout(speed = state.reading.speed ?: 0, unitSpeed = state.settings.unitSpeed)
            }
            VitalsRow(
                tps = state.reading.tps,
                battery = state.reading.battery,
                ect = state.reading.ect,
                unitTemp = state.settings.unitTemp,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            ButtonRow(
                lapRunning = state.lapRunning,
                isTripRecording = state.isTripRecording,
                onSelClick = onSelClick,
                onTripShortClick = onTripShortClick,
                onTripLongPress = onTripLongPress,
                onSetShortClick = onSetShortClick,
                onSetLongPress = onSetLongPress,
            )
        }

        Box(modifier = Modifier.align(Alignment.BottomStart).padding(16.dp)) {
            MusicWidget(reader = mediaSessionReader)
        }

        Box(modifier = Modifier.align(Alignment.TopEnd).padding(top = 92.dp, end = 16.dp)) {
            SpeedLimitBadge(
                speedLimitKmh = state.speedLimitKmh,
                currentSpeed = state.reading.speed,
                enabled = state.settings.speedWarnEnabled,
            )
        }

        ShiftFlashOverlay(rpm = state.reading.rpm, threshold = state.settings.shiftRpmThreshold)

        if (state.resetFlash) {
            Box(modifier = Modifier.fillMaxSize().background(Color.White.copy(alpha = 0.5f)))
        }
    }
}

@Composable
private fun ConnectionStatusRow(
    connectionState: BleConnectionState,
    ecuConnected: Boolean,
    sideStandDown: Boolean,
    onConnectClick: () -> Unit,
    onLogsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val (label, color) = when (connectionState) {
        BleConnectionState.Idle -> "Chạm để kết nối ECU" to DashDim
        BleConnectionState.Scanning -> "Đang tìm ECU..." to DashAmber
        BleConnectionState.Connecting -> "Đang kết nối..." to DashAmber
        BleConnectionState.Connected -> {
            if (ecuConnected) "Đã kết nối BLE · ECU K-Line ONLINE ✓" to DashGreen
            else "Đã kết nối BLE · Chờ khóa điện K-Line" to DashGreen
        }
        BleConnectionState.Disconnected -> "Mất kết nối -- đang tự kết nối lại" to DashRed
        is BleConnectionState.Error -> "Lỗi: ${connectionState.message}" to DashRed
    }
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = label,
                color = color,
                fontSize = 11.sp,
                letterSpacing = 1.sp,
                fontFamily = ShareTechMono,
                style = TextStyle(shadow = textGlow(color, 8f)),
                modifier = Modifier.clickable(onClick = onConnectClick),
            )
            if (sideStandDown) {
                Text(
                    text = "⚠ HẠ CHÂN CHỐNG",
                    color = DashRed,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = ShareTechMono,
                )
            }
        }
        Box(
            modifier = Modifier
                .background(DashCyan.copy(alpha = 0.12f), RoundedCornerShape(6.dp))
                .border(1.dp, DashCyan.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                .clickable(onClick = onLogsClick)
                .padding(horizontal = 8.dp, vertical = 2.dp),
        ) {
            Text(
                text = "📟 LOG CHI TIẾT",
                color = DashCyan,
                fontSize = 10.sp,
                fontFamily = ShareTechMono,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}
