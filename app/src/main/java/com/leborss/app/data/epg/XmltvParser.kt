package com.leborss.app.data.epg

import android.util.Xml
import com.leborss.app.data.db.EpgProgrammeEntity
import org.xmlpull.v1.XmlPullParser
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.Locale

/** Parseur XMLTV en flux -> EpgProgrammeEntity. */
object XmltvParser {
    private val FMT = SimpleDateFormat("yyyyMMddHHmmss Z", Locale.US)

    private fun parseTime(raw: String?): Long? {
        if (raw.isNullOrBlank()) return null
        return try {
            val s = raw.trim()
            val norm = if (s.length >= 15 && (s[14] == ' ')) s else {
                // "20261222140000+0100" -> insérer l'espace
                if (s.length >= 15) s.substring(0, 14) + " " + s.substring(14) else s
            }
            FMT.parse(norm)?.time
        } catch (e: Exception) { null }
    }

    fun parse(input: InputStream): List<EpgProgrammeEntity> {
        val out = ArrayList<EpgProgrammeEntity>(4096)
        val p = Xml.newPullParser()
        p.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        p.setInput(input, null)
        var event = p.eventType
        var chan: String? = null
        var start: Long? = null
        var stop: Long? = null
        var title: String? = null
        var inTitle = false
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (p.name) {
                    "programme" -> {
                        chan = p.getAttributeValue(null, "channel")
                        start = parseTime(p.getAttributeValue(null, "start"))
                        stop = parseTime(p.getAttributeValue(null, "stop"))
                        title = null
                    }
                    "title" -> inTitle = true
                }
                XmlPullParser.TEXT -> if (inTitle && title == null) title = p.text?.trim()
                XmlPullParser.END_TAG -> when (p.name) {
                    "title" -> inTitle = false
                    "programme" -> {
                        if (chan != null && start != null && stop != null && !title.isNullOrBlank()) {
                            out += EpgProgrammeEntity(
                                epgChannelId = chan!!, startAt = start!!, stopAt = stop!!, title = title!!,
                            )
                        }
                    }
                }
            }
            event = p.next()
        }
        return out
    }
}
