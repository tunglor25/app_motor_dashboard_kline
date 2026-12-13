package vn.ab.dashnative.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Thermostat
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vn.ab.dashnative.data.EcuReading
import vn.ab.dashnative.data.UnitConversions
import vn.ab.dashnative.ui.components.RacingStripe
import vn.ab.dashnative.ui.components.ScreenHeader
import vn.ab.dashnative.ui.components.dashboardBackground
import vn.ab.dashnative.ui.theme.DashAmber
import vn.ab.dashnative.ui.theme.DashCardBackground
import vn.ab.dashnative.ui.theme.DashCardBorder
import vn.ab.dashnative.ui.theme.DashCyan
import vn.ab.dashnative.ui.theme.DashGreen
import vn.ab.dashnative.ui.theme.DashRed
import vn.ab.dashnative.ui.theme.DashTextSecondary
import vn.ab.dashnative.ui.theme.ShareTechMono
import vn.ab.dashnative.ui.theme.textGlow

@Composable
fun DiagnosticsScreen(
    reading: EcuReading,
    unitTemp: String = "c",
    onBack: () -> Unit,
    onClearDtc: () -> Unit = {},
    onOpenLogs: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .dashboardBackground()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RacingStripe()
            ScreenHeader(title = "CHẨN ĐOÁN ECU K-LINE", onBack = onBack, modifier = Modifier.weight(1f).padding(start = 12.dp))
            Box(
                modifier = Modifier
                    .background(DashCyan.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                    .border(1.dp, DashCyan, RoundedCornerShape(8.dp))
                    .clickable(onClick = onOpenLogs)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Text(text = "📟 XEM LOG CHI TIẾT", color = DashCyan, fontFamily = ShareTechMono, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(Modifier.height(14.dp))

        // K-Line & Side Stand Banner
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(DashCardBackground, RoundedCornerShape(12.dp))
                .border(1.dp, if (reading.ecuConnected) DashGreen.copy(alpha = 0.4f) else DashAmber.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text = if (reading.ecuConnected) "K-LINE: ĐÃ KẾT NỐI ECU HONDA (10400 BAUD)" else "K-LINE: ĐANG CHỜ PHẢN HỒI ECU (FAST INIT)",
                    color = if (reading.ecuConnected) DashGreen else DashAmber,
                    fontFamily = ShareTechMono,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Gói BLE: #${reading.packetCount} (${"%.1f".format(reading.packetHz)} Hz) · Thời gian nổ máy: ${reading.runTimeSec ?: 0}s",
                    color = DashTextSecondary,
                    fontFamily = ShareTechMono,
                    fontSize = 11.sp,
                )
            }
            Box(
                modifier = Modifier
                    .background(if (reading.sideStandDown) DashRed.copy(alpha = 0.2f) else DashGreen.copy(alpha = 0.15f), RoundedCornerShape(6.dp))
                    .border(1.dp, if (reading.sideStandDown) DashRed else DashGreen, RoundedCornerShape(6.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Text(
                    text = if (reading.sideStandDown) "⚠ HẠ CHÂN CHỐNG" else "✓ CHÂN CHỐNG GẠT LÊN",
                    color = if (reading.sideStandDown) DashRed else DashGreen,
                    fontFamily = ShareTechMono,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            DiagCard(
                icon = Icons.Filled.Thermostat,
                label = "NƯỚC LÀM MÁT (ECT)",
                value = reading.ect?.let { UnitConversions.tempText(it, unitTemp) + UnitConversions.tempUnitLabel(unitTemp) } ?: "--",
                sub = if ((reading.ect ?: 0) >= 105) "QUÁ NHIỆT!" else "Bình thường (<105°C)",
                accent = if ((reading.ect ?: 0) >= 105) DashRed else DashCyan,
                modifier = Modifier.weight(1f),
            )
            DiagCard(
                icon = Icons.Filled.Thermostat,
                label = "NHIỆT ĐỘ KHÍ NẠP (IAT)",
                value = reading.iat?.let { UnitConversions.tempText(it, unitTemp) + UnitConversions.tempUnitLabel(unitTemp) } ?: "--",
                sub = "Cảm biến bầu lọc gió",
                accent = DashCyan,
                modifier = Modifier.weight(1f),
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            val o2 = reading.o2Voltage
            val afrStatus = when {
                o2 == null -> "Chờ dữ liệu"
                o2 < 0.35f -> "Hòa khí NGHÈO (Lean)"
                o2 > 0.65f -> "Hòa khí ĐẬM (Rich)"
                else -> "Tối ưu (Stoich ~14.7:1)"
            }
            DiagCard(
                icon = Icons.Filled.Bolt,
                label = "CẢM BIẾN OXY (O2)",
                value = o2?.let { "%.2fV".format(it) } ?: "--",
                sub = afrStatus,
                accent = DashGreen,
                modifier = Modifier.weight(1f),
            )
            DiagCard(
                icon = Icons.Filled.Bolt,
                label = "ĐIỆN ÁP ẮC QUY / SẠC",
                value = reading.battery?.let { "%.2fV".format(it) } ?: "--",
                sub = if ((reading.battery ?: 12.5f) < 11.8f) "Ắc quy yếu!" else "Mạch sạc ổn định",
                accent = if ((reading.battery ?: 12.5f) < 11.8f) DashRed else DashAmber,
                modifier = Modifier.weight(1f),
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            DiagCard(
                icon = Icons.Filled.Speed,
                label = "THỜI GIAN PHUN XĂNG (Ti)",
                value = reading.injectorTi?.let { "%.2f ms".format(it / 1000f) } ?: "--",
                sub = reading.injectorTi?.let { "$it µs / chu kỳ" } ?: "Kim phun PGM-FI",
                accent = Color(0xFFFF4D94),
                modifier = Modifier.weight(1f),
            )
            DiagCard(
                icon = Icons.Filled.Speed,
                label = "GÓC ĐÁNH LỬA SỚM (IGN)",
                value = reading.ignitionTiming?.let { "${it}° BTDC" } ?: "--",
                sub = "Tải động cơ: ${reading.engineLoad ?: "--"}% · TPS: ${reading.tps ?: "--"}%",
                accent = DashAmber,
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(Modifier.height(6.dp))
        DtcCard(reading = reading, onClearDtc = onClearDtc)
    }
}

@Composable
private fun DtcCard(reading: EcuReading, onClearDtc: () -> Unit) {
    val hasDtc = reading.dtcCodes.isNotEmpty()
    var confirmClear by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .background(DashCardBackground, RoundedCornerShape(14.dp))
            .border(1.dp, if (hasDtc) DashRed.copy(alpha = 0.4f) else DashCardBorder, RoundedCornerShape(14.dp))
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(44.dp).background((if (hasDtc) DashRed else DashGreen).copy(alpha = 0.1f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (hasDtc) Icons.Filled.Warning else Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = if (hasDtc) DashRed else DashGreen,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column(modifier = Modifier.padding(start = 14.dp)) {
                Text(text = "MÃ LỖI ĐỘNG CƠ (DTC MODE 03)", color = DashTextSecondary, fontFamily = ShareTechMono, fontSize = 11.sp, letterSpacing = 1.sp)
                Text(
                    text = if (hasDtc) reading.dtcCodes.joinToString(", ") else "Không có mã lỗi lưu trong ECU",
                    color = if (hasDtc) DashRed else DashGreen,
                    fontFamily = ShareTechMono,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        if (hasDtc) {
            Text(
                text = if (confirmClear) "CHẠM LẦN NỮA ĐỂ XÁC NHẬN XÓA (MODE 04)" else "XÓA MÃ LỖI ECU (Mode 04)",
                color = if (confirmClear) DashRed else DashCyan,
                fontFamily = ShareTechMono,
                fontSize = 12.sp,
                letterSpacing = 1.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .padding(top = 12.dp)
                    .clickable {
                        if (confirmClear) {
                            onClearDtc()
                            confirmClear = false
                        } else {
                            confirmClear = true
                        }
                    },
            )
        }
    }
}

@Composable
private fun DiagCard(
    icon: ImageVector,
    label: String,
    value: String,
    sub: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .padding(vertical = 5.dp)
            .background(DashCardBackground, RoundedCornerShape(14.dp))
            .border(1.dp, DashCardBorder, RoundedCornerShape(14.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(42.dp).background(accent.copy(alpha = 0.12f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
        }
        Column(modifier = Modifier.padding(start = 12.dp)) {
            Text(text = label, color = DashTextSecondary, fontFamily = ShareTechMono, fontSize = 10.sp, letterSpacing = 1.sp)
            Text(
                text = value,
                color = Color.White,
                fontFamily = ShareTechMono,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                style = TextStyle(shadow = textGlow(accent, 10f)),
            )
            Text(text = sub, color = DashTextSecondary, fontFamily = ShareTechMono, fontSize = 10.sp)
        }
    }
}
