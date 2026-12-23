package com.leborss.app.ui.screens

import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Stop
import androidx.compose.ui.graphics.Brush
import androidx.media3.common.C
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.leborss.app.data.StreamRecorder
import com.leborss.app.data.db.ChannelEntity
import com.leborss.app.ui.container
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import java.io.File

@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(url: String, title: String, onBack: () -> Unit = {}) {
    val context = LocalContext.current
    val c = container()
    var currentUrl by remember { mutableStateOf(url) }
    var currentTitle by remember { mutableStateOf(title) }
    var barVisible by remember { mutableStateOf(false) }

    val player = remember {
        val buf = c.settings.bufferMs
        val load = DefaultLoadControl.Builder().setBufferDurationsMs(buf, buf, 2_500, 5_000).build()
        val http = DefaultHttpDataSource.Factory()
            .setUserAgent(c.settings.userAgent).setAllowCrossProtocolRedirects(true)
        val step = (c.settings.get("seek_step", "30").toLongOrNull() ?: 30L) * 1000
        ExoPlayer.Builder(context)
            .setLoadControl(load)
            .setMediaSourceFactory(DefaultMediaSourceFactory(http))
            .setSeekForwardIncrementMs(step).setSeekBackIncrementMs(step)
            .build().apply { setMediaItem(MediaItem.fromUri(url)); prepare(); playWhenReady = true }
    }
    val resize = when (c.settings.get("aspect", "Ajusté")) {
        "Remplir" -> AspectRatioFrameLayout.RESIZE_MODE_FILL
        "16:9", "4:3" -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
        else -> AspectRatioFrameLayout.RESIZE_MODE_FIT
    }
    DisposableEffect(Unit) { onDispose { player.release() } }

    // Chaînes de la source active (pour le zapping) — seulement pertinent en direct.
    val sourceId by produceState(initialValue = com.leborss.app.ui.HomeCache.sourceId) { value = c.channelRepo.activeSource()?.id?.also { com.leborss.app.ui.HomeCache.sourceId = it } }
    val channels by remember(sourceId) {
        sourceId?.let { c.channelRepo.filteredChannels(it, null, "") } ?: emptyFlow()
    }.collectAsState(initial = emptyList())
    val isLive = channels.any { it.streamUrl == currentUrl }

    fun play(ch: ChannelEntity) {
        currentUrl = ch.streamUrl; currentTitle = ch.name
        player.setMediaItem(MediaItem.fromUri(ch.streamUrl)); player.prepare(); player.playWhenReady = true
        barVisible = false
    }

    val recScope = rememberCoroutineScope()
    val recorder = remember { StreamRecorder(c.http, c.settings.userAgent) }
    var recording by remember { mutableStateOf(false) }
    var showTracks by remember { mutableStateOf(false) }
    val canRecord = c.settings.bool("feat_dvr", false)
    DisposableEffect(Unit) { onDispose { recorder.stop() } }
    LaunchedEffect(currentUrl) { runCatching { c.channelRepo.recordPlay(currentUrl, currentTitle) } }
    // Reprise à la position sauvegardée (VOD seulement) + sauvegarde périodique
    LaunchedEffect(currentUrl) {
        val target = runCatching { c.channelRepo.resumePosition(currentUrl) }.getOrDefault(0L)
        if (target > 5000) {
            var tries = 0
            while (tries < 50) {
                val d = player.duration
                if (d > 0 && d != androidx.media3.common.C.TIME_UNSET) {
                    if (target < d) player.seekTo(target); break
                }
                kotlinx.coroutines.delay(200); tries++
            }
        }
        while (true) {
            kotlinx.coroutines.delay(10_000)
            val d = player.duration
            if (d > 0 && d != androidx.media3.common.C.TIME_UNSET)
                runCatching { c.channelRepo.savePosition(currentUrl, player.currentPosition, d) }
        }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(
            factory = { PlayerView(it).apply { this.player = player; resizeMode = resize } },
            modifier = Modifier.fillMaxSize(),
        )
        // Barre supérieure : retour + titre
        Row(
            Modifier.align(Alignment.TopStart).fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.6f), Color.Transparent)))
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour", tint = Color.White)
            }
            Text(currentTitle, color = Color.White, style = MaterialTheme.typography.bodyLarge,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(start = 4.dp))
            IconButton(onClick = { showTracks = true }) {
                Icon(Icons.Filled.ClosedCaption, contentDescription = "Pistes audio / sous-titres", tint = Color.White)
            }
            if (canRecord) Spacer(Modifier.width(48.dp))
        }
        if (showTracks) TrackPickerDialog(player) { showTracks = false }
        if (canRecord) {
            IconButton(
                onClick = {
                    if (recording) { recorder.stop(); recording = false }
                    else {
                        val dir = File(context.getExternalFilesDir(null), "records").apply { mkdirs() }
                        val safe = currentTitle.replace(Regex("[^A-Za-z0-9]+"), "_").take(40)
                        val f = File(dir, "${safe}_${System.currentTimeMillis()}.ts")
                        recording = true
                        recScope.launch { recorder.record(currentUrl, f); recording = false }
                    }
                },
                modifier = Modifier.align(Alignment.TopEnd).padding(12.dp),
            ) {
                Icon(if (recording) Icons.Filled.Stop else Icons.Filled.FiberManualRecord,
                    contentDescription = "Enregistrer",
                    tint = if (recording) Color.Red else Color.White)
            }
        }
        if (isLive) {
            // Bouton pour ouvrir la barre de zapping
            FilledTonalButton(
                onClick = { barVisible = !barVisible },
                modifier = Modifier.align(Alignment.BottomStart).padding(16.dp),
            ) { Icon(Icons.Filled.LiveTv, null); Spacer(Modifier.width(6.dp)); Text("Chaînes") }

            if (barVisible) {
                Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.65f)).padding(vertical = 10.dp)) {
                    Text("  ${currentTitle}", color = Color.White,
                        style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.height(6.dp))
                    LazyRow(contentPadding = PaddingValues(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(channels, key = { it.id }) { ch ->
                            ZapCard(ch, selected = ch.streamUrl == currentUrl) { play(ch) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ZapCard(ch: ChannelEntity, selected: Boolean, onClick: () -> Unit) {
    Column(
        Modifier.width(96.dp).clip(RoundedCornerShape(10.dp))
            .background(if (selected) Color.White.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.06f))
            .clickable(onClick = onClick).padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.height(44.dp), contentAlignment = Alignment.Center) {
            if (!ch.logo.isNullOrBlank())
                AsyncImage(model = ch.logo, contentDescription = null, contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize())
            else Text(ch.name.take(3).uppercase(), color = Color.White)
        }
        Spacer(Modifier.height(4.dp))
        Text(ch.name, color = Color.White, style = MaterialTheme.typography.labelMedium,
            maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
    }
}

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
private fun TrackPickerDialog(player: ExoPlayer, onDismiss: () -> Unit) {
    val groups = player.currentTracks.groups
    val audio = groups.filter { it.type == C.TRACK_TYPE_AUDIO }
    val text = groups.filter { it.type == C.TRACK_TYPE_TEXT }

    fun label(g: Tracks.Group, i: Int): String {
        val f = g.getTrackFormat(i)
        return f.label ?: f.language?.let { java.util.Locale(it).displayLanguage.ifBlank { it } } ?: "Piste ${i + 1}"
    }
    fun select(g: Tracks.Group, i: Int, type: Int) {
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(type, false)
            .setOverrideForType(TrackSelectionOverride(g.mediaTrackGroup, i))
            .build()
    }
    fun disableText() {
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true).build()
    }
    val textOn = text.any { g -> (0 until g.length).any { g.isTrackSelected(it) } }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("Fermer") } },
        containerColor = com.leborss.app.ui.theme.LeBorss.colors.surface,
        title = { Text("Audio & sous-titres", color = com.leborss.app.ui.theme.LeBorss.colors.text) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                val muted = com.leborss.app.ui.theme.LeBorss.colors.textMuted
                val accent = com.leborss.app.ui.theme.LeBorss.colors.accent
                val txt = com.leborss.app.ui.theme.LeBorss.colors.text
                if (audio.isNotEmpty()) {
                    Text("Audio", color = accent, style = MaterialTheme.typography.labelMedium)
                    audio.forEach { g ->
                        for (i in 0 until g.length) {
                            val sel = g.isTrackSelected(i)
                            Text(label(g, i), color = if (sel) accent else txt,
                                modifier = Modifier.fillMaxWidth().clickable { select(g, i, C.TRACK_TYPE_AUDIO) }
                                    .padding(vertical = 10.dp))
                        }
                    }
                }
                Text("Sous-titres", color = accent, style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(top = 10.dp))
                Text("Désactivés", color = if (!textOn) accent else txt,
                    modifier = Modifier.fillMaxWidth().clickable { disableText() }.padding(vertical = 10.dp))
                text.forEach { g ->
                    for (i in 0 until g.length) {
                        val sel = g.isTrackSelected(i)
                        Text(label(g, i), color = if (sel) accent else txt,
                            modifier = Modifier.fillMaxWidth().clickable { select(g, i, C.TRACK_TYPE_TEXT) }
                                .padding(vertical = 10.dp))
                    }
                }
                if (audio.isEmpty() && text.isEmpty())
                    Text("Aucune piste alternative disponible", color = muted,
                        modifier = Modifier.padding(vertical = 8.dp))
            }
        },
    )
}
