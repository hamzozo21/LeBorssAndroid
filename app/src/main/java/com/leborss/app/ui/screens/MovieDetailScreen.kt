package com.leborss.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.leborss.app.data.MovieMeta
import com.leborss.app.data.db.MovieEntity
import com.leborss.app.ui.container
import kotlinx.coroutines.launch
import com.leborss.app.ui.nav.Routes
import com.leborss.app.ui.theme.LeBorss
import kotlinx.coroutines.flow.emptyFlow

@Composable
fun MovieDetailScreen(nav: NavController, movieId: Long) {
    val c = container()
    val movie by produceState<MovieEntity?>(initialValue = null, movieId) { value = c.channelRepo.getMovie(movieId) }
    val meta by produceState<MovieMeta?>(initialValue = null, movie) {
        value = movie?.let { runCatching { c.channelRepo.movieMeta(it) }.getOrNull() }
    }
    val m = movie ?: run {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = LeBorss.colors.accent) }
        return
    }
    val sourceId = m.sourceId
    val similar by remember(sourceId, m.category) {
        if (m.category == null) emptyFlow() else c.channelRepo.moviesByCategory(sourceId, m.category!!)
    }.collectAsState(initial = emptyList())

    val appear = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(Unit) { appear.animateTo(1f, androidx.compose.animation.core.tween(260)) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).graphicsLayer { alpha = appear.value; translationY = (1f - appear.value) * 40f }) {
        Box(Modifier.fillMaxWidth().height(260.dp)) {
            AsyncImage(model = meta?.backdrop ?: m.poster, contentDescription = m.title,
                contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            Box(Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(Color.Transparent, LeBorss.colors.bg))))
            Column(Modifier.align(Alignment.BottomStart).padding(16.dp)) {
                Text(m.title, style = MaterialTheme.typography.headlineSmall, color = LeBorss.colors.text)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    meta?.rating?.takeIf { it.isNotBlank() }?.let { Chip("★ $it") }
                    meta?.year?.takeIf { it.isNotBlank() }?.let { Chip(it) }
                    meta?.duration?.takeIf { it.isNotBlank() }?.let { Chip(it) }
                    meta?.genre?.takeIf { it.isNotBlank() }?.let { Chip(it) }
                    m.category?.let { Chip(it) }
                }
            }
        }
        val scope = rememberCoroutineScope()
        Button(onClick = {
            scope.launch { runCatching { c.channelRepo.recordPlay(m.streamUrl, m.title, m.poster) } }
            nav.navigate(Routes.player(m.streamUrl, m.title))
        },
            colors = ButtonDefaults.buttonColors(containerColor = LeBorss.colors.accent, contentColor = LeBorss.colors.onAccent),
            modifier = Modifier.padding(16.dp)) { Text("Regarder") }
        meta?.plot?.takeIf { it.isNotBlank() }?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, color = LeBorss.colors.textMuted,
                modifier = Modifier.padding(horizontal = 16.dp))
        }
        if (similar.size > 1) {
            PosterRail("Contenu similaire",
                similar.filter { it.id != m.id }.map { BrowseItem(it.id, it.title, it.poster, it.category, it.rating) }) { id ->
                nav.navigate(Routes.movieDetail(id))
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun Chip(text: String) {
    Surface(color = LeBorss.colors.surface2, shape = MaterialTheme.shapes.small) {
        Text(text, color = LeBorss.colors.text, style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
    }
}
