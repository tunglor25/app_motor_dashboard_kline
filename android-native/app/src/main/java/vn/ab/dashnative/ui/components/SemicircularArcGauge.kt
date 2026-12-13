package vn.ab.dashnative.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import vn.ab.dashnative.ui.theme.DashAmber
import vn.ab.dashnative.ui.theme.DashCyan
import vn.ab.dashnative.ui.theme.DashRed

private const val START_ANGLE = 165f
private const val SWEEP_ANGLE = 210f
private val TRACK_COLOR = androidx.compose.ui.graphics.Color(0xFF20242C)

/**
 * Simplified native port of daily.html's semicircular RPM arc (horseshoe open at
 * the bottom, 210deg sweep). The web version bakes a fixed cyan->amber->red
 * gradient along the whole track and reveals it via stroke-dashoffset; here the
 * lit portion is a single interpolated color instead of a true baked gradient --
 * a deliberate simplification, close enough visually for a secondary theme.
 */
@Composable
fun SemicircularArcGauge(ratio: Float, modifier: Modifier = Modifier) {
    val clamped = ratio.coerceIn(0f, 1f)
    val liveColor = if (clamped < 0.65f) {
        lerp(DashCyan, DashAmber, clamped / 0.65f)
    } else {
        lerp(DashAmber, DashRed, ((clamped - 0.65f) / 0.35f).coerceIn(0f, 1f))
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1.4f),
    ) {
        val strokeWidthPx = size.minDimension * 0.09f
        val inset = strokeWidthPx / 2
        val arcTopLeft = Offset(inset, inset)
        val arcSize = Size(size.width - strokeWidthPx, size.height - strokeWidthPx)

        drawArc(
            color = TRACK_COLOR,
            startAngle = START_ANGLE,
            sweepAngle = SWEEP_ANGLE,
            useCenter = false,
            topLeft = arcTopLeft,
            size = arcSize,
            style = Stroke(width = strokeWidthPx, cap = StrokeCap.Round),
        )
        drawArc(
            color = liveColor,
            startAngle = START_ANGLE,
            sweepAngle = SWEEP_ANGLE * clamped,
            useCenter = false,
            topLeft = arcTopLeft,
            size = arcSize,
            style = Stroke(width = strokeWidthPx, cap = StrokeCap.Round),
        )
    }
}
