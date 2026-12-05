package com.leborss.app.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.leborss.app.R
import com.leborss.app.data.Channel

/** Horizontal poster row — Films / Séries in HomeFragment */
class PosterAdapter(
    private val onItemClick: (Channel) -> Unit
) : RecyclerView.Adapter<PosterAdapter.VH>() {

    private val items = mutableListOf<Channel>()

    fun submitList(list: List<Channel>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }

    override fun getItemCount() = items.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_poster_card, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(h: VH, position: Int) {
        val ch = items[position]
        h.title.text = ch.name
        if (ch.logo.isNotBlank()) {
            Glide.with(h.img)
                .load(ch.logo)
                .diskCacheStrategy(DiskCacheStrategy.ALL)
                .centerCrop()
                .placeholder(android.R.color.darker_gray)
                .into(h.img)
        } else {
            h.img.setImageResource(android.R.color.darker_gray)
        }
        h.itemView.setOnClickListener { onItemClick(ch) }
        h.itemView.isFocusable = true
        h.itemView.setOnFocusChangeListener { v, focused ->
            v.scaleX = if (focused) 1.08f else 1f
            v.scaleY = if (focused) 1.08f else 1f
            v.elevation = if (focused) 12f else 2f
        }
    }

    class VH(view: View) : RecyclerView.ViewHolder(view) {
        val img: ImageView = view.findViewById(R.id.poster_img)
        val title: TextView = view.findViewById(R.id.poster_title)
    }
}
