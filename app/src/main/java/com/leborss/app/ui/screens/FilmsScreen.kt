package com.leborss.app.ui.screens

import androidx.compose.runtime.*
import androidx.navigation.NavController
import com.leborss.app.ui.container
import com.leborss.app.ui.nav.Routes
import kotlinx.coroutines.flow.emptyFlow

@Composable
fun FilmsScreen(nav: NavController) {
    val c = container()
    val sourceId by produceState(initialValue = com.leborss.app.ui.HomeCache.sourceId) { value = c.channelRepo.activeSource()?.id?.also { com.leborss.app.ui.HomeCache.sourceId = it } }
    var cat by remember { mutableStateOf<String?>(null) }
    val categories by remember(sourceId) {
        sourceId?.let { c.channelRepo.movieCategories(it) } ?: emptyFlow()
    }.collectAsState(initial = emptyList())
    val movies by remember(sourceId, cat) {
        val sid = sourceId
        when {
            sid == null -> emptyFlow()
            cat == null -> c.channelRepo.moviesRecent(sid)
            else -> c.channelRepo.moviesByCategory(sid, cat!!)
        }
    }.collectAsState(initial = emptyList())
    val kids = c.settings.bool("kids_mode", false)
    val frFirst = c.settings.bool("fr_first", false)
    var cats = if (kids) categories.filterNot { com.leborss.app.ui.Kids.adult(it.name) } else categories
    com.leborss.app.ui.CatOrder.parse(c.settings.get("order_films", "")).let { o -> if (o.isNotEmpty()) cats = com.leborss.app.ui.CatOrder.apply(cats, o) { it.name } }
    if (frFirst) cats = cats.sortedByDescending { com.leborss.app.ui.Fr.isFrench(it.name) }
    val hidden = com.leborss.app.ui.HiddenCats.set(c.settings.get("hidden_films", ""))
    cats = cats.filterNot { it.name in hidden }
    val mv = movies.filter { it.title.isNotBlank() }.filterNot {
        (kids && (com.leborss.app.ui.Kids.adult(it.category) || com.leborss.app.ui.Kids.adult(it.title))) ||
            (it.category != null && it.category in hidden)
    }
    CatalogLayout("Films", cats, cat, { cat = it },
        mv.map { BrowseItem(it.id, it.title, it.poster, it.category, it.rating) }) { id ->
        nav.navigate(Routes.movieDetail(id))
    }
}
