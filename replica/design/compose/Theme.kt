package com.leborss.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.dp

private val LeBorssShapes = Shapes(
    small  = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(12.dp),
    large  = RoundedCornerShape(20.dp),
)

private val DarkScheme = darkColorScheme(
    primary = Mint, onPrimary = OnMint,
    background = BgNight, onBackground = TextPrimary,
    surface = SurfaceCard, onSurface = TextPrimary,
    surfaceVariant = Surface2, onSurfaceVariant = TextMuted,
    error = Danger,
)

@Composable
fun LeBorssTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalLeBorssColors provides LeBorssColors()) {
        MaterialTheme(
            colorScheme = DarkScheme,
            typography = LeBorssType,
            shapes = LeBorssShapes,
            content = content,
        )
    }
}

// Accès aux rôles IPTV : LeBorss.colors.accent, etc.
object LeBorss {
    val colors: LeBorssColors
        @Composable get() = LocalLeBorssColors.current
}
