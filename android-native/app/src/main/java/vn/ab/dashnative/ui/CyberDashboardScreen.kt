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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vn.ab.dashnative.ble.BleConnectionState
import vn.ab.dashnative.data.DashboardUiState
import vn.ab.dashnative.data.UnitConversions
import vn.ab.dashnative.music.MediaSessionReader
import vn.ab.dashnative.ui.components.MusicWidget
import vn.ab.dashnative.ui.components.ShiftFlashOverlay
import vn.ab.dashnative.ui.components.SpeedLimitBadge
import vn.ab.dashnative.ui.components.TripRecordingBar
import vn.ab.dashnative.ui.theme.DashAmber
import vn.ab.dashnative.ui.theme.DashCyan
import vn.ab.dashnative.ui.theme.DashGreen
import vn.ab.dashnative.ui.theme.DashRed
import vn.ab.dashnative.ui.theme.Orbitron
import vn.ab.dashnative.ui.theme.ShareTechMono
import vn.ab.dashnative.ui.theme.textGlow

private val CyberMagenta = Color(0xFFFF007F)
private val CyberYellow = Color(0xFFFCEE09)
private val CyberBgTop = Color(0xFF090414)
private val CyberBgBot = Color(0xFF03060C)

@Composable
fun CyberDashboardScreen(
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
    val rpm = r.rpm ?: 0
    val rpmRatio = (rpm / 12000f).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(CyberBgTop, CyberBgBot)))
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
            // Top HUD Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    vn.ab.dashnative.ui.components.BrandLogoImage(brandLogo = state.settings.brandLogo, height = 22.dp, showName = false)
                    CyberPill(
                        text = "CYBER COCKPIT // AB125",
                        color = CyberMagenta,
                        onClick = onConnectClick,
                    )
                    val (connTxt, connCol) = when (state.connectionState) {
                        BleConnectionState.Connected -> (if (r.ecuConnected) "K-LINE ONLINE" else "BLE OK · WAIT ECU") to (if (r.ecuConnected) DashGreen else CyberYellow)
                        BleConnectionState.Scanning, BleConnectionState.Connecting -> "SCANNING..." to CyberYellow
                        else -> "OFFLINE (TAP)" to DashRed
                    }
                    CyberPill(text = connTxt, color = connCol, onClick = onConnectClick)
                    if (r.sideStandDown) {
                        CyberPill(text = "⚠ SIDE STAND DOWN", color = DashRed, onClick = {})
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    CyberPill(
                        text = if (state.isTripRecording) "⏹ DỪNG TRIP (${"%.2f".format(state.liveTripStats.distanceKm)}km)" else "▶ BẮT ĐẦU TRIP (${"%.1f".format(state.tripKm)}km)",
                        color = if (state.isTripRecording) DashRed else DashCyan,
                        onClick = { if (!state.isTripRecording) onTripShortClick() else onTripLongPress() },
                    )
                    CyberPill(text = "📟 LOG", color = CyberYellow, onClick = onLogsClick)
                    CyberPill(text = "⚙ CÀI ĐẶT", color = DashCyan, onClick = onGearClick)
                }
            }

            if (state.isTripRecording) {
                TripRecordingBar(stats = state.liveTripStats, onStop = onTripLongPress)
            }

            // Cyber Segmented RPM Bar
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Text(
                        text = "TACHOMETER // PGM-FI",
                        color = CyberMagenta,
                        fontFamily = ShareTechMono,
                        fontSize = 11.sp,
                        letterSpacing = 2.sp,
                    )
                    Text(
                        text = "$rpm RPM",
                        color = if (rpm >= 9500) DashRed else DashCyan,
                        fontFamily = Orbitron,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        style = TextStyle(shadow = textGlow(if (rpm >= 9500) DashRed else DashCyan, 10f)),
                    )
                }
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().height(18.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    val totalBars = 36
                    val activeBars = (rpmRatio * totalBars).toInt()
                    for (i in 0 until totalBars) {
                        val barColor = when {
                            i >= 30 -> DashRed
                            i >= 22 -> CyberMagenta
                            else -> DashCyan
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(
                                    if (i < activeBars) barColor else Color.White.copy(alpha = 0.07f),
                                    RoundedCornerShape(2.dp),
                                ),
                        )
                    }
                }
            }

            // Center Speed + PGM-FI Extended Telemetry
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f).padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Left Telemetry Column (PGM-FI Deep Parameters)
                Column(
                    modifier = Modifier.weight(0.9f).fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
                ) {
                    CyberMetricBox(
                        label = "PHUN XĂNG (Ti)",
                        value = r.injectorTi?.let { "%.2f ms".format(it / 1000f) } ?: "--",
                        sub = r.injectorTi?.let { "$it µs" } ?: "PGM-FI",
                        accent = CyberMagenta,
                    )
                    CyberMetricBox(
                        label = "ĐÁNH LỬA (IGN)",
                        value = r.ignitionTiming?.let { "${it}°" } ?: "--",
                        sub = "BTDC Advance",
                        accent = CyberYellow,
                    )
                }

                // Center Giant Speedometer
                Box(
                    modifier = Modifier
                        .weight(1.4f)
                        .fillMaxHeight()
                        .background(Color(0xFF0A0E18), RoundedCornerShape(16.dp))
                        .border(1.5.dp, Brush.linearGradient(listOf(DashCyan, CyberMagenta)), RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = UnitConversions.speedText(r.speed, state.settings.unitSpeed),
                            color = Color.White,
                            fontFamily = Orbitron,
                            fontSize = 76.sp,
                            fontWeight = FontWeight.Bold,
                            style = TextStyle(shadow = textGlow(DashCyan, 18f)),
                        )
                        Text(
                            text = UnitConversions.speedUnitLabel(state.settings.unitSpeed),
                            color = CyberYellow,
                            fontFamily = ShareTechMono,
                            fontSize = 14.sp,
                            letterSpacing = 4.sp,
                        )
                    }
                }

                // Right Telemetry Column (Load & O2 AFR)
                Column(
                    modifier = Modifier.weight(0.9f).fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
                ) {
                    CyberMetricBox(
                        label = "TẢI ĐỘNG CƠ (LOAD)",
                        value = r.engineLoad?.let { "$it%" } ?: "--",
                        sub = "TPS: ${r.tps ?: 0}%",
                        accent = DashCyan,
                    )
                    CyberMetricBox(
                        label = "CẢM BIẾN O2 / IAT",
                        value = r.o2Voltage?.let { "%.2fV".format(it) } ?: "--",
                        sub = "Khí nạp: ${r.iat ?: "--"}°C",
                        accent = DashGreen,
                    )
                }
            }

            // Bottom Vitals Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CyberBottomCell("BƯỚM GA (TPS)", r.tps?.let { "$it%" } ?: "--", DashCyan, Modifier.weight(1f))
                CyberBottomCell("ĐIỆN ÁP (BATT)", r.battery?.let { "%.2fV".format(it) } ?: "--", CyberYellow, Modifier.weight(1f))
                CyberBottomCell(
                    "NƯỚC MÁT (ECT)",
                    r.ect?.let { UnitConversions.tempText(it, state.settings.unitTemp) + UnitConversions.tempUnitLabel(state.settings.unitTemp) } ?: "--",
                    if ((r.ect ?: 0) >= 105) DashRed else DashGreen,
                    Modifier.weight(1f),
                )
                CyberBottomCell(
                    "MÃ LỖI (DTC)",
                    if (r.dtcCodes.isEmpty()) "OK (0)" else r.dtcCodes.joinToString(","),
                    if (r.dtcCodes.isEmpty()) DashGreen else DashRed,
                    Modifier.weight(1f),
                )
            }
        }

        Box(modifier = Modifier.align(Alignment.BottomStart).padding(bottom = 52.dp)) {
            MusicWidget(reader = mediaSessionReader)
        }

        Box(modifier = Modifier.align(Alignment.TopEnd).padding(top = 48.dp)) {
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
private fun CyberPill(text: String, color: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .background(color.copy(alpha = 0.14f), RoundedCornerShape(6.dp))
            .border(1.dp, color.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
    ) {
        Text(text = text, color = color, fontFamily = ShareTechMono, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun CyberMetricBox(label: String, value: String, sub: String, accent: Color) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0C101C), RoundedCornerShape(10.dp))
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Text(text = label, color = accent, fontFamily = ShareTechMono, fontSize = 10.sp, letterSpacing = 1.sp)
        Text(
            text = value,
            color = Color.White,
            fontFamily = Orbitron,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            style = TextStyle(shadow = textGlow(accent, 8f)),
        )
        Text(text = sub, color = Color.White.copy(alpha = 0.55f), fontFamily = ShareTechMono, fontSize = 10.sp)
    }
}

@Composable
private fun CyberBottomCell(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(Color(0xFF0B0F1A), RoundedCornerShape(8.dp))
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = label, color = Color.White.copy(alpha = 0.5f), fontFamily = ShareTechMono, fontSize = 9.sp)
        Text(text = value, color = accent, fontFamily = ShareTechMono, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}
