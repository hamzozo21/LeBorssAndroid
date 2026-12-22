package com.leborss.app.ui

import com.leborss.app.data.db.MovieEntity
import com.leborss.app.data.db.SeriesEntity

/**
 * Cache mémoire léger pour éviter le clignotement en changeant d'onglet :
 * la source active et les listes déjà chargées servent de valeur initiale,
 * donc l'écran s'affiche instantanément avec le contenu, sans spinner.
 */
object HomeCache {
    @Volatile var sourceId: Long? = null
    @Volatile var movies: List<MovieEntity> = emptyList()
    @Volatile var series: List<SeriesEntity> = emptyList()
}
