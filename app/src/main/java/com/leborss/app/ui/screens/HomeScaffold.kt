package com.leborss.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.leborss.app.R
import com.leborss.app.ui.theme.LeBorss
import com.leborss.app.ui.tvFocus

private enum class Dest(val label: String, val icon: ImageVector) {
    ACCUEIL("Accueil", Icons.Filled.Home),
    LIVE("Live", Icons.Filled.LiveTv),
    FILMS("Films", Icons.Filled.Movie),
    SERIES("Séries", Icons.Filled.VideoLibrary),
    GUIDE("Guide", Icons.Filled.GridView),
    FAVORIS("Favoris", Icons.Filled.Star),
    RECHERCHE("Recherche", Icons.Filled.Search),
    PARAMETRES("Réglages", Icons.Filled.Settings),
}

@Composable
fun HomeScaffold(nav: NavController) {
    var dest by rememberSaveable { mutableStateOf(Dest.ACCUEIL) }
    // Focus initial sur le menu : la télécommande a un point de départ à l'ouverture.
    val railFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { railFocus.requestFocus() } }
    // Aperçu live en fond : la vidéo passe derrière le menu + les panneaux (mode liste).
    val live = com.leborss.app.ui.LivePreview
    // Opacité du menu propre à chaque page.
    val railKey = when (dest) {
        Dest.ACCUEIL -> "op_rail_accueil"; Dest.LIVE -> "op_rail_live"; Dest.FILMS -> "op_rail_films"
        Dest.SERIES -> "op_rail_series"; Dest.GUIDE -> "op_rail_guide"; Dest.FAVORIS -> "op_rail_favoris"
        Dest.RECHERCHE -> "op_rail_recherche"; Dest.PARAMETRES -> "op_rail_reglages"
    }
    val railAlpha = if (live.active)
        com.leborss.app.ui.LivePreview.frac(com.leborss.app.ui.container().settings.get(railKey, "100 %")) else 1f
    Box(Modifier.fillMaxSize().background(LeBorss.colors.bg)) {
        if (live.active) {
            val ch = live.channel
            if (ch != null) {
                FullPlayer(ch)
            } else live.imageUrl?.let { url ->
                coil.compose.AsyncImage(model = url, contentDescription = null,
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    modifier = Modifier.fillMaxSize())
                // Voile uniforme pour garder le texte lisible ; l'opacité des panneaux révèle le fond
                Box(Modifier.fillMaxSize().background(LeBorss.colors.bg.copy(alpha = 0.5f)))
            }
        }
        Row(Modifier.fillMaxSize()) {
        // Barre latérale maison : toujours visible, défilable si l'écran est court
        Column(
            Modifier.width(78.dp).fillMaxHeight().background(LeBorss.colors.surface.copy(alpha = railAlpha))
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val tintLogo = com.leborss.app.ui.container().settings.bool("logo_tint", false)
            // Harmonisation = même logo 3D, teinte décalée vers l'accent (on garde le relief).
            val filter = if (tintLogo) {
                val hsv = FloatArray(3)
                android.graphics.Color.colorToHSV(LeBorss.colors.accent.toArgb(), hsv)
                androidx.compose.ui.graphics.ColorFilter.colorMatrix(hueRotation(hsv[0] - 223f))
            } else null
            Image(
                painter = painterResource(R.drawable.leborss_logo),
                contentDescription = "Le Borss",
                colorFilter = filter,
                modifier = Modifier.padding(vertical = 10.dp).height(46.dp),
            )
            Dest.entries.forEach { d ->
                RailItem(d, dest == d,
                    modifier = if (d == Dest.ACCUEIL) Modifier.focusRequester(railFocus) else Modifier) { dest = d }
            }
            Spacer(Modifier.height(8.dp))
        }
        Box(Modifier.weight(1f).fillMaxHeight()) {
            when (dest) {
                Dest.ACCUEIL -> AccueilScreen(nav)
                Dest.LIVE -> LiveScreen(nav)
                Dest.GUIDE -> GuideScreen(nav)
                Dest.FILMS -> FilmsScreen(nav)
                Dest.SERIES -> SeriesScreen(nav)
                Dest.FAVORIS -> FavorisScreen(nav)
                Dest.RECHERCHE -> RechercheScreen(nav)
                Dest.PARAMETRES -> ParametresScreen(nav)
            }
        }
        }
    }
}

@Composable
private fun RailItem(d: Dest, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val fg = if (selected) LeBorss.colors.accent else LeBorss.colors.textMuted
    Column(
        modifier.fillMaxWidth().tvFocus(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(width = 48.dp, height = 32.dp)
                .background(if (selected) LeBorss.colors.accent.copy(alpha = 0.18f) else Color.Transparent,
                    RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center,
        ) { Icon(d.icon, contentDescription = d.label, tint = fg) }
        Spacer(Modifier.height(2.dp))
        Text(d.label, color = fg, style = MaterialTheme.typography.labelMedium,
            textAlign = TextAlign.Center, maxLines = 1)
    }
}

/** Matrice de rotation de teinte (garde le relief, change la couleur). */
private fun hueRotation(deg: Float): androidx.compose.ui.graphics.ColorMatrix {
    val rad = Math.toRadians(deg.toDouble())
    val cos = kotlin.math.cos(rad).toFloat()
    val sin = kotlin.math.sin(rad).toFloat()
    val lr = 0.213f; val lg = 0.715f; val lb = 0.072f
    return androidx.compose.ui.graphics.ColorMatrix(floatArrayOf(
        lr + cos * (1 - lr) + sin * (-lr), lg + cos * (-lg) + sin * (-lg), lb + cos * (-lb) + sin * (1 - lb), 0f, 0f,
        lr + cos * (-lr) + sin * (0.143f), lg + cos * (1 - lg) + sin * (0.140f), lb + cos * (-lb) + sin * (-0.283f), 0f, 0f,
        lr + cos * (-lr) + sin * (-(1 - lr)), lg + cos * (-lg) + sin * (lg), lb + cos * (1 - lb) + sin * (lb), 0f, 0f,
        0f, 0f, 0f, 1f, 0f,
    ))
}
