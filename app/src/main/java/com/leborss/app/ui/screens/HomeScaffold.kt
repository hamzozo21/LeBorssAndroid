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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.leborss.app.R
import com.leborss.app.ui.theme.LeBorss

private enum class Dest(val label: String, val icon: ImageVector) {
    ACCUEIL("Accueil", Icons.Filled.Home),
    LIVE("Live", Icons.Filled.LiveTv),
    GUIDE("Guide", Icons.Filled.GridView),
    FILMS("Films", Icons.Filled.Movie),
    SERIES("Séries", Icons.Filled.VideoLibrary),
    FAVORIS("Favoris", Icons.Filled.Star),
    RECHERCHE("Recherche", Icons.Filled.Search),
    PARAMETRES("Réglages", Icons.Filled.Settings),
}

@Composable
fun HomeScaffold(nav: NavController) {
    var dest by rememberSaveable { mutableStateOf(Dest.ACCUEIL) }
    Row(Modifier.fillMaxSize().background(LeBorss.colors.bg)) {
        // Barre latérale maison : toujours visible, défilable si l'écran est court
        Column(
            Modifier.width(78.dp).fillMaxHeight().background(LeBorss.colors.surface)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Image(
                painter = painterResource(R.drawable.leborss_logo),
                contentDescription = "Le Borss",
                modifier = Modifier.padding(vertical = 10.dp).height(46.dp),
            )
            Dest.entries.forEach { d -> RailItem(d, dest == d) { dest = d } }
            Spacer(Modifier.height(8.dp))
        }
        Box(Modifier.weight(1f).fillMaxHeight()) {
            androidx.compose.animation.Crossfade(targetState = dest, label = "tab") { d ->
                when (d) {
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
private fun RailItem(d: Dest, selected: Boolean, onClick: () -> Unit) {
    val fg = if (selected) LeBorss.colors.accent else LeBorss.colors.textMuted
    Column(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 10.dp),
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
