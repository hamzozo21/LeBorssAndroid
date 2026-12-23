package com.leborss.app.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "source")
data class SourceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String,            // m3u | xtream | stalker
    val name: String,
    val url: String? = null,
    val server: String? = null,
    val username: String? = null,
    val password: String? = null,
    val active: Boolean = false,
    val epgUrl: String? = null,     // M3U : url-tvg du XMLTV
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(tableName = "channel_group", indices = [Index("sourceId")])
data class ChannelGroupEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sourceId: Long,
    val name: String,
    val sortOrder: Int = 0,
)

@Entity(
    tableName = "channel",
    indices = [Index("sourceId"), Index("groupId"), Index("epgChannelId")]
)
data class ChannelEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sourceId: Long,
    val groupId: Long? = null,
    val groupName: String? = null,
    val number: Int? = null,
    val name: String,
    val logo: String? = null,
    val streamUrl: String,
    val epgChannelId: String? = null,
    val isAdult: Boolean = false,
)

@Entity(tableName = "epg_programme", indices = [Index(value = ["epgChannelId", "startAt"])])
data class EpgProgrammeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val epgChannelId: String,
    val startAt: Long,
    val stopAt: Long,
    val title: String,
    val description: String? = null,
)

@Entity(tableName = "favorite")
data class FavoriteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val channelId: Long,
    val createdAt: Long,
)

@Entity(tableName = "setting")
data class SettingEntity(
    @PrimaryKey val key: String,
    val value: String,
)

@Entity(tableName = "movie", indices = [Index("sourceId")])
data class MovieEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sourceId: Long,
    val title: String,
    val poster: String? = null,
    val category: String? = null,
    val rating: String? = null,
    val streamUrl: String,
)

@Entity(tableName = "series", indices = [Index("sourceId")])
data class SeriesEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sourceId: Long,
    val seriesRef: Long,          // series_id Xtream (pour charger les saisons)
    val title: String,
    val poster: String? = null,
    val category: String? = null,
    val rating: String? = null,
    val streamUrl: String? = null,  // M3U : série jouable directement
)

@androidx.room.Entity(tableName = "watch_history")
data class WatchHistoryEntity(
    @androidx.room.PrimaryKey val url: String,
    val title: String,
    val poster: String? = null,
    val updatedAt: Long,
    val position: Long = 0,
    val duration: Long = 0,
)

@androidx.room.Entity(tableName = "poster_cache")
data class PosterCacheEntity(
    @androidx.room.PrimaryKey val title: String,
    val url: String,
)
