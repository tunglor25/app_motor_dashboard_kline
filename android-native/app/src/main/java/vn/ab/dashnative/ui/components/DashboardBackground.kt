package vn.ab.dashnative.ui.components

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp

/**
 * Exact port of race.html's body+#app background: solid #050608, a -45deg
 * diagonal hatch (3% white, 2px stripe / 10px period), a radial blue-tinted
 * glow centered top (circle at 50% 20%), and an inset vignette darkening the
 * edges. This was skipped for the first native pass in favor of a plain flat
 * gradient, which read as flat/lifeless -- this is what the source actually does.
 */
fun Modifier.dashboardBackground(): Modifier = this
    .fillMaxSize()
    .drawWithCache {
        val hatchPeriodPx = 10.dp.toPx()
        val hatchStrokePx = 2.dp.toPx()
        val w = size.width
        val h = size.height
        val glowBrush = Brush.radialGradient(
            colors = listOf(Color(0xCC001428), Color(0x99030304), Color(0xF2030304)),
            center = Offset(w * 0.5f, h * 0.2f),
            radius = maxOf(w, h) * 0.9f,
        )
        val vignetteBrush = Brush.radialGradient(
            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.5f)),
            center = Offset(w * 0.5f, h * 0.5f),
            radius = maxOf(w, h) * 0.75f,
        )
        onDrawBehind {
            drawRect(color = Color(0xFF050608))
            drawRect(brush = glowBrush)
            rotate(-45f) {
                val diagW = size.width * 2.5f
                val diagH = size.height * 2.5f
                var y = -diagH
                while (y < diagH) {
                    drawLine(
                        color = Color.White.copy(alpha = 0.03f),
                        start = Offset(-diagW, y),
                        end = Offset(diagW, y),
                        strokeWidth = hatchStrokePx,
                    )
                    y += hatchPeriodPx
                }
            }
            drawRect(brush = vignetteBrush)
        }
    }
