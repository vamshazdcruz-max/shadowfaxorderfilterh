package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [OrderEventEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class OrderRadarDatabase : RoomDatabase() {
    abstract fun orderEventDao(): OrderEventDao

    companion object {
        @Volatile
        private var instance: OrderRadarDatabase? = null

        fun getInstance(context: Context): OrderRadarDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    OrderRadarDatabase::class.java,
                    "order_radar.db",
                ).build().also { instance = it }
            }
        }
    }
}
