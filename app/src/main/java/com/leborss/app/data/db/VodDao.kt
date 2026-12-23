package com.leborss.app.data.db

import androidx.room.*
import kotlinx.coroutines.flow.Flow

data class CategoryCount(val name: String, val count: Int)

@Dao
interface VodDao {
    @Insert suspend fun insertMovies(movies: List<MovieEntity>)
    @Insert suspend fun insertSeries(series: List<SeriesEntity>)
    @Query("DELETE FROM movie WHERE sourceId = :sourceId") suspend fun clearMovies(sourceId: Long)
    @Query("DELETE FROM series WHERE sourceId = :sourceId") suspend fun clearSeries(sourceId: Long)
    @Query("SELECT * FROM movie WHERE sourceId = :sourceId ORDER BY title") fun movies(sourceId: Long): Flow<List<MovieEntity>>
    @Query("SELECT * FROM series WHERE sourceId = :sourceId ORDER BY title") fun series(sourceId: Long): Flow<List<SeriesEntity>>
    @Query("SELECT * FROM movie WHERE sourceId = :sourceId AND title LIKE '%' || :q || '%' ORDER BY title LIMIT 200")
    fun searchMovies(sourceId: Long, q: String): Flow<List<MovieEntity>>
    @Query("SELECT * FROM series WHERE sourceId = :sourceId AND title LIKE '%' || :q || '%' ORDER BY title LIMIT 200")
    fun searchSeries(sourceId: Long, q: String): Flow<List<SeriesEntity>>

    @Query("""SELECT category AS name, COUNT(*) AS count FROM movie
        WHERE sourceId = :sourceId AND category IS NOT NULL AND category != ''
        GROUP BY category ORDER BY count DESC""")
    fun movieCategories(sourceId: Long): Flow<List<CategoryCount>>
    @Query("SELECT * FROM movie WHERE sourceId = :sourceId AND category = :cat ORDER BY title LIMIT 500")
    fun moviesByCategory(sourceId: Long, cat: String): Flow<List<MovieEntity>>
    @Query("SELECT * FROM movie WHERE sourceId = :sourceId ORDER BY id DESC LIMIT 500")
    fun moviesRecent(sourceId: Long): Flow<List<MovieEntity>>
    @Query("SELECT * FROM movie WHERE id = :id") suspend fun getMovie(id: Long): MovieEntity?

    @Query("""SELECT category AS name, COUNT(*) AS count FROM series
        WHERE sourceId = :sourceId AND category IS NOT NULL AND category != ''
        GROUP BY category ORDER BY count DESC""")
    fun seriesCategories(sourceId: Long): Flow<List<CategoryCount>>
    @Query("SELECT * FROM series WHERE sourceId = :sourceId AND category = :cat ORDER BY title LIMIT 500")
    fun seriesByCategory(sourceId: Long, cat: String): Flow<List<SeriesEntity>>
    @Query("SELECT * FROM series WHERE sourceId = :sourceId ORDER BY id DESC LIMIT 500")
    fun seriesRecent(sourceId: Long): Flow<List<SeriesEntity>>
    @Query("SELECT * FROM series WHERE sourceId = :sourceId") suspend fun seriesAll(sourceId: Long): List<SeriesEntity>

    @Transaction
    suspend fun replaceVod(sourceId: Long, movies: List<MovieEntity>, series: List<SeriesEntity>) {
        clearMovies(sourceId); clearSeries(sourceId); insertMovies(movies); insertSeries(series)
    }
}
