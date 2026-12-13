package vn.ab.dashnative.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import kotlinx.coroutines.delay
import vn.ab.dashnative.ui.theme.DashAmber
import vn.ab.dashnative.ui.theme.DashCyan
import vn.ab.dashnative.ui.theme.DashRed
import kotlin.math.roundToInt

private const val BOOT_HOLD_MS = 800L

private const val SEGMENTS = 56
private const val MAX_RPM = 14000
private const val VIEW_W = 400f
private const val VIEW_H = 90f
private const val STEP = 368f / SEGMENTS
private const val GAP = 1.0f
private const val SLANT = 3f
private val UNLIT_COLOR = Color(0xFF1E1E24)
private val LABEL_STEPS = listOf(0, 2, 4, 6, 8, 10, 12, 14)

// Curve baseline read directly from race.html's curveY(x): flat at 68 below x=90,
// flat at 28 above x=330, linear ramp between.
private fun curveY(x: Float): Float = when {
    x <= 90f -> 68f
    x >= 330f -> 28f
    else -> 68f - ((x - 90f) / 240f) * 40f
}

private fun segmentColor(ratio: Float): Color = when {
    ratio <= 0f -> DashCyan
    ratio < 0.6f -> lerp(DashCyan, DashAmber, ratio / 0.6f)
    else -> lerp(DashAmber, DashRed, ((ratio - 0.6f) / 0.4f).coerceIn(0f, 1f))
}

/**
 * Custom 56-segment trapezoid tachometer, a faithful port of the hand-built SVG
 * gauge in www/race.html (not a generic drawArc -- the curved baseline and
 * per-segment growing stroke width are the point of the design).
 */
@Composable
fun TachometerGauge(rpm: Int?, modifier: Modifier = Modifier) {
    val safeRpm = (rpm ?: 0).coerceIn(0, MAX_RPM)
    val ratio = safeRpm.toFloat() / MAX_RPM
    val realLitCount = (ratio * SEGMENTS).roundToInt().coerceIn(0, SEGMENTS)

    // Boot sweep-in/hold/sweep-out, matching race.html's load animation, before
    // settling into real RPM-driven rendering.
    var bootDone by remember { mutableStateOf(false) }
    val bootProgress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        bootProgress.animateTo(SEGMENTS.toFloat(), animationSpec = tween(SEGMENTS * 4))
        delay(BOOT_HOLD_MS)
        bootProgress.animateTo(0f, animationSpec = tween(SEGMENTS * 3))
        bootDone = true
    }
    val litCount = if (bootDone) realLitCount else bootProgress.value.roundToInt().coerceIn(0, SEGMENTS)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(VIEW_W / VIEW_H)
    ) {
        val scaleX = size.width / VIEW_W
        val scaleY = size.height / VIEW_H

        for (i in 0 until SEGMENTS) {
            val x1 = 16f + i * STEP
            val x2 = 16f + (i + 1) * STEP - GAP
            val strokeWidth = 6f + (i.toFloat() / (SEGMENTS - 1)) * 16f
            val yc1 = curveY(x1)
            val yc2 = curveY(x2)
            val halfSw = strokeWidth / 2f

            val path = Path().apply {
                moveTo((x1 - SLANT) * scaleX, (yc1 - halfSw) * scaleY)
                lineTo((x2 - SLANT) * scaleX, (yc2 - halfSw) * scaleY)
                lineTo((x2 + SLANT) * scaleX, (yc2 + halfSw) * scaleY)
                lineTo((x1 + SLANT) * scaleX, (yc1 + halfSw) * scaleY)
                close()
            }

            val isLit = i < litCount
            val color = if (isLit) segmentColor(i.toFloat() / (SEGMENTS - 1)) else UNLIT_COLOR

            if (isLit) {
                // Cheap glow approximation: a blurred wider duplicate underneath.
                drawContext.canvas.nativeCanvas.apply {
                    val paint = android.graphics.Paint().apply {
                        this.color = color.copy(alpha = 0.55f).toArgb()
                        maskFilter = android.graphics.BlurMaskFilter(10f, android.graphics.BlurMaskFilter.Blur.NORMAL)
                    }
                    drawPath(path.asAndroidPath(), paint)
                }
            }
            drawPath(path, color = color)
        }

        val labelPaint = android.graphics.Paint().apply {
            textSize = 8f * scaleY
            textAlign = android.graphics.Paint.Align.CENTER
            isAntiAlias = true
        }
        for (step in LABEL_STEPS) {
            val x = 16f + (step * 1000f / MAX_RPM) * 368f
            val y = curveY(x) - 12f
            labelPaint.color = if (step >= 12) DashRed.toArgb() else Color(0xFF888888).toArgb()
            drawContext.canvas.nativeCanvas.drawText(
                step.toString(), x * scaleX, y * scaleY, labelPaint
            )
        }
    }
}
