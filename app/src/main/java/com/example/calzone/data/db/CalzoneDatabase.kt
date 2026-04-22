package com.example.calzone.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters

@TypeConverters(CalzoneTypeConverters::class)
@Database(
    entities = [
        EventEntity::class,
        AlertEntity::class,
        WeatherCacheEntity::class,
        CanvasAnnotationEntity::class,
        AutoTagRuleEntity::class,
        ScheduleBranchEntity::class,
        CalendarSourceEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class CalzoneDatabase : RoomDatabase() {
    abstract fun calzoneDao(): CalzoneDao

    companion object {
        @Volatile private var INSTANCE: CalzoneDatabase? = null

        fun getInstance(context: Context): CalzoneDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    CalzoneDatabase::class.java,
                    "calzone.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}

class CalzoneTypeConverters {
    @TypeConverter
    fun fromAlertStatus(value: AlertStatus): String = value.name

    @TypeConverter
    fun toAlertStatus(value: String): AlertStatus = AlertStatus.valueOf(value)
}

