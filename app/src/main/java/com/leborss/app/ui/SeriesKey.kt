package com.leborss.app.ui

/** Regroupement des épisodes M3U sous un même titre de série, et extraction saison/épisode. */
object SeriesKey {
    // "S03 E04", "S03E04", "s3e4", " - S03E04 - ..."
    private val SE = Regex("(?i)\\s*[-_.·]*\\s*s\\s?\\d{1,3}\\s*[-_.·x]?\\s*e\\s?\\d{1,4}.*$")
    private val SAISON = Regex("(?i)\\s*[-_.·]*\\s*(saison|season)\\s?\\d{1,3}.*$")
    private val EPONLY = Regex("(?i)\\s*[-_.·]*\\s*(episode|épisode|ep)\\s?\\d{1,4}.*$")

    private val SE_NUM = Regex("(?i)s\\s?(\\d{1,3})\\s*[-_.·x]?\\s*e\\s?(\\d{1,4})")
    private val SAISON_NUM = Regex("(?i)(?:saison|season)\\s?(\\d{1,3})")
    private val EP_NUM = Regex("(?i)(?:episode|épisode|\\bep)\\s?(\\d{1,4})")

    /** Titre de base, sans le marqueur saison/épisode. */
    fun base(title: String): String {
        var t = title
        t = SE.replace(t, "")
        t = SAISON.replace(t, "")
        t = EPONLY.replace(t, "")
        return t.trim(' ', '-', '_', '.', ':', '·').ifBlank { title.trim() }
    }

    /** (saison, épisode) déduits du titre. Saison 1 par défaut. */
    fun seasonEpisode(title: String): Pair<Int, Int?> {
        SE_NUM.find(title)?.let { return (it.groupValues[1].toIntOrNull() ?: 1) to it.groupValues[2].toIntOrNull() }
        val s = SAISON_NUM.find(title)?.groupValues?.get(1)?.toIntOrNull() ?: 1
        val e = EP_NUM.find(title)?.groupValues?.get(1)?.toIntOrNull()
        return s to e
    }
}
