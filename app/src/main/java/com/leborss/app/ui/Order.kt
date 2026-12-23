package com.leborss.app.ui

/** Ordre personnalisé des catégories (bouquets), mémorisé par type. */
object CatOrder {
    private const val SEP = "\u0001"
    fun parse(s: String): List<String> = if (s.isBlank()) emptyList() else s.split(SEP)
    fun join(l: List<String>): String = l.joinToString(SEP)

    /** Fusionne l'ordre enregistré avec les catégories réelles (nouvelles à la fin). */
    fun merge(saved: List<String>, actual: List<String>): List<String> {
        val set = actual.toSet()
        val kept = saved.filter { it in set }
        val rest = actual.filterNot { it in kept }
        return kept + rest
    }

    /** Applique un ordre de noms à une liste d'éléments (stable, inconnus à la fin). */
    fun <T> apply(items: List<T>, order: List<String>, name: (T) -> String): List<T> {
        if (order.isEmpty()) return items
        val idx = order.withIndex().associate { it.value to it.index }
        return items.sortedBy { idx[name(it)] ?: Int.MAX_VALUE }
    }
}

/** Catégories masquées (désactivées) par type. */
object HiddenCats {
    private const val SEP = "\u0001"
    fun set(s: String): Set<String> = if (s.isBlank()) emptySet() else s.split(SEP).toSet()
    fun join(s: Set<String>): String = s.joinToString(SEP)
}
