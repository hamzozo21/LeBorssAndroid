package com.leborss.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.leborss.app.ui.container
import com.leborss.app.ui.nav.Routes
import com.leborss.app.ui.theme.LeBorss
import kotlinx.coroutines.flow.emptyFlow

@Composable
fun AccueilScreen(nav: NavController) {
    val c = container()
    val sourceId by produceState(initialValue = null as Long?) { value = c.channelRepo.activeSource()?.id }
    val movies by remember(sourceId) {
        sourceId?.let { c.channelRepo.movies(it) } ?: emptyFlow()
    }.collectAsState(initial = emptyList())
    val series by remember(sourceId) {
        sourceId?.let { c.channelRepo.series(it) } ?: emptyFlow()
    }.collectAsState(initial = emptyList())

    val movieItems = movies.map { BrowseItem(it.id, it.title, it.poster, it.category) }
    val seriesItems = series.map { BrowseItem(it.id, it.title, it.poster, it.category) }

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
    val openMovie: (Long) -> Unit = { id ->
        movies.firstOrNull { it.id == id }?.let { nav.navigate(Routes.player(it.streamUrl, it.title)) }
    }
    val openSeries: (Long) -> Unit = { id ->
        series.firstOrNull { it.id == id }?.let { nav.navigate(Routes.seriesDetail(it.seriesRef, it.title)) }
    }
    val heroIsMovie = movieItems.isNotEmpty()

    LazyColumn(Modifier.fillMaxSize()) {
        item { HeroBanner(hero) { if (heroIsMovie) openMovie(hero.id) else openSeries(hero.id) } }
        if (movieItems.isNotEmpty()) {
            item { NumberedRail("Top films de la semaine", movieItems.take(10), openMovie) }
        }
        if (seriesItems.isNotEmpty()) {
            item { NumberedRail("Top séries de la semaine", seriesItems.take(10), openSeries) }
        }
        if (movieItems.isNotEmpty()) {
            item { PosterRail("Récemment ajouté", movieItems.takeLast(20).reversed(), openMovie) }
        }
        if (seriesItems.isNotEmpty()) {
            item { PosterRail("Séries", seriesItems.take(30), openSeries) }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}
