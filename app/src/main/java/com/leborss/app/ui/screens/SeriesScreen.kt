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
    val kids = c.settings.bool("kids_mode", false)
    val frFirst = c.settings.bool("fr_first", false)
    var cats = if (kids) categories.filterNot { com.leborss.app.ui.Kids.adult(it.name) } else categories
    com.leborss.app.ui.CatOrder.parse(c.settings.get("order_series", "")).let { o -> if (o.isNotEmpty()) cats = com.leborss.app.ui.CatOrder.apply(cats, o) { it.name } }
    if (frFirst) cats = cats.sortedByDescending { com.leborss.app.ui.Fr.isFrench(it.name) }
    val hidden = com.leborss.app.ui.HiddenCats.set(c.settings.get("hidden_series", ""))
    cats = cats.filterNot { it.name in hidden }
    val sv = series.filter { it.title.isNotBlank() }.filterNot {
        (kids && (com.leborss.app.ui.Kids.adult(it.category) || com.leborss.app.ui.Kids.adult(it.title))) ||
            (it.category != null && it.category in hidden)
    }
    // Regroupe les épisodes M3U sous un seul titre de série (une carte par série).
    val groups = LinkedHashMap<String, com.leborss.app.data.db.SeriesEntity>()
    sv.forEach { s ->
        val m3u = !s.streamUrl.isNullOrBlank()
        val key = if (m3u) "m3u:" + com.leborss.app.ui.SeriesKey.base(s.title).lowercase() else "x:${s.seriesRef}"
        groups.getOrPut(key) { s }
    }
    val items = groups.values.map { s ->
        val m3u = !s.streamUrl.isNullOrBlank()
        BrowseItem(s.id, if (m3u) com.leborss.app.ui.SeriesKey.base(s.title) else s.title, s.poster, s.category, s.rating)
    }
    CatalogLayout("Séries", cats, cat, { cat = it }, items, series = true) { id ->
        groups.values.firstOrNull { it.id == id }?.let { s ->
            if (!s.streamUrl.isNullOrBlank())
                nav.navigate(Routes.seriesDetail(0L, com.leborss.app.ui.SeriesKey.base(s.title)))
            else nav.navigate(Routes.seriesDetail(s.seriesRef, s.title))
        }
    }
}
