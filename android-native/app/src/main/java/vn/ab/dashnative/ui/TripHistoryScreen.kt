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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import vn.ab.dashnative.data.LiveTripStats
import vn.ab.dashnative.data.TripRecord
import vn.ab.dashnative.data.TripRepository
import vn.ab.dashnative.ui.components.ScreenHeader
import vn.ab.dashnative.ui.components.dashboardBackground
import vn.ab.dashnative.ui.theme.DashBackground
import vn.ab.dashnative.ui.theme.DashCardBackground
import vn.ab.dashnative.ui.theme.DashCardBorder
import vn.ab.dashnative.ui.theme.DashCyan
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

    Column(
        modifier = modifier
            .fillMaxSize()
            .dashboardBackground()
            .padding(horizontal = 16.dp),
    ) {
        Box(modifier = Modifier.fillMaxWidth().background(DashBackground).padding(top = 8.dp, bottom = 12.dp)) {
            ScreenHeader(title = "Lịch sử hành trình", onBack = onBack)
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(DashCardBackground)
                .border(1.dp, if (isTripRecording) DashRed.copy(alpha = 0.5f) else DashCardBorder, RoundedCornerShape(14.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (isTripRecording) "Đang ghi hành trình" else "Ghi hành trình mới",
                    color = if (isTripRecording) DashRed else Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                if (isTripRecording) {
                    Text(
                        text = "${"%.2f".format(liveStats.distanceKm)} km · ${formatDuration(liveStats.elapsedMs)}",
                        color = DashTextSecondary,
                        fontFamily = ShareTechMono,
                        fontSize = 13.sp,
                    )
                }
            }
            if (isTripRecording) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(10.dp))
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
                        Text("Dừng và lưu", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Box(
                        modifier = Modifier
                            .height(44.dp)
                            .clip(RoundedCornerShape(10.dp))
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
                        .height(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(DashCyan.copy(alpha = 0.14f))
                        .border(1.dp, DashCyan.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                        .clickable(onClick = onStartTrip),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Bắt đầu ghi hành trình", color = DashCyan, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        if (trips.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(DashCardBackground)
                    .border(1.dp, DashCardBorder, RoundedCornerShape(14.dp))
                    .padding(vertical = 48.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Default.Map, contentDescription = null, tint = DashTextSecondary, modifier = Modifier.size(28.dp))
                Text("Chưa có chuyến đi nào được lưu", color = DashTextSecondary, fontSize = 14.sp)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(DashCyan.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Default.Route, contentDescription = null, tint = DashCyan, modifier = Modifier.size(20.dp))
        }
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
            color = if (confirmingDelete) DashRed else Color.White,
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
