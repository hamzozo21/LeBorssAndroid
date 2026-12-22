package com.leborss.app.ui.screens

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.leborss.app.ui.container

@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(url: String, title: String) {
    val context = LocalContext.current
    val c = container()
    val player = remember {
        val buf = c.settings.bufferMs
        val load = DefaultLoadControl.Builder()
            .setBufferDurationsMs(buf, buf, 2_500, 5_000)
            .build()
        // L'UA défini dans les Réglages s'applique aussi au flux (évite les 403).
        val http = DefaultHttpDataSource.Factory()
            .setUserAgent(c.settings.userAgent)
            .setAllowCrossProtocolRedirects(true)
        val step = (c.settings.get("seek_step", "30").toLongOrNull() ?: 30L) * 1000
        ExoPlayer.Builder(context)
            .setLoadControl(load)
            .setMediaSourceFactory(DefaultMediaSourceFactory(http))
            .setSeekForwardIncrementMs(step)
            .setSeekBackIncrementMs(step)
            .build().apply {
                setMediaItem(MediaItem.fromUri(url))
                prepare()
                playWhenReady = true
            }
    }
    val resize = when (c.settings.get("aspect", "Ajusté")) {
        "Remplir" -> AspectRatioFrameLayout.RESIZE_MODE_FILL
        "16:9", "4:3" -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
        else -> AspectRatioFrameLayout.RESIZE_MODE_FIT
    }
    DisposableEffect(Unit) { onDispose { player.release() } }
    AndroidView(
        factory = { PlayerView(it).apply { this.player = player; resizeMode = resize } },
        modifier = Modifier.fillMaxSize(),
    )
}
