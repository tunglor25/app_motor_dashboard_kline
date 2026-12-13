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
import androidx.compose.foundation.shape.CircleShape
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
import vn.ab.dashnative.ui.components.BrandLogoImage
import vn.ab.dashnative.ui.components.MusicWidget
import vn.ab.dashnative.ui.components.ShiftFlashOverlay
import vn.ab.dashnative.ui.components.SpeedLimitBadge
import vn.ab.dashnative.ui.components.TripRecordingBar
import vn.ab.dashnative.ui.theme.DashAmber
import vn.ab.dashnative.ui.theme.DashCyan
import vn.ab.dashnative.ui.theme.DashGreen
import vn.ab.dashnative.ui.theme.DashRed
import vn.ab.dashnative.ui.theme.Orbitron
import vn.ab.dashnative.ui.theme.Rajdhani
import vn.ab.dashnative.ui.theme.ShareTechMono
import vn.ab.dashnative.ui.theme.textGlow

private val HondaRed = Color(0xFFE40521)
private val AbBlue = Color(0xFF00A8FF)
private val AbDarkTop = Color(0xFF071324)
private val AbDarkBot = Color(0xFF02070E)

@Composable
fun AirBladeDashboardScreen(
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
    val spd = r.speed ?: 0
    val tps = r.tps ?: 0
    val isEco = rpm in 2200..6200 && tps in 1..35 && spd in 15..65

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.radialGradient(listOf(AbDarkTop, AbDarkBot)))
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
            // Top Honda Air Blade Indicator Cluster
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    BrandLogoImage(brandLogo = state.settings.brandLogo, height = 22.dp, showName = false)
                    Box(
                        modifier = Modifier
                            .background(HondaRed, RoundedCornerShape(6.dp))
                            .clickable(onClick = onConnectClick)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = "HONDA AIR BLADE 125",
                            color = Color.White,
                            fontFamily = ShareTechMono,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                        )
                    }
                    IndicatorLamp(label = "ECO", active = isEco, activeColor = DashGreen)
                    IndicatorLamp(label = "A OFF/ON", active = !r.idlingStopActive, activeColor = DashGreen)
                    IndicatorLamp(label = "SIDE STAND", active = r.sideStandDown, activeColor = DashRed)
                    IndicatorLamp(label = "PGM-FI", active = r.dtcCodes.isNotEmpty(), activeColor = DashRed)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    val bleConnected = state.connectionState == BleConnectionState.Connected
                    IndicatorLamp(
                        label = if (bleConnected) "BLE ✓" else "BLE ...",
                        active = bleConnected,
                        activeColor = AbBlue,
                        onClick = onConnectClick,
                    )
                    IndicatorLamp(label = "📟 LOG", active = true, activeColor = DashAmber, onClick = onLogsClick)
                    IndicatorLamp(label = "⚙", active = true, activeColor = AbBlue, onClick = onGearClick)
                }
            }

            if (state.isTripRecording) {
                TripRecordingBar(stats = state.liveTripStats, onStop = onTripLongPress)
            }

            // Main LCD Cluster
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 8.dp)
                    .background(Color(0xFF06101E), RoundedCornerShape(20.dp))
                    .border(1.5.dp, Brush.horizontalGradient(listOf(HondaRed, AbBlue, HondaRed)), RoundedCornerShape(20.dp))
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Left Wing: RPM Bar + Engine Temp + Battery
                Column(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text(text = "ENGINE SPEED", color = AbBlue, fontFamily = ShareTechMono, fontSize = 10.sp, letterSpacing = 2.sp)
                        Text(
                            text = "$rpm RPM",
                            color = Color.White,
                            fontFamily = Orbitron,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.fillMaxWidth().height(12.dp)) {
                            val segs = 24
                            val lit = ((rpm / 11000f).coerceIn(0f, 1f) * segs).toInt()
                            for (i in 0 until segs) {
                                val c = if (i >= 19) HondaRed else if (i >= 14) DashAmber else AbBlue
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .background(if (i < lit) c else Color.White.copy(alpha = 0.08f), RoundedCornerShape(2.dp)),
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        AbSubCard("ECT TEMP", r.ect?.let { "${it}°C" } ?: "--", if ((r.ect ?: 0) >= 105) HondaRed else DashCyan, Modifier.weight(1f))
                        AbSubCard("BATTERY", r.battery?.let { "%.1fV".format(it) } ?: "--", DashGreen, Modifier.weight(1f))
                    }
                }

                // Center Digital Speedometer
                Column(
                    modifier = Modifier.weight(1.1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    if (isEco) {
                        Text(
                            text = "● ECO DRIVE ●",
                            color = DashGreen,
                            fontFamily = ShareTechMono,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            style = TextStyle(shadow = textGlow(DashGreen, 10f)),
                        )
                    } else {
                        Text(
                            text = "eSP+ 4-VALVE",
                            color = HondaRed,
                            fontFamily = ShareTechMono,
                            fontSize = 11.sp,
                            letterSpacing = 2.sp,
                        )
                    }
                    Text(
                        text = UnitConversions.speedText(r.speed, state.settings.unitSpeed),
                        color = Color.White,
                        fontFamily = Rajdhani,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 86.sp,
                        style = TextStyle(shadow = textGlow(AbBlue, 16f)),
                    )
                    Text(
                        text = UnitConversions.speedUnitLabel(state.settings.unitSpeed),
                        color = AbBlue,
                        fontFamily = ShareTechMono,
                        fontSize = 14.sp,
                        letterSpacing = 3.sp,
                    )
                }

                // Right Wing: TPS / Fuel Injection / Trip
                Column(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text(text = "PGM-FI INJECTION / THROTTLE", color = HondaRed, fontFamily = ShareTechMono, fontSize = 10.sp, letterSpacing = 1.sp)
                        Text(
                            text = "TPS ${r.tps ?: 0}% · Ti ${r.injectorTi?.let { "%.1fms".format(it / 1000f) } ?: "--"}",
                            color = Color.White,
                            fontFamily = ShareTechMono,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .background(Color.White.copy(alpha = 0.08f), RoundedCornerShape(5.dp)),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth((tps / 100f).coerceIn(0.02f, 1f))
                                    .fillMaxHeight()
                                    .background(Brush.horizontalGradient(listOf(DashGreen, DashAmber, HondaRed)), RoundedCornerShape(5.dp)),
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        AbSubCard("IAT / O2", "${r.iat ?: "--"}°C / ${r.o2Voltage?.let { "%.2fV".format(it) } ?: "--"}", AbBlue, Modifier.weight(1f))
                        AbSubCard(
                            if (state.isTripRecording) "⏹ DỪNG & LƯU TRIP" else "▶ BẮT ĐẦU TRIP",
                            if (state.isTripRecording) "● ${"%.2f".format(state.liveTripStats.distanceKm)}km" else "${"%.1f".format(state.tripKm)}km",
                            if (state.isTripRecording) HondaRed else DashAmber,
                            Modifier.weight(1f).clickable { if (!state.isTripRecording) onTripShortClick() else onTripLongPress() },
                        )
                    }
                }
            }
        }

        Box(modifier = Modifier.align(Alignment.BottomStart).padding(16.dp)) {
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
private fun IndicatorLamp(label: String, active: Boolean, activeColor: Color, onClick: (() -> Unit)? = null) {
    Box(
        modifier = Modifier
            .background(if (active) activeColor.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.04f), CircleShape)
            .border(1.dp, if (active) activeColor else Color.White.copy(alpha = 0.12f), CircleShape)
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(
            text = label,
            color = if (active) activeColor else Color.White.copy(alpha = 0.3f),
            fontFamily = ShareTechMono,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun AbSubCard(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(Color.White.copy(alpha = 0.04f), RoundedCornerShape(10.dp))
            .border(1.dp, color.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Text(text = label, color = Color.White.copy(alpha = 0.5f), fontFamily = ShareTechMono, fontSize = 9.sp)
        Text(text = value, color = color, fontFamily = ShareTechMono, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}
