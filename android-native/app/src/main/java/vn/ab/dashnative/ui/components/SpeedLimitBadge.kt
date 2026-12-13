package vn.ab.dashnative.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vn.ab.dashnative.ui.theme.DashRed
import vn.ab.dashnative.ui.theme.Orbitron

// Native port of race.html's speed-limit sign: circular badge, pulses red when
// the current speed exceeds the fetched limit (real TomTom/OSM lookup via
// SpeedLimitTracker). VN road coverage for posted limits is genuinely sparse in
// both free sources, so rather than sit there showing a permanent "--" (which
// reads as broken), the badge simply doesn't render until real data exists.
@Composable
fun SpeedLimitBadge(speedLimitKmh: Int, currentSpeed: Int?, enabled: Boolean, modifier: Modifier = Modifier) {
    if (!enabled || speedLimitKmh <= 0) return
    val overspeed = (currentSpeed ?: 0) > speedLimitKmh

    val transition = rememberInfiniteTransition(label = "speedLimitPulse")
    val scale by transition.animateFloat(
        initialValue = 1f,
        targetValue = if (overspeed) 1.15f else 1f,
        animationSpec = infiniteRepeatable(animation = tween(400), repeatMode = RepeatMode.Reverse),
        label = "speedLimitScale",
    )

    Box(
        modifier = modifier
            .size(52.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .background(Color.Black, CircleShape)
            .border(3.dp, if (overspeed) DashRed else Color.White, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = speedLimitKmh.toString(),
            color = if (overspeed) DashRed else Color.White,
            fontFamily = Orbitron,
            fontSize = 18.sp,
        )
    }
}
