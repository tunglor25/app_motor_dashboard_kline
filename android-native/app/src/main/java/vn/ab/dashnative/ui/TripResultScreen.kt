package vn.ab.dashnative.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vn.ab.dashnative.data.TripRecord
import vn.ab.dashnative.data.TripRepository
import vn.ab.dashnative.ui.components.RacingStripe
import vn.ab.dashnative.ui.components.ScreenHeader
import vn.ab.dashnative.ui.components.TripRouteMap
import vn.ab.dashnative.ui.components.dashboardBackground
import vn.ab.dashnative.ui.theme.DashCardBackground
import vn.ab.dashnative.ui.theme.DashCardBorder
import vn.ab.dashnative.ui.theme.DashCyan
import vn.ab.dashnative.ui.theme.DashTextSecondary
import vn.ab.dashnative.ui.theme.ShareTechMono
import vn.ab.dashnative.ui.theme.textGlow

@Composable
fun TripResultScreen(
    tripId: String,
    tripRepository: TripRepository,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var trip by remember { mutableStateOf<TripRecord?>(null) }
    var loaded by remember { mutableStateOf(false) }

    LaunchedEffect(tripId) {
        trip = tripRepository.getTripById(tripId)
        loaded = true
    }

    Column(
        modifier = modifier
            .dashboardBackground()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RacingStripe()
            ScreenHeader(title = "KẾT QUẢ HÀNH TRÌNH", onBack = onBack, modifier = Modifier.weight(1f).padding(start = 12.dp))
        }

        val current = trip
        if (loaded && current == null) {
            Text(
                text = "Không tìm thấy hành trình này.",
                color = DashTextSecondary,
                fontFamily = ShareTechMono,
                fontSize = 13.sp,
                modifier = Modifier.padding(top = 24.dp),
            )
        }

        current?.let { t ->
            Column(modifier = Modifier.padding(top = 20.dp)) {
                if (t.routeCoords.size >= 2) {
                    TripRouteMap(points = t.routeCoords, modifier = Modifier.padding(bottom = 12.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCard(label = "QUÃNG ĐƯỜNG", value = "${"%.2f".format(t.totalDistance)} km", modifier = Modifier.weight(1f))
                    StatCard(label = "THỜI GIAN", value = formatDuration(t.duration), modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCard(label = "TỐC ĐỘ TỐI ĐA", value = "${t.maxSpeedECU.toInt()} km/h", sub = "GPS ${t.maxSpeedGPS.toInt()}", modifier = Modifier.weight(1f))
                    StatCard(label = "TỐC ĐỘ TB", value = "${t.avgSpeedECU.toInt()} km/h", sub = "GPS ${t.avgSpeedGPS.toInt()}", modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCard(label = "RPM MAX / TB", value = "${t.maxRPM}", sub = "TB ${t.avgRPM.toInt()}", modifier = Modifier.weight(1f))
                    StatCard(label = "NHIỆT ĐỘ MAX", value = "${t.maxECT}°C", modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, sub: String? = null, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .padding(4.dp)
            .background(DashCardBackground, RoundedCornerShape(12.dp))
            .border(1.dp, DashCardBorder, RoundedCornerShape(12.dp))
            .padding(16.dp),
    ) {
        Text(text = label, color = DashTextSecondary, fontFamily = ShareTechMono, fontSize = 11.sp, letterSpacing = 1.sp)
        Text(
            text = value,
            color = Color.White,
            fontFamily = ShareTechMono,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            style = TextStyle(shadow = textGlow(DashCyan, 8f)),
        )
        sub?.let { Text(text = it, color = DashTextSecondary, fontFamily = ShareTechMono, fontSize = 11.sp) }
    }
}

private fun formatDuration(ms: Long): String {
    val totalSeconds = ms / 1000
    val h = totalSeconds / 3600
    val m = (totalSeconds % 3600) / 60
    val s = totalSeconds % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}
