package com.leborss.app.ui

/** Filtre « mode enfant » : masque les contenus adultes par mots-clés. */
object Kids {
    private val ADULT = listOf(
        "xxx", "adult", "adulte", "porn", "+18", "18+", "sexe", " sex",
        "nsfw", "erotic", "érotique", "hentai", "sextv",
    )
    fun adult(s: String?): Boolean {
        val t = s?.lowercase() ?: return false
        return ADULT.any { t.contains(it) }
    }
}
