package com.leborss.app.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit

object ChannelRepo {

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .build()

    var channels: List<Channel> = emptyList()
        private set

    var loadError: String? = null
        private set

    val liveChannels get() = channels.filter { it.type == ChannelType.LIVE }
    val movies       get() = channels.filter { it.type == ChannelType.MOVIE }
    val series       get() = channels.filter { it.type == ChannelType.SERIES }
    val groups       get() = channels.map { it.group }.filter { it.isNotBlank() }.distinct().sorted()

    fun isLoaded() = channels.isNotEmpty()

    suspend fun load(url: String, context: Context): Boolean = withContext(Dispatchers.IO) {
        loadError = null
        try {
            val parsed = fetchAndParseStream(url)
            if (parsed.isEmpty()) {
                loadError = "Aucune chaîne trouvée dans la playlist"
                return@withContext false
            }
            channels = parsed
            context.getSharedPreferences("leborss", Context.MODE_PRIVATE)
                .edit().putString("m3u_url", url).apply()
            true
        } catch (e: OutOfMemoryError) {
            loadError = "Playlist trop volumineuse — mémoire insuffisante"
            false
        } catch (e: Exception) {
            loadError = e.message ?: "Erreur réseau inconnue"
            false
        }
    }

    suspend fun loadFromPrefs(context: Context): Boolean {
        val url = context.getSharedPreferences("leborss", Context.MODE_PRIVATE)
            .getString("m3u_url", null)
            ?: context.getSharedPreferences("leborss_client", Context.MODE_PRIVATE)
                .getString("m3u_url", null)
        return if (!url.isNullOrBlank()) load(url, context) else false
    }

    // Lecture ligne par ligne — pas de OutOfMemoryError même sur 50 000 chaînes
    private fun fetchAndParseStream(url: String): List<Channel> {
        val proxies = listOf(
            url,
            "https://corsproxy.io/?${java.net.URLEncoder.encode(url, "UTF-8")}",
            "https://api.allorigins.win/raw?url=${java.net.URLEncoder.encode(url, "UTF-8")}"
        )
        var lastEx: Exception? = null
        for (u in proxies) {
            try {
                val req = Request.Builder().url(u).build()
                val response = client.newCall(req).execute()
                val body = response.body ?: continue
                val result = mutableListOf<Channel>()
                var extinf = ""
                var num = 0
                BufferedReader(InputStreamReader(body.byteStream(), Charsets.UTF_8)).use { reader ->
                    var line = reader.readLine()
                    if (line == null || !line.startsWith("#EXTM3U", ignoreCase = true)) {
                        loadError = "Format invalide — ce n'est pas un fichier M3U"
                        return emptyList()
                    }
                    line = reader.readLine()
                    while (line != null) {
                        val trimmed = line.trim()
                        when {
                            trimmed.startsWith("#EXTINF", ignoreCase = true) -> extinf = trimmed
                            trimmed.isNotEmpty() && !trimmed.startsWith("#") && extinf.isNotEmpty() -> {
                                val ch = M3uParser.parseLine(extinf, trimmed, ++num)
                                if (ch != null) result.add(ch)
                                extinf = ""
                            }
                        }
                        line = reader.readLine()
                    }
                }
                if (result.isNotEmpty()) return result
            } catch (e: Exception) {
                lastEx = e
            }
        }
        throw lastEx ?: Exception("Impossible de charger la playlist")
    }

    fun search(query: String): List<Channel> {
        val q = query.lowercase()
        return channels.filter { it.name.lowercase().contains(q) || it.group.lowercase().contains(q) }
    }

    fun byGroup(group: String) = channels.filter { it.group == group }
}
