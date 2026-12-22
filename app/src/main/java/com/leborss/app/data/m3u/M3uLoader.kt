package com.leborss.app.data.m3u

import com.leborss.app.data.db.ChannelEntity

/** Parseur M3U minimal -> ChannelEntity (groupName depuis group-title). */
object M3uLoader {
    private val NAME = Regex(",(.*)$")
    private fun attr(line: String, key: String): String? =
        Regex("$key=\"([^\"]*)\"").find(line)?.groupValues?.getOrNull(1)?.ifBlank { null }

    fun parse(sourceId: Long, text: String): List<ChannelEntity> {
        val channels = mutableListOf<ChannelEntity>()
        val lines = text.lines()
        var i = 0
        var num = 1
        while (i < lines.size) {
            val line = lines[i].trim()
            if (line.startsWith("#EXTINF")) {
                val name = NAME.find(line)?.groupValues?.getOrNull(1)?.trim().orEmpty()
                val logo = attr(line, "tvg-logo")
                val group = attr(line, "group-title") ?: "Autres"
                val epgId = attr(line, "tvg-id")
                var j = i + 1
                var url = ""
                while (j < lines.size) {
                    val c = lines[j].trim()
                    if (c.isNotEmpty() && !c.startsWith("#")) { url = c; break }
                    j++
                }
                if (url.isNotEmpty() && name.isNotEmpty()) {
                    channels += ChannelEntity(
                        sourceId = sourceId, number = num++, name = name,
                        logo = logo, groupName = group, streamUrl = url, epgChannelId = epgId,
                    )
                }
                i = j + 1
            } else i++
        }
        return channels
    }
}
