package vn.ab.dashnative.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import vn.ab.dashnative.ble.BleConnectionState
import vn.ab.dashnative.data.DashboardUiState
import vn.ab.dashnative.ui.theme.DashCyan
import vn.ab.dashnative.ui.theme.DashGreen
import vn.ab.dashnative.ui.theme.DashRed

@Composable
fun DynamicIslandCapsuleOverlay(
    state: DashboardUiState,
    justReturnedFromBackground: Boolean,
    onDismissReturnedBanner: () -> Unit,
    onStartTrip: () -> Unit,
    onStopTrip: () -> Unit,
    onOpenTripHistory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "islandPulse")
    val glowAlpha by transition.animateFloat(
        initialValue = 0.85f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(animation = tween(1100), repeatMode = RepeatMode.Reverse),
        label = "islandGlowAlpha",
    )

    val accent = when {
        state.isTripRecording -> DashRed
        state.connectionState == BleConnectionState.Connected -> DashGreen
        else -> DashCyan
    }

    // Ultra-thin top edge ambient status line — never covers or blocks the TopBar
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(2.dp)
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        accent.copy(alpha = 0f),
                        accent.copy(alpha = glowAlpha),
                        accent.copy(alpha = 0f),
                    ),
                ),
            ),
    )
}
