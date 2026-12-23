package com.leborss.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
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
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.leborss.app.data.db.ChannelEntity
import com.leborss.app.ui.container
import com.leborss.app.ui.nav.Routes
import com.leborss.app.ui.theme.LeBorss
import com.leborss.app.ui.tvFocus
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch

private const val FAVS = "\u2605 Favoris"
private const val ALL = "Toutes les chaînes"

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveScreen(nav: NavController) {
    val c = container()
    val scope = rememberCoroutineScope()
    val showLogos = c.settings.bool("show_logos", true)
    val showNumbers = c.settings.bool("show_numbers", true)
    // Mémorisé entre les pages (et au redémarrage) : on retrouve son mode liste/grille.
    val listMode = c.settings.bool("live_list_mode", false)

    val sourceId by produceState(initialValue = com.leborss.app.ui.HomeCache.sourceId) { value = c.channelRepo.activeSource()?.id?.also { com.leborss.app.ui.HomeCache.sourceId = it } }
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
    var preview by remember { mutableStateOf<ChannelEntity?>(null) }
    LaunchedEffect(shown, listMode) {
        if (listMode && preview == null) preview = shown.firstOrNull()
    }

    val kids = c.settings.bool("kids_mode", false)
    val frFirst = c.settings.bool("fr_first", false)
    val hidden = com.leborss.app.ui.HiddenCats.set(c.settings.get("hidden_live", ""))
    val shownFiltered = shown.filterNot {
        (kids && (com.leborss.app.ui.Kids.adult(it.name) || com.leborss.app.ui.Kids.adult(it.groupName))) ||
            // masque les chaînes des catégories désactivées, sauf si on l'a sélectionnée exprès
            (selected != it.groupName && it.groupName != null && it.groupName in hidden)
    }
    val shownF = if (frFirst && (selected == ALL || selected == FAVS))
        shownFiltered.sortedByDescending { com.leborss.app.ui.Fr.isFrench(it.groupName) || com.leborss.app.ui.Fr.isFrench(it.name) }
    else shownFiltered
    val countsK0 = if (kids) counts.filterNot { com.leborss.app.ui.Kids.adult(it.category) } else counts
    val countsK = countsK0.filterNot { it.category in hidden }
    val liveOrder = com.leborss.app.ui.CatOrder.parse(c.settings.get("order_live", ""))
    val countsOrd = if (liveOrder.isNotEmpty())
        com.leborss.app.ui.CatOrder.apply(countsK, liveOrder) { it.category } else countsK
    val countsF = if (c.settings.bool("fr_first", false))
        countsOrd.sortedByDescending { com.leborss.app.ui.Fr.isFrench(it.category) } else countsOrd

    // Opacités réglables des panneaux (actives en mode liste : la vidéo passe derrière).
    val catAlpha = com.leborss.app.ui.LivePreview.frac(c.settings.get("op_cat_live", "80 %"))
    val listAlpha = if (listMode) com.leborss.app.ui.LivePreview.frac(c.settings.get("op_list", "80 %")) else 1f
    // Pilote le lecteur de fond (rendu par le Scaffold, derrière le menu + les panneaux).
    LaunchedEffect(listMode) { com.leborss.app.ui.LivePreview.active = listMode }
    LaunchedEffect(preview) { com.leborss.app.ui.LivePreview.channel = preview }
    DisposableEffect(Unit) { onDispose { com.leborss.app.ui.LivePreview.active = false } }

    Row(Modifier.fillMaxSize()) {
        // Volet gauche : catégories + compteurs
        Column(Modifier.width(240.dp).fillMaxHeight().background(LeBorss.colors.surface.copy(alpha = catAlpha))) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically) {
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
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { c.settings.setBool("live_list_mode", !listMode) }) {
                    Icon(if (listMode) Icons.Filled.GridView else Icons.Filled.ViewList,
                        contentDescription = "Mode d'affichage", tint = LeBorss.colors.accent)
                }
            }
            LazyColumn(Modifier.fillMaxSize()) {
                item { CatRow(FAVS, favSet.size, selected == FAVS) { selected = FAVS } }
                item { CatRow(ALL, total, selected == ALL) { selected = ALL } }
                items(countsF, key = { it.category }) { gc ->
                    CatRow(gc.category, gc.count, selected == gc.category) { selected = gc.category }
                }
            }
        }

        if (!listMode) {
            // Mode grille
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
                        gridItems(shownF, key = { it.id }) { ch ->
                            ChannelTile(ch, epg[ch.epgChannelId], ch.id in favIds, showLogos, showNumbers,
                                { scope.launch { c.channelRepo.toggleFavorite(ch.id, ch.id in favIds) } },
                                { nav.navigate(Routes.player(ch.streamUrl, ch.name)) })
                        }
                    }
                }
            }
        } else {
            // Mode liste : la vidéo est en fond (rendue par le Scaffold). Ici, seule la liste + le bandeau.
            Box(Modifier.weight(1f).fillMaxHeight()) {
                val p = preview
                // Liste par-dessus la vidéo, opacité réglable
                Box(Modifier.fillMaxHeight().width(340.dp).background(LeBorss.colors.bg.copy(alpha = listAlpha))) {
                    LazyColumn(Modifier.fillMaxSize()) {
                        items(shownF, key = { it.id }) { ch ->
                            ChannelRow(ch, epg[ch.epgChannelId], ch.id in favIds, selected = preview?.id == ch.id,
                                onClick = {
                                    if (preview?.id == ch.id) nav.navigate(Routes.player(ch.streamUrl, ch.name))
                                    else preview = ch
                                })
                        }
                    }
                }

                if (p == null) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Sélectionne une chaîne", color = LeBorss.colors.textMuted)
                    }
                } else {
                    // Bandeau bas : nom + émission + plein écran (à droite de la liste)
                    Row(
                        Modifier.align(Alignment.BottomStart).fillMaxWidth()
                            .padding(start = 356.dp, end = 20.dp, bottom = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(p.name, style = MaterialTheme.typography.titleMedium, color = Color.White,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                            epg[p.epgChannelId]?.let {
                                Text(it, style = MaterialTheme.typography.bodySmall, color = LeBorss.colors.accent,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Button(onClick = { nav.navigate(Routes.player(p.streamUrl, p.name)) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = LeBorss.colors.accent, contentColor = LeBorss.colors.onAccent)) {
                            Text("Plein écran")
                        }
                    }
                }
            }
        }
    }
}

