package com.leborss.app.data

import androidx.compose.runtime.mutableStateMapOf
import com.leborss.app.data.db.SettingDao
import com.leborss.app.data.db.SettingEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Magasin de réglages réactif, adossé à Room (table setting, clé/valeur).
 * Le cache est un mutableStateMap : lu dans un @Composable, il déclenche une
 * recomposition quand une valeur change (donc l'UI reflète le réglage aussitôt).
 * Lu hors composition (intercepteur OkHttp, lecteur), il renvoie la valeur courante.
 */
class SettingsStore(private val dao: SettingDao) {
    private val cache = mutableStateMapOf<String, String>()
    private val scope = CoroutineScope(Dispatchers.IO)

    /** Chargé une fois au démarrage (table minuscule). */
    suspend fun load() { dao.all().forEach { cache[it.key] = it.value } }

    fun get(key: String, def: String): String = cache[key] ?: def
    fun bool(key: String, def: Boolean): Boolean = cache[key]?.toBooleanStrictOrNull() ?: def

    fun set(key: String, value: String) {
        cache[key] = value
        scope.launch { dao.put(SettingEntity(key, value)) }
    }
    fun setBool(key: String, value: Boolean) = set(key, value.toString())

    /** Instantané complet (pour la sauvegarde). */
    fun snapshot(): Map<String, String> = cache.toMap()
    fun restore(map: Map<String, String>) { map.forEach { (k, v) -> set(k, v) } }

    // --- Valeurs dérivées lues par d'autres couches ---
    val userAgent: String get() = get("user_agent", "VLC/3.0.20 LibVLC/3.0.20").ifBlank { "VLC/3.0.20 LibVLC/3.0.20" }
    val bufferMs: Int get() = when (get("buffer", "Moyen")) {
        "Petit" -> 15_000; "Grand" -> 60_000; "Très grand" -> 120_000; else -> 30_000
    }
}
