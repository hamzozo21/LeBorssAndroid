package com.leborss.app.ui.screens

import androidx.compose.runtime.*
import androidx.navigation.NavController
import com.leborss.app.ui.container
import com.leborss.app.ui.nav.Routes
import kotlinx.coroutines.flow.emptyFlow

@Composable
fun SeriesScreen(nav: NavController) {
    val c = container()
    val sourceId by produceState(initialValue = com.leborss.app.ui.HomeCache.sourceId) { value = c.channelRepo.activeSource()?.id?.also { com.leborss.app.ui.HomeCache.sourceId = it } }
    var cat by remember { mutableStateOf<String?>(null) }
    val categories by remember(sourceId) {
        sourceId?.let { c.channelRepo.seriesCategories(it) } ?: emptyFlow()
    }.collectAsState(initial = emptyList())
    val series by remember(sourceId, cat) {
        val sid = sourceId
        when {
            sid == null -> emptyFlow()
            cat == null -> c.channelRepo.seriesRecent(sid)
            else -> c.channelRepo.seriesByCategory(sid, cat!!)
        }
    }.collectAsState(initial = emptyList())
    CatalogLayout("Séries", categories, cat, { cat = it },
        series.map { BrowseItem(it.id, it.title, it.poster, it.category, it.rating) }) { id ->
        series.firstOrNull { it.id == id }?.let { nav.navigate(Routes.seriesDetail(it.seriesRef, it.title)) }
    }
}
