package com.leborss.app.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Search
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
fun RechercheScreen(nav: NavController) {
    val c = container()
    val sourceId by produceState(initialValue = com.leborss.app.ui.HomeCache.sourceId) { value = c.channelRepo.activeSource()?.id?.also { com.leborss.app.ui.HomeCache.sourceId = it } }
    var q by remember { mutableStateOf("") }
    val qt = q.trim()

    val voiceLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let { q = it }
        }
    }
    fun startVoice() {
        val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Dis le nom d'une chaîne, d'un film ou d'une série")
        }
        runCatching { voiceLauncher.launch(i) }
    }

    val channels by remember(sourceId, qt) {
        val sid = sourceId
        if (sid == null || qt.length < 2) emptyFlow() else c.channelRepo.filteredChannels(sid, null, qt)
    }.collectAsState(initial = emptyList())
    val movies by remember(sourceId, qt) {
        val sid = sourceId
        if (sid == null || qt.length < 2) emptyFlow() else c.channelRepo.searchMovies(sid, qt)
    }.collectAsState(initial = emptyList())
    val series by remember(sourceId, qt) {
        val sid = sourceId
        if (sid == null || qt.length < 2) emptyFlow() else c.channelRepo.searchSeries(sid, qt)
    }.collectAsState(initial = emptyList())

    val kids = c.settings.bool("kids_mode", false)
    val moviesF = if (kids) movies.filterNot { com.leborss.app.ui.Kids.adult(it.category) || com.leborss.app.ui.Kids.adult(it.title) } else movies
    val seriesF = if (kids) series.filterNot { com.leborss.app.ui.Kids.adult(it.category) || com.leborss.app.ui.Kids.adult(it.title) } else series
    val channelsF = if (kids) channels.filterNot { com.leborss.app.ui.Kids.adult(it.name) || com.leborss.app.ui.Kids.adult(it.groupName) } else channels
    PageBackdrop("op_recherche", moviesF.firstOrNull()?.poster ?: seriesF.firstOrNull()?.poster) {
      Column(Modifier.fillMaxSize()) {
        Text("Rechercher", style = MaterialTheme.typography.headlineSmall, color = LeBorss.colors.text,
            modifier = Modifier.padding(16.dp))
        OutlinedTextField(
            value = q, onValueChange = { q = it },
            placeholder = { Text("Chaîne, film, série…") },
            leadingIcon = { Icon(Icons.Filled.Search, null, tint = LeBorss.colors.textMuted) },
            trailingIcon = {
                IconButton(onClick = { startVoice() }) {
                    Icon(Icons.Filled.Mic, contentDescription = "Recherche vocale", tint = LeBorss.colors.accent)
                }
            },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = LeBorss.colors.accent, unfocusedBorderColor = LeBorss.colors.borderInput,
                focusedTextColor = LeBorss.colors.text, unfocusedTextColor = LeBorss.colors.text,
                cursorColor = LeBorss.colors.accent),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        )
        if (qt.length < 2) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Tapez au moins 2 lettres", color = LeBorss.colors.textMuted)
            }
        } else {
            LazyColumn(Modifier.fillMaxSize().padding(top = 8.dp)) {
                if (moviesF.isNotEmpty()) item {
                    PosterRail("Films", moviesF.map { BrowseItem(it.id, it.title, it.poster, it.category, it.rating) }) { id ->
                        nav.navigate(Routes.movieDetail(id))
                    }
                }
                if (seriesF.isNotEmpty()) item {
                    PosterRail("Séries", seriesF.map { BrowseItem(it.id, it.title, it.poster, it.category, it.rating) }) { id ->
                        seriesF.firstOrNull { it.id == id }?.let { nav.navigate(Routes.seriesDetail(it.seriesRef, it.title)) }
                    }
                }
                if (channelsF.isNotEmpty()) {
                    item { Text("Chaînes", style = MaterialTheme.typography.titleLarge, color = LeBorss.colors.text,
                        modifier = Modifier.padding(start = 16.dp, top = 18.dp, bottom = 8.dp)) }
                    items(channelsF.size) { i ->
                        val ch = channelsF[i]
                        Row(Modifier.fillMaxWidth().clickable { nav.navigate(Routes.player(ch.streamUrl, ch.name)) }
                            .padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            AsyncImage(model = ch.logo, contentDescription = null, modifier = Modifier.size(36.dp))
                            Spacer(Modifier.width(12.dp))
                            Text(ch.name, color = LeBorss.colors.text, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }
        }
      }
    }
}
