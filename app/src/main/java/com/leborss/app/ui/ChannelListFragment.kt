package com.leborss.app.ui

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.leborss.app.R
import com.leborss.app.data.Channel
import com.leborss.app.data.ChannelRepo
import com.leborss.app.data.ChannelType

class ChannelListFragment : Fragment() {

    companion object {
        const val ARG_TYPE = "type"
        fun forType(type: ChannelType): ChannelListFragment {
            return ChannelListFragment().also {
                it.arguments = Bundle().apply { putString(ARG_TYPE, type.name) }
            }
        }
        fun forAll(): ChannelListFragment = ChannelListFragment()
    }

    private lateinit var rv: RecyclerView
    private lateinit var searchInput: EditText
    private lateinit var listTitle: TextView
    private val adapter = ChannelCardAdapter({ ch -> playChannel(ch) })
    private var filterType: ChannelType? = null
    private var allChannels: List<Channel> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        filterType = arguments?.getString(ARG_TYPE)?.let { ChannelType.valueOf(it) }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        return inflater.inflate(R.layout.fragment_channel_list, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        rv = view.findViewById(R.id.channels_rv)
        searchInput = view.findViewById(R.id.search_input)
        listTitle = view.findViewById(R.id.list_title)

        rv.layoutManager = LinearLayoutManager(requireContext())
        rv.adapter = adapter
        rv.setHasFixedSize(true)

        loadChannels()

        searchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) { filterChannels(s.toString()) }
        })
    }

    private fun loadChannels() {
        allChannels = when (filterType) {
            ChannelType.LIVE -> ChannelRepo.liveChannels
            ChannelType.MOVIE -> ChannelRepo.movies
            ChannelType.SERIES -> ChannelRepo.series
            null -> ChannelRepo.channels
        }
        listTitle.text = when (filterType) {
            ChannelType.LIVE -> "📡 ${allChannels.size} chaînes live"
            ChannelType.MOVIE -> "🎬 ${allChannels.size} films"
            ChannelType.SERIES -> "📺 ${allChannels.size} séries"
            null -> "▶ ${allChannels.size} chaînes"
        }
        adapter.submitList(allChannels)
    }

    private fun filterChannels(query: String) {
        val filtered = if (query.isBlank()) allChannels
        else allChannels.filter {
            it.name.contains(query, ignoreCase = true) ||
            it.group.contains(query, ignoreCase = true)
        }
        adapter.submitList(filtered)
    }

    fun reload() {
        if (!isAdded || !::listTitle.isInitialized) return  // onViewCreated pas encore terminé
        loadChannels()
    }

    private fun playChannel(ch: Channel) {
        PlayerActivity.start(requireContext(), ch.url, ch.name)
    }
}
