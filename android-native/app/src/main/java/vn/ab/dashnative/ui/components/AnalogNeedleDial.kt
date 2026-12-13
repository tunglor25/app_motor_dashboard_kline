package vn.ab.dashnative.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vn.ab.dashnative.ui.theme.DashDim
import vn.ab.dashnative.ui.theme.PlayfairDisplayItalic
import vn.ab.dashnative.ui.theme.Rajdhani
import vn.ab.dashnative.ui.theme.ShareTechMono

private const val SWEEP_DEGREES = 270f
private const val START_DEGREES = -135f

/**
 * Simplified native port of classic.html's twin chrome-bezel analog needle
 * dials -- bezel gradient/brand text/full tick set are cut for time, keeping
 * the needle sweep (-135deg..+135deg) and center readout faithful.
 */
@Composable
fun AnalogNeedleDial(
    ratio: Float,
    valueText: String,
    subText: String? = null,
    label: String,
    needleColor: Color,
    modifier: Modifier = Modifier,
) {
    val angle = START_DEGREES + ratio.coerceIn(0f, 1f) * SWEEP_DEGREES

    Box(modifier = modifier.aspectRatio(1f), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidthPx = size.minDimension * 0.03f
            drawCircle(
                color = Color(0xFF2A2A2A),
                radius = size.minDimension / 2 - strokeWidthPx,
                style = Stroke(width = strokeWidthPx),
            )
        }
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { rotationZ = angle },
        ) {
            val cx = size.width / 2
            val cy = size.height / 2
            val needleLength = size.minDimension / 2 * 0.75f
            drawLine(
                color = needleColor,
                start = Offset(cx, cy),
                end = Offset(cx, cy - needleLength),
                strokeWidth = size.minDimension * 0.02f,
                cap = StrokeCap.Round,
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = valueText, color = Color.White, fontFamily = Rajdhani, fontSize = 28.sp)
            subText?.let { Text(text = it, color = DashDim, fontFamily = ShareTechMono, fontSize = 11.sp) }
            Text(text = label, color = DashDim, fontFamily = PlayfairDisplayItalic, fontSize = 11.sp)
        }
    }
}
