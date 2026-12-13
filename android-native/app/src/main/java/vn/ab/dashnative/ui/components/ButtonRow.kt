package vn.ab.dashnative.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import vn.ab.dashnative.ui.theme.DashCyan
import vn.ab.dashnative.ui.theme.DashRed
import vn.ab.dashnative.ui.theme.ShareTechMono
import vn.ab.dashnative.ui.theme.textGlow

// Matches www/race.html exactly: SEL and SET both short-click-toggle the lap timer;
// TRIP short-click starts GPS recording, a 1.5s hold while recording stops+saves it;
// SET's 1.2s hold resets the lap timer + trip odometer.
@Composable
fun ButtonRow(
    lapRunning: Boolean,
    isTripRecording: Boolean,
    onSelClick: () -> Unit,
    onTripShortClick: () -> Unit,
    onTripLongPress: () -> Unit,
    onSetShortClick: () -> Unit,
    onSetLongPress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        DashButton(
            label = if (isTripRecording) "⏹ DỪNG TRIP" else "▶ TRIP",
            highlighted = isTripRecording,
            highlightColor = DashRed,
            onShortClick = {
                if (isTripRecording) onTripLongPress() else onTripShortClick()
            },
            onLongPress = onTripLongPress,
            longPressMs = 1200,
        )
        DashButton(
            label = if (lapRunning) "STOP" else "SEL",
            highlighted = lapRunning,
            highlightColor = DashCyan,
            onShortClick = onSelClick,
            onLongPress = {},
            longPressMs = Long.MAX_VALUE,
        )
        DashButton(
            label = "SET",
            highlighted = false,
            highlightColor = DashCyan,
            onShortClick = onSetShortClick,
            onLongPress = onSetLongPress,
            longPressMs = 1200,
        )
    }
}

@Composable
private fun DashButton(
    label: String,
    highlighted: Boolean,
    highlightColor: Color,
    onShortClick: () -> Unit,
    onLongPress: () -> Unit,
    longPressMs: Long,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    Box(
        modifier = modifier
            // Matches race.html's .btn exactly: background:#111; border:1px solid #333;
            // active/highlighted state swaps the border to the accent color.
            .background(Color(0xFF111111), RoundedCornerShape(4.dp))
            .border(1.dp, if (highlighted) highlightColor else Color(0xFF333333), RoundedCornerShape(4.dp))
            .pointerInput(onShortClick, onLongPress, longPressMs) {
                detectTapGestures(
                    onPress = {
                        var longPressed = false
                        val job = scope.launch {
                            delay(longPressMs)
                            if (isActive) {
                                longPressed = true
                                onLongPress()
                            }
                        }
                        val released = tryAwaitRelease()
                        job.cancel()
                        if (released && !longPressed) onShortClick()
                    },
                )
            }
            .padding(horizontal = 20.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (highlighted) highlightColor else Color.White,
            fontFamily = ShareTechMono,
            fontSize = 12.sp,
            letterSpacing = 3.sp,
            style = if (highlighted) TextStyle(shadow = textGlow(highlightColor, 8f)) else TextStyle.Default,
        )
    }
}
