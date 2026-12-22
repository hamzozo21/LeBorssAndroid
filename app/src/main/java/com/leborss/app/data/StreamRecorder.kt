package com.leborss.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream

/**
 * Enregistreur simple : copie le flux (.ts) vers un fichier jusqu'à l'arrêt.
 * Fonctionne pour les flux directs ; les HLS segmentés ne sont pas (encore) gérés.
 */
class StreamRecorder(private val http: OkHttpClient, private val userAgent: String) {
    @Volatile private var active = false
    val isRecording get() = active

    fun stop() { active = false }

    suspend fun record(url: String, outFile: File, onBytes: (Long) -> Unit = {}) = withContext(Dispatchers.IO) {
        active = true
        try {
            val req = Request.Builder().url(url).header("User-Agent", userAgent).build()
            http.newCall(req).execute().use { resp ->
                val body = resp.body ?: return@withContext
                body.byteStream().use { input ->
                    FileOutputStream(outFile).use { out ->
                        val buf = ByteArray(64 * 1024)
                        var total = 0L
                        while (active) {
                            val n = input.read(buf)
                            if (n < 0) break
                            out.write(buf, 0, n)
                            total += n
                            onBytes(total)
                        }
                    }
                }
            }
        } finally {
            active = false
        }
    }
}
