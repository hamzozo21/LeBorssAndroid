package com.leborss.app.data

object M3uParser {

    private val VOD_KEYWORDS = listOf(
        "vod", "movie", "film", "cinema", "cine", "movies",
        "series", "serie", "tv show", "tvshow", "episode"
    )
    private val SERIES_KEYWORDS = listOf(
        "series", "serie", "tv show", "tvshow", "episode", "saison", "season", "s0", "s1", "s2", "s3", "e0", "e1", "e2"
    )

    fun parse(text: String): List<Channel> {
        val channels = mutableListOf<Channel>()
        val lines = text.lines()
        var num = 1
        var i = 0

        while (i < lines.size) {
            val line = lines[i].trim()
            if (line.startsWith("#EXTINF")) {
                val name = extractName(line)
                val logo = extractAttr(line, "tvg-logo") ?: extractAttr(line, "logo") ?: ""
                val group = extractAttr(line, "group-title") ?: ""

                // Find the URL on the next non-empty, non-comment line
                var urlLine = ""
                var j = i + 1
                while (j < lines.size) {
                    val candidate = lines[j].trim()
                    if (candidate.isNotEmpty() && !candidate.startsWith("#")) {
                        urlLine = candidate
                        i = j
                        break
                    }
                    j++
                }

                if (urlLine.startsWith("http") || urlLine.startsWith("rtmp") || urlLine.startsWith("rtsp")) {
                    val type = detectType(name, group, urlLine)
                    channels.add(Channel(num++, name, urlLine, logo, group, type))
                }
            }
            i++
        }

        return channels
    }

    // Version streaming : parse une seule ligne #EXTINF + son URL
    fun parseLine(extinf: String, url: String, num: Int): Channel? {
        if (!url.startsWith("http") && !url.startsWith("rtmp") && !url.startsWith("rtsp")) return null
        val name = extractName(extinf)
        val logo = extractAttr(extinf, "tvg-logo") ?: extractAttr(extinf, "logo") ?: ""
        val group = extractAttr(extinf, "group-title") ?: ""
        val type = detectType(name, group, url)
        return Channel(num, name, url, logo, group, type)
    }

    private fun extractName(line: String): String {
        val comma = line.lastIndexOf(',')
        return if (comma >= 0) line.substring(comma + 1).trim() else "Unknown"
    }

    private fun extractAttr(line: String, attr: String): String? {
        val pattern = Regex("""$attr\s*=\s*"([^"]*?)"""", RegexOption.IGNORE_CASE)
        return pattern.find(line)?.groupValues?.get(1)?.takeIf { it.isNotEmpty() }
    }

    private fun detectType(name: String, group: String, url: String): ChannelType {
        val combined = "$name $group $url".lowercase()
        if (SERIES_KEYWORDS.any { combined.contains(it) }) return ChannelType.SERIES
        if (VOD_KEYWORDS.any { combined.contains(it) }) return ChannelType.MOVIE
        // URL patterns for VOD: contains /movie/ or /series/ path segments
        if (url.contains("/movie/") || url.contains("/vod/")) return ChannelType.MOVIE
        if (url.contains("/series/")) return ChannelType.SERIES
        // Extension-based: .mp4 .mkv = VOD
        val path = url.substringBefore("?").lowercase()
        if (path.endsWith(".mp4") || path.endsWith(".mkv") || path.endsWith(".avi")) return ChannelType.MOVIE
        return ChannelType.LIVE
    }
}
