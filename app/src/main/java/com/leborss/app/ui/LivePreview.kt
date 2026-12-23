package com.leborss.app.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.leborss.app.data.db.ChannelEntity

/**
 * État partagé de l'aperçu live : permet d'afficher la chaîne en lecture EN FOND
 * de tout le Scaffold (derrière le menu, les catégories et la liste), pour que ces
 * panneaux puissent avoir une opacité réglable et laisser voir la vidéo.
 */
object LivePreview {
    var channel by mutableStateOf<ChannelEntity?>(null)   // vidéo live en fond
    var imageUrl by mutableStateOf<String?>(null)         // image de fond (Films/Séries)
    var active by mutableStateOf(false)   // vrai quand un fond doit s'afficher

    /** Convertit un réglage "80 %" en fraction 0..1. */
    fun frac(value: String): Float =
        (value.filter { it.isDigit() }.toIntOrNull() ?: 100).coerceIn(0, 100) / 100f
}
