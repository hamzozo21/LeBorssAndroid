package com.leborss.app.ui.screens

import androidx.compose.runtime.*
import androidx.navigation.NavController
import com.leborss.app.ui.container
import com.leborss.app.ui.nav.Routes
import kotlinx.coroutines.flow.emptyFlow

@Composable
fun SeriesScreen(nav: NavController) {
    val c = container()
    val sourceId by produceState(initialValue = null as Long?) { value = c.channelRepo.activeSource()?.id }
    val series by remember(sourceId) {
        sourceId?.let { c.channelRepo.series(it) } ?: emptyFlow()
    }.collectAsState(initial = emptyList())
    BrowseScreen(
        items = series.map { BrowseItem(it.id, it.title, it.poster, it.category) },
        loading = sourceId == null,
        emptyText = "Aucune série dans cette source",
    ) { id -> series.firstOrNull { it.id == id }?.let { nav.navigate(Routes.seriesDetail(it.seriesRef, it.title)) } }
}
