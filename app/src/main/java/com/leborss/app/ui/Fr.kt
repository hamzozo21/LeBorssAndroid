package com.leborss.app.ui

/** Détecte les catégories/chaînes françaises (préfixes FR ·, VF, French…). */
object Fr {
    private val RE = Regex("(^|[^a-z])(fr|vf|fra|vff)([^a-z]|$)")
    fun isFrench(s: String?): Boolean {
        val t = s?.lowercase()?.trim() ?: return false
        if (t.contains("franç") || t.contains("france") || t.contains("french")) return true
        return RE.containsMatchIn(t)
    }
}
