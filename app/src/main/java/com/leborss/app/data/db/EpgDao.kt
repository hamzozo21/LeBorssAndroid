package com.leborss.app.data.db

import androidx.room.*

@Dao
interface EpgDao {
    @Insert suspend fun insertAll(programmes: List<EpgProgrammeEntity>)
    @Query("DELETE FROM epg_programme") suspend fun clear()
    @Query("DELETE FROM epg_programme WHERE stopAt < :before") suspend fun purgeBefore(before: Long)

    /** Programme en cours pour chaque chaîne à l'instant :now. */
    @Query("SELECT * FROM epg_programme WHERE startAt <= :now AND stopAt > :now")
    suspend fun currentAll(now: Long): List<EpgProgrammeEntity>

    /** 'now' + 'next' pour une chaîne. */
    @Query("SELECT * FROM epg_programme WHERE epgChannelId = :chan AND stopAt > :now ORDER BY startAt LIMIT 2")
    suspend fun nowNext(chan: String, now: Long): List<EpgProgrammeEntity>

    @Query("SELECT * FROM epg_programme WHERE stopAt > :start AND startAt < :end ORDER BY startAt")
    suspend fun inWindow(start: Long, end: Long): List<EpgProgrammeEntity>

    @Query("SELECT COUNT(*) FROM epg_programme") suspend fun count(): Int
}
