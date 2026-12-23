package com.leborss.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.compose.ui.draw.blur
import coil.compose.AsyncImage
import com.leborss.app.data.MovieMeta
import com.leborss.app.data.db.MovieEntity
import com.leborss.app.ui.container
import kotlinx.coroutines.launch
import com.leborss.app.ui.nav.Routes
import com.leborss.app.ui.theme.LeBorss
import com.leborss.app.ui.tvFocus
import kotlinx.coroutines.flow.emptyFlow

@Composable
fun MovieDetailScreen(nav: NavController, movieId: Long) {
    val c = container()
    val scope = rememberCoroutineScope()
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

    val play = {
        scope.launch { runCatching { c.channelRepo.recordPlay(m.streamUrl, m.title, m.poster) } }
        nav.navigate(Routes.player(m.streamUrl, m.title))
    }

    val appear = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(Unit) { appear.animateTo(1f, androidx.compose.animation.core.tween(260)) }

    // Fond : backdrop fourni, sinon affiche, sinon image de secours (Cinemeta).
    val backdrop by produceState<String?>(initialValue = m.poster, m.title, meta?.backdrop) {
        value = meta?.backdrop ?: m.poster
            ?: runCatching { c.channelRepo.extBackdrop(m.title, false) }.getOrNull()
    }
    BoxWithConstraints(Modifier.fillMaxSize().background(LeBorss.colors.bg).graphicsLayer { alpha = appear.value }) {
        val wide = maxWidth >= 620.dp
        AsyncImage(model = backdrop, contentDescription = m.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().blur(30.dp))
        Box(Modifier.fillMaxSize().background(LeBorss.colors.bg.copy(alpha = 0.72f)))
        Box(Modifier.fillMaxSize().background(
            Brush.horizontalGradient(0f to LeBorss.colors.bg, 0.55f to LeBorss.colors.bg.copy(alpha = 0.6f), 1f to Color.Transparent)))

        val cast = meta?.cast?.split(",")?.map { it.trim() }?.filter { it.isNotBlank() }?.take(12) ?: emptyList()

        if (wide) {
            Row(Modifier.fillMaxSize().padding(start = 28.dp, end = 20.dp, top = 28.dp, bottom = 16.dp)) {
                Column(Modifier.weight(0.48f).fillMaxHeight().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.Center) {
                    MovieInfo(m, meta, onPlay = { play() })
                }
                Spacer(Modifier.width(24.dp))
                Column(Modifier.weight(0.52f).fillMaxHeight().verticalScroll(rememberScrollState())) {
                    Spacer(Modifier.height(8.dp))
                    if (cast.isNotEmpty()) {
                        Text("Distribution", style = MaterialTheme.typography.titleMedium,
                            color = LeBorss.colors.text, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(12.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            items(cast) { CastCircle(it) }
                        }
                    }
                }
            }
        } else {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                Spacer(Modifier.height(130.dp))
                Column(Modifier.padding(horizontal = 16.dp)) { MovieInfo(m, meta, onPlay = { play() }) }
                if (cast.isNotEmpty()) {
                    Spacer(Modifier.height(16.dp))
                    Text("Distribution", style = MaterialTheme.typography.titleMedium, color = LeBorss.colors.text,
                        fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 16.dp))
                    Spacer(Modifier.height(10.dp))
                    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        items(cast) { CastCircle(it) }
                    }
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
    }
}

@Composable
private fun MovieInfo(m: MovieEntity, meta: MovieMeta?, onPlay: () -> Unit) {
    var fav by remember { mutableStateOf(false) }
    Text(m.title, style = MaterialTheme.typography.headlineMedium, color = LeBorss.colors.text,
        fontWeight = FontWeight.Bold, maxLines = 3, overflow = TextOverflow.Ellipsis)
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        meta?.year?.takeIf { it.isNotBlank() }?.let { Chip(it) }
        meta?.genre?.takeIf { it.isNotBlank() }?.let { Chip(it.take(22)) }
        meta?.duration?.takeIf { it.isNotBlank() }?.let { Chip(it) }
        meta?.rating?.takeIf { it.isNotBlank() }?.let { Chip("★ $it") }
    }
    Spacer(Modifier.height(14.dp))
    meta?.plot?.takeIf { it.isNotBlank() }?.let {
        Text(it, style = MaterialTheme.typography.bodyMedium, color = LeBorss.colors.text,
            maxLines = 6, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(12.dp))
    }
    meta?.director?.takeIf { it.isNotBlank() }?.let {
        Text("Réalisation : $it", style = MaterialTheme.typography.bodySmall, color = LeBorss.colors.textMuted)
        Spacer(Modifier.height(16.dp))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Button(onClick = onPlay,
            colors = ButtonDefaults.buttonColors(containerColor = LeBorss.colors.accent, contentColor = LeBorss.colors.onAccent),
            modifier = Modifier.tvFocus(MaterialTheme.shapes.small)) {
            Icon(Icons.Filled.PlayArrow, null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(6.dp))
            Text("Regarder", fontWeight = FontWeight.SemiBold)
        }
        OutlinedButton(onClick = { fav = !fav },
            colors = ButtonDefaults.outlinedButtonColors(contentColor = LeBorss.colors.text),
            modifier = Modifier.tvFocus(MaterialTheme.shapes.small)) {
            Icon(if (fav) Icons.Filled.Star else Icons.Outlined.StarBorder, null, modifier = Modifier.size(18.dp),
                tint = if (fav) LeBorss.colors.accent else LeBorss.colors.text)
            Spacer(Modifier.width(6.dp))
            Text("Favori")
        }
    }
}

@Composable
private fun CastCircle(name: String) {
    val initials = name.split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(72.dp)) {
        Box(Modifier.size(58.dp).clip(CircleShape).background(LeBorss.colors.surface2),
            contentAlignment = Alignment.Center) {
            Text(initials, style = MaterialTheme.typography.titleMedium, color = LeBorss.colors.text)
        }
        Spacer(Modifier.height(6.dp))
        Text(name, style = MaterialTheme.typography.labelSmall, color = LeBorss.colors.textMuted,
            maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
    }
}

@Composable
private fun Chip(text: String) {
    Surface(color = LeBorss.colors.surface2, shape = MaterialTheme.shapes.small) {
        Text(text, color = LeBorss.colors.text, style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
    }
}
