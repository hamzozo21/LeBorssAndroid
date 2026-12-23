package com.leborss.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.leborss.app.data.xtream.XtreamClient
import com.leborss.app.ui.container
import com.leborss.app.ui.nav.Routes
import com.leborss.app.ui.theme.LeBorss

@Composable
fun SeriesDetailScreen(nav: NavController, seriesRef: Long, title: String) {
    val c = container()
    var details by remember { mutableStateOf<XtreamClient.SeriesDetails?>(null) }
    var season by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(seriesRef) {
        details = runCatching { c.channelRepo.seriesDetails(seriesRef) }
            .getOrDefault(XtreamClient.SeriesDetails(null, emptyList()))
    }
    val d = details
    if (d == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = LeBorss.colors.accent)
        }
        return
    }
    val meta = d.meta
    val seasons = d.episodes.map { it.season }.distinct().sortedBy { it.toIntOrNull() ?: 0 }
    val curSeason = season ?: seasons.firstOrNull()
    val eps = d.episodes.filter { it.season == curSeason }

    val appear = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(Unit) { appear.animateTo(1f, androidx.compose.animation.core.tween(260)) }
    LazyColumn(Modifier.fillMaxSize().graphicsLayer { alpha = appear.value; translationY = (1f - appear.value) * 40f }) {
        item {
            Box(Modifier.fillMaxWidth().height(240.dp)) {
                AsyncImage(model = meta?.backdrop, contentDescription = title,
                    contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                Box(Modifier.fillMaxSize().background(
                    Brush.verticalGradient(listOf(Color.Transparent, LeBorss.colors.bg))))
                Column(Modifier.align(Alignment.BottomStart).padding(16.dp)) {
                    Text(title, style = MaterialTheme.typography.headlineSmall, color = LeBorss.colors.text, maxLines = 2)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        meta?.rating?.takeIf { it.isNotBlank() }?.let { Chip("★ $it") }
                        meta?.year?.takeIf { it.isNotBlank() }?.let { Chip(it) }
                        meta?.genre?.takeIf { it.isNotBlank() }?.let { Chip(it.take(22)) }
                    }
                }
            }
        }
        meta?.plot?.takeIf { it.isNotBlank() }?.let {
            item {
                Text(it, style = MaterialTheme.typography.bodyMedium, color = LeBorss.colors.textMuted,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
            }
        }
        meta?.cast?.takeIf { it.isNotBlank() }?.let {
            item {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                    Text("Avec", style = MaterialTheme.typography.labelMedium, color = LeBorss.colors.textMuted)
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = LeBorss.colors.text)
                }
            }
        }
        meta?.director?.takeIf { it.isNotBlank() }?.let {
            item {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                    Text("Réalisation", style = MaterialTheme.typography.labelMedium, color = LeBorss.colors.textMuted)
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = LeBorss.colors.text)
                }
            }
        }
        if (seasons.size > 1) {
            item {
                Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    seasons.forEach { s ->
                        val sel = s == curSeason
                        Surface(color = if (sel) LeBorss.colors.accent else LeBorss.colors.surface2,
                            shape = MaterialTheme.shapes.small, modifier = Modifier.clickable { season = s }) {
                            Text("Saison $s", color = if (sel) LeBorss.colors.onAccent else LeBorss.colors.textMuted,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
                        }
                    }
                }
            }
        }
        items(eps.size) { i ->
            val e = eps[i]
            Column(Modifier.fillMaxWidth().clickable { nav.navigate(Routes.player(e.url, e.title)) }
                .padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text(e.title, style = MaterialTheme.typography.bodyLarge, color = LeBorss.colors.text)
            }
            Divider(color = LeBorss.colors.border, thickness = 0.5.dp)
        }
    }
}

@Composable
private fun Chip(text: String) {
    Surface(color = LeBorss.colors.surface2, shape = MaterialTheme.shapes.small) {
        Text(text, color = LeBorss.colors.text, style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
    }
}
