package com.leborss.app.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

data class EpgNow(val epgChannelId: String, val title: String, val startAt: Long, val stopAt: Long)

@Dao
interface EpgDao {
    @Insert suspend fun insertAll(programmes: List<EpgProgrammeEntity>)
    @Query("DELETE FROM epg_programme") suspend fun clear()
    @Query("DELETE FROM epg_programme WHERE stopAt < :before") suspend fun purgeBefore(before: Long)

    @Query("""SELECT epgChannelId, title, startAt, stopAt FROM epg_programme
              WHERE startAt <= :now AND stopAt > :now""")
    suspend fun currentAt(now: Long): List<EpgNow>
}
