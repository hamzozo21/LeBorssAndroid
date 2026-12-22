package com.leborss.app.data.epg

import android.util.Xml
import com.leborss.app.data.db.EpgProgrammeEntity
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.text.SimpleDateFormat
import java.util.Locale

/** Parseur XMLTV minimal -> EpgProgrammeEntity. */
object EpgLoader {
    private val FMT = SimpleDateFormat("yyyyMMddHHmmss Z", Locale.US)

    private fun parseTime(s: String?): Long? {
        if (s.isNullOrBlank()) return null
        val norm = if (s.contains(' ')) s else "$s +0000"
        return runCatching { FMT.parse(norm)?.time }.getOrNull()
    }

    fun parse(xml: String): List<EpgProgrammeEntity> {
        val out = mutableListOf<EpgProgrammeEntity>()
        val parser = Xml.newPullParser()
        parser.setInput(StringReader(xml))
        var event = parser.eventType
        var channel: String? = null
        var start: Long? = null
        var stop: Long? = null
        var title: String? = null
        var inTitle = false
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "programme" -> {
                        channel = parser.getAttributeValue(null, "channel")
                        start = parseTime(parser.getAttributeValue(null, "start"))
                        stop = parseTime(parser.getAttributeValue(null, "stop"))
                        title = null
                    }
                    "title" -> inTitle = true
                }
                XmlPullParser.TEXT -> if (inTitle && title == null) title = parser.text?.trim()
                XmlPullParser.END_TAG -> when (parser.name) {
                    "title" -> inTitle = false
                    "programme" -> {
                        val c = channel; val s = start; val e = stop; val t = title
                        if (c != null && s != null && e != null && !t.isNullOrBlank()) {
                            out += EpgProgrammeEntity(epgChannelId = c, startAt = s, stopAt = e, title = t)
                        }
                    }
                }
            }
            event = parser.next()
        }
        return out
    }
}
