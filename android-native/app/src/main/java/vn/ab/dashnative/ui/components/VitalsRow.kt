package vn.ab.dashnative.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vn.ab.dashnative.data.UnitConversions
import vn.ab.dashnative.ui.theme.DashAmber
import vn.ab.dashnative.ui.theme.DashDim
import vn.ab.dashnative.ui.theme.DashGreen
import vn.ab.dashnative.ui.theme.DashRed
import vn.ab.dashnative.ui.theme.ShareTechMono

// Thresholds read directly from www/race.html.
private fun ectColor(ect: Int?): Color = when {
    ect == null -> DashDim
    ect >= 110 -> DashRed
    ect > 100 -> DashAmber
    else -> Color.White
}

private fun battColor(batt: Float?): Color = when {
    batt == null -> DashDim
    batt > 14.8f || batt < 11.5f -> DashRed
    batt <= 12.0f -> DashAmber
    else -> Color.White
}

@Composable
fun VitalsRow(tps: Int?, battery: Float?, ect: Int?, unitTemp: String = "c", modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth()) {
            VitalBox(label = "TPS", value = tps?.let { "$it" } ?: "--", unit = "%", valueColor = Color.White, modifier = Modifier.weight(1f))
            VitalBox(label = "BATT", value = battery?.let { "%.1f".format(it) } ?: "--", unit = "V", valueColor = battColor(battery), modifier = Modifier.weight(1f))
            VitalBox(
                label = "ECT",
                value = UnitConversions.tempText(ect, unitTemp),
                unit = UnitConversions.tempUnitLabel(unitTemp),
                valueColor = ectColor(ect),
                modifier = Modifier.weight(1f),
            )
        }
        EctFillBar(ect = ect, modifier = Modifier.padding(top = 6.dp))
    }
}

@Composable
private fun VitalBox(label: String, value: String, unit: String, valueColor: Color, modifier: Modifier = Modifier) {
    val accentColor = if (valueColor == Color.White) Color.White.copy(alpha = 0.2f) else valueColor
    Column(
        modifier = modifier
            .padding(4.dp)
            .background(Color.White.copy(alpha = 0.03f), RoundedCornerShape(6.dp))
            .drawBehind {
                drawLine(
                    color = accentColor,
                    start = Offset(0f, 0f),
                    end = Offset(0f, size.height),
                    strokeWidth = 3.dp.toPx(),
                )
            }
            .padding(10.dp),
    ) {
        Text(text = label, color = DashDim, fontSize = 12.sp, fontFamily = ShareTechMono)
        Row(verticalAlignment = Alignment.Bottom) {
            Text(text = value, color = valueColor, fontSize = 28.sp, fontFamily = ShareTechMono)
            Text(text = unit, color = DashDim, fontSize = 13.sp, fontFamily = ShareTechMono, modifier = Modifier.padding(start = 2.dp, bottom = 3.dp))
        }
    }
}

@Composable
private fun EctFillBar(ect: Int?, modifier: Modifier = Modifier) {
    val fraction = ((ect ?: 0).toFloat() / 120f).coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(targetValue = fraction, animationSpec = tween(300), label = "ectFill")
    val color = if ((ect ?: 0) > 105) DashRed else DashGreen

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(3.dp)
            .background(Color.White.copy(alpha = 0.08f)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(animatedFraction)
                .height(3.dp)
                .background(color),
        )
    }
}
