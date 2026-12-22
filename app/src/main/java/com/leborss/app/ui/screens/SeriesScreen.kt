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
    PosterGrid("Séries", series.map { PosterItem(it.id, it.title, it.poster) }) { p ->
        series.firstOrNull { it.id == p.id }?.let { nav.navigate(Routes.seriesDetail(it.seriesRef, it.title)) }
    }
}
