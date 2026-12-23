package com.leborss.app.ui

/** Détecte les catégories/chaînes françaises pour les placer en tête. */
object Fr {
    private val RE = Regex("(^|[^a-z])fr([^a-z]|$)")
    fun isFrench(s: String?): Boolean {
        val t = s?.lowercase() ?: return false
        return t.contains("franç") || t.contains("france") || RE.containsMatchIn(t)
    }
}
