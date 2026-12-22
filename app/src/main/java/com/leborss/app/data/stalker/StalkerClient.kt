package com.leborss.app.data.stalker

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * Client Stalker / Ministra (portail MAC), en clean-room.
 * Protocole : handshake → token, puis get_all_channels.
 * Beaucoup de portails renvoient une commande « ffmpeg <url> » : on isole l'URL.
 */
class StalkerClient(private val http: OkHttpClient, private val json: Json) {

    data class Channel(val name: String, val url: String, val logo: String?, val number: Int?, val genreId: String?)

    private fun endpoint(portal: String): String {
        var p = portal.trim().trimEnd('/')
        if (!p.startsWith("http")) p = "http://$p"
        return if (p.endsWith(".php")) p else "$p/portal.php"
    }

    private suspend fun call(url: String, mac: String, token: String?): String = withContext(Dispatchers.IO) {
        val b = Request.Builder().url(url)
            .header("User-Agent", "Mozilla/5.0 (QtEmbedded; U; Linux; C) AppleWebKit/533.3 (KHTML, like Gecko) MAG200 stbapp ver: 2")
            .header("Cookie", "mac=$mac; stb_lang=en; timezone=Europe/Paris")
            .header("Referer", url)
        if (token != null) b.header("Authorization", "Bearer $token")
        http.newCall(b.build()).execute().use { r ->
            if (!r.isSuccessful) throw RuntimeException("Portail HTTP ${r.code}")
            r.body?.string() ?: throw RuntimeException("Réponse vide")
        }
    }

    suspend fun handshake(portal: String, mac: String): String {
        val url = "${endpoint(portal)}?type=stb&action=handshake&JsHttpRequest=1-xml"
        val body = call(url, mac, null)
        val token = runCatching {
            json.parseToJsonElement(body).jsonObject["js"]?.jsonObject?.get("token")?.jsonPrimitive?.content
        }.getOrNull()
        return token ?: throw RuntimeException("Handshake refusé (MAC invalide ?)")
    }

    private fun cleanCmd(cmd: String): String {
        // « ffmpeg http://... » ou « http://... » → URL jouable
        val parts = cmd.trim().split(" ")
        return parts.lastOrNull { it.startsWith("http") } ?: cmd.trim()
    }

    suspend fun channels(portal: String, mac: String, token: String): List<Channel> {
        val url = "${endpoint(portal)}?type=itv&action=get_all_channels&JsHttpRequest=1-xml"
        val body = call(url, mac, token)
        val data = runCatching {
            json.parseToJsonElement(body).jsonObject["js"]?.jsonObject?.get("data")?.jsonArray
        }.getOrNull() ?: return emptyList()
        val out = ArrayList<Channel>(data.size)
        for (el in data) {
            val o = runCatching { el.jsonObject }.getOrNull() ?: continue
            val name = o["name"]?.jsonPrimitive?.content ?: continue
            val cmd = o["cmd"]?.jsonPrimitive?.content ?: continue
            val logo = o["logo"]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() }
            val num = o["number"]?.jsonPrimitive?.content?.toIntOrNull()
            val genre = o["tv_genre_id"]?.jsonPrimitive?.content
            out += Channel(name, cleanCmd(cmd), logo, num, genre)
        }
        return out
    }
}
