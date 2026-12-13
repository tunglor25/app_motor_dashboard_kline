package vn.ab.dashnative.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vn.ab.dashnative.data.LiveTripStats
import vn.ab.dashnative.ui.theme.DashAmber
import vn.ab.dashnative.ui.theme.DashCyan
import vn.ab.dashnative.ui.theme.DashRed
import vn.ab.dashnative.ui.theme.ShareTechMono

@Composable
fun TripRecordingBar(
    stats: LiveTripStats,
    modifier: Modifier = Modifier,
    onStop: (() -> Unit)? = null,
) {
    val transition = rememberInfiniteTransition(label = "recDot")
    val alpha by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0.2f,
        animationSpec = infiniteRepeatable(animation = tween(600), repeatMode = RepeatMode.Reverse),
        label = "recDotAlpha",
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .background(DashRed.copy(alpha = 0.14f), RoundedCornerShape(8.dp))
            .border(1.dp, DashRed.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.foundation.Canvas(modifier = Modifier.size(8.dp)) {
                drawCircle(color = DashRed.copy(alpha = alpha))
            }
            Text(
                text = "ĐANG GHI TRIP",
                color = DashRed,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = ShareTechMono,
                modifier = Modifier.padding(start = 6.dp),
            )
        }
        Text(text = "${"%.2f".format(stats.distanceKm)} km", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = ShareTechMono)
        Text(text = formatElapsed(stats.elapsedMs), color = DashCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = ShareTechMono)
        Text(text = "MAX ${stats.maxSpeedGpsKmh.toInt()}km/h", color = DashAmber, fontSize = 10.sp, fontFamily = ShareTechMono)
        if (onStop != null) {
            Box(
                modifier = Modifier
                    .background(DashRed, RoundedCornerShape(6.dp))
                    .clickable(onClick = onStop)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "⏹ DỪNG & LƯU",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = ShareTechMono,
                )
            }
        }
    }
}

private fun formatElapsed(ms: Long): String {
    val totalSeconds = ms / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%02d:%02d".format(minutes, seconds)
}
