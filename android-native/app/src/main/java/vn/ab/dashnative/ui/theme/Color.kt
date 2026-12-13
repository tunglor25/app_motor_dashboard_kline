package vn.ab.dashnative.ui.theme

import androidx.compose.ui.graphics.Color

// Palette read directly from www/race.html + settings.html's :root CSS custom
// properties (dark theme only).
val DashCyan = Color(0xFF2BE7FF)
val DashRed = Color(0xFFFF2130)
val DashAmber = Color(0xFFFFB703)
val DashGreen = Color(0xFF00FF66)
val DashDim = Color(0x73FFFFFF) // rgba(255,255,255,0.45)
val DashBackground = Color(0xFF050608)

// settings.html's --card / --card-border exactly -- cards are genuinely
// translucent in the source, not solid. What makes the source not read as
// flat is the textured background behind them plus glow/letter-spacing
// details, not opaque card fills -- see DashboardBackground.kt.
val DashCardBackground = Color(0x0AFFFFFF) // rgba(255,255,255,0.04)
val DashCardBorder = Color(0x14FFFFFF) // rgba(255,255,255,0.08)
val DashSurfaceRaised = Color(0xFF1A2029) // toggle-off track, needs to read as a distinct control
val DashDivider = Color(0x14FFFFFF)
val DashTextSecondary = Color(0x73FFFFFF) // --text-dim: rgba(255,255,255,0.45)
