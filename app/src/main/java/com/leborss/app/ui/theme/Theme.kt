package com.leborss.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp

private val LeBorssShapes = Shapes(
    small  = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(12.dp),
    large  = RoundedCornerShape(20.dp),
)

@Composable
fun LeBorssTheme(
    accent: Color = Mint,
    onAccent: Color = OnMint,
    textScale: Float = 1f,
    surfaceAlpha: Float = 1f,
    glass: Boolean = false,
    bg: Color = BgNight,
    content: @Composable () -> Unit,
) {
    val scheme = darkColorScheme(
        primary = accent, onPrimary = onAccent,
        background = bg, onBackground = TextPrimary,
        surface = SurfaceCard, onSurface = TextPrimary,
        surfaceVariant = Surface2, onSurfaceVariant = TextMuted,
        error = Danger,
    )
    val colors = if (glass) LeBorssColors(
        bg = bg, accent = accent, onAccent = onAccent,
        surface = Color(0x1FFFFFFF),   // blanc translucide ~12 %
        surface2 = Color(0x2EFFFFFF),  // blanc translucide ~18 %
        border = Color(0x33FFFFFF),
    ) else LeBorssColors(
        bg = bg, accent = accent, onAccent = onAccent,
        surface = SurfaceCard.copy(alpha = surfaceAlpha),
        surface2 = Surface2.copy(alpha = surfaceAlpha),
    )
    val d = LocalDensity.current
    CompositionLocalProvider(
        LocalLeBorssColors provides colors,
        LocalDensity provides Density(d.density, d.fontScale * textScale),
    ) {
        MaterialTheme(
            colorScheme = scheme,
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
