package com.leborss.app.ui

import android.app.PictureInPictureParams
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.Rational
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.leborss.app.R

class PlayerActivity : AppCompatActivity() {

    companion object {
        private const val EXTRA_URL = "url"
        private const val EXTRA_NAME = "name"

        fun start(context: Context, url: String, name: String) {
            context.startActivity(Intent(context, PlayerActivity::class.java).apply {
                putExtra(EXTRA_URL, url)
                putExtra(EXTRA_NAME, name)
            })
        }
    }

    private lateinit var playerView: PlayerView
    private lateinit var channelName: TextView
    private lateinit var typeBadge: TextView
    private lateinit var topBar: View
    private var player: ExoPlayer? = null
    private var url = ""
    private var name = ""
    private val hideBarRunnable = Runnable { topBar.visibility = View.GONE }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        hideSystemUI()
        setContentView(R.layout.activity_player)

        url = intent.getStringExtra(EXTRA_URL) ?: run { finish(); return }
        name = intent.getStringExtra(EXTRA_NAME) ?: ""

        playerView = findViewById(R.id.player_view)
        channelName = findViewById(R.id.player_channel_name)
        typeBadge = findViewById(R.id.player_type_badge)
        topBar = findViewById(R.id.player_top_bar)

        channelName.text = name
        typeBadge.text = when {
            url.contains("/movie/") || url.endsWith(".mp4") -> "FILM"
            url.contains("/series/") -> "SÉRIE"
            else -> "LIVE"
        }

        setupPlayer()
        scheduleHideBar()
    }

    private fun setupPlayer() {
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(15_000, 50_000, 1_500, 3_000)
            .build()
        player = ExoPlayer.Builder(this)
            .setLoadControl(loadControl)
            .build()
            .also { exo ->
                playerView.player = exo
                exo.setMediaItem(buildMediaItem(url))
                exo.prepare()
                exo.playWhenReady = true
                exo.addListener(object : Player.Listener {
                    override fun onPlayerError(error: PlaybackException) {
                        // Try TS fallback if HLS failed
                        val fallback = url.replace(".m3u8", ".ts")
                        if (fallback != url) {
                            exo.setMediaItem(buildMediaItem(fallback))
                            exo.prepare()
                            exo.playWhenReady = true
                        }
                    }
                })
            }
    }

    private fun buildMediaItem(streamUrl: String): MediaItem {
        val mime = when {
            streamUrl.contains(".m3u8") -> MimeTypes.APPLICATION_M3U8
            streamUrl.contains(".mpd") -> MimeTypes.APPLICATION_MPD
            else -> null
        }
        return MediaItem.Builder().setUri(streamUrl)
            .apply { mime?.let { setMimeType(it) } }
            .build()
    }

    private fun scheduleHideBar() {
        topBar.visibility = View.VISIBLE
        topBar.removeCallbacks(hideBarRunnable)
        topBar.postDelayed(hideBarRunnable, 3000)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        return when (keyCode) {
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                scheduleHideBar()
                true
            }
            KeyEvent.KEYCODE_BACK -> {
                finish(); true
            }
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
                player?.let { if (it.isPlaying) it.pause() else it.play() }
                true
            }
            else -> super.onKeyDown(keyCode, event)
        }
    }

    override fun onStop() {
        super.onStop()
        player?.pause()
    }

    override fun onDestroy() {
        super.onDestroy()
        player?.release()
        player = null
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            enterPictureInPictureMode(
                PictureInPictureParams.Builder()
                    .setAspectRatio(Rational(16, 9))
                    .build()
            )
        }
    }

    private fun hideSystemUI() {
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            or View.SYSTEM_UI_FLAG_FULLSCREEN
            or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
        )
    }
}
