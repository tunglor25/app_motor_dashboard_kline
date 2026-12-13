package vn.ab.dashnative.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vn.ab.dashnative.ble.BleConnectionState
import vn.ab.dashnative.data.AppLogEntry
import vn.ab.dashnative.data.EcuReading
import vn.ab.dashnative.data.LogCategory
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

@Composable
fun LogViewerScreen(
    connectionState: BleConnectionState,
    reading: EcuReading,
    logs: List<AppLogEntry>,
    logRawPackets: Boolean,
    onToggleLogRawPackets: (Boolean) -> Unit,
    onClearLogs: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var selectedCategory by remember { mutableStateOf<LogCategory?>(null) }
    var paused by remember { mutableStateOf(false) }
    val frozenLogs = remember(paused, logs) { if (paused) logs else logs }
    val filteredLogs = remember(frozenLogs, selectedCategory) {
        if (selectedCategory == null) frozenLogs else frozenLogs.filter { it.category == selectedCategory }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .dashboardBackground()
            .padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RacingStripe()
            ScreenHeader(
                title = "LOG CHI TIẾT (BLE / K-LINE)",
                onBack = onBack,
                modifier = Modifier.weight(1f).padding(start = 12.dp),
            )
        }

        Spacer(Modifier.height(10.dp))

        // Live Frame & Connection Telemetry Banner
        LiveInspectorBanner(connectionState = connectionState, reading = reading)

        Spacer(Modifier.height(10.dp))

        // Filter & Action Controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilterChip(
                text = "TẤT CẢ (${logs.size})",
                active = selectedCategory == null,
                color = DashCyan,
                onClick = { selectedCategory = null },
            )
            LogCategory.entries.forEach { cat ->
                val count = logs.count { it.category == cat }
                FilterChip(
                    text = "${cat.label} ($count)",
                    active = selectedCategory == cat,
                    color = categoryColor(cat),
                    onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                )
            }
            FilterChip(
                text = if (logRawPackets) "● LIVE HEX: BẬT" else "LIVE HEX: TẮT",
                active = logRawPackets,
                color = DashGreen,
                onClick = { onToggleLogRawPackets(!logRawPackets) },
            )
            FilterChip(
                text = if (paused) "▶ TIẾP TỤC" else "⏸ DỪNG",
                active = paused,
                color = DashAmber,
                onClick = { paused = !paused },
            )
            FilterChip(
                text = "📋 COPY",
                active = false,
                color = DashCyan,
                onClick = { copyLogsToClipboard(context, filteredLogs) },
            )
            FilterChip(
                text = "🗑 XÓA",
                active = false,
                color = DashRed,
                onClick = onClearLogs,
            )
        }

        Spacer(Modifier.height(10.dp))

        if (filteredLogs.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(DashCardBackground, RoundedCornerShape(12.dp))
                    .border(1.dp, DashCardBorder, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Chưa có bản ghi log nào trong mục này.",
                    color = DashTextSecondary,
                    fontFamily = ShareTechMono,
                    fontSize = 13.sp,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(filteredLogs, key = { it.id }) { entry ->
                    LogEntryRow(entry)
                }
            }
        }
    }
}

