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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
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
import vn.ab.dashnative.ui.theme.DashGreen
import vn.ab.dashnative.ui.theme.DashRed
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
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(DashCardBackground)
                    .border(1.dp, DashCardBorder, RoundedCornerShape(14.dp))
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(
                        imageVector = if (reading.ecuConnected) Icons.Default.CheckCircle else Icons.Default.Schedule,
                        contentDescription = null,
                        tint = if (reading.ecuConnected) DashGreen else DashAmber,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = if (reading.ecuConnected) "K-Line ECU đã kết nối" else "Đang chờ phản hồi ECU Honda",
                        color = if (reading.ecuConnected) DashGreen else DashAmber,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Text(
                    text = "${"%.1f".format(reading.packetHz)} Hz",
                    color = DashTextSecondary,
                    fontFamily = ShareTechMono,
                    fontSize = 12.sp,
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                DiagParamTile("Vòng tua", reading.rpm?.let { "$it RPM" } ?: "--", Color.White, Modifier.weight(1f))
                DiagParamTile("Tốc độ xe", reading.speed?.let { "$it km/h" } ?: "--", Color.White, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                DiagParamTile(
                    "Nước mát (ECT)",
                    reading.ect?.let { UnitConversions.tempText(it, unitTemp) + UnitConversions.tempUnitLabel(unitTemp) } ?: "--",
                    if ((reading.ect ?: 0) >= 105) DashRed else DashGreen,
                    Modifier.weight(1f),
                )
                DiagParamTile(
                    "Khí nạp (IAT)",
                    reading.iat?.let { UnitConversions.tempText(it, unitTemp) + UnitConversions.tempUnitLabel(unitTemp) } ?: "--",
                    Color.White,
                    Modifier.weight(1f),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                DiagParamTile("Bướm ga (TPS)", reading.tps?.let { "$it%" } ?: "--", DashCyan, Modifier.weight(1f))
                DiagParamTile("Áp suất MAP", reading.mapKpa?.let { "$it kPa" } ?: "--", Color.White, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                DiagParamTile("Ắc quy", reading.battery?.let { "${"%.2f".format(it)} V" } ?: "--", DashGreen, Modifier.weight(1f))
                DiagParamTile("Cảm biến O2", reading.o2Voltage?.let { "${"%.2f".format(it)} V" } ?: "--", DashCyan, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                DiagParamTile("Góc đánh lửa", reading.ignitionTiming?.let { "${it}° BTDC" } ?: "--", Color.White, Modifier.weight(1f))
                DiagParamTile("Phun xăng (Ti)", reading.injectorTi?.let { "${"%.2f".format(it / 1000.0)} ms" } ?: "--", DashCyan, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                DiagParamTile("Hòa khí (STFT)", reading.stft?.let { "%+d%%".format(it) } ?: "--", Color.White, Modifier.weight(1f))
                DiagParamTile(
                    "Chân chống / Tải",
                    reading.engineLoad?.let { (if (reading.sideStandDown) "Hạ · " else "Gạt · ") + "$it%" } ?: "--",
                    if (reading.sideStandDown) DashAmber else DashGreen,
                    Modifier.weight(1f),
                )
            }

            DtcCard(dtcCodes = reading.dtcCodes, onClearDtc = onClearDtc)

            if (reading.rawHex.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(DashCardBackground)
                        .border(1.dp, DashCardBorder, RoundedCornerShape(14.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text("Khung dữ liệu BLE (#${reading.packetCount})", color = DashTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    Text(reading.rawHex, color = DashCyan, fontFamily = ShareTechMono, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun DiagParamTile(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .height(68.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(DashCardBackground)
            .border(1.dp, DashCardBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(text = label, color = DashTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(4.dp))
        Text(text = value, color = color, fontFamily = ShareTechMono, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun DtcCard(dtcCodes: List<String>, onClearDtc: () -> Unit) {
    var confirmClear by remember { mutableStateOf(false) }
    val hasDtc = dtcCodes.isNotEmpty()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(DashCardBackground)
            .border(1.dp, if (hasDtc) DashRed.copy(alpha = 0.4f) else DashCardBorder, RoundedCornerShape(14.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background((if (hasDtc) DashRed else DashGreen).copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (hasDtc) Icons.Default.Warning else Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = if (hasDtc) DashRed else DashGreen,
                    modifier = Modifier.size(22.dp),
                )
            }
            Column {
                Text("Mã lỗi ECU (DTC)", color = DashTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                Text(
                    text = if (hasDtc) dtcCodes.joinToString(", ") else "Không có mã lỗi",
                    color = if (hasDtc) DashRed else DashGreen,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        if (hasDtc) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(DashRed.copy(alpha = if (confirmClear) 0.85f else 0.22f))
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
                    text = if (confirmClear) "Chạm lần nữa để xác nhận xóa" else "Xóa mã lỗi ECU (0x60 / Mode 04)",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}
