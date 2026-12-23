package com.leborss.app.data.m3u

import com.leborss.app.data.db.ChannelEntity

/** Parseur M3U -> ChannelEntity. Version streaming pour éviter l'OutOfMemory. */
object M3uLoader {
    @PublishedApi internal fun attr(line: String, key: String): String? =
        Regex("$key=\"([^\"]*)\"").find(line)?.groupValues?.getOrNull(1)?.ifBlank { null }

    /** Titre affiché = texte après le dernier guillemet (fin des attributs) puis la virgule.
     *  Évite de capturer les virgules présentes dans l'URL du logo (ex. 0,190,281_.jpg). */
    @PublishedApi internal fun titleOf(line: String): String {
        val q = line.lastIndexOf('"')
        val seg = if (q >= 0) line.substring(q + 1) else line
        return (if (seg.contains(',')) seg.substringAfter(",") else line.substringAfterLast(",")).trim()
    }

    /** Parse ligne par ligne et émet chaque chaîne (pas de grande liste en mémoire). */
    inline fun parseStreaming(
        sourceId: Long,
        lines: Iterator<String>,
        startNum: Int = 1,
        onTvgUrl: (String) -> Unit = {},
        emit: (ChannelEntity) -> Unit,
    ): Int {
        var num = startNum
        var pendingName: String? = null
        var pendingLogo: String? = null
        var pendingGroup: String? = null
        var pendingEpg: String? = null
        while (lines.hasNext()) {
            val line = lines.next().trim()
            when {
                line.startsWith("#EXTM3U") -> {
                    (attr(line, "url-tvg") ?: attr(line, "x-tvg-url"))?.let { onTvgUrl(it) }
                }
                line.startsWith("#EXTINF") -> {
                    pendingName = titleOf(line)
                    pendingLogo = attr(line, "tvg-logo")
                    pendingGroup = attr(line, "group-title") ?: "Autres"
                    pendingEpg = attr(line, "tvg-id")
                }
                line.isNotEmpty() && !line.startsWith("#") && pendingName != null -> {
                    if (pendingName!!.isNotEmpty()) {
                        emit(
                            ChannelEntity(
                                sourceId = sourceId, number = num++, name = pendingName!!,
                                logo = pendingLogo, groupName = pendingGroup,
                                streamUrl = line, epgChannelId = pendingEpg,
                            )
                        )
                    }
                    pendingName = null
                }
            }
        }
        return num - startNum
    }

    /** Variante pour un texte déjà en mémoire (fichier local). */
    fun parse(sourceId: Long, text: String): List<ChannelEntity> {
        val out = ArrayList<ChannelEntity>()
        parseStreaming(sourceId, text.lineSequence().iterator()) { out += it }
        return out
    }
}
