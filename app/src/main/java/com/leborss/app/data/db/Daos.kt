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
    @Query("SELECT DISTINCT groupName FROM channel WHERE sourceId = :sourceId AND groupName IS NOT NULL ORDER BY groupName")
    fun distinctGroups(sourceId: Long): Flow<List<String>>

    @Transaction
    suspend fun replaceLive(sourceId: Long, channels: List<ChannelEntity>) {
        clear(sourceId); insertAll(channels)
    }
}

@Dao
interface SettingDao {
    @Query("SELECT value FROM setting WHERE key = :key") suspend fun get(key: String): String?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun put(s: SettingEntity)
}

@Dao
interface FavoriteDao {
    @Query("SELECT channelId FROM favorite") fun channelIds(): Flow<List<Long>>
    @Insert suspend fun add(f: FavoriteEntity)
    @Query("DELETE FROM favorite WHERE channelId = :channelId") suspend fun remove(channelId: Long)
}
