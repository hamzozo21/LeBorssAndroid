package com.leborss.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.leborss.app.data.db.WatchHistoryEntity
import com.leborss.app.ui.HomeCache
import com.leborss.app.ui.tvFocus
import com.leborss.app.ui.container
import com.leborss.app.ui.nav.Routes
import com.leborss.app.ui.theme.LeBorss
import kotlinx.coroutines.flow.emptyFlow

@Composable
fun AccueilScreen(nav: NavController) {
    val c = container()
    val sourceId by produceState(initialValue = com.leborss.app.ui.HomeCache.sourceId) { value = c.channelRepo.activeSource()?.id?.also { com.leborss.app.ui.HomeCache.sourceId = it } }
    val movies by remember(sourceId) {
        sourceId?.let { c.channelRepo.movies(it) } ?: emptyFlow()
    }.collectAsState(initial = HomeCache.movies)
    val series by remember(sourceId) {
        sourceId?.let { c.channelRepo.series(it) } ?: emptyFlow()
    }.collectAsState(initial = HomeCache.series)
    LaunchedEffect(movies) { if (movies.isNotEmpty()) HomeCache.movies = movies }
    LaunchedEffect(series) { if (series.isNotEmpty()) HomeCache.series = series }

    val history by c.channelRepo.history().collectAsState(initial = emptyList())
    val kids = c.settings.bool("kids_mode", false)
    fun ok(cat: String?, title: String) = !kids || (!com.leborss.app.ui.Kids.adult(cat) && !com.leborss.app.ui.Kids.adult(title))
    val movieItems = movies.filter { it.title.isNotBlank() && ok(it.category, it.title) }.map { BrowseItem(it.id, it.title, it.poster, it.category, it.rating) }
    val seriesItems = series.filter { it.title.isNotBlank() && ok(it.category, it.title) }.map { BrowseItem(it.id, it.title, it.poster, it.category, it.rating) }

    if (sourceId == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = LeBorss.colors.accent)
        }
        return
    }
    if (movieItems.isEmpty() && seriesItems.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Ajoutez une source pour voir votre contenu",
                color = LeBorss.colors.textMuted, style = MaterialTheme.typography.bodyMedium)
        }
        return
    }

    val hero = movieItems.firstOrNull() ?: seriesItems.first()
    val openMovie: (Long) -> Unit = { id -> nav.navigate(Routes.movieDetail(id)) }
    val openSeries: (Long) -> Unit = { id ->
        series.firstOrNull { it.id == id }?.let { nav.navigate(Routes.seriesDetail(it.seriesRef, it.title)) }
    }
    val heroIsMovie = movieItems.isNotEmpty()

    PageBackdrop("op_accueil", hero.poster) {
      LazyColumn(Modifier.fillMaxSize()) {
        item { HeroBanner(hero) { if (heroIsMovie) openMovie(hero.id) else openSeries(hero.id) } }
        if (history.isNotEmpty()) {
            item { ContinueRow(history) { h -> nav.navigate(Routes.player(h.url, h.title)) } }
        }
        if (movieItems.isNotEmpty()) {
            item { NumberedRail("Top films de la semaine", movieItems.take(10), openMovie) }
        }
        if (seriesItems.isNotEmpty()) {
            item { NumberedRail("Top séries de la semaine", seriesItems.take(10), openSeries) }
        }
        if (movieItems.isNotEmpty()) {
            item { PosterRail("Films récemment ajoutés", movieItems.takeLast(20).reversed(), openMovie) }
        }
        if (seriesItems.isNotEmpty()) {
            item { PosterRail("Séries récemment ajoutées", seriesItems.takeLast(20).reversed(), openSeries) }
        }
        item { Spacer(Modifier.height(16.dp)) }
      }
    }
}

@Composable
private fun ContinueRow(items: List<WatchHistoryEntity>, onOpen: (WatchHistoryEntity) -> Unit) {
    Column {
        Text("Continuer à regarder", style = MaterialTheme.typography.titleLarge, color = LeBorss.colors.text,
            modifier = Modifier.padding(start = 16.dp, top = 18.dp, bottom = 8.dp))
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(items, key = { it.url }) { h ->
                Box(Modifier.width(180.dp).height(104.dp).clip(RoundedCornerShape(10.dp)).tvFocus(RoundedCornerShape(10.dp)).clickable { onOpen(h) }) {
                    if (!h.poster.isNullOrBlank()) {
                        AsyncImage(model = h.poster, contentDescription = h.title,
                            contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    } else {
                        Box(Modifier.fillMaxSize().background(
                            Brush.linearGradient(listOf(LeBorss.colors.surface2, LeBorss.colors.surface))))
                    }
                    Box(Modifier.fillMaxSize().background(
                        Brush.verticalGradient(listOf(androidx.compose.ui.graphics.Color.Transparent, LeBorss.colors.bg))))
                    Icon(Icons.Filled.PlayArrow, null, tint = LeBorss.colors.onAccent,
                        modifier = Modifier.align(Alignment.Center).size(40.dp)
                            .background(LeBorss.colors.accent.copy(alpha = 0.85f), RoundedCornerShape(50)).padding(6.dp))
                    Text(h.title, color = LeBorss.colors.text, style = MaterialTheme.typography.labelMedium,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.align(Alignment.BottomStart).padding(start = 8.dp, end = 8.dp, bottom = 10.dp))
                    // Barre de progression (reprise)
                    if (h.duration > 0 && h.position > 0) {
                        val ratio = (h.position.toFloat() / h.duration).coerceIn(0f, 1f)
                        Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(3.dp)
                            .background(LeBorss.colors.text.copy(alpha = 0.25f))) {
                            Box(Modifier.fillMaxWidth(ratio).fillMaxHeight().background(LeBorss.colors.accent))
                        }
                    }
                }
            }
        }
    }
}
