package com.leborss.app.data

import android.content.Context
import com.leborss.app.data.db.AppDatabase
import com.leborss.app.data.license.LicenseRepository
import com.leborss.app.data.epg.EpgRepository
import com.leborss.app.data.xtream.XtreamClient
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

/** DI manuel : une instance par process, créée dans PlayerApp. */
class AppContainer(context: Context) {
    val db = AppDatabase.get(context)

    val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }

    val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    val xtream = XtreamClient(http, json)

    val licenseRepo = LicenseRepository(db.settingDao())
    val epgRepo = EpgRepository(db, http)
    val channelRepo = ChannelRepository(db, xtream, http, epgRepo)
}
