package com.leborss.app.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.leborss.app.R
import com.leborss.app.data.Channel
import com.leborss.app.data.ChannelRepo

class HomeFragment : Fragment() {

    private lateinit var heroImg: ImageView
    private lateinit var heroTitle: TextView
    private lateinit var heroMeta: TextView
    private lateinit var heroBadge: TextView
    private lateinit var rvLive: RecyclerView
    private lateinit var rvMovies: RecyclerView
    private lateinit var rvSeries: RecyclerView

    private val liveAdapter = ChannelCardAdapter(onItemClick = { ch -> playChannel(ch) })
    private val moviesAdapter = PosterAdapter { ch -> playChannel(ch) }
    private val seriesAdapter = PosterAdapter { ch -> playChannel(ch) }

    private var heroChannel: Channel? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        return inflater.inflate(R.layout.fragment_home, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        heroImg = view.findViewById(R.id.hero_img)
        heroTitle = view.findViewById(R.id.hero_title)
        heroMeta = view.findViewById(R.id.hero_meta)
        heroBadge = view.findViewById(R.id.hero_badge)
        rvLive = view.findViewById(R.id.rv_live)
        rvMovies = view.findViewById(R.id.rv_movies)
        rvSeries = view.findViewById(R.id.rv_series)

        setupRecyclerViews()

        view.findViewById<TextView>(R.id.see_all_live)?.setOnClickListener {
            (activity as? MainActivity)?.navigateTo(R.id.nav_btn_live)
        }
        view.findViewById<TextView>(R.id.see_all_movies)?.setOnClickListener {
            (activity as? MainActivity)?.navigateTo(R.id.nav_btn_movies)
        }
        view.findViewById<TextView>(R.id.see_all_series)?.setOnClickListener {
            (activity as? MainActivity)?.navigateTo(R.id.nav_btn_series)
        }

        view.findViewById<View>(R.id.hero_container)?.setOnClickListener {
            heroChannel?.let { playChannel(it) }
        }

        if (ChannelRepo.isLoaded()) populateContent()
    }

    private fun setupRecyclerViews() {
        fun horizontal() = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        rvLive.layoutManager = horizontal(); rvLive.adapter = liveAdapter
        rvMovies.layoutManager = horizontal(); rvMovies.adapter = moviesAdapter
        rvSeries.layoutManager = horizontal(); rvSeries.adapter = seriesAdapter
    }

    fun populateContent() {
        if (!isAdded || !::heroImg.isInitialized) return

        if (!ChannelRepo.isLoaded()) {
            heroTitle.text = "LeBorss"
            heroMeta.text = "Allez dans ⚙️ Paramètres pour charger une playlist"
            heroBadge.visibility = View.GONE
            return
        }

        val live = ChannelRepo.liveChannels.take(30)
        val movies = ChannelRepo.movies.shuffled().take(30)
        val series = ChannelRepo.series.shuffled().take(30)

        liveAdapter.submitList(live)
        moviesAdapter.submitList(movies)
        seriesAdapter.submitList(series)

        val featured = (live + movies).firstOrNull { it.logo.isNotBlank() }
            ?: live.firstOrNull()
            ?: movies.firstOrNull()
        heroChannel = featured

        if (featured != null) {
            heroTitle.text = featured.name
            heroMeta.text = featured.group.ifBlank { "${ChannelRepo.channels.size} chaînes · LeBorss TV" }
            heroBadge.visibility = View.VISIBLE
            if (featured.logo.isNotBlank()) {
                Glide.with(this)
                    .load(featured.logo)
                    .diskCacheStrategy(DiskCacheStrategy.ALL)
                    .centerCrop()
                    .into(heroImg)
            }
        } else {
            heroTitle.text = "LeBorss TV"
            heroMeta.text = "${ChannelRepo.channels.size} chaînes disponibles"
            heroBadge.visibility = View.GONE
        }
    }

    private fun playChannel(ch: Channel) {
        PlayerActivity.start(requireContext(), ch.url, ch.name)
    }
}
