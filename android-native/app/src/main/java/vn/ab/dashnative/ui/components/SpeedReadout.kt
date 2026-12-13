package vn.ab.dashnative.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vn.ab.dashnative.data.UnitConversions
import vn.ab.dashnative.ui.theme.DashDim
import vn.ab.dashnative.ui.theme.ShareTechMono
import vn.ab.dashnative.ui.theme.textGlow

@Composable
fun SpeedReadout(speed: Int?, unitSpeed: String = "kmh", modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.Bottom,
        modifier = modifier.padding(vertical = 8.dp),
    ) {
        Text(
            text = UnitConversions.speedText(speed, unitSpeed),
            color = Color.White,
            fontSize = 96.sp,
            fontFamily = ShareTechMono,
            style = TextStyle(shadow = textGlow(Color.White.copy(alpha = 0.5f), 30f)),
        )
        Text(
            text = UnitConversions.speedUnitLabel(unitSpeed),
            color = DashDim,
            fontSize = 20.sp,
            fontFamily = ShareTechMono,
            modifier = Modifier.padding(start = 8.dp, bottom = 16.dp),
        )
    }
}
