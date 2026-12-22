package com.leborss.app.ui.screens

import androidx.compose.runtime.*
import androidx.navigation.NavController
import com.leborss.app.ui.container
import com.leborss.app.ui.nav.Routes
import kotlinx.coroutines.flow.emptyFlow

@Composable
fun FilmsScreen(nav: NavController) {
    val c = container()
    val sourceId by produceState(initialValue = null as Long?) { value = c.channelRepo.activeSource()?.id }
    val movies by remember(sourceId) {
        sourceId?.let { c.channelRepo.movies(it) } ?: emptyFlow()
    }.collectAsState(initial = emptyList())
    BrowseScreen(
        items = movies.map { BrowseItem(it.id, it.title, it.poster, it.category) },
        loading = sourceId == null,
        emptyText = "Aucun film dans cette source",
    ) { id -> movies.firstOrNull { it.id == id }?.let { nav.navigate(Routes.player(it.streamUrl, it.title)) } }
}
