package com.leborss.app.data.xtream

import com.leborss.app.data.db.ChannelEntity
import com.leborss.app.data.db.ChannelGroupEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request

class XtreamException(message: String) : Exception(message)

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

    /** Charge catégories + chaînes live et les mappe vers les entités Room. */
    suspend fun loadLive(
        sourceId: Long, server: String, user: String, pass: String,
    ): Pair<List<ChannelGroupEntity>, List<ChannelEntity>> {
        val cats = json.decodeFromString<List<XtreamCategory>>(
            get("${base(server, user, pass)}&action=get_live_categories")
        )
        val streams = json.decodeFromString<List<XtreamStream>>(
            get("${base(server, user, pass)}&action=get_live_streams")
        )
        val groups = cats.map {
            ChannelGroupEntity(sourceId = sourceId, name = it.categoryName)
        }
        // id de groupe par categoryId (résolu après insertion côté repo si besoin ;
        // ici on garde le nom pour le mapping simple de la slice)
        val catName = cats.associate { it.categoryId to it.categoryName }
        val channels = streams.map { s ->
            ChannelEntity(
                sourceId = sourceId,
                number = s.num,
                name = s.name,
                logo = s.streamIcon,
                epgChannelId = s.epgChannelId?.ifBlank { null },
                streamUrl = "${server.trimEnd('/')}/live/$user/$pass/${s.streamId}.ts",
            )
        }
        return groups to channels
    }
}
