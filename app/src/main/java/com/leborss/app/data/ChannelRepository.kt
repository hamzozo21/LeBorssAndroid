package com.leborss.app.data

import com.leborss.app.data.db.AppDatabase
import com.leborss.app.data.db.ChannelEntity
import com.leborss.app.data.db.MovieEntity
import com.leborss.app.data.db.SeriesEntity
import com.leborss.app.data.db.SourceEntity
import com.leborss.app.data.epg.EpgRepository
import com.leborss.app.data.m3u.M3uLoader
import com.leborss.app.data.xtream.XtreamClient
import com.leborss.app.data.xtream.XtreamException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

class ChannelRepository(
    private val db: AppDatabase,
    private val xtream: XtreamClient,
    private val http: OkHttpClient,
    private val epgRepo: EpgRepository,
) {
    suspend fun activeSource(): SourceEntity? = db.sourceDao().active()

    suspend fun addXtream(name: String, server: String, user: String, pass: String): Long {
        xtream.authenticate(server, user, pass)
        val now = System.currentTimeMillis()
        val id = db.sourceDao().insert(
            SourceEntity(
                type = "xtream", name = name, server = server,
                username = user, password = pass, active = false,
                createdAt = now, updatedAt = now,
            )
        )
        val channels = xtream.loadLive(id, server, user, pass)
        db.channelDao().replaceLive(id, channels)
        // VOD + séries : best-effort (certains serveurs n'en ont pas)
        runCatching {
            val movies = xtream.loadVod(id, server, user, pass)
            val series = xtream.loadSeries(id, server, user, pass)
            db.vodDao().replaceVod(id, movies, series)
        }
        runCatching { epgRepo.refreshFromXtream(server, user, pass) }
        db.sourceDao().setActive(id)
        return id
    }

    suspend fun addM3u(name: String, url: String): Long = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val id = db.sourceDao().insert(
            SourceEntity(
                type = "m3u", name = name, url = url, active = false,
                createdAt = now, updatedAt = now,
            )
        )
        db.channelDao().clear(id)
        var total = 0
        val batch = ArrayList<ChannelEntity>(BATCH)
        http.newCall(Request.Builder().url(url).build()).execute().use { r ->
            if (!r.isSuccessful) throw XtreamException("HTTP ${r.code}")
            val reader = r.body?.charStream()?.buffered() ?: throw XtreamException("Réponse vide")
            reader.use { br ->
                val it = br.lineSequence().iterator()
                M3uLoader.parseStreaming(id, it) { ch ->
                    batch.add(ch)
                    if (batch.size >= BATCH) {
                        db.channelDao().insertAll(batch.toList()); total += batch.size; batch.clear()
                    }
                }
            }
        }
        if (batch.isNotEmpty()) { db.channelDao().insertAll(batch.toList()); total += batch.size }
        if (total == 0) throw XtreamException("Aucune chaîne trouvée (format M3U invalide ?)")
        db.sourceDao().setActive(id)
        id
    }

    fun channels(sourceId: Long): Flow<List<ChannelEntity>> = db.channelDao().bySource(sourceId)
    fun groups(sourceId: Long): Flow<List<String>> = db.channelDao().distinctGroups(sourceId)
    fun movies(sourceId: Long): Flow<List<MovieEntity>> = db.vodDao().movies(sourceId)
    fun series(sourceId: Long): Flow<List<SeriesEntity>> = db.vodDao().series(sourceId)

    suspend fun seriesEpisodes(seriesRef: Long): List<XtreamClient.EpisodeRef> {
        val src = activeSource() ?: return emptyList()
        if (src.type != "xtream") return emptyList()
        return xtream.seriesEpisodes(src.server!!, src.username!!, src.password!!, seriesRef)
    }

    /** Programme en cours par epgChannelId. */
    suspend fun currentEpg(): Map<String, String> =
        epgRepo.currentMap().mapValues { it.value.title }

    private companion object { const val BATCH = 2000 }

    fun favoriteIds(): Flow<List<Long>> = db.favoriteDao().channelIds()

    suspend fun toggleFavorite(channelId: Long, isCurrentlyFav: Boolean) {
        if (isCurrentlyFav) db.favoriteDao().remove(channelId)
        else db.favoriteDao().add(com.leborss.app.data.db.FavoriteEntity(channelId = channelId, createdAt = System.currentTimeMillis()))
    }
}
