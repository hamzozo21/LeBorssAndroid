package com.leborss.app.data.epg

import com.leborss.app.data.db.AppDatabase
import com.leborss.app.data.db.EpgProgrammeEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

class EpgRepository(
    private val db: AppDatabase,
    private val http: OkHttpClient,
) {
    // Le XMLTV peut être volumineux (plusieurs milliers de chaînes) : délais longs.
    private val epgHttp: OkHttpClient = http.newBuilder()
        .readTimeout(120, TimeUnit.SECONDS)
        .callTimeout(240, TimeUnit.SECONDS)
        .build()

    /** Récupère le XMLTV complet du serveur Xtream et le stocke. */
    suspend fun refreshFromXtream(server: String, user: String, pass: String) =
        refreshFromUrl("${server.trimEnd('/')}/xmltv.php?username=$user&password=$pass")

    /** Récupère un XMLTV depuis une URL directe (M3U url-tvg) et le stocke. */
    suspend fun refreshFromUrl(url: String) = withContext(Dispatchers.IO) {
        epgHttp.newCall(Request.Builder().url(url).build()).execute().use { resp ->
            if (!resp.isSuccessful) return@withContext
            val stream = resp.body?.byteStream() ?: return@withContext
            val list = XmltvParser.parse(stream)
            if (list.isEmpty()) return@withContext
            db.epgDao().clear()
            list.chunked(1000).forEach { db.epgDao().insertAll(it) }
            db.epgDao().purgeBefore(System.currentTimeMillis() - 86_400_000L)
        }
    }

    /** Programme en cours par epgChannelId (pour la liste Live). */
    suspend fun currentMap(): Map<String, EpgProgrammeEntity> =
        db.epgDao().currentAll(System.currentTimeMillis()).associateBy { it.epgChannelId }

    /** Programmes d'une fenêtre, groupés par chaîne EPG. */
    suspend fun window(start: Long, end: Long): Map<String, List<EpgProgrammeEntity>> =
        db.epgDao().inWindow(start, end).groupBy { it.epgChannelId }
}
