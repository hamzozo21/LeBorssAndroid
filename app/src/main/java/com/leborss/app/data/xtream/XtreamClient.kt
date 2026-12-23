package com.leborss.app.data.xtream

import com.leborss.app.data.db.ChannelEntity
import com.leborss.app.data.db.MovieEntity
import com.leborss.app.data.db.SeriesEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.decodeFromJsonElement
import okhttp3.OkHttpClient
import okhttp3.Request

class XtreamException(message: String) : Exception(message)

private fun ratingOf(e: JsonElement?): String? {
    val v = runCatching { e?.jsonPrimitive?.content }.getOrNull()?.trim()
    if (v.isNullOrBlank()) return null
    val d = v.toDoubleOrNull() ?: return null
    return if (d > 0.0) (if (d == d.toInt().toDouble()) "${d.toInt()}.0" else v) else null
}

/**
 * Client Xtream Codes minimal pour la slice live.
 * server ex : http://exemple:8080  (sans slash final)
 */
class XtreamClient(
    private val http: OkHttpClient,
    private val json: Json,
) {
    private fun base(server: String, user: String, pass: String) =
        "${server.trimEnd('/')}/player_api.php?username=$user&password=$pass"

    private suspend fun get(url: String): String = withContext(Dispatchers.IO) {
        http.newCall(Request.Builder().url(url).build()).execute().use { resp ->
            if (!resp.isSuccessful) throw XtreamException("HTTP ${resp.code}")
            resp.body?.string() ?: throw XtreamException("Réponse vide")
        }
    }

    /** Vérifie les identifiants. Lève XtreamException si refusé. */
    suspend fun authenticate(server: String, user: String, pass: String) {
        val auth = json.decodeFromString<XtreamAuth>(get(base(server, user, pass)))
        if (auth.userInfo?.auth != 1)
            throw XtreamException("Identifiants Xtream refusés")
    }

    /** Charge catégories + chaînes live et les mappe vers des ChannelEntity. */
    suspend fun loadLive(
        sourceId: Long, server: String, user: String, pass: String,
    ): List<ChannelEntity> {
        val cats = json.decodeFromString<List<XtreamCategory>>(
            get("${base(server, user, pass)}&action=get_live_categories")
        )
        val streams = json.decodeFromString<List<XtreamStream>>(
            get("${base(server, user, pass)}&action=get_live_streams")
        )
        val catName = cats.associate { it.categoryId to it.categoryName }
        return streams.map { s ->
            ChannelEntity(
                sourceId = sourceId,
                number = s.num,
                name = s.name,
                logo = s.streamIcon,
                groupName = s.categoryId?.let { catName[it] } ?: "Autres",
                epgChannelId = s.epgChannelId?.ifBlank { null },
                streamUrl = "${server.trimEnd('/')}/live/$user/$pass/${s.streamId}.ts",
            )
        }
    }

    /** Films (VOD) -> MovieEntity. Résilient : un enregistrement mal formé est ignoré. */
    suspend fun loadVod(sourceId: Long, server: String, user: String, pass: String): List<MovieEntity> {
        val cats = runCatching {
            json.decodeFromString<List<XtreamCategory>>(get("${base(server, user, pass)}&action=get_vod_categories"))
        }.getOrDefault(emptyList())
        val catName = cats.associate { it.categoryId to it.categoryName }
        val arr = json.parseToJsonElement(
            get("${base(server, user, pass)}&action=get_vod_streams")).jsonArray
        return arr.mapNotNull { el ->
            runCatching { json.decodeFromJsonElement(XtreamVodStream.serializer(), el) }.getOrNull()
                ?.takeIf { it.name.isNotBlank() }?.let { v ->
                MovieEntity(
                    sourceId = sourceId, title = v.name, poster = v.streamIcon,
                    category = v.categoryId?.let { catName[it] },
                    rating = ratingOf(v.rating),
                    streamUrl = "${server.trimEnd('/')}/movie/$user/$pass/${v.streamId}.${v.containerExtension ?: "mp4"}",
                )
            }
        }
    }

    /** Séries (grille) -> SeriesEntity. Résilient : un enregistrement mal formé est ignoré. */
    suspend fun loadSeries(sourceId: Long, server: String, user: String, pass: String): List<SeriesEntity> {
        val cats = runCatching {
            json.decodeFromString<List<XtreamCategory>>(get("${base(server, user, pass)}&action=get_series_categories"))
        }.getOrDefault(emptyList())
        val catName = cats.associate { it.categoryId to it.categoryName }
        val arr = json.parseToJsonElement(
            get("${base(server, user, pass)}&action=get_series")).jsonArray
        return arr.mapNotNull { el ->
            runCatching { json.decodeFromJsonElement(XtreamSeriesItem.serializer(), el) }.getOrNull()
                ?.takeIf { it.name.isNotBlank() }
        }.map { it2 ->
            SeriesEntity(
                sourceId = sourceId, seriesRef = it2.seriesId, title = it2.name,
                poster = it2.cover, category = it2.categoryId?.let { catName[it] },
                rating = ratingOf(it2.rating),
            )
        }
    }

    data class EpisodeRef(
        val title: String, val url: String, val season: String,
        val num: Int? = null, val plot: String? = null, val duration: String? = null,
    )
    data class SeriesMeta(
        val plot: String?, val cast: String?, val genre: String?,
        val director: String?, val year: String?, val backdrop: String?, val rating: String?,
    )
    data class SeriesDetails(val meta: SeriesMeta?, val episodes: List<EpisodeRef>)

    /** Détails complets d'une série (info + épisodes) en un appel. */
    suspend fun seriesDetails(server: String, user: String, pass: String, seriesRef: Long): SeriesDetails {
        val info = json.decodeFromString<XtreamSeriesInfo>(
            get("${base(server, user, pass)}&action=get_series_info&series_id=$seriesRef"))
        val out = mutableListOf<EpisodeRef>()
        for ((season, eps) in info.episodes) {
            for (e in eps) {
                val n = e.episodeNum?.toString()?.trim('"')?.toIntOrNull()
                out += EpisodeRef(
                    title = e.title ?: "Épisode ${e.id}",
                    url = "${server.trimEnd('/')}/series/$user/$pass/${e.id}.${e.containerExtension ?: "mp4"}",
                    season = season,
                    num = n,
                    plot = e.info?.plot,
                    duration = e.info?.duration,
                )
            }
        }
        val b = info.info
        val meta = if (b == null) null else SeriesMeta(
            b.plot, b.cast, b.genre, b.director, b.releaseDate?.take(4),
            b.backdrop.firstOrNull(), ratingOf(b.rating),
        )
        return SeriesDetails(meta, out)
    }

    /** Épisodes seuls (compat). */
    suspend fun seriesEpisodes(server: String, user: String, pass: String, seriesRef: Long): List<EpisodeRef> =
        seriesDetails(server, user, pass, seriesRef).episodes


    /** Détails d'un film (get_vod_info). */
    suspend fun vodInfo(server: String, user: String, pass: String, vodId: String): XVodInfo? =
        runCatching {
            json.decodeFromString<XtreamVodInfoResp>(
                get("${base(server, user, pass)}&action=get_vod_info&vod_id=$vodId")
            ).info
        }.getOrNull()

}
