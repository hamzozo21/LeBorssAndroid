package com.leborss.app.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.leborss.app.R
import com.leborss.app.data.ChannelRepo
import kotlinx.coroutines.launch

class SettingsFragment : Fragment() {

    private lateinit var inputUrl: EditText
    private lateinit var btnLoad: Button
    private lateinit var loadProgress: ProgressBar
    private lateinit var loadStatus: TextView
    private lateinit var statsContainer: LinearLayout
    private lateinit var statLive: TextView
    private lateinit var statMovies: TextView
    private lateinit var statSeries: TextView
    private lateinit var btnReload: Button

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        return inflater.inflate(R.layout.fragment_settings, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        inputUrl = view.findViewById(R.id.input_url)
        btnLoad = view.findViewById(R.id.btn_load)
        loadProgress = view.findViewById(R.id.load_progress)
        loadStatus = view.findViewById(R.id.load_status)
        statsContainer = view.findViewById(R.id.stats_container)
        statLive = view.findViewById(R.id.stat_live)
        statMovies = view.findViewById(R.id.stat_movies)
        statSeries = view.findViewById(R.id.stat_series)
        btnReload = view.findViewById(R.id.btn_reload)

        // Pre-fill saved URL
        val savedUrl = requireContext()
            .getSharedPreferences("leborss", android.content.Context.MODE_PRIVATE)
            .getString("m3u_url", null)
            ?: requireContext()
                .getSharedPreferences("leborss_client", android.content.Context.MODE_PRIVATE)
                .getString("m3u_url", null)
        if (!savedUrl.isNullOrBlank()) inputUrl.setText(savedUrl)

        if (ChannelRepo.isLoaded()) showStats()

        btnLoad.setOnClickListener {
            val url = inputUrl.text.toString().trim()
            if (url.isBlank()) {
                loadStatus.text = "⚠ Entrez une URL valide"
                loadStatus.visibility = View.VISIBLE
                return@setOnClickListener
            }
            loadPlaylist(url)
        }

        btnReload.setOnClickListener {
            val url = inputUrl.text.toString().trim()
            if (url.isNotBlank()) loadPlaylist(url)
        }
    }

    private fun loadPlaylist(url: String) {
        loadProgress.visibility = View.VISIBLE
        loadStatus.visibility = View.VISIBLE
        loadStatus.text = "Chargement en cours…"
        btnLoad.isEnabled = false
        statsContainer.visibility = View.GONE

        val appContext = requireContext().applicationContext
        lifecycleScope.launch {
            val ok = ChannelRepo.load(url, appContext)
            if (!isAdded) return@launch  // Fragment détaché pendant le chargement
            loadProgress.visibility = View.GONE
            btnLoad.isEnabled = true
            if (ok) {
                loadStatus.text = "✓ ${ChannelRepo.channels.size} chaînes chargées"
                showStats()
                (activity as? MainActivity)?.onPlaylistLoaded()
            } else {
                loadStatus.text = "✗ ${ChannelRepo.loadError ?: "Erreur inconnue"}"
            }
        }
    }

    private fun showStats() {
        statsContainer.visibility = View.VISIBLE
        statLive.text = "📡\n${ChannelRepo.liveChannels.size}\nLive"
        statMovies.text = "🎬\n${ChannelRepo.movies.size}\nFilms"
        statSeries.text = "📺\n${ChannelRepo.series.size}\nSéries"
    }
}
