package vn.ab.dashnative.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

// Dark-only for phase 1 -- the web app's light theme is out of scope.
private val DashColorScheme = darkColorScheme(
    primary = DashCyan,
    error = DashRed,
    background = DashBackground,
    surface = DashBackground,
    onBackground = androidx.compose.ui.graphics.Color.White,
    onSurface = androidx.compose.ui.graphics.Color.White,
)

@Composable
fun MotoDashTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DashColorScheme,
        content = content,
    )
}
