package vn.ab.dashnative.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.unit.dp
import vn.ab.dashnative.ui.theme.DashCyan
import vn.ab.dashnative.ui.theme.DashRed

/** Small motorsport-livery mark -- two skewed bars, echoing the tachometer's angular character. */
@Composable
fun RacingStripe() {
    Row {
        Box(modifier = Modifier.size(width = 6.dp, height = 22.dp).rotate(-18f).background(DashCyan))
        Box(modifier = Modifier.size(width = 6.dp, height = 22.dp).rotate(-18f).background(DashRed))
    }
}
