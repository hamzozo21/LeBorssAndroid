package com.leborss.app.data

import com.leborss.app.data.db.AppDatabase
import com.leborss.app.data.db.ChannelEntity
import com.leborss.app.data.db.SourceEntity
import com.leborss.app.data.xtream.XtreamClient
import kotlinx.coroutines.flow.Flow

class ChannelRepository(
    private val db: AppDatabase,
    private val xtream: XtreamClient,
) {
    suspend fun activeSource(): SourceEntity? = db.sourceDao().active()

    /** Ajoute une source Xtream, charge les chaînes live, l'active. Renvoie son id. */
    suspend fun addXtream(name: String, server: String, user: String, pass: String): Long {
        xtream.authenticate(server, user, pass)   // lève XtreamException si refusé
        val now = System.currentTimeMillis()
        val id = db.sourceDao().insert(
            SourceEntity(
                type = "xtream", name = name, server = server,
                username = user, password = pass, active = false,
                createdAt = now, updatedAt = now,
            )
        )
        val (groups, channels) = xtream.loadLive(id, server, user, pass)
        db.channelDao().replaceLive(id, groups, channels)
        db.sourceDao().setActive(id)
        return id
    }

    fun channels(sourceId: Long): Flow<List<ChannelEntity>> = db.channelDao().bySource(sourceId)
}
