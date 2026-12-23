package com.leborss.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.leborss.app.ui.container
import com.leborss.app.ui.nav.Routes
import com.leborss.app.ui.card3d
import com.leborss.app.ui.tvFocus
import com.leborss.app.ui.theme.LeBorss
import kotlinx.coroutines.flow.emptyFlow

@Composable
fun FavorisScreen(nav: NavController) {
    val c = container()
    val sourceId by produceState(initialValue = com.leborss.app.ui.HomeCache.sourceId) { value = c.channelRepo.activeSource()?.id?.also { com.leborss.app.ui.HomeCache.sourceId = it } }
    val favs by remember(sourceId) {
        val sid = sourceId
        if (sid == null) emptyFlow() else c.channelRepo.favoriteChannels(sid, "")
    }.collectAsState(initial = emptyList())

    Column(Modifier.fillMaxSize()) {
        Text("Favoris", style = MaterialTheme.typography.headlineSmall, color = LeBorss.colors.text,
            modifier = Modifier.padding(16.dp))
        if (favs.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Pas encore de favori", color = LeBorss.colors.text, style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(6.dp))
                    Text("Touchez l'étoile sur une chaîne pour l'ajouter.",
                        color = LeBorss.colors.textMuted, style = MaterialTheme.typography.bodyMedium)
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(104.dp),
                contentPadding = PaddingValues(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(favs, key = { it.id }) { ch ->
                    Surface(color = LeBorss.colors.surface, shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.card3d(MaterialTheme.shapes.medium)
                            .tvFocus(MaterialTheme.shapes.medium).fillMaxWidth()
                            .clickable { nav.navigate(Routes.player(ch.streamUrl, ch.name)) }) {
                        Column(Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.fillMaxWidth().height(60.dp), contentAlignment = Alignment.Center) {
                                AsyncImage(model = ch.logo, contentDescription = null,
                                    contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().padding(8.dp))
                            }
                            Text(ch.name, color = LeBorss.colors.text, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}
