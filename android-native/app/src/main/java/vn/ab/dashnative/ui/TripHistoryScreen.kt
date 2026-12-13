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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsBike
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import vn.ab.dashnative.data.LiveTripStats
import vn.ab.dashnative.data.TripRecord
import vn.ab.dashnative.data.TripRepository
import vn.ab.dashnative.ui.components.RacingStripe
import vn.ab.dashnative.ui.components.ScreenHeader
import vn.ab.dashnative.ui.components.dashboardBackground
import vn.ab.dashnative.ui.theme.DashCardBackground
import vn.ab.dashnative.ui.theme.DashCardBorder
import vn.ab.dashnative.ui.theme.DashCyan
import vn.ab.dashnative.ui.theme.DashRed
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

    Column(
        modifier = modifier
            .dashboardBackground()
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RacingStripe()
            ScreenHeader(title = "LỊCH SỬ HÀNH TRÌNH", onBack = onBack, modifier = Modifier.weight(1f).padding(start = 12.dp))
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
                .background(if (isTripRecording) DashRed.copy(alpha = 0.12f) else DashCardBackground, RoundedCornerShape(12.dp))
                .border(1.dp, if (isTripRecording) DashRed.copy(alpha = 0.6f) else DashCardBorder, RoundedCornerShape(12.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (isTripRecording) "● ĐANG GHI HÀNH TRÌNH TRỰC TIẾP" else "GHI HÀNH TRÌNH MỚI (GPS + ECU)",
                    color = if (isTripRecording) DashRed else DashCyan,
                    fontFamily = ShareTechMono,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                )
                if (isTripRecording) {
                    Text(
                        text = "${"%.2f".format(liveStats.distanceKm)} km · ${formatDuration(liveStats.elapsedMs)}",
                        color = Color.White,
                        fontFamily = ShareTechMono,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            if (isTripRecording) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .background(DashRed, RoundedCornerShape(8.dp))
                            .clickable {
                                onStopTrip()
                                scope.launch {
                                    delay(350)
                                    reload()
                                }
                            }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "⏹ DỪNG & LƯU HÀNH TRÌNH",
                            color = Color.White,
                            fontFamily = ShareTechMono,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .background(Color.White.copy(alpha = 0.06f), RoundedCornerShape(8.dp))
                            .border(1.dp, DashCardBorder, RoundedCornerShape(8.dp))
                            .clickable(onClick = onCancelTrip)
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(text = "✕ HỦY", color = DashTextSecondary, fontFamily = ShareTechMono, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(DashCyan.copy(alpha = 0.14f), RoundedCornerShape(8.dp))
                        .border(1.dp, DashCyan, RoundedCornerShape(8.dp))
                        .clickable(onClick = onStartTrip)
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "▶ BẮT ĐẦU HÀNH TRÌNH MỚI",
                        color = DashCyan,
                        fontFamily = ShareTechMono,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        if (trips.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 60.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier.size(64.dp).background(DashCardBackground, CircleShape).border(1.dp, DashCardBorder, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.DirectionsBike, contentDescription = null, tint = DashTextSecondary, modifier = Modifier.size(30.dp))
                }
                Text(
                    text = "Chưa có hành trình nào được lưu.",
                    color = DashTextSecondary,
                    fontFamily = ShareTechMono,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(top = 16.dp),
                )
            }
        }

        LazyColumn(modifier = Modifier.padding(top = 16.dp)) {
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
        }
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
            .padding(vertical = 4.dp)
            .background(if (confirmingDelete) DashRed.copy(alpha = 0.15f) else DashCardBackground, RoundedCornerShape(12.dp))
            .border(1.dp, if (confirmingDelete) DashRed.copy(alpha = 0.5f) else DashCardBorder, RoundedCornerShape(12.dp))
            .combinedClickable(
                onClick = { if (confirmingDelete) onConfirmDelete() else onClick() },
                onLongClick = onLongPress,
            )
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(38.dp).background(Color.White.copy(alpha = 0.05f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Route, contentDescription = null, tint = DashCyan, modifier = Modifier.size(18.dp))
            }
            Column(modifier = Modifier.padding(start = 12.dp)) {
                Text(text = formatDate(trip.startTime), color = Color.White, fontFamily = ShareTechMono, fontSize = 13.sp)
                Text(
                    text = "${"%.2f".format(trip.totalDistance)} km · ${formatDuration(trip.duration)}",
                    color = DashTextSecondary,
                    fontFamily = ShareTechMono,
                    fontSize = 11.sp,
                )
            }
        }
        Text(
            text = if (confirmingDelete) "Chạm để xóa" else "${trip.maxSpeedECU.toInt()} km/h max",
            color = if (confirmingDelete) DashRed else DashTextSecondary,
            fontFamily = ShareTechMono,
            fontSize = 12.sp,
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
