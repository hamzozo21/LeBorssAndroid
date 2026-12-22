package com.leborss.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.leborss.app.ui.container
import com.leborss.app.ui.nav.Routes
import com.leborss.app.ui.theme.LeBorss
import kotlinx.coroutines.flow.emptyFlow

@Composable
fun GuideScreen(nav: NavController) {
    val c = container()
    val sourceId by produceState(initialValue = null as Long?) { value = c.channelRepo.activeSource()?.id }
    val channels by remember(sourceId) {
        val sid = sourceId
        if (sid == null) emptyFlow() else c.channelRepo.filteredChannels(sid, null, "")
    }.collectAsState(initial = emptyList())
    val epg by produceState(initialValue = emptyMap<String, String>(), sourceId) {
        value = runCatching { c.channelRepo.currentEpg() }.getOrDefault(emptyMap())
    }

    Column(Modifier.fillMaxSize()) {
        Text("Guide TV", style = MaterialTheme.typography.headlineSmall, color = LeBorss.colors.text,
            modifier = Modifier.padding(16.dp))
        if (channels.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Aucune chaîne", color = LeBorss.colors.textMuted)
            }
        } else {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(channels, key = { it.id }) { ch ->
                    Surface(color = LeBorss.colors.surface, shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth().clickable { nav.navigate(Routes.player(ch.streamUrl, ch.name)) }) {
                        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            AsyncImage(model = ch.logo, contentDescription = null, modifier = Modifier.size(40.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(ch.name, color = LeBorss.colors.text, style = MaterialTheme.typography.bodyLarge, maxLines = 1)
                                Text(epg[ch.epgChannelId] ?: "Pas de guide",
                                    color = if (epg[ch.epgChannelId] != null) LeBorss.colors.accent else LeBorss.colors.textMuted,
                                    style = MaterialTheme.typography.labelMedium, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}
