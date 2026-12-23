package com.leborss.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.leborss.app.data.db.ChannelEntity
import com.leborss.app.data.db.EpgProgrammeEntity
import com.leborss.app.ui.container
import com.leborss.app.ui.nav.Routes
import com.leborss.app.ui.theme.LeBorss
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

private const val WINDOW_MIN = 180          // 3 h visibles
private const val MIN_W = 4f                 // dp par minute
private val LABEL_W = 150.dp

@Composable
@OptIn(ExperimentalFoundationApi::class)
fun GuideScreen(nav: NavController) {
    val c = container()
    val ctx = LocalContext.current
    val sourceId by produceState(initialValue = com.leborss.app.ui.HomeCache.sourceId) { value = c.channelRepo.activeSource()?.id?.also { com.leborss.app.ui.HomeCache.sourceId = it } }
    val channels by remember(sourceId) {
        sourceId?.let { c.channelRepo.filteredChannels(it, null, "") } ?: emptyFlow()
    }.collectAsState(initial = emptyList())

    fun floor30(t: Long) = t - (t % (30 * 60_000L))
    var windowStart by remember { mutableStateOf(floor30(System.currentTimeMillis())) }
    val windowEnd = windowStart + WINDOW_MIN * 60_000L

    var reload by remember { mutableStateOf(0) }
    var epgStatus by remember { mutableStateOf<String?>(null) }
    // Charge l'EPG automatiquement s'il est vide (téléchargement long possible).
    LaunchedEffect(sourceId) {
        if (sourceId == null) return@LaunchedEffect
        val n = runCatching { c.channelRepo.epgCount() }.getOrDefault(0)
        if (n == 0) {
            epgStatus = "Mise à jour de l'EPG en cours… (ça peut prendre jusqu'à 1 min)"
            val after = runCatching { c.channelRepo.refreshEpgNow() }.getOrDefault(0)
            epgStatus = if (after == 0) "EPG indisponible pour cette source." else null
            reload++
        }
    }

    val progs by produceState(initialValue = emptyMap<String, List<EpgProgrammeEntity>>(), windowStart, channels.size, reload) {
        value = runCatching { c.channelRepo.epgWindow(windowStart, windowEnd) }.getOrDefault(emptyMap())
    }

    val hScroll = rememberScrollState()
    val tf = remember { SimpleDateFormat("HH:mm", Locale.FRANCE) }
    val totalW = (WINDOW_MIN * MIN_W).dp

    Column(Modifier.fillMaxSize()) {
        Text("Guide TV", style = MaterialTheme.typography.headlineSmall, color = LeBorss.colors.text,
            modifier = Modifier.padding(16.dp))
        // Contrôles
        Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CtrlBtn("◄ 30 min") { windowStart -= 30 * 60_000L }
            CtrlBtn("Maintenant") { windowStart = floor30(System.currentTimeMillis()) }
            CtrlBtn("30 min ►") { windowStart += 30 * 60_000L }
        }
        epgStatus?.let {
            Text(it, color = LeBorss.colors.accent, style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
        }
        Spacer(Modifier.height(8.dp))
        // En-tête temps
        Row {
            Spacer(Modifier.width(LABEL_W))
            Row(Modifier.horizontalScroll(hScroll).width(totalW)) {
                var t = windowStart
                repeat(WINDOW_MIN / 30) {
                    Text(tf.format(Date(t)), style = MaterialTheme.typography.labelMedium,
                        color = LeBorss.colors.textMuted,
                        modifier = Modifier.width((30 * MIN_W).dp).padding(start = 4.dp))
                    t += 30 * 60_000L
                }
            }
        }
        Divider(color = LeBorss.colors.border)
        if (channels.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Aucune chaîne", color = LeBorss.colors.textMuted)
            }
        } else {
            val scope = rememberCoroutineScope()
            // Le Guide suit le même ordre que Live : masquage + ordre perso des bouquets + FR
            val hidden = com.leborss.app.ui.HiddenCats.set(c.settings.get("hidden_live", ""))
            var chans = channels.filterNot { it.groupName != null && it.groupName in hidden }
            val order = com.leborss.app.ui.CatOrder.parse(c.settings.get("order_live", ""))
            if (order.isNotEmpty()) {
                val idx = order.withIndex().associate { it.value to it.index }
                chans = chans.sortedBy { idx[it.groupName] ?: Int.MAX_VALUE }
            }
            if (c.settings.bool("fr_first", false))
                chans = chans.sortedByDescending { com.leborss.app.ui.Fr.isFrench(it.groupName) || com.leborss.app.ui.Fr.isFrench(it.name) }
            LazyColumn(Modifier.fillMaxSize()) {
                items(chans, key = { it.id }) { ch ->
                    GuideRow(
                        ch, progs[ch.epgChannelId].orEmpty(), windowStart, totalW, hScroll, tf,
                        labelAlpha = com.leborss.app.ui.LivePreview.frac(c.settings.get("op_cat_guide", "80 %")),
                        onRemind = { p ->
                            if (android.os.Build.VERSION.SDK_INT >= 33)
                                runCatching {
                                    (ctx as? android.app.Activity)?.let { a ->
                                        androidx.core.app.ActivityCompat.requestPermissions(
                                            a, arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 55)
                                    }
                                }
                            val ok = com.leborss.app.data.Reminders.schedule(ctx, p.startAt, ch.name, p.title, ch.streamUrl)
                            android.widget.Toast.makeText(ctx,
                                if (ok) "Rappel programmé : ${p.title}" else "Impossible de programmer le rappel",
                                android.widget.Toast.LENGTH_SHORT).show()
                        },
                        onLive = { nav.navigate(Routes.player(ch.streamUrl, ch.name)) },
                        onReplay = { p ->
                            scope.launch {
                                val u = runCatching { c.channelRepo.catchupUrl(ch, p.startAt, p.stopAt) }.getOrNull()
                                nav.navigate(Routes.player(u ?: ch.streamUrl, "${ch.name} • ${p.title}"))
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
@OptIn(ExperimentalFoundationApi::class)
private fun GuideRow(
    ch: ChannelEntity, programmes: List<EpgProgrammeEntity>, windowStart: Long,
    totalW: androidx.compose.ui.unit.Dp, hScroll: androidx.compose.foundation.ScrollState,
    tf: SimpleDateFormat, labelAlpha: Float,
    onRemind: (EpgProgrammeEntity) -> Unit, onLive: () -> Unit, onReplay: (EpgProgrammeEntity) -> Unit,
) {
    val now = System.currentTimeMillis()
    Row(Modifier.height(60.dp).padding(vertical = 2.dp)) {
        Row(Modifier.width(LABEL_W).fillMaxHeight()
            .background(LeBorss.colors.surface.copy(alpha = labelAlpha))
            .clickable(onClick = onLive).padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            if ((ch.number ?: 0) > 0)
                Text("${ch.number}", color = LeBorss.colors.textMuted,
                    style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(22.dp))
            Box(Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                if (!ch.logo.isNullOrBlank())
                    coil.compose.AsyncImage(model = ch.logo, contentDescription = null,
                        contentScale = androidx.compose.ui.layout.ContentScale.Fit, modifier = Modifier.fillMaxSize())
            }
            Spacer(Modifier.width(6.dp))
            Text(ch.name, color = LeBorss.colors.text, style = MaterialTheme.typography.labelMedium, maxLines = 2)
        }
        Box(Modifier.horizontalScroll(hScroll)) {
            Box(Modifier.width(totalW).fillMaxHeight()) {
                programmes.forEach { p ->
                    val startMin = ((p.startAt - windowStart) / 60000f).coerceAtLeast(0f)
                    val endMin = ((p.stopAt - windowStart) / 60000f).coerceAtMost(WINDOW_MIN.toFloat())
                    val w = (endMin - startMin)
                    if (w > 1f) {
                        val isNow = now in p.startAt until p.stopAt
                        val isPast = p.stopAt <= now
                        val isFuture = p.startAt > now
                        Surface(
                            color = if (isNow) LeBorss.colors.accent else LeBorss.colors.surface,
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.offset(x = (startMin * MIN_W).dp)
                                .width((w * MIN_W).dp).fillMaxHeight().padding(1.dp)
                                .combinedClickable(
                                    onClick = { if (isPast) onReplay(p) else onLive() },
                                    onLongClick = { if (isFuture) onRemind(p) },
                                ),
                        ) {
                            Column(Modifier.padding(horizontal = 6.dp, vertical = 4.dp)) {
                                Text(p.title, color = if (isNow) LeBorss.colors.onAccent else LeBorss.colors.text,
                                    style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                Text((if (isPast) "⟲ " else if (isFuture) "🔔 " else "") + tf.format(Date(p.startAt)),
                                    color = if (isNow) LeBorss.colors.onAccent
                                        else if (isPast) LeBorss.colors.accent else LeBorss.colors.textMuted,
                                    style = MaterialTheme.typography.labelMedium, maxLines = 1)
                            }
                        }
                    }
                }
                // ligne "maintenant"
                val nowMin = (now - windowStart) / 60000f
                if (nowMin in 0f..WINDOW_MIN.toFloat()) {
                    Box(Modifier.offset(x = (nowMin * MIN_W).dp).width(2.dp).fillMaxHeight()
                        .background(LeBorss.colors.accent))
                }
            }
        }
    }
}

@Composable
private fun CtrlBtn(label: String, onClick: () -> Unit) {
    Surface(color = LeBorss.colors.surface2, shape = RoundedCornerShape(8.dp),
        modifier = Modifier.clickable(onClick = onClick)) {
        Text(label, color = LeBorss.colors.text, style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
    }
}
