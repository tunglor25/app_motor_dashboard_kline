package vn.ab.dashnative.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import vn.ab.dashnative.ui.theme.DashCyan
import vn.ab.dashnative.ui.theme.DashDim
import vn.ab.dashnative.ui.theme.ShareTechMono
import vn.ab.dashnative.ui.theme.textGlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun BrandLogoImage(
    brandLogo: String,
    height: Dp = 24.dp,
    showName: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val key = brandLogo.lowercase().ifBlank { "honda" }
    val bitmap = remember(key) {
        runCatching {
            context.assets.open("logos/$key.png").use { stream ->
                BitmapFactory.decodeStream(stream)?.asImageBitmap()
            }
        }.getOrNull()
    }
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = key.uppercase(),
                contentScale = ContentScale.Fit,
                modifier = Modifier.height(height),
            )
        }
        if (showName) {
            Text(
                text = key.uppercase(),
                color = DashCyan,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp,
                fontFamily = ShareTechMono,
                style = TextStyle(shadow = textGlow(DashCyan, 6f)),
            )
        }
    }
}

@Composable
fun TopBar(
    lapText: String,
    tripKm: Double,
    brandLogo: String = "honda",
    onGearClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var clockText by remember { mutableStateOf(currentClock()) }
    LaunchedEffect(Unit) {
        while (true) {
            clockText = currentClock()
            delay(1000)
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            BrandLogoImage(brandLogo = brandLogo, height = 26.dp, showName = true)
            Column {
                InfoLine(label = "LAP", value = lapText)
                InfoLine(label = "TRIP", value = "${"%.1f".format(tripKm)} km")
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = clockText,
                color = DashCyan,
                fontSize = 16.sp,
                letterSpacing = 2.sp,
                fontFamily = ShareTechMono,
                style = TextStyle(shadow = textGlow(DashCyan, 10f)),
            )
            Text(
                text = "⚙",
                color = DashDim,
                fontSize = 18.sp,
                modifier = Modifier
                    .padding(start = 12.dp)
                    .clickable(onClick = onGearClick),
            )
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row {
        Text(text = "$label ", color = DashDim, fontSize = 11.sp, letterSpacing = 1.sp, fontFamily = ShareTechMono)
        Text(
            text = value,
            color = DashCyan,
            fontSize = 12.sp,
            fontFamily = ShareTechMono,
            style = TextStyle(shadow = textGlow(DashCyan, 6f)),
        )
    }
}

private fun currentClock(): String = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

