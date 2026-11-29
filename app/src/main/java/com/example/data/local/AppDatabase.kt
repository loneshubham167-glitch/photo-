package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        PhotographerEntity::class,
        ClientEntity::class,
        EventEntity::class,
        PhotoEntity::class,
        NotificationEntity::class,
        MessageEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun photographerDao(): PhotographerDao
    abstract fun clientDao(): ClientDao
    abstract fun eventDao(): EventDao
    abstract fun photoDao(): PhotoDao
    abstract fun notificationDao(): NotificationDao
    abstract fun messageDao(): MessageDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "photo_select_pro.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
