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
    LIVE("Live", Icons.Filled.LiveTv),
    FILMS("Films", Icons.Filled.Movie),
    SERIES("Séries", Icons.Filled.Tv),
}

@Composable
fun HomeScaffold(nav: NavController) {
    var tab by remember { mutableStateOf(Tab.LIVE) }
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
                Tab.LIVE -> LiveScreen(nav)
                Tab.FILMS -> FilmsScreen(nav)
                Tab.SERIES -> SeriesScreen(nav)
            }
        }
    }
}

@Composable
private fun BrandHeader() {
    Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 6.dp)) {
        Text("Le Borss", style = MaterialTheme.typography.headlineSmall,
            color = LeBorss.colors.accent, fontWeight = FontWeight.Bold)
        Text("Votre univers IPTV", style = MaterialTheme.typography.labelMedium,
            color = LeBorss.colors.textMuted)
    }
}
