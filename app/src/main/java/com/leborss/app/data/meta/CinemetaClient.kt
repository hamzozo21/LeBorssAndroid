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
}
