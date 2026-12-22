package com.leborss.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.leborss.app.data.db.ChannelEntity
import com.leborss.app.ui.container
import com.leborss.app.ui.nav.Routes
import com.leborss.app.ui.theme.LeBorss
import kotlinx.coroutines.flow.emptyFlow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveScreen(nav: NavController) {
    val c = container()
    val sourceId by produceState(initialValue = null as Long?) {
        value = c.channelRepo.activeSource()?.id
    }
    val channels by remember(sourceId) {
        sourceId?.let { c.channelRepo.channels(it) } ?: emptyFlow()
    }.collectAsState(initial = emptyList())
    val groups by remember(sourceId) {
        sourceId?.let { c.channelRepo.groups(it) } ?: emptyFlow()
    }.collectAsState(initial = emptyList())

    val epg by produceState(initialValue = emptyMap<String, String>(), sourceId, channels.size) {
        value = runCatching { c.channelRepo.currentEpg() }.getOrDefault(emptyMap())
    }
    var selected by remember { mutableStateOf<String?>(null) }
    val shown = remember(channels, selected) {
        if (selected == null) channels else channels.filter { it.groupName == selected }
    }

    Column(Modifier.fillMaxSize()) {
        Text("Live", style = MaterialTheme.typography.titleLarge, color = LeBorss.colors.text,
            modifier = Modifier.padding(16.dp))

        if (groups.isNotEmpty()) {
            LazyRow(
                Modifier.fillMaxWidth().padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
            ) {
                item { CategoryChip("Tous", selected == null) { selected = null } }
                items(groups) { g -> CategoryChip(g, selected == g) { selected = g } }
            }
        }

        if (sourceId != null && channels.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = LeBorss.colors.accent)
            }
        } else {
            LazyColumn(Modifier.fillMaxSize()) {
                items(shown, key = { it.id }) { ch ->
                    ChannelRow(ch, epg[ch.epgChannelId]) { nav.navigate(Routes.player(ch.streamUrl, ch.name)) }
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

@Composable
private fun ChannelRow(ch: ChannelEntity, now: String?, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AsyncImage(model = ch.logo, contentDescription = null, modifier = Modifier.size(40.dp))
        Spacer(Modifier.width(12.dp))
        Column {
            Text(ch.name, style = MaterialTheme.typography.bodyLarge, color = LeBorss.colors.text)
            if (now != null) Text(now, style = MaterialTheme.typography.labelMedium,
                color = LeBorss.colors.textMuted, maxLines = 1)
        }
    }
}
