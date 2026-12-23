package com.leborss.app.data.db

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface SourceDao {
    @Insert suspend fun insert(source: SourceEntity): Long
    @Update suspend fun update(source: SourceEntity)
    @Query("SELECT * FROM source ORDER BY updatedAt DESC") fun all(): Flow<List<SourceEntity>>
    @Query("SELECT * FROM source WHERE active = 1 LIMIT 1") suspend fun active(): SourceEntity?
    @Query("UPDATE source SET active = (id = :id)") suspend fun setActive(id: Long)
    @Query("UPDATE source SET epgUrl = :url WHERE id = :id") suspend fun setEpgUrl(id: Long, url: String?)
    @Query("DELETE FROM source WHERE id = :id") suspend fun delete(id: Long)
}

@Dao
interface ChannelDao {
    @Insert suspend fun insertAll(channels: List<ChannelEntity>)
    @Insert suspend fun insertGroups(groups: List<ChannelGroupEntity>)
    @Query("DELETE FROM channel WHERE sourceId = :sourceId") suspend fun clear(sourceId: Long)
    @Query("DELETE FROM channel_group WHERE sourceId = :sourceId") suspend fun clearGroups(sourceId: Long)
    @Query("SELECT * FROM channel WHERE sourceId = :sourceId ORDER BY number, name")
    fun bySource(sourceId: Long): Flow<List<ChannelEntity>>
    @Query("SELECT * FROM channel_group WHERE sourceId = :sourceId ORDER BY sortOrder, name")
    fun groups(sourceId: Long): Flow<List<ChannelGroupEntity>>
    @Query("SELECT COUNT(*) FROM channel WHERE sourceId = :sourceId") suspend fun count(sourceId: Long): Int
    @Query("SELECT groupName AS category, COUNT(*) AS count FROM channel WHERE sourceId = :sourceId AND groupName IS NOT NULL GROUP BY groupName ORDER BY groupName")
    fun groupCounts(sourceId: Long): Flow<List<GroupCount>>
    @Query("SELECT COUNT(*) FROM channel WHERE sourceId = :sourceId")
    fun countFlow(sourceId: Long): Flow<Int>
    @Query("SELECT DISTINCT groupName FROM channel WHERE sourceId = :sourceId AND groupName IS NOT NULL ORDER BY groupName")
    fun distinctGroups(sourceId: Long): Flow<List<String>>

    @Query("""SELECT * FROM channel WHERE sourceId = :sourceId
        AND (:group IS NULL OR groupName = :group)
        AND (:q = '' OR name LIKE '%' || :q || '%')
        ORDER BY number, name""")
    fun filtered(sourceId: Long, group: String?, q: String): Flow<List<ChannelEntity>>

    @Query("""SELECT c.* FROM channel c INNER JOIN favorite f ON c.id = f.channelId
        WHERE c.sourceId = :sourceId AND (:q = '' OR c.name LIKE '%' || :q || '%')
        ORDER BY c.number, c.name""")
    fun favorites(sourceId: Long, q: String): Flow<List<ChannelEntity>>

    @Transaction
    suspend fun replaceLive(sourceId: Long, channels: List<ChannelEntity>) {
        clear(sourceId); insertAll(channels)
    }
}

@Dao
interface SettingDao {
    @Query("SELECT value FROM setting WHERE key = :key") suspend fun get(key: String): String?
    @Query("SELECT * FROM setting") suspend fun all(): List<SettingEntity>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun put(s: SettingEntity)
}

@Dao
interface FavoriteDao {
    @Query("SELECT channelId FROM favorite") fun channelIds(): Flow<List<Long>>
    @Insert suspend fun add(f: FavoriteEntity)
    @Query("DELETE FROM favorite WHERE channelId = :channelId") suspend fun remove(channelId: Long)
}

data class GroupCount(val category: String, val count: Int)

@androidx.room.Dao
interface HistoryDao {
    @androidx.room.Insert(onConflict = androidx.room.OnConflictStrategy.IGNORE)
    suspend fun insertIfNew(h: WatchHistoryEntity)
    @androidx.room.Query("UPDATE watch_history SET title = :title, poster = COALESCE(:poster, poster), updatedAt = :ts WHERE url = :url")
    suspend fun touch(url: String, title: String, poster: String?, ts: Long)
    @androidx.room.Query("UPDATE watch_history SET position = :pos, duration = :dur, updatedAt = :ts WHERE url = :url")
    suspend fun savePosition(url: String, pos: Long, dur: Long, ts: Long)
    @androidx.room.Query("SELECT position FROM watch_history WHERE url = :url")
    suspend fun position(url: String): Long?
    @androidx.room.Query("SELECT * FROM watch_history ORDER BY updatedAt DESC LIMIT 20")
    fun recent(): kotlinx.coroutines.flow.Flow<List<WatchHistoryEntity>>
    @androidx.room.Query("SELECT * FROM watch_history WHERE url IN (:urls) AND position > 5000 ORDER BY updatedAt DESC LIMIT 1")
    suspend fun lastInProgress(urls: List<String>): WatchHistoryEntity?
    @androidx.room.Query("DELETE FROM watch_history") suspend fun clear()
}

@androidx.room.Dao
interface PosterDao {
    @androidx.room.Query("SELECT url FROM poster_cache WHERE title = :t") suspend fun get(t: String): String?
    @androidx.room.Insert(onConflict = androidx.room.OnConflictStrategy.REPLACE)
    suspend fun put(e: PosterCacheEntity)
}
