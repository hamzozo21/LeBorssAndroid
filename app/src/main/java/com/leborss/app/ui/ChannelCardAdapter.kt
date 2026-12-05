package com.leborss.app.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.leborss.app.R
import com.leborss.app.data.Channel
import com.leborss.app.data.isLive

/** Grid/list card — used in ChannelListFragment */
class ChannelCardAdapter(
    private val onItemClick: (Channel) -> Unit,
    private val onItemLongClick: (Channel) -> Boolean = { false }
) : RecyclerView.Adapter<ChannelCardAdapter.VH>() {

    private val items = mutableListOf<Channel>()

    fun submitList(list: List<Channel>) {
        val diff = DiffUtil.calculateDiff(object : DiffUtil.Callback() {
            override fun getOldListSize() = items.size
            override fun getNewListSize() = list.size
            override fun areItemsTheSame(o: Int, n: Int) = items[o].url == list[n].url
            override fun areContentsTheSame(o: Int, n: Int) = items[o] == list[n]
        })
        items.clear()
        items.addAll(list)
        diff.dispatchUpdatesTo(this)
    }

    override fun getItemCount() = items.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_channel_row, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(h: VH, position: Int) {
        val ch = items[position]
        h.name.text = ch.name
        h.group.text = ch.group.ifBlank { if (ch.isLive()) "Live" else ch.type.name }
        if (ch.logo.isNotBlank()) {
            Glide.with(h.logo)
                .load(ch.logo)
                .diskCacheStrategy(DiskCacheStrategy.ALL)
                .placeholder(android.R.color.darker_gray)
                .error(android.R.color.darker_gray)
                .into(h.logo)
        } else {
            h.logo.setImageResource(android.R.color.darker_gray)
        }
        h.itemView.setOnClickListener { onItemClick(ch) }
        h.itemView.setOnLongClickListener { onItemLongClick(ch) }
        // TV focus highlight
        h.itemView.isFocusable = true
        h.itemView.setOnFocusChangeListener { v, focused ->
            v.alpha = if (focused) 1f else 0.85f
            v.scaleX = if (focused) 1.04f else 1f
            v.scaleY = if (focused) 1.04f else 1f
        }
    }

    class VH(view: View) : RecyclerView.ViewHolder(view) {
        val logo: ImageView = view.findViewById(R.id.ch_logo)
        val name: TextView = view.findViewById(R.id.ch_name)
        val group: TextView = view.findViewById(R.id.ch_group)
    }
}
