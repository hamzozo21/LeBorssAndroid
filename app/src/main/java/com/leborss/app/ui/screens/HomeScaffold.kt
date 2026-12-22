package com.leborss.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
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
    var dest by remember { mutableStateOf(Dest.ACCUEIL) }
    Row(Modifier.fillMaxSize()) {
        NavigationRail(
            containerColor = LeBorss.colors.surface,
            header = {
                Image(
                    painter = painterResource(R.drawable.leborss_logo),
                    contentDescription = "Le Borss",
                    modifier = Modifier.padding(vertical = 10.dp).height(34.dp),
                )
            },
        ) {
            Dest.entries.forEach { d ->
                NavigationRailItem(
                    selected = dest == d,
                    onClick = { dest = d },
                    icon = { Icon(d.icon, contentDescription = d.label) },
                    label = { Text(d.label, style = MaterialTheme.typography.labelMedium) },
                    colors = NavigationRailItemDefaults.colors(
                        selectedIconColor = LeBorss.colors.onAccent,
                        indicatorColor = LeBorss.colors.accent,
                        unselectedIconColor = LeBorss.colors.textMuted,
                        selectedTextColor = LeBorss.colors.accent,
                        unselectedTextColor = LeBorss.colors.textMuted,
                    ),
                )
            }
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
