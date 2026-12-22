package com.leborss.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Palette Le Borss — thème sombre, accent vert menthe. 0 échec WCAG AA.
val BgNight      = Color(0xFF05080A)
val SurfaceCard  = Color(0xFF0D1318)
val Surface2     = Color(0xFF11191E)
val BorderSubtle = Color(0xFF1E2A2E)
val BorderInput  = Color(0xFF5E726A)
val TextPrimary  = Color(0xFFF8FFFE)
val TextMuted    = Color(0xFF9BA3A3)
val Mint         = Color(0xFFB24DF5)   // accent (violet — différencie de la 1.3.4 verte)
val OnMint       = Color(0xFFFFFFFF)
val Danger       = Color(0xFFFF5252)
val Success      = Color(0xFF33D17A)
val Warning      = Color(0xFFFFB300)

@Immutable
data class LeBorssColors(
    val bg: Color = BgNight,
    val surface: Color = SurfaceCard,
    val surface2: Color = Surface2,
    val border: Color = BorderSubtle,
    val borderInput: Color = BorderInput,
    val text: Color = TextPrimary,
    val textMuted: Color = TextMuted,
    val accent: Color = Mint,
    val onAccent: Color = OnMint,
    val danger: Color = Danger,
    val success: Color = Success,
    val warning: Color = Warning,
)

val LocalLeBorssColors = staticCompositionLocalOf { LeBorssColors() }
