package vn.ab.dashnative.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Route
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import vn.ab.dashnative.data.LiveTripStats
import vn.ab.dashnative.data.TripRecord
import vn.ab.dashnative.data.TripRepository
import vn.ab.dashnative.ui.components.ScreenHeader
import vn.ab.dashnative.ui.components.dashboardBackground
import vn.ab.dashnative.ui.theme.DashAmber
import vn.ab.dashnative.ui.theme.DashBackground
import vn.ab.dashnative.ui.theme.DashCardBackground
import vn.ab.dashnative.ui.theme.DashCardBorder
import vn.ab.dashnative.ui.theme.DashCyan
import vn.ab.dashnative.ui.theme.DashGreen
import vn.ab.dashnative.ui.theme.DashRed
import vn.ab.dashnative.ui.theme.DashSurfaceRaised
import vn.ab.dashnative.ui.theme.DashTextSecondary
import vn.ab.dashnative.ui.theme.ShareTechMono
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TripHistoryScreen(
    tripRepository: TripRepository,
    isTripRecording: Boolean = false,
    liveStats: LiveTripStats = LiveTripStats(),
    onStartTrip: () -> Unit = {},
    onStopTrip: () -> Unit = {},
    onCancelTrip: () -> Unit = {},
    onOpenTrip: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var trips by remember { mutableStateOf<List<TripRecord>>(emptyList()) }
    var deleteConfirmId by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    suspend fun reload() { trips = tripRepository.getAllTrips() }
    LaunchedEffect(Unit, isTripRecording) { reload() }

    val totalKm = trips.sumOf { it.totalDistance }
    val peakSpeed = trips.maxOfOrNull { it.maxSpeedECU }?.toInt() ?: 0

    Column(
        modifier = modifier
            .fillMaxSize()
            .dashboardBackground()
            .padding(horizontal = 16.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(DashBackground)
                .padding(top = 8.dp, bottom = 12.dp),
        ) {
            ScreenHeader(title = "Hành trình", onBack = onBack)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            TripSummaryStat("Tổng quãng", "${"%.1f".format(totalKm)} km", DashCyan, Modifier.weight(1f))
            TripSummaryStat("Số chuyến", "${trips.size}", Color.White, Modifier.weight(1f))
            TripSummaryStat("Đỉnh tốc", if (peakSpeed > 0) "$peakSpeed km/h" else "--", DashAmber, Modifier.weight(1f))
        }

        Spacer(Modifier.height(12.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(DashCardBackground)
                .border(1.dp, if (isTripRecording) DashRed.copy(alpha = 0.55f) else DashCardBorder, RoundedCornerShape(14.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (isTripRecording) "Đang ghi hành trình GPS + ECU" else "Ghi lộ trình trực tiếp",
                        color = if (isTripRecording) DashRed else Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = if (isTripRecording) {
                            "${"%.2f".format(liveStats.distanceKm)} km · ${formatDuration(liveStats.elapsedMs)} · Đỉnh ${liveStats.maxSpeedGpsKmh.toInt()} km/h"
                        } else {
                            "Lưu tốc độ thực, nhiệt độ máy và bản đồ lộ trình"
                        },
                        color = DashTextSecondary,
                        fontSize = 12.sp,
                    )
                }
            }
            if (isTripRecording) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(DashRed)
                            .clickable {
                                onStopTrip()
                                scope.launch {
                                    delay(350)
                                    reload()
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("Dừng và lưu", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                    Box(
                        modifier = Modifier
                            .height(46.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(DashSurfaceRaised)
                            .clickable(onClick = onCancelTrip)
                            .padding(horizontal = 18.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("Hủy", color = DashTextSecondary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(DashCyan)
                        .clickable(onClick = onStartTrip),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Bắt đầu ghi hành trình", color = Color(0xFF05070A), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        Text(
            text = "Chuyến đi đã lưu",
            color = DashTextSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(bottom = 8.dp, start = 2.dp),
        )

        if (trips.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(DashCardBackground)
                    .border(1.dp, DashCardBorder, RoundedCornerShape(14.dp))
                    .padding(horizontal = 20.dp, vertical = 34.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Default.Map, contentDescription = null, tint = DashCyan, modifier = Modifier.size(28.dp))
                Text("Chưa có chuyến đi nào", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    text = "Nhấn Bắt đầu ghi hành trình ở trên hoặc từ màn hình Đồng hồ để tự động ghi lại lộ trình chạy xe.",
                    color = DashTextSecondary,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(trips, key = { it.id }) { trip ->
                    TripRow(
                        trip = trip,
                        confirmingDelete = deleteConfirmId == trip.id,
                        onClick = { onOpenTrip(trip.id) },
                        onLongPress = { deleteConfirmId = trip.id },
                        onConfirmDelete = {
                            scope.launch {
                                tripRepository.deleteTrip(trip.id)
                                deleteConfirmId = null
                                reload()
                            }
                        },
                    )
                }
                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun TripSummaryStat(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .height(70.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(DashCardBackground)
            .border(1.dp, DashCardBorder, RoundedCornerShape(13.dp))
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, color = DashTextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 1)
        Text(value, color = color, fontFamily = ShareTechMono, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TripRow(
    trip: TripRecord,
    confirmingDelete: Boolean,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
    onConfirmDelete: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(68.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (confirmingDelete) DashRed.copy(alpha = 0.14f) else DashCardBackground)
            .border(1.dp, if (confirmingDelete) DashRed.copy(alpha = 0.5f) else DashCardBorder, RoundedCornerShape(14.dp))
            .combinedClickable(
                onClick = { if (confirmingDelete) onConfirmDelete() else onClick() },
                onLongClick = onLongPress,
            )
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Default.Route, contentDescription = null, tint = if (confirmingDelete) DashRed else DashCyan, modifier = Modifier.size(20.dp))
        Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(formatDate(trip.startTime), color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(
                text = "${"%.2f".format(trip.totalDistance)} km · ${formatDuration(trip.duration)}",
                color = DashTextSecondary,
                fontFamily = ShareTechMono,
                fontSize = 12.sp,
            )
        }
        Text(
            text = if (confirmingDelete) "Chạm để xóa" else "${trip.maxSpeedECU.toInt()} km/h",
            color = if (confirmingDelete) DashRed else DashGreen,
            fontFamily = ShareTechMono,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

private fun formatDate(epochMs: Long): String =
    SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(epochMs))

private fun formatDuration(ms: Long): String {
    val totalSeconds = ms / 1000
    val h = totalSeconds / 3600
    val m = (totalSeconds % 3600) / 60
    val s = totalSeconds % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}
