package com.leborss.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.compose.ui.draw.blur
import coil.compose.AsyncImage
import com.leborss.app.data.xtream.XtreamClient
import com.leborss.app.ui.container
import com.leborss.app.ui.nav.Routes
import com.leborss.app.ui.theme.LeBorss
import com.leborss.app.ui.tvFocus

@Composable
fun SeriesDetailScreen(nav: NavController, seriesRef: Long, title: String) {
    val c = container()
    var details by remember { mutableStateOf<XtreamClient.SeriesDetails?>(null) }
    var season by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(seriesRef, title) {
        details = if (seriesRef != 0L) {
            runCatching { c.channelRepo.seriesDetails(seriesRef) }
                .getOrDefault(XtreamClient.SeriesDetails(null, emptyList()))
        } else {
            // Série M3U : on regroupe tous les épisodes partageant le même titre de base.
            val src = c.channelRepo.activeSource()
            val rows = src?.let { runCatching { c.channelRepo.seriesAll(it.id) }.getOrNull() } ?: emptyList()
            val mine = rows.filter {
                !it.streamUrl.isNullOrBlank() && com.leborss.app.ui.SeriesKey.base(it.title).equals(title, true)
            }
            val eps = mine.mapNotNull { row ->
                val url = row.streamUrl ?: return@mapNotNull null
                val (s, n) = com.leborss.app.ui.SeriesKey.seasonEpisode(row.title)
                XtreamClient.EpisodeRef(title = row.title, url = url, season = s.toString(), num = n)
            }.sortedWith(compareBy({ it.season.toIntOrNull() ?: 0 }, { it.num ?: Int.MAX_VALUE }))
            // Enrichissement (synopsis, fond, casting) via Cinemeta
            val ext = runCatching { c.channelRepo.seriesExtMeta(title) }.getOrNull()
            val meta = XtreamClient.SeriesMeta(
                plot = ext?.plot, cast = ext?.cast, genre = ext?.genre, director = ext?.director,
                year = ext?.year, backdrop = ext?.backdrop ?: mine.firstOrNull()?.poster, rating = null,
            )
            XtreamClient.SeriesDetails(meta, eps)
        }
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
        .sortedBy { it.num ?: Int.MAX_VALUE }
    val firstEp = eps.firstOrNull()
    // Épisode à reprendre (dernier commencé, toutes saisons confondues).
    val resumeEp by produceState<XtreamClient.EpisodeRef?>(initialValue = null, d.episodes) {
        val urls = d.episodes.map { it.url }
        val h = runCatching { c.channelRepo.lastInProgress(urls) }.getOrNull()
        value = h?.let { hist -> d.episodes.firstOrNull { it.url == hist.url } }
    }

    // Fond : backdrop fourni, sinon image de secours (Cinemeta).
    val backdrop by produceState<String?>(initialValue = meta?.backdrop, meta?.backdrop, title) {
        value = meta?.backdrop ?: runCatching { c.channelRepo.extBackdrop(title, true) }.getOrNull()
    }

    val appear = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(Unit) { appear.animateTo(1f, androidx.compose.animation.core.tween(260)) }

    BoxWithConstraints(
        Modifier.fillMaxSize().background(LeBorss.colors.bg)
            .graphicsLayer { alpha = appear.value }
    ) {
        val wide = maxWidth >= 620.dp
        // Fond plein écran assombri
        AsyncImage(model = backdrop, contentDescription = title,
            contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().blur(30.dp))
        Box(Modifier.fillMaxSize().background(LeBorss.colors.bg.copy(alpha = 0.72f)))
        Box(Modifier.fillMaxSize().background(
            Brush.horizontalGradient(0f to LeBorss.colors.bg, 0.55f to LeBorss.colors.bg.copy(alpha = 0.6f), 1f to Color.Transparent)))

        if (wide) {
            Row(Modifier.fillMaxSize().padding(start = 28.dp, end = 20.dp, top = 24.dp, bottom = 16.dp)) {
                // Colonne gauche : infos
                Column(Modifier.weight(0.44f).fillMaxHeight().verticalScroll(rememberScrollState())) {
                    SeriesInfo(title, meta, firstEp, resumeEp,
                        onResume = { resumeEp?.let { nav.navigate(Routes.player(it.url, it.title)) } },
                        onPlay = { firstEp?.let { nav.navigate(Routes.player(it.url, it.title)) } })
                }
                Spacer(Modifier.width(24.dp))
                // Colonne droite : saisons + épisodes
                Column(Modifier.weight(0.56f).fillMaxHeight()) {
                    SeasonTabs(seasons, curSeason) { season = it }
                    Spacer(Modifier.height(8.dp))
                    LazyColumn(Modifier.fillMaxSize()) {
                        items(eps, key = { it.url }) { e ->
                            EpisodeRow(e) { nav.navigate(Routes.player(e.url, e.title)) }
                        }
                    }
                }
            }
        } else {
            // Portrait : une colonne
            LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                item { Spacer(Modifier.height(140.dp)) }
                item {
                    SeriesInfo(title, meta, firstEp, resumeEp,
                        onResume = { resumeEp?.let { nav.navigate(Routes.player(it.url, it.title)) } },
                        onPlay = { firstEp?.let { nav.navigate(Routes.player(it.url, it.title)) } })
                }
                item { SeasonTabs(seasons, curSeason) { season = it } }
                items(eps, key = { it.url }) { e ->
                    EpisodeRow(e) { nav.navigate(Routes.player(e.url, e.title)) }
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }
}

@Composable
private fun SeriesInfo(
    title: String, meta: XtreamClient.SeriesMeta?, firstEp: XtreamClient.EpisodeRef?,
    resumeEp: XtreamClient.EpisodeRef?, onResume: () -> Unit, onPlay: () -> Unit,
) {
    var fav by remember { mutableStateOf(false) }
    Text(title, style = MaterialTheme.typography.headlineMedium, color = LeBorss.colors.text,
        fontWeight = FontWeight.Bold, maxLines = 3, overflow = TextOverflow.Ellipsis)
    Spacer(Modifier.height(8.dp))
    val line = buildList {
        meta?.year?.takeIf { it.isNotBlank() }?.let { add(it) }
        meta?.rating?.takeIf { it.isNotBlank() }?.let { add("★ $it") }
        meta?.genre?.takeIf { it.isNotBlank() }?.let { add(it) }
    }.joinToString("  ·  ")
    if (line.isNotBlank())
        Text(line, style = MaterialTheme.typography.bodyMedium, color = LeBorss.colors.textMuted)
    Spacer(Modifier.height(12.dp))
    meta?.plot?.takeIf { it.isNotBlank() }?.let {
        Text(it, style = MaterialTheme.typography.bodyMedium, color = LeBorss.colors.text,
            maxLines = 6, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(12.dp))
    }
    meta?.director?.takeIf { it.isNotBlank() }?.let {
        Text("Réalisation : $it", style = MaterialTheme.typography.bodySmall, color = LeBorss.colors.textMuted)
        Spacer(Modifier.height(4.dp))
    }
    meta?.cast?.takeIf { it.isNotBlank() }?.let {
        Text("Avec : $it", style = MaterialTheme.typography.bodySmall, color = LeBorss.colors.textMuted,
            maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
    Spacer(Modifier.height(16.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        if (resumeEp != null) {
            Button(onClick = onResume,
                colors = ButtonDefaults.buttonColors(containerColor = LeBorss.colors.accent, contentColor = LeBorss.colors.onAccent),
                modifier = Modifier.tvFocus(MaterialTheme.shapes.small)) {
                Icon(Icons.Filled.PlayArrow, null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
                Text("Reprendre S${resumeEp.season} · É${resumeEp.num ?: 1}", fontWeight = FontWeight.SemiBold)
            }
        }
        val playIsPrimary = resumeEp == null
        Button(onClick = onPlay, enabled = firstEp != null,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (playIsPrimary) LeBorss.colors.accent else LeBorss.colors.surface2,
                contentColor = if (playIsPrimary) LeBorss.colors.onAccent else LeBorss.colors.text),
            modifier = Modifier.tvFocus(MaterialTheme.shapes.small)) {
            Icon(Icons.Filled.PlayArrow, null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(6.dp))
            Text(firstEp?.let { "Lire S${it.season} · É${it.num ?: 1}" } ?: "Lire",
                fontWeight = FontWeight.SemiBold)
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
private fun SeasonTabs(seasons: List<String>, current: String?, onSelect: (String) -> Unit) {
    if (seasons.size <= 1) return
    Row(Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        seasons.forEach { s ->
            val sel = s == current
            Surface(
                color = if (sel) LeBorss.colors.surface2 else Color.Transparent,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.tvFocus(MaterialTheme.shapes.small).clickable { onSelect(s) },
            ) {
                Text("Saison $s", color = if (sel) LeBorss.colors.accent else LeBorss.colors.textMuted,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp))
            }
        }
    }
}

@Composable
private fun EpisodeRow(e: XtreamClient.EpisodeRef, onPlay: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().tvFocus(MaterialTheme.shapes.small).clickable(onClick = onPlay)
            .padding(horizontal = 6.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("${e.num ?: ""}", style = MaterialTheme.typography.titleMedium, color = LeBorss.colors.textMuted,
            modifier = Modifier.width(40.dp))
        Column(Modifier.weight(1f)) {
            Text(e.title, style = MaterialTheme.typography.bodyLarge, color = LeBorss.colors.text,
                fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            e.plot?.takeIf { it.isNotBlank() }?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = LeBorss.colors.textMuted,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        e.duration?.takeIf { it.isNotBlank() }?.let {
            Spacer(Modifier.width(10.dp))
            Text(it, style = MaterialTheme.typography.labelMedium, color = LeBorss.colors.textMuted)
        }
    }
}
