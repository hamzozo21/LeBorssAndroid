package com.leborss.app.data

import android.content.Context
import com.leborss.app.data.db.AppDatabase
import com.leborss.app.data.license.LicenseRepository
import com.leborss.app.data.epg.EpgRepository
import com.leborss.app.data.xtream.XtreamClient
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

/** DI manuel : une instance par process, créée dans PlayerApp. */
class AppContainer(context: Context) {
    val db = AppDatabase.get(context)

    val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }

    // Chargé de façon synchrone au démarrage : la table est minuscule et
    // le thème + l'intercepteur en ont besoin dès la première frame.
    val settings = SettingsStore(db.settingDao()).also { runBlocking { it.load() } }

    val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            val req = chain.request().newBuilder()
                .header("User-Agent", settings.userAgent)
                .build()
            chain.proceed(req)
        }
        .build()

    val xtream = XtreamClient(http, json)
    val stalker = com.leborss.app.data.stalker.StalkerClient(http, json)
    val cinemeta = com.leborss.app.data.meta.CinemetaClient(http, json)

    val licenseRepo = LicenseRepository(db.settingDao())
    val epgRepo = EpgRepository(db, http)
    val channelRepo = ChannelRepository(db, xtream, http, epgRepo, stalker, cinemeta)
}
