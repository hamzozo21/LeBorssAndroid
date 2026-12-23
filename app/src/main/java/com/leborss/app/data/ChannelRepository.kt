package com.leborss.app.data

import com.leborss.app.data.db.AppDatabase
import com.leborss.app.data.db.ChannelEntity
import com.leborss.app.data.db.MovieEntity
import com.leborss.app.data.db.SeriesEntity
import com.leborss.app.data.db.SourceEntity
import com.leborss.app.data.epg.EpgRepository
import com.leborss.app.data.m3u.M3uLoader
import com.leborss.app.data.stalker.StalkerClient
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
    private val stalker: StalkerClient,
    private val cinemeta: com.leborss.app.data.meta.CinemetaClient,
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

    suspend fun addStalker(name: String, portal: String, mac: String): Long {
        val token = stalker.handshake(portal, mac)
        val now = System.currentTimeMillis()
        val id = db.sourceDao().insert(
            SourceEntity(
                type = "stalker", name = name, server = portal,
                username = mac, password = token, active = false,
                createdAt = now, updatedAt = now,
            )
        )
        val chs = stalker.channels(portal, mac, token).map {
            ChannelEntity(sourceId = id, number = it.number, name = it.name,
                logo = it.logo, streamUrl = it.url, groupName = null)
        }
        db.channelDao().replaceLive(id, chs)
        db.sourceDao().setActive(id)
        return id
    }

    /** Détecte un serveur Xtream caché derrière une URL get.php (username/password dans l'URL). */
    private data class XtCreds(val server: String, val user: String, val pass: String)
    private fun xtreamCredsFromUrl(url: String?): XtCreds? {
        if (url == null || !url.contains("get.php", ignoreCase = true)) return null
        return runCatching {
            val uri = java.net.URI(url)
            val host = uri.host ?: return null
            val port = if (uri.port > 0) ":${uri.port}" else ""
            val server = "${uri.scheme}://$host$port"
            val q = (uri.rawQuery ?: "").split("&").mapNotNull {
                val i = it.indexOf('='); if (i < 0) null
                else it.substring(0, i) to java.net.URLDecoder.decode(it.substring(i + 1), "UTF-8")
            }.toMap()
            val user = q["username"] ?: return null
            val pass = q["password"] ?: return null
            XtCreds(server, user, pass)
        }.getOrNull()
    }

    suspend fun addM3u(name: String, url: String): Long = withContext(Dispatchers.IO) {
        // Si l'URL get.php cache un serveur Xtream, on passe par l'API (vrais titres, affiches, saisons).
        xtreamCredsFromUrl(url)?.let { cr ->
            if (runCatching { xtream.authenticate(cr.server, cr.user, cr.pass) }.isSuccess)
                return@withContext addXtream(name, cr.server, cr.user, cr.pass)
        }
        val now = System.currentTimeMillis()
        val id = db.sourceDao().insert(
            SourceEntity(
                type = "m3u", name = name, url = url, active = false,
                createdAt = now, updatedAt = now,
            )
        )
        val total = fillFromM3u(id, url)
        if (total == 0) throw XtreamException("Aucune chaîne trouvée (format M3U invalide ?)")
        db.sourceDao().setActive(id)
        id
    }

    /** (Ré)importe le contenu d'une playlist M3U dans une source existante. Renvoie le nombre d'entrées. */
    private suspend fun fillFromM3u(id: Long, url: String): Int = withContext(Dispatchers.IO) {
        db.channelDao().clear(id)
        db.vodDao().clearMovies(id)
        db.vodDao().clearSeries(id)
        var total = 0
        var tvgUrl: String? = null
        val live = ArrayList<ChannelEntity>(BATCH)
        val vod = ArrayList<MovieEntity>(BATCH)
        val ser = ArrayList<SeriesEntity>(BATCH)
        http.newCall(Request.Builder().url(url).build()).execute().use { r ->
            if (!r.isSuccessful) throw XtreamException("HTTP ${r.code}")
            val reader = r.body?.charStream()?.buffered() ?: throw XtreamException("Réponse vide")
            reader.use { br ->
                val it = br.lineSequence().iterator()
                M3uLoader.parseStreaming(id, it, onTvgUrl = { if (tvgUrl == null) tvgUrl = it }) { ch ->
                    when {
                        !isVodEntry(ch.groupName, ch.name, ch.streamUrl) -> {
                            live.add(ch)
                            if (live.size >= BATCH) { db.channelDao().insertAll(live.toList()); live.clear() }
                        }
                        isSeriesEntry(ch.groupName, ch.name) -> {
                            ser.add(SeriesEntity(sourceId = id, seriesRef = 0, title = ch.name,
                                poster = ch.logo, category = ch.groupName, streamUrl = ch.streamUrl))
                            if (ser.size >= BATCH) { db.vodDao().insertSeries(ser.toList()); ser.clear() }
                        }
                        else -> {
                            vod.add(MovieEntity(sourceId = id, title = ch.name, poster = ch.logo,
                                category = ch.groupName, streamUrl = ch.streamUrl))
                            if (vod.size >= BATCH) { db.vodDao().insertMovies(vod.toList()); vod.clear() }
                        }
                    }
                    total++
                }
            }
        }
        if (live.isNotEmpty()) db.channelDao().insertAll(live.toList())
        if (vod.isNotEmpty()) db.vodDao().insertMovies(vod.toList())
        if (ser.isNotEmpty()) db.vodDao().insertSeries(ser.toList())
        val epg = tvgUrl ?: deriveXmltv(url)
        epg?.let { db.sourceDao().setEpgUrl(id, it) }
        total
    }

    /** Recharge la source active (re-parse M3U / re-fetch Xtream). Renvoie le nombre d'entrées, -1 si Xtream. */
    suspend fun reloadActiveSource(): Int = withContext(Dispatchers.IO) {
        val s = db.sourceDao().active() ?: return@withContext 0
        when (s.type) {
            "m3u" -> {
                // Upgrade M3U get.php -> Xtream API (classification propre comme TiviMate)
                val cr = xtreamCredsFromUrl(s.url)
                val movies = if (cr != null && runCatching { xtream.authenticate(cr.server, cr.user, cr.pass) }.isSuccess)
                    runCatching { xtream.loadVod(s.id, cr.server, cr.user, cr.pass) }.getOrNull() else null
                if (cr != null && !movies.isNullOrEmpty()) {
                    val channels = xtream.loadLive(s.id, cr.server, cr.user, cr.pass)
                    db.channelDao().replaceLive(s.id, channels)
                    val series = runCatching { xtream.loadSeries(s.id, cr.server, cr.user, cr.pass) }.getOrDefault(emptyList())
                    db.vodDao().replaceVod(s.id, movies, series)
                    db.sourceDao().update(s.copy(type = "xtream", server = cr.server,
                        username = cr.user, password = cr.pass, updatedAt = System.currentTimeMillis()))
                    runCatching { epgRepo.refreshFromXtream(cr.server, cr.user, cr.pass) }
                    -1
                } else s.url?.let { fillFromM3u(s.id, it) } ?: 0 // repli : M3U propre (titres corrigés)
            }
            "xtream" -> {
                val srv = s.server; val usr = s.username; val pwd = s.password
                if (srv != null && usr != null && pwd != null) {
                    val channels = runCatching { xtream.loadLive(s.id, srv, usr, pwd) }.getOrNull()
                    if (channels != null) db.channelDao().replaceLive(s.id, channels)
                    val movies = runCatching { xtream.loadVod(s.id, srv, usr, pwd) }.getOrDefault(emptyList())
                    val series = runCatching { xtream.loadSeries(s.id, srv, usr, pwd) }.getOrDefault(emptyList())
                    // On ne remplace le catalogue que si l'API a renvoyé du contenu (sinon on garde l'existant)
                    if (movies.isNotEmpty() || series.isNotEmpty()) db.vodDao().replaceVod(s.id, movies, series)
                }
                -1
            }
            else -> 0
        }
    }

    /** Détecte une entrée VOD/film/série dans un M3U (groupe, nom ou URL). */
    private fun isVodEntry(group: String?, name: String, url: String): Boolean {
        val hay = ((group ?: "") + " " + name).lowercase()
        val byMeta = VOD_WORDS.any { hay.contains(it) }
        val byUrl = url.contains("/movie/") || url.contains("/series/") ||
            url.endsWith(".mp4") || url.endsWith(".mkv") || url.endsWith(".avi")
        return byMeta || byUrl
    }

    private val SERIES_RE = Regex("s\\d{1,2}\\s*[\\.\\-_ ]?\\s*e\\d{1,2}", RegexOption.IGNORE_CASE)
    private fun isSeriesEntry(group: String?, name: String): Boolean {
        val g = (group ?: "").lowercase()
        return g.contains("serie") || g.contains("série") || g.contains("series") ||
            name.contains("/series/") || SERIES_RE.containsMatchIn(name) ||
            Regex("saison\\s*\\d", RegexOption.IGNORE_CASE).containsMatchIn(name)
    }

    fun channels(sourceId: Long): Flow<List<ChannelEntity>> = db.channelDao().bySource(sourceId)
    fun groups(sourceId: Long): Flow<List<String>> = db.channelDao().distinctGroups(sourceId)
    fun filteredChannels(sourceId: Long, group: String?, q: String) = db.channelDao().filtered(sourceId, group, q)
    fun favoriteChannels(sourceId: Long, q: String) = db.channelDao().favorites(sourceId, q)
    fun movies(sourceId: Long): Flow<List<MovieEntity>> = db.vodDao().movies(sourceId)
    fun series(sourceId: Long): Flow<List<SeriesEntity>> = db.vodDao().series(sourceId)
    suspend fun seriesAll(sourceId: Long): List<SeriesEntity> = db.vodDao().seriesAll(sourceId)

    /** Supprime la source active (playlist gérée) et tout son contenu. */
    suspend fun deleteManagedSource() = withContext(Dispatchers.IO) {
        val s = db.sourceDao().active() ?: return@withContext
        db.channelDao().clear(s.id)
        db.vodDao().clearMovies(s.id)
        db.vodDao().clearSeries(s.id)
        db.sourceDao().delete(s.id)
    }
    suspend fun seriesExtMeta(title: String): com.leborss.app.data.meta.CinemetaClient.Meta? =
        runCatching { cinemeta.meta(title, true) }.getOrNull()
    /** Image de fond de secours (Cinemeta) quand le fournisseur n'en donne pas. */
    suspend fun extBackdrop(title: String, series: Boolean): String? =
        runCatching { cinemeta.meta(title, series)?.let { it.backdrop ?: it.poster } }.getOrNull()
    fun searchMovies(sourceId: Long, q: String) = db.vodDao().searchMovies(sourceId, q)
    fun searchSeries(sourceId: Long, q: String) = db.vodDao().searchSeries(sourceId, q)
    fun movieCategories(sourceId: Long) = db.vodDao().movieCategories(sourceId)
    fun moviesByCategory(sourceId: Long, cat: String) = db.vodDao().moviesByCategory(sourceId, cat)
    fun moviesRecent(sourceId: Long) = db.vodDao().moviesRecent(sourceId)
    fun seriesCategories(sourceId: Long) = db.vodDao().seriesCategories(sourceId)
    fun seriesByCategory(sourceId: Long, cat: String) = db.vodDao().seriesByCategory(sourceId, cat)
    fun seriesRecent(sourceId: Long) = db.vodDao().seriesRecent(sourceId)

    suspend fun seriesEpisodes(seriesRef: Long): List<XtreamClient.EpisodeRef> {
        val src = activeSource() ?: return emptyList()
        if (src.type != "xtream") return emptyList()
        return xtream.seriesEpisodes(src.server!!, src.username!!, src.password!!, seriesRef)
    }

    /** URL de catch-up (timeshift) Xtream pour un programme passé. Best-effort. */
    suspend fun catchupUrl(ch: ChannelEntity, startAt: Long, stopAt: Long): String? {
        val s = activeSource() ?: return null
        if (s.type != "xtream" || s.server == null || s.username == null || s.password == null) return null
        val streamId = ch.streamUrl.substringAfterLast('/').substringBeforeLast('.')
        if (streamId.isBlank()) return null
        val dur = ((stopAt - startAt) / 60000L).coerceAtLeast(1)
        val fmt = java.text.SimpleDateFormat("yyyy-MM-dd:HH-mm", java.util.Locale.US)
        val start = fmt.format(java.util.Date(startAt))
        return "${s.server.trimEnd('/')}/streaming/timeshift.php?username=${s.username}" +
            "&password=${s.password}&stream=$streamId&start=$start&duration=$dur"
    }

    suspend fun seriesDetails(seriesRef: Long): XtreamClient.SeriesDetails {
        val src = activeSource() ?: return XtreamClient.SeriesDetails(null, emptyList())
        if (src.type != "xtream") return XtreamClient.SeriesDetails(null, emptyList())
        return runCatching { xtream.seriesDetails(src.server!!, src.username!!, src.password!!, seriesRef) }
            .getOrDefault(XtreamClient.SeriesDetails(null, emptyList()))
    }

    /** Programme en cours par epgChannelId. */
    suspend fun currentEpg(): Map<String, String> =
        epgRepo.currentMap().mapValues { it.value.title }

    suspend fun epgWindow(start: Long, end: Long) = epgRepo.window(start, end)

    suspend fun getMovie(id: Long) = db.vodDao().getMovie(id)

    suspend fun movieMeta(movie: MovieEntity): MovieMeta? {
        val src = activeSource() ?: return null
        if (src.type != "xtream") return null
        val vodId = movie.streamUrl.substringAfterLast('/').substringBeforeLast('.')
        if (vodId.isBlank()) return null
        val info = xtream.vodInfo(src.server!!, src.username!!, src.password!!, vodId) ?: return null
        return MovieMeta(info.plot, info.genre, info.rating, info.backdrop.firstOrNull(), info.duration, info.releaseDate?.take(4),
            info.cast ?: info.actors, info.director)
    }

    private companion object {
        const val BATCH = 2000
        val VOD_WORDS = listOf("vod", "film", "movie", "cinema", "ciné", "serie", "série", "séries",
            "saison", "season", "replay")
    }

    // Jaquettes auto (Cinemeta) avec cache en base
    private val POSTER_TAGS = Regex("(?i)\\b(FHD|UHD|HD|SD|4K|MULTI|VF|VFF|VOSTFR|VOST|FRENCH|TRUEFRENCH|DUB|HEVC|H265|X265|H264|X264|AAC|DOLBY)\\b")
    private fun cleanTitle(s: String): String {
        var t = s
        t = t.replace(Regex("\\(.*?\\)"), " ")
        t = t.replace(Regex("\\[.*?\\]"), " ")
        t = t.replace(Regex("(?i)\\bS\\d{1,2}\\s*E\\d{1,2}\\b"), " ")
        t = t.replace(Regex("(?i)\\bsaison\\s*\\d+"), " ")
        t = t.replace(POSTER_TAGS, " ")
        t = t.replace("\"", " ").replace("'", " ")
        t = t.replace(Regex("[|•\\-_]+"), " ")
        t = t.replace(Regex("\\s+"), " ").trim()
        return t
    }
    suspend fun posterFor(rawTitle: String, preferSeries: Boolean): String? = withContext(Dispatchers.IO) {
        val t = cleanTitle(rawTitle)
        if (t.length < 2) return@withContext null
        db.posterDao().get(t)?.let { return@withContext it.ifBlank { null } }
        val url = cinemeta.poster(t, preferSeries) ?: cinemeta.poster(t, !preferSeries)
        runCatching { db.posterDao().put(com.leborss.app.data.db.PosterCacheEntity(t, url ?: "")) }
        url
    }

    // Historique « Continuer à regarder »
    fun history() = db.historyDao().recent()
    suspend fun recordPlay(url: String, title: String, poster: String? = null) {
        val now = System.currentTimeMillis()
        db.historyDao().insertIfNew(com.leborss.app.data.db.WatchHistoryEntity(url, title, poster, now, 0))
        db.historyDao().touch(url, title, poster, now)
    }
    suspend fun savePosition(url: String, pos: Long, dur: Long) =
        db.historyDao().savePosition(url, pos, dur, System.currentTimeMillis())
    suspend fun resumePosition(url: String): Long = db.historyDao().position(url) ?: 0L
    /** Épisode en cours (dernier regardé parmi les urls fournies), pour « Reprendre ». */
    suspend fun lastInProgress(urls: List<String>) =
        if (urls.isEmpty()) null else db.historyDao().lastInProgress(urls)

    fun favoriteIds(): Flow<List<Long>> = db.favoriteDao().channelIds()

    suspend fun toggleFavorite(channelId: Long, isCurrentlyFav: Boolean) {
        if (isCurrentlyFav) db.favoriteDao().remove(channelId)
        else db.favoriteDao().add(com.leborss.app.data.db.FavoriteEntity(channelId = channelId, createdAt = System.currentTimeMillis()))
    }

    fun groupCounts(sourceId: Long) = db.channelDao().groupCounts(sourceId)
    fun channelCount(sourceId: Long) = db.channelDao().countFlow(sourceId)

    // --- EPG : actions manuelles depuis les Réglages ---
    /** Déduit l'URL XMLTV depuis un lien M3U get.php (Xtream déguisé en M3U). */
    private fun deriveXmltv(m3u: String): String? = try {
        val u = java.net.URI(m3u)
        val q = (u.query ?: "").split("&").mapNotNull {
            val p = it.split("="); if (p.size == 2) p[0] to p[1] else null
        }.toMap()
        val user = q["username"]; val pass = q["password"]
        if ((u.path?.contains("get.php") == true) && user != null && pass != null) {
            val port = if (u.port > 0) ":${u.port}" else ""
            "${u.scheme}://${u.host}$port/xmltv.php?username=$user&password=$pass"
        } else null
    } catch (e: Exception) { null }

    suspend fun refreshEpgNow(): Int {
        val s = activeSource()
        val manual = db.settingDao().get("epg_url_manual")?.ifBlank { null }
        // URL EPG : manuelle > enregistrée > déduite du lien M3U (sans ré-ajout)
        val derived = s?.epgUrl?.ifBlank { null } ?: s?.url?.let { deriveXmltv(it) }
        when {
            manual != null -> runCatching { epgRepo.refreshFromUrl(manual) }
            s == null -> {}
            s.type == "xtream" && s.server != null && s.username != null && s.password != null ->
                runCatching { epgRepo.refreshFromXtream(s.server, s.username, s.password) }
            derived != null -> {
                runCatching { epgRepo.refreshFromUrl(derived) }
                if (s.epgUrl.isNullOrBlank()) runCatching { db.sourceDao().setEpgUrl(s.id, derived) }
            }
        }
        return db.epgDao().count()
    }
    suspend fun clearEpg() = db.epgDao().clear()
    suspend fun epgCount(): Int = db.epgDao().count()
    fun sources() = db.sourceDao().all()
}

data class MovieMeta(
    val plot: String? = null,
    val genre: String? = null,
    val rating: String? = null,
    val backdrop: String? = null,
    val duration: String? = null,
    val year: String? = null,
    val cast: String? = null,
    val director: String? = null,
)
