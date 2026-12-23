package com.leborss.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.leborss.app.ui.LivePreview
import com.leborss.app.ui.container
import com.leborss.app.ui.theme.LeBorss
import kotlinx.coroutines.flow.first

/**
 * Fond d'affiche commun aux pages sans panneau de catégories
 * (Accueil, Favoris, Guide, Recherche, Réglages).
 * L'opacité (clé opKey) règle la noirceur du voile par-dessus l'affiche :
 * 0 % = voile transparent (on voit l'affiche), 100 % = voile sombre opaque.
 * Chaque page a sa propre clé, donc son propre réglage indépendant.
 */
@Composable
fun PageBackdrop(
    opKey: String,
    model: String? = null,
    defaultOp: String = "80 %",
    content: @Composable BoxScope.() -> Unit,
) {
    val c = container()
    val alpha = LivePreview.frac(c.settings.get(opKey, defaultOp))
    // Affiche propre à la page (fournie par la page) ; repli : 1re affiche de la source.
    val fallback by produceState<String?>(initialValue = null, model) {
        if (model == null) runCatching {
            val sid = c.channelRepo.activeSource()?.id
            if (sid != null) {
                val list = c.channelRepo.movies(sid).first { it.isNotEmpty() }
                value = list.firstOrNull { !it.poster.isNullOrBlank() }?.poster
            }
        }
    }
    val img = model ?: fallback
    // Publie l'affiche au scaffold : elle s'affiche aussi DERRIÈRE le menu de gauche,
    // dont l'opacité (réglée par page) peut alors la révéler.
    androidx.compose.runtime.LaunchedEffect(img) {
        LivePreview.channel = null
        LivePreview.imageUrl = img
        LivePreview.active = img != null
    }
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose { LivePreview.active = false; LivePreview.imageUrl = null }
    }
    Box(Modifier.fillMaxSize()) {
        if (img != null) {
            AsyncImage(model = img, contentDescription = null, contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter, modifier = Modifier.fillMaxSize())
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = alpha)))
        } else {
            Box(Modifier.fillMaxSize().background(LeBorss.colors.bg))
        }
        content()
    }
}
