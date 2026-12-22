package com.leborss.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.leborss.app.data.db.ChannelEntity
import com.leborss.app.ui.container
import com.leborss.app.ui.nav.Routes
import com.leborss.app.ui.theme.LeBorss
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch

private const val FAVS = "\u2605 Favoris"
private const val ALL = "Toutes les chaînes"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveScreen(nav: NavController) {
    val c = container()
    val scope = rememberCoroutineScope()
    val showLogos = c.settings.bool("show_logos", true)
    val showNumbers = c.settings.bool("show_numbers", true)

    val sourceId by produceState(initialValue = null as Long?) { value = c.channelRepo.activeSource()?.id }
    val counts by remember(sourceId) {
        sourceId?.let { c.channelRepo.groupCounts(it) } ?: emptyFlow()
    }.collectAsState(initial = emptyList())
    val total by remember(sourceId) {
        sourceId?.let { c.channelRepo.channelCount(it) } ?: emptyFlow()
    }.collectAsState(initial = 0)
    val favSet by c.channelRepo.favoriteIds().collectAsState(initial = emptyList())

    var query by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf(ALL) }

    val shown by remember(sourceId, selected, query) {
        val sid = sourceId
        when {
            sid == null -> emptyFlow()
            selected == FAVS -> c.channelRepo.favoriteChannels(sid, query.trim())
            else -> c.channelRepo.filteredChannels(sid, if (selected == ALL) null else selected, query.trim())
        }
    }.collectAsState(initial = emptyList())

    val favIds = favSet.toSet()
    val epg by produceState(initialValue = emptyMap<String, String>(), sourceId) {
        value = runCatching { c.channelRepo.currentEpg() }.getOrDefault(emptyMap())
    }

    Row(Modifier.fillMaxSize()) {
        // Volet gauche : catégories + compteurs (façon Atlas Pro)
        Column(Modifier.width(240.dp).fillMaxHeight().background(LeBorss.colors.surface)) {
            OutlinedTextField(
                value = query, onValueChange = { query = it },
                placeholder = { Text("Rechercher", style = MaterialTheme.typography.bodyMedium) },
                leadingIcon = { Icon(Icons.Filled.Search, null, tint = LeBorss.colors.textMuted) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = LeBorss.colors.accent,
                    unfocusedBorderColor = LeBorss.colors.borderInput,
                    focusedTextColor = LeBorss.colors.text, unfocusedTextColor = LeBorss.colors.text,
                    cursorColor = LeBorss.colors.accent,
                ),
                modifier = Modifier.fillMaxWidth().padding(10.dp),
            )
            LazyColumn(Modifier.fillMaxSize()) {
                item { CatRow(FAVS, favSet.size, selected == FAVS) { selected = FAVS } }
                item { CatRow(ALL, total, selected == ALL) { selected = ALL } }
                items(counts, key = { it.category }) { gc ->
                    CatRow(gc.category, gc.count, selected == gc.category) { selected = gc.category }
                }
            }
        }
        // Volet droit : grille de chaînes
        Box(Modifier.weight(1f).fillMaxHeight()) {
            if (sourceId != null && shown.isEmpty() && query.isBlank() && selected == ALL && total == 0) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = LeBorss.colors.accent)
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 118.dp),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    gridItems(shown, key = { it.id }) { ch ->
                        ChannelTile(
                            ch = ch, now = epg[ch.epgChannelId], isFav = ch.id in favIds,
                            showLogo = showLogos, showNumber = showNumbers,
                            onToggleFav = { scope.launch { c.channelRepo.toggleFavorite(ch.id, ch.id in favIds) } },
                            onClick = { nav.navigate(Routes.player(ch.streamUrl, ch.name)) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CatRow(label: String, count: Int, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick)
            .background(if (selected) LeBorss.colors.accent.copy(alpha = 0.16f) else Color.Transparent)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = if (selected) LeBorss.colors.accent else LeBorss.colors.text,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            style = MaterialTheme.typography.bodyMedium, maxLines = 1,
            overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        Text("$count", color = LeBorss.colors.textMuted, style = MaterialTheme.typography.labelMedium)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChannelTile(
    ch: ChannelEntity, now: String?, isFav: Boolean,
    showLogo: Boolean, showNumber: Boolean,
    onToggleFav: () -> Unit, onClick: () -> Unit,
) {
    Surface(
        color = LeBorss.colors.surface, shape = MaterialTheme.shapes.medium,
        onClick = onClick, modifier = Modifier.fillMaxWidth(),
    ) {
        Box {
            Column(
                Modifier.fillMaxWidth().padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.fillMaxWidth().height(60.dp), contentAlignment = Alignment.Center) {
                    if (showLogo && !ch.logo.isNullOrBlank()) {
                        AsyncImage(model = ch.logo, contentDescription = null,
                            contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().padding(6.dp))
                    } else {
                        Text(ch.name.take(3).uppercase(), color = LeBorss.colors.textMuted,
                            style = MaterialTheme.typography.titleLarge)
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    (if (showNumber && (ch.number ?: 0) > 0) "${ch.number}  " else "") + ch.name,
                    style = MaterialTheme.typography.labelMedium, color = LeBorss.colors.text,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                Text(now ?: " ", style = MaterialTheme.typography.labelMedium,
                    color = if (now != null) LeBorss.colors.accent else LeBorss.colors.textMuted,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
            }
            Icon(
                imageVector = if (isFav) Icons.Filled.Star else Icons.Outlined.StarBorder,
                contentDescription = "Favori",
                tint = if (isFav) LeBorss.colors.accent else LeBorss.colors.textMuted,
                modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(18.dp)
                    .clickable(onClick = onToggleFav),
            )
        }
    }
}
