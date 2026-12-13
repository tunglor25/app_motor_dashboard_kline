package vn.ab.dashnative.ui.theme

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow

/** CSS `text-shadow: 0 0 <blurPx> <color>` equivalent for Compose TextStyle/Text(style=). */
fun textGlow(color: Color, blurRadius: Float = 12f): Shadow =
    Shadow(color = color, offset = Offset.Zero, blurRadius = blurRadius)
