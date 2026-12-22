package com.leborss.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.leborss.app.data.xtream.XtreamClient
import com.leborss.app.ui.container
import com.leborss.app.ui.nav.Routes
import com.leborss.app.ui.theme.LeBorss

@Composable
fun SeriesDetailScreen(nav: NavController, seriesRef: Long, title: String) {
    val c = container()
    var episodes by remember { mutableStateOf<List<XtreamClient.EpisodeRef>?>(null) }
    LaunchedEffect(seriesRef) {
        episodes = runCatching { c.channelRepo.seriesEpisodes(seriesRef) }.getOrDefault(emptyList())
    }
    Column(Modifier.fillMaxSize()) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = LeBorss.colors.text,
            modifier = Modifier.padding(16.dp))
        when (val eps = episodes) {
            null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = LeBorss.colors.accent)
            }
            else -> LazyColumn(Modifier.fillMaxSize()) {
                items(eps) { e ->
                    Column(Modifier.fillMaxWidth()
                        .clickable { nav.navigate(Routes.player(e.url, e.title)) }
                        .padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Text("Saison ${e.season}", style = MaterialTheme.typography.labelMedium, color = LeBorss.colors.textMuted)
                        Text(e.title, style = MaterialTheme.typography.bodyLarge, color = LeBorss.colors.text)
                    }
                }
            }
        }
    }
}
