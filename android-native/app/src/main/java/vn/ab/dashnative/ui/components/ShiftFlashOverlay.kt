package vn.ab.dashnative.ui.components

import androidx.compose.animation.core.InfiniteTransition
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import vn.ab.dashnative.ui.theme.DashRed

// Only composed/animated while rpm >= threshold -- no infinite animation running
// in the background otherwise (battery), mirroring race.html's `.active` gating.
// threshold comes from settings.rpm_warn_val * 1000 (or disabled -> Int.MAX_VALUE).
@Composable
fun ShiftFlashOverlay(rpm: Int?, threshold: Int) {
    if ((rpm ?: 0) < threshold) return

    val transition: InfiniteTransition = rememberInfiniteTransition(label = "shiftFlash")
    val alpha by transition.animateFloat(
        initialValue = 0f,
        targetValue = 0.4f,
        animationSpec = infiniteRepeatable(animation = tween(100), repeatMode = RepeatMode.Reverse),
        label = "shiftFlashAlpha",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DashRed.copy(alpha = alpha)),
    )
}
