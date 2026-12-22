package com.leborss.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.leborss.app.ui.theme.LeBorss

private enum class Tab(val label: String, val icon: ImageVector) {
    ACCUEIL("Accueil", Icons.Filled.Home),
    LIVE("Live", Icons.Filled.LiveTv),
    FILMS("Films", Icons.Filled.Movie),
    SERIES("Séries", Icons.Filled.Tv),
}

@Composable
fun HomeScaffold(nav: NavController) {
    var tab by remember { mutableStateOf(Tab.ACCUEIL) }
    Scaffold(
        containerColor = LeBorss.colors.bg,
        topBar = { BrandHeader() },
        bottomBar = {
            NavigationBar(containerColor = LeBorss.colors.surface) {
                Tab.entries.forEach { t ->
                    NavigationBarItem(
                        selected = tab == t,
                        onClick = { tab = t },
                        icon = { Icon(t.icon, contentDescription = t.label) },
                        label = { Text(t.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = LeBorss.colors.onAccent,
                            indicatorColor = LeBorss.colors.accent,
                            unselectedIconColor = LeBorss.colors.textMuted,
                            selectedTextColor = LeBorss.colors.accent,
                            unselectedTextColor = LeBorss.colors.textMuted,
                        ),
                    )
                }
            }
        },
    ) { pad ->
        Box(Modifier.padding(pad)) {
            when (tab) {
                Tab.ACCUEIL -> AccueilScreen(nav)
                Tab.LIVE -> LiveScreen(nav)
                Tab.FILMS -> FilmsScreen(nav)
                Tab.SERIES -> SeriesScreen(nav)
            }
        }
    }
}

@Composable
private fun BrandHeader() {
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        androidx.compose.foundation.Image(
            painter = androidx.compose.ui.res.painterResource(com.leborss.app.R.drawable.leborss_logo),
            contentDescription = "Le Borss",
            modifier = Modifier.height(40.dp),
        )
    }
}
