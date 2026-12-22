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
import com.leborss.app.data.db.ChannelEntity
import com.leborss.app.ui.container
import com.leborss.app.ui.nav.Routes
import com.leborss.app.ui.theme.LeBorss
import kotlinx.coroutines.flow.emptyFlow

@Composable
fun LiveScreen(nav: NavController) {
    val c = container()
    val sourceId by produceState(initialValue = null as Long?) {
        value = c.channelRepo.activeSource()?.id
    }
    val channels by remember(sourceId) {
        sourceId?.let { c.channelRepo.channels(it) } ?: emptyFlow()
    }.collectAsState(initial = emptyList())

    Column(Modifier.fillMaxSize()) {
        Text("Live", style = MaterialTheme.typography.titleLarge, color = LeBorss.colors.text,
            modifier = Modifier.padding(16.dp))
        if (sourceId != null && channels.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = LeBorss.colors.accent)
            }
        } else {
            LazyColumn(Modifier.fillMaxSize()) {
                items(channels, key = { it.id }) { ch ->
                    ChannelRow(ch) { nav.navigate(Routes.player(ch.streamUrl, ch.name)) }
                }
            }
        }
    }
}

@Composable
private fun ChannelRow(ch: ChannelEntity, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AsyncImage(model = ch.logo, contentDescription = null, modifier = Modifier.size(40.dp))
        Spacer(Modifier.width(12.dp))
        Text(ch.name, style = MaterialTheme.typography.bodyLarge, color = LeBorss.colors.text)
    }
}
