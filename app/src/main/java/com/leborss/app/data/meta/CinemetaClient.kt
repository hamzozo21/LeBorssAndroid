package com.leborss.app.data.meta

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder

/** Jaquettes via Cinemeta (Stremio) — base publique, sans clé API. */
class CinemetaClient(private val http: OkHttpClient, private val json: Json) {

    suspend fun poster(title: String, series: Boolean): String? = withContext(Dispatchers.IO) {
        val type = if (series) "series" else "movie"
        val q = URLEncoder.encode(title, "UTF-8")
        val url = "https://v3-cinemeta.strem.io/catalog/$type/top/search=$q.json"
        runCatching {
            http.newCall(Request.Builder().url(url).header("User-Agent", "LeBorss").build()).execute().use { r ->
                if (!r.isSuccessful) return@use null
                val body = r.body?.string() ?: return@use null
                val metas = json.parseToJsonElement(body).jsonObject["metas"]?.jsonArray ?: return@use null
                metas.firstOrNull()?.jsonObject?.get("poster")?.jsonPrimitive?.content?.takeIf { it.isNotBlank() }
            }
        }.getOrNull()
    }

    data class Meta(
        val plot: String?, val backdrop: String?, val poster: String?,
        val cast: String?, val genre: String?, val year: String?, val director: String?,
    )

    /** Fiche complète (synopsis, fond, casting) pour une série/film M3U. */
    suspend fun meta(title: String, series: Boolean): Meta? = withContext(Dispatchers.IO) {
        val type = if (series) "series" else "movie"
        val q = URLEncoder.encode(title, "UTF-8")
        runCatching {
            // 1) recherche -> id
            val searchUrl = "https://v3-cinemeta.strem.io/catalog/$type/top/search=$q.json"
            val id = http.newCall(Request.Builder().url(searchUrl).header("User-Agent", "LeBorss").build()).execute().use { r ->
                if (!r.isSuccessful) return@use null
                val body = r.body?.string() ?: return@use null
                json.parseToJsonElement(body).jsonObject["metas"]?.jsonArray
                    ?.firstOrNull()?.jsonObject?.get("id")?.jsonPrimitive?.content
            } ?: return@runCatching null
            // 2) fiche complète
            val metaUrl = "https://v3-cinemeta.strem.io/meta/$type/$id.json"
            http.newCall(Request.Builder().url(metaUrl).header("User-Agent", "LeBorss").build()).execute().use { r ->
                if (!r.isSuccessful) return@use null
                val body = r.body?.string() ?: return@use null
                val m = json.parseToJsonElement(body).jsonObject["meta"]?.jsonObject ?: return@use null
                fun str(k: String) = m[k]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() }
                fun arr(k: String) = m[k]?.jsonArray?.mapNotNull { it.jsonPrimitive.content }?.filter { it.isNotBlank() }
                Meta(
                    plot = str("description"),
                    backdrop = str("background"),
                    poster = str("poster"),
                    cast = arr("cast")?.take(12)?.joinToString(", "),
                    genre = arr("genres")?.take(3)?.joinToString(", "),
                    year = str("releaseInfo")?.take(4),
                    director = arr("director")?.firstOrNull(),
                )
            }
        }.getOrNull()
    }
}
