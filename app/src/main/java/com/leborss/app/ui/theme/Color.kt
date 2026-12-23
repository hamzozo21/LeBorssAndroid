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
val Mint         = Color(0xFF8E24E0)   // accent (violet — différencie de la 1.3.4 verte)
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

// Accents proposés dans Apparence → Couleurs du thème (accent, texte sur accent).
val AccentChoices: LinkedHashMap<String, Pair<Color, Color>> = linkedMapOf(
    "Violet"        to (Color(0xFF8E24E0) to Color(0xFFFFFFFF)),
    "Violet clair"  to (Color(0xFFB388FF) to Color(0xFF05080A)),
    "Violet foncé"  to (Color(0xFF5E17A0) to Color(0xFFFFFFFF)),
    "Vert"          to (Color(0xFF00C853) to Color(0xFF05080A)),
    "Vert clair"    to (Color(0xFF69F0AE) to Color(0xFF05080A)),
    "Vert foncé"    to (Color(0xFF00803A) to Color(0xFFFFFFFF)),
    "Bleu"          to (Color(0xFF2F6BFF) to Color(0xFFFFFFFF)),
    "Bleu clair"    to (Color(0xFF64B5FF) to Color(0xFF05080A)),
    "Bleu foncé"    to (Color(0xFF1A3FB0) to Color(0xFFFFFFFF)),
    "Indigo"        to (Color(0xFF3D5AFE) to Color(0xFFFFFFFF)),
    "Cyan"          to (Color(0xFF00ACC1) to Color(0xFF05080A)),
    "Cyan clair"    to (Color(0xFF4DD0E1) to Color(0xFF05080A)),
    "Turquoise"     to (Color(0xFF1DE9B6) to Color(0xFF05080A)),
    "Teal"          to (Color(0xFF009688) to Color(0xFFFFFFFF)),
    "Lime"          to (Color(0xFFAEEA00) to Color(0xFF05080A)),
    "Jaune"         to (Color(0xFFFFD600) to Color(0xFF05080A)),
    "Ambre"         to (Color(0xFFFFC400) to Color(0xFF05080A)),
    "Orange"        to (Color(0xFFF57C00) to Color(0xFF05080A)),
    "Orange foncé"  to (Color(0xFFE65100) to Color(0xFFFFFFFF)),
    "Corail"        to (Color(0xFFFF6E40) to Color(0xFF05080A)),
    "Rouge"         to (Color(0xFFE53935) to Color(0xFFFFFFFF)),
    "Rouge foncé"   to (Color(0xFFB71C1C) to Color(0xFFFFFFFF)),
    "Rose"          to (Color(0xFFEC407A) to Color(0xFFFFFFFF)),
    "Rose clair"    to (Color(0xFFFF80AB) to Color(0xFF05080A)),
    "Magenta"       to (Color(0xFFD500F9) to Color(0xFFFFFFFF)),
)

// Couleurs de fond proposées (Apparence → Couleur de fond).
val BgChoices: LinkedHashMap<String, Color> = linkedMapOf(
    "Noir profond" to Color(0xFF05080A),
    "Noir pur"     to Color(0xFF000000),
    "Bleu nuit"    to Color(0xFF0A1020),
    "Marine"       to Color(0xFF071A2B),
    "Océan"        to Color(0xFF061018),
    "Bleu acier"   to Color(0xFF0A141C),
    "Anthracite"   to Color(0xFF121214),
    "Gris ardoise" to Color(0xFF0E1418),
    "Vert forêt"   to Color(0xFF07140E),
    "Prune"        to Color(0xFF140A1E),
    "Violet nuit"  to Color(0xFF0E0A1E),
    "Bordeaux"     to Color(0xFF1A0A0E),
    "Café"         to Color(0xFF140F0A),
    // Fonds plus clairs (restent lisibles avec le texte clair)
    "Gris foncé"   to Color(0xFF1A1D22),
    "Gris"         to Color(0xFF23272E),
    "Gris clair"   to Color(0xFF2C323B),
    "Ardoise"      to Color(0xFF1C2530),
    "Bleu-gris"    to Color(0xFF1B2733),
    "Gris chaud"   to Color(0xFF26231F),
    "Taupe"        to Color(0xFF2A2522),
)
