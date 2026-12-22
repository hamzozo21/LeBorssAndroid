package com.leborss.app.data.db

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface VodDao {
    @Insert suspend fun insertMovies(movies: List<MovieEntity>)
    @Insert suspend fun insertSeries(series: List<SeriesEntity>)
    @Query("DELETE FROM movie WHERE sourceId = :sourceId") suspend fun clearMovies(sourceId: Long)
    @Query("DELETE FROM series WHERE sourceId = :sourceId") suspend fun clearSeries(sourceId: Long)
    @Query("SELECT * FROM movie WHERE sourceId = :sourceId ORDER BY title") fun movies(sourceId: Long): Flow<List<MovieEntity>>
    @Query("SELECT * FROM series WHERE sourceId = :sourceId ORDER BY title") fun series(sourceId: Long): Flow<List<SeriesEntity>>

    @Transaction
    suspend fun replaceVod(sourceId: Long, movies: List<MovieEntity>, series: List<SeriesEntity>) {
        clearMovies(sourceId); clearSeries(sourceId); insertMovies(movies); insertSeries(series)
    }
}