/** Lecteur plein écran (sans contrôles) utilisé comme fond du mode liste. */
@androidx.annotation.OptIn(UnstableApi::class)
@Composable
internal fun FullPlayer(ch: ChannelEntity) {
    val c = container(); val ctx = LocalContext.current
    // UN SEUL lecteur, créé une fois : changer de chaîne ne le recrée pas (plus de gel/lenteur).
    val player = remember {
        val http = DefaultHttpDataSource.Factory()
            .setUserAgent(c.settings.userAgent).setAllowCrossProtocolRedirects(true)
        // Petits buffers : démarrage rapide pour le direct.
        val load = DefaultLoadControl.Builder()
            .setBufferDurationsMs(2_000, 20_000, 1_000, 2_000).build()
        ExoPlayer.Builder(ctx)
            .setLoadControl(load)
            .setMediaSourceFactory(DefaultMediaSourceFactory(http))
            .build().apply { playWhenReady = true }
    }
    var buffering by remember { mutableStateOf(true) }
    DisposableEffect(Unit) {
        val l = object : androidx.media3.common.Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                buffering = state == androidx.media3.common.Player.STATE_BUFFERING
            }
        }
        player.addListener(l)
        onDispose { player.removeListener(l); player.release() }
    }
    // Changement de chaîne : on remplace seulement la source. Petit délai anti-rafales
    // (si on parcourt vite les chaînes, seule la dernière est réellement chargée).
    LaunchedEffect(ch.streamUrl) {
        buffering = true
        kotlinx.coroutines.delay(280)
        player.setMediaItem(MediaItem.fromUri(ch.streamUrl))
        player.prepare()
        player.playWhenReady = true
    }
    Box(Modifier.fillMaxSize()) {
        // TextureView (et non PlayerView/SurfaceView) : se compose correctement SOUS la liste.
        AndroidView(
            factory = { android.view.TextureView(it).apply { player.setVideoTextureView(this) } },
            modifier = Modifier.fillMaxSize(),
        )
        if (buffering) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = LeBorss.colors.accent)
        }
    }
}

@Composable
private fun ChannelRow(ch: ChannelEntity, now: String?, isFav: Boolean, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().tvFocus().clickable(onClick = onClick)
            .background(if (selected) LeBorss.colors.accent.copy(alpha = 0.16f) else Color.Transparent)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
            if (!ch.logo.isNullOrBlank())
                AsyncImage(model = ch.logo, contentDescription = null, contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize())
            else Text(ch.name.take(2).uppercase(), color = LeBorss.colors.textMuted,
                style = MaterialTheme.typography.labelMedium)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text((if ((ch.number ?: 0) > 0) "${ch.number}  " else "") + ch.name,
                color = if (selected) LeBorss.colors.accent else LeBorss.colors.text,
                style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(now ?: "—", color = LeBorss.colors.textMuted,
                style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (isFav) Icon(Icons.Filled.Star, null, tint = LeBorss.colors.accent, modifier = Modifier.size(16.dp))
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

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChannelTile(
    ch: ChannelEntity, now: String?, isFav: Boolean,
    showLogo: Boolean, showNumber: Boolean,
    onToggleFav: () -> Unit, onClick: () -> Unit,
) {
    Surface(
        color = LeBorss.colors.surface, shape = MaterialTheme.shapes.medium,
        onClick = onClick, modifier = Modifier.tvFocus(MaterialTheme.shapes.medium).fillMaxWidth(),
    ) {
        Box {
            Column(Modifier.fillMaxWidth().padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.fillMaxWidth().height(60.dp), contentAlignment = Alignment.Center) {
                    if (showLogo && !ch.logo.isNullOrBlank())
                        AsyncImage(model = ch.logo, contentDescription = null,
                            contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().padding(6.dp))
                    else Text(ch.name.take(3).uppercase(), color = LeBorss.colors.textMuted,
                        style = MaterialTheme.typography.titleLarge)
                }
                Spacer(Modifier.height(6.dp))
                Text((if (showNumber && (ch.number ?: 0) > 0) "${ch.number}  " else "") + ch.name,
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
                modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(18.dp).clickable(onClick = onToggleFav),
            )
        }
    }
}
