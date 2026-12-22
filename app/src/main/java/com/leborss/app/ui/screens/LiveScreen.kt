package com.leborss.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveScreen(nav: NavController) {
    val c = container()
    val scope = rememberCoroutineScope()
    val sourceId by produceState(initialValue = null as Long?) { value = c.channelRepo.activeSource()?.id }
    val channels by remember(sourceId) {
        sourceId?.let { c.channelRepo.channels(it) } ?: emptyFlow()
    }.collectAsState(initial = emptyList())
    val groups by remember(sourceId) {
        sourceId?.let { c.channelRepo.groups(it) } ?: emptyFlow()
    }.collectAsState(initial = emptyList())
    val favs by c.channelRepo.favoriteIds().collectAsState(initial = emptyList())
    val epg by produceState(initialValue = emptyMap<String, String>(), sourceId, channels.size) {
        value = runCatching { c.channelRepo.currentEpg() }.getOrDefault(emptyMap())
    }

    var query by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<String?>(null) }
    val favSet = favs.toSet()
    val shown = remember(channels, selected, query, favSet) {
        channels.asSequence()
            .filter { selected == null || (if (selected == FAVS) it.id in favSet else it.groupName == selected) }
            .filter { query.isBlank() || it.name.contains(query, ignoreCase = true) }
            .toList()
    }

    Column(Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = query, onValueChange = { query = it },
            placeholder = { Text("Rechercher une chaîne") },
            leadingIcon = { Icon(Icons.Filled.Search, null, tint = LeBorss.colors.textMuted) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = LeBorss.colors.accent,
                unfocusedBorderColor = LeBorss.colors.borderInput,
                focusedTextColor = LeBorss.colors.text, unfocusedTextColor = LeBorss.colors.text,
                cursorColor = LeBorss.colors.accent,
            ),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        )
        if (groups.isNotEmpty()) {
            LazyRow(
                Modifier.fillMaxWidth().padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
            ) {
                item { CategoryChip(FAVS, selected == FAVS) { selected = FAVS } }
                item { CategoryChip("Tous", selected == null) { selected = null } }
                items(groups) { g -> CategoryChip(g, selected == g) { selected = g } }
            }
        }
        if (sourceId != null && channels.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = LeBorss.colors.accent)
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 104.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                gridItems(shown, key = { it.id }) { ch ->
                    ChannelTile(
                        ch = ch, now = epg[ch.epgChannelId], isFav = ch.id in favSet,
                        onToggleFav = { scope.launch { c.channelRepo.toggleFavorite(ch.id, ch.id in favSet) } },
                        onClick = { nav.navigate(Routes.player(ch.streamUrl, ch.name)) },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategoryChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val bg = if (selected) LeBorss.colors.accent else LeBorss.colors.surface2
    val fg = if (selected) LeBorss.colors.onAccent else LeBorss.colors.textMuted
    Surface(color = bg, shape = MaterialTheme.shapes.small, onClick = onClick) {
        Text(label, color = fg, style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChannelTile(
    ch: ChannelEntity, now: String?, isFav: Boolean,
    onToggleFav: () -> Unit, onClick: () -> Unit,
) {
    Surface(
        color = LeBorss.colors.surface,
        shape = MaterialTheme.shapes.medium,
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box {
            Column(
                Modifier.fillMaxWidth().padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier.fillMaxWidth().height(64.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    AsyncImage(
                        model = ch.logo, contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize().padding(8.dp),
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    ch.name, style = MaterialTheme.typography.labelMedium,
                    color = LeBorss.colors.text, maxLines = 1, textAlign = TextAlign.Center,
                )
                Text(
                    now ?: " ", style = MaterialTheme.typography.labelMedium,
                    color = if (now != null) LeBorss.colors.accent else LeBorss.colors.textMuted,
                    maxLines = 1, textAlign = TextAlign.Center,
                )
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
