package com.leborss.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        SourceEntity::class, ChannelGroupEntity::class, ChannelEntity::class,
        EpgProgrammeEntity::class, FavoriteEntity::class, SettingEntity::class,
        MovieEntity::class, SeriesEntity::class,
    ],
    version = 3,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun sourceDao(): SourceDao
    abstract fun channelDao(): ChannelDao
    abstract fun settingDao(): SettingDao
    abstract fun favoriteDao(): FavoriteDao
    abstract fun vodDao(): VodDao
    abstract fun epgDao(): EpgDao

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null
        fun get(context: Context): AppDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(
                context.applicationContext, AppDatabase::class.java, "leborss.db"
            ).fallbackToDestructiveMigration().build().also { INSTANCE = it }
        }
    }
}