@Composable
private fun LiveInspectorBanner(connectionState: BleConnectionState, reading: EcuReading) {
    val (bleText, bleColor) = when (connectionState) {
        BleConnectionState.Connected -> "BLE: ĐÃ KẾT NỐI" to DashGreen
        BleConnectionState.Connecting, BleConnectionState.Scanning -> "BLE: ĐANG DÒ..." to DashAmber
        is BleConnectionState.Error -> "BLE LỖI: ${connectionState.message}" to DashRed
        else -> "BLE: NGẮT" to DashTextSecondary
    }
    val klineText = if (reading.ecuConnected) "K-LINE: ECU ONLINE ✓" else "K-LINE: CHỜ ECU (ECHO)"
    val klineColor = if (reading.ecuConnected) DashGreen else DashAmber

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0B1017), RoundedCornerShape(12.dp))
            .border(1.dp, DashCyan.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
            .padding(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = bleText, color = bleColor, fontFamily = ShareTechMono, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text(text = klineText, color = klineColor, fontFamily = ShareTechMono, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text(
                text = "PKT #${reading.packetCount} (${"%.1f".format(reading.packetHz)} Hz)",
                color = DashCyan,
                fontFamily = ShareTechMono,
                fontSize = 11.sp,
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = "RAW 20B: ${reading.rawHex.ifEmpty { "-- -- -- -- -- -- -- -- -- -- -- -- -- -- -- -- -- -- -- --" }}",
            color = Color(0xFF9EEBFF),
            fontFamily = ShareTechMono,
            fontSize = 11.sp,
        )
        Spacer(Modifier.height(4.dp))
        val standTxt = if (reading.sideStandDown) "HẠ CHÂN CHỐNG" else "GẠT LÊN"
        Text(
            text = "RPM=${reading.rpm ?: "--"} · SPD=${reading.speed ?: "--"}km/h · ECT=${reading.ect ?: "--"}°C · TPS=${reading.tps ?: "--"}% · BATT=${reading.battery?.let { "%.2fV".format(it) } ?: "--"} · IAT=${reading.iat ?: "--"}°C · O2=${reading.o2Voltage?.let { "%.2fV".format(it) } ?: "--"} · Ti=${reading.injectorTi ?: "--"}us · IGN=${reading.ignitionTiming ?: "--"}° · [$standTxt]",
            color = DashTextSecondary,
            fontFamily = ShareTechMono,
            fontSize = 10.sp,
        )
    }
}

@Composable
private fun LogEntryRow(entry: AppLogEntry) {
    val catColor = if (entry.isError) DashRed else categoryColor(entry.category)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background( Color(0xFF0A0D12), RoundedCornerShape(8.dp) )
            .border(1.dp, if (entry.isError) DashRed.copy(alpha = 0.45f) else DashCardBorder, RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 7.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = entry.timestamp,
                color = DashTextSecondary,
                fontFamily = ShareTechMono,
                fontSize = 10.sp,
            )
            Box(
                modifier = Modifier
                    .background(catColor.copy(alpha = 0.15f), RoundedCornerShape(4.dp))
                    .border(0.5.dp, catColor.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 6.dp, vertical = 1.dp),
            ) {
                Text(
                    text = entry.category.label,
                    color = catColor,
                    fontFamily = ShareTechMono,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            Text(
                text = entry.title,
                color = if (entry.isError) DashRed else Color.White,
                fontFamily = ShareTechMono,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        if (entry.detail.isNotEmpty()) {
            Text(
                text = entry.detail,
                color = DashTextSecondary,
                fontFamily = ShareTechMono,
                fontSize = 11.sp,
                modifier = Modifier.padding(top = 3.dp),
            )
        }
    }
}

@Composable
private fun FilterChip(text: String, active: Boolean, color: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .background(if (active) color.copy(alpha = 0.18f) else Color(0xFF12161F), RoundedCornerShape(6.dp))
            .border(1.dp, if (active) color else DashCardBorder, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Text(
            text = text,
            color = if (active) color else DashTextSecondary,
            fontFamily = ShareTechMono,
            fontSize = 11.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
        )
    }
}

private fun categoryColor(cat: LogCategory): Color = when (cat) {
    LogCategory.BLE -> DashCyan
    LogCategory.KLINE -> DashGreen
    LogCategory.PACKET -> Color(0xFFB388FF)
    LogCategory.WARN -> DashRed
    LogCategory.AUDIO -> DashAmber
}

private fun copyLogsToClipboard(context: Context, logs: List<AppLogEntry>) {
    val sb = StringBuilder()
    logs.forEach { e ->
        sb.append("[${e.timestamp}] [${e.category.label}] ${e.title}\n")
        if (e.detail.isNotEmpty()) sb.append("   ${e.detail}\n")
    }
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText("MotoDash Logs", sb.toString()))
    Toast.makeText(context, "Đã sao chép ${logs.size} dòng log!", Toast.LENGTH_SHORT).show()
}
