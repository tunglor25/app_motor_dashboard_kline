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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vn.ab.dashnative.data.EcuReading
import vn.ab.dashnative.data.UnitConversions
import vn.ab.dashnative.ui.components.ScreenHeader
import vn.ab.dashnative.ui.components.dashboardBackground
import vn.ab.dashnative.ui.theme.DashAmber
import vn.ab.dashnative.ui.theme.DashBackground
import vn.ab.dashnative.ui.theme.DashCardBackground
import vn.ab.dashnative.ui.theme.DashCardBorder
import vn.ab.dashnative.ui.theme.DashCyan
import vn.ab.dashnative.ui.theme.DashDivider
import vn.ab.dashnative.ui.theme.DashGreen
import vn.ab.dashnative.ui.theme.DashRed
import vn.ab.dashnative.ui.theme.DashSurfaceRaised
import vn.ab.dashnative.ui.theme.DashTextSecondary
import vn.ab.dashnative.ui.theme.ShareTechMono

@Composable
fun DiagnosticsScreen(
    reading: EcuReading,
    unitTemp: String = "c",
    onBack: () -> Unit,
    onClearDtc: () -> Unit = {},
    onOpenLogs: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var showRawHex by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .dashboardBackground()
            .padding(horizontal = 16.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(DashBackground)
                .padding(top = 8.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ScreenHeader(title = "Chẩn đoán ECU", onBack = onBack, modifier = Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .height(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(DashCardBackground)
                    .border(1.dp, DashCardBorder, RoundedCornerShape(10.dp))
                    .clickable(onClick = onOpenLogs)
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = "Nhật ký", color = DashCyan, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            EcuHeroCard(reading = reading, onClearDtc = onClearDtc)

            DiagSectionTitle("Động cơ & Nhiệt độ")
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    DiagBarTile(
                        label = "Vòng tua",
                        value = reading.rpm?.let { "$it RPM" } ?: "--",
                        fraction = ((reading.rpm ?: 0) / 11000f).coerceIn(0f, 1f),
                        accent = if ((reading.rpm ?: 0) >= 9000) DashRed else DashCyan,
                        modifier = Modifier.weight(1f),
                    )
                    DiagBarTile(
                        label = "Tốc độ xe",
                        value = reading.speed?.let { "$it km/h" } ?: "--",
                        fraction = ((reading.speed ?: 0) / 120f).coerceIn(0f, 1f),
                        accent = DashCyan,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    val ectVal = reading.ect ?: 0
                    DiagBarTile(
                        label = "Nước mát (ECT)",
                        value = reading.ect?.let { UnitConversions.tempText(it, unitTemp) + UnitConversions.tempUnitLabel(unitTemp) } ?: "--",
                        fraction = if (reading.ect != null) (ectVal / 115f).coerceIn(0.04f, 1f) else 0f,
                        accent = if (ectVal >= 105) DashRed else if (ectVal in 1..44) DashAmber else DashGreen,
                        modifier = Modifier.weight(1f),
                    )
                    DiagBarTile(
                        label = "Khí nạp (IAT)",
                        value = reading.iat?.let { UnitConversions.tempText(it, unitTemp) + UnitConversions.tempUnitLabel(unitTemp) } ?: "--",
                        fraction = if (reading.iat != null) ((reading.iat ?: 0) / 80f).coerceIn(0.04f, 1f) else 0f,
                        accent = DashCyan,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            DiagSectionTitle("Nhiên liệu & Đánh lửa")
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(DashCardBackground)
                    .border(1.dp, DashCardBorder, RoundedCornerShape(14.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                DiagInlineMeterRow(
                    label = "Bướm ga (TPS)",
                    value = reading.tps?.let { "$it%" } ?: "--",
                    fraction = ((reading.tps ?: 0) / 100f).coerceIn(0f, 1f),
                    accent = if ((reading.tps ?: 0) >= 85) DashRed else DashCyan,
                )
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(DashDivider))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    DiagKeyVal("Áp suất MAP", reading.mapKpa?.let { "$it kPa" } ?: "--", Color.White, Modifier.weight(1f))
                    DiagKeyVal("Phun xăng (Ti)", reading.injectorTi?.let { "${"%.2f".format(it / 1000.0)} ms" } ?: "--", DashCyan, Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    DiagKeyVal("Góc đánh lửa", reading.ignitionTiming?.let { "${it}° BTDC" } ?: "--", Color.White, Modifier.weight(1f))
                    DiagKeyVal("Cảm biến O2", reading.o2Voltage?.let { "${"%.2f".format(it)} V" } ?: "--", DashCyan, Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    DiagKeyVal("Hòa khí (STFT)", reading.stft?.let { "%+d%%".format(it) } ?: "--", Color.White, Modifier.weight(1f))
                    DiagKeyVal("Tải động cơ", reading.engineLoad?.let { "$it%" } ?: "--", DashGreen, Modifier.weight(1f))
                }
            }

            DiagSectionTitle("Hệ thống điện & Công tắc")
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(DashCardBackground)
                    .border(1.dp, DashCardBorder, RoundedCornerShape(14.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val batt = reading.battery
                val battAccent = when {
                    batt == null -> DashTextSecondary
                    batt > 15.2f || batt < 11.4f -> DashRed
                    batt < 12.0f -> DashAmber
                    else -> DashGreen
                }
                DiagInlineMeterRow(
                    label = "Điện áp Ắc quy (ACG)",
                    value = batt?.let { "${"%.2f".format(it)} V" } ?: "--",
                    fraction = batt?.let { ((it - 10f) / 5f).coerceIn(0.05f, 1f) } ?: 0f,
                    accent = battAccent,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    SwitchPill(
                        label = if (reading.sideStandDown) "Chống: Hạ" else "Chống: Gạt",
                        active = reading.sideStandDown,
                        accent = DashAmber,
                        modifier = Modifier.weight(1f),
                    )
                    SwitchPill(
                        label = if (reading.brakePressed) "Phanh: Bóp" else "Phanh: Nhả",
                        active = reading.brakePressed,
                        accent = DashCyan,
                        modifier = Modifier.weight(1f),
                    )
                    SwitchPill(
                        label = if (reading.idlingStopActive) "ISS: Bật" else "ISS: Tắt",
                        active = reading.idlingStopActive,
                        accent = DashGreen,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            if (reading.rawHex.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(DashCardBackground)
                        .border(1.dp, DashCardBorder, RoundedCornerShape(14.dp))
                        .clickable { showRawHex = !showRawHex }
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Dữ liệu khung thô BLE (#${reading.packetCount})",
                            color = DashTextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                        )
                        Icon(
                            imageVector = if (showRawHex) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = null,
                            tint = DashTextSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    if (showRawHex) {
                        Text(reading.rawHex, color = DashCyan, fontFamily = ShareTechMono, fontSize = 11.sp)
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun DiagSectionTitle(text: String) {
    Text(
        text = text,
        color = DashTextSecondary,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 4.dp, start = 2.dp),
    )
}

@Composable
private fun EcuHeroCard(reading: EcuReading, onClearDtc: () -> Unit) {
    var confirmClear by remember { mutableStateOf(false) }
    val hasDtc = reading.dtcCodes.isNotEmpty()
    val statusColor = when {
        hasDtc -> DashRed
        reading.ecuConnected -> DashGreen
        else -> DashAmber
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(15.dp))
            .background(DashCardBackground)
            .border(1.dp, statusColor.copy(alpha = 0.42f), RoundedCornerShape(15.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(
                    imageVector = if (hasDtc) Icons.Default.Warning else if (reading.ecuConnected) Icons.Default.CheckCircle else Icons.Default.Schedule,
                    contentDescription = null,
                    tint = statusColor,
                    modifier = Modifier.size(22.dp),
                )
                Column {
                    Text(
                        text = if (hasDtc) "Phát hiện ${reading.dtcCodes.size} mã lỗi DTC" else if (reading.ecuConnected) "K-Line Honda ECU ổn định" else "Đang chờ phản hồi ECU Honda",
                        color = statusColor,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = if (hasDtc) reading.dtcCodes.joinToString(", ") else "Mã lỗi DTC: Không có lỗi",
                        color = DashTextSecondary,
                        fontSize = 12.sp,
                    )
                }
            }
            Text(
                text = "${"%.1f".format(reading.packetHz)} Hz",
                color = DashCyan,
                fontFamily = ShareTechMono,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
            )
        }

        if (hasDtc) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (confirmClear) DashRed else DashRed.copy(alpha = 0.18f))
                    .border(1.dp, DashRed.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                    .clickable {
                        if (confirmClear) {
                            onClearDtc()
                            confirmClear = false
                        } else {
                            confirmClear = true
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (confirmClear) "Chạm lần nữa để xác nhận xóa" else "Xóa mã lỗi ECU (Lệnh 0x60)",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun DiagBarTile(label: String, value: String, fraction: Float, accent: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .height(74.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(DashCardBackground)
            .border(1.dp, DashCardBorder, RoundedCornerShape(13.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, color = DashTextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(value, color = Color.White, fontFamily = ShareTechMono, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(99.dp))
                .background(DashSurfaceRaised),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .background(accent),
            )
        }
    }
}

@Composable
private fun DiagInlineMeterRow(label: String, value: String, fraction: Float, accent: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = DashTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            Text(value, color = Color.White, fontFamily = ShareTechMono, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(99.dp))
                .background(DashSurfaceRaised),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .background(accent),
            )
        }
    }
}

@Composable
private fun DiagKeyVal(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, color = DashTextSecondary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(value, color = color, fontFamily = ShareTechMono, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun SwitchPill(label: String, active: Boolean, accent: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(if (active) accent.copy(alpha = 0.16f) else DashSurfaceRaised)
            .border(1.dp, if (active) accent.copy(alpha = 0.5f) else DashCardBorder, RoundedCornerShape(9.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (active) accent else DashTextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}
