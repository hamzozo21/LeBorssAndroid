package com.leborss.app.data

data class Channel(
    val num: Int,
    val name: String,
    val url: String,
    val logo: String,
    val group: String,
    val type: ChannelType
)

enum class ChannelType { LIVE, MOVIE, SERIES }

fun Channel.isMovie() = type == ChannelType.MOVIE
fun Channel.isSeries() = type == ChannelType.SERIES
fun Channel.isLive() = type == ChannelType.LIVE
