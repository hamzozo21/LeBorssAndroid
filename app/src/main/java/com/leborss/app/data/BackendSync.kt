package com.leborss.app.data

import android.content.Context
import android.provider.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

/**
 * Synchronisation avec le backend d'administration (Firestore via API REST).
 *
 * Flux : chaque appli a un identifiant (ANDROID_ID). Depuis la page admin, on écrit
 * dans Firestore un document `devices/{ID}` avec la playlist et l'abonnement du client.
 * L'app lit ce document et applique : ajoute la playlist + active l'abonnement.
 *
 * Config Firebase récupérée automatiquement via l'URL réservée de Firebase Hosting
 * (`/__/firebase/init.json`) — rien à coller manuellement.
 *
 * Schéma Firestore attendu (collection `devices`, doc = ANDROID_ID) :
 *   playlist  (string)  : URL M3U / get.php
 *   name      (string)  : nom de la liste (optionnel)
 *   active    (bool)    : abonnement actif
 *   expires   (string)  : date d'expiration (optionnel, ISO)
 *   revoke    (bool)    : si true, supprime la playlist gérée
 */
object BackendSync {
    private const val HOSTING = "https://leborss-licence.web.app"

    fun deviceId(context: Context): String =
        runCatching {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: "unknown"

    /** Récupère apiKey + projectId depuis Firebase Hosting (public). */
    private fun fetchFirebaseConfig(http: OkHttpClient): Pair<String, String>? = runCatching {
        http.newCall(Request.Builder().url("$HOSTING/__/firebase/init.json").build()).execute().use { r ->
            if (!r.isSuccessful) return null
            val o = JSONObject(r.body?.string() ?: return null)
            val key = o.optString("apiKey").takeIf { it.isNotBlank() } ?: return null
            val pid = o.optString("projectId").takeIf { it.isNotBlank() } ?: return null
            key to pid
        }
    }.getOrNull()

    /** Lit le document Firestore devices/{id}. Renvoie les champs utiles, ou null. */
    private fun fetchDeviceDoc(http: OkHttpClient, apiKey: String, projectId: String, id: String): JSONObject? = runCatching {
        val url = "https://firestore.googleapis.com/v1/projects/$projectId/databases/(default)/documents/devices/$id?key=$apiKey"
        http.newCall(Request.Builder().url(url).build()).execute().use { r ->
            if (!r.isSuccessful) return null   // 404 = pas encore configuré, 403 = règles
            JSONObject(r.body?.string() ?: return null).optJSONObject("fields")
        }
    }.getOrNull()

    private fun str(fields: JSONObject, k: String): String? =
        fields.optJSONObject(k)?.optString("stringValue")?.takeIf { it.isNotBlank() }
    private fun bool(fields: JSONObject, k: String): Boolean =
        fields.optJSONObject(k)?.optBoolean("booleanValue", false) ?: false

    /**
     * Applique la config distante : playlist + abonnement. Best-effort (silencieux si réseau/absent).
     * Renvoie true si quelque chose a changé.
     */
    suspend fun sync(context: Context, container: AppContainer): Boolean = withContext(Dispatchers.IO) {
        val http = container.http
        val (apiKey, projectId) = fetchFirebaseConfig(http) ?: return@withContext false
        val id = deviceId(context)
        val fields = fetchDeviceDoc(http, apiKey, projectId, id) ?: return@withContext false
        var changed = false
        val s = container.settings

        // Abonnement : on active si le backend le dit (on ne révoque pas l'essai local autrement).
        if (bool(fields, "active")) {
            if (s.get("licensed", "0") != "1") { s.set("licensed", "1"); changed = true }
            str(fields, "expires")?.let { s.set("license_expires", it) }
        }

        // Playlist gérée : on l'ajoute/remplace si elle a changé ; on supprime si revoke.
        val playlist = str(fields, "playlist")
        val name = str(fields, "name") ?: "Ma playlist"
        when {
            bool(fields, "revoke") -> {
                if (s.get("managed_playlist", "").isNotBlank()) {
                    runCatching { container.channelRepo.deleteManagedSource() }
                    s.set("managed_playlist", ""); changed = true
                }
            }
            playlist != null && playlist != s.get("managed_playlist", "") -> {
                runCatching { container.channelRepo.addM3u(name, playlist) }
                s.set("managed_playlist", playlist); changed = true
            }
        }
        changed
    }
}
