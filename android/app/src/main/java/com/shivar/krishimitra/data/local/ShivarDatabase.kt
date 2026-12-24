package com.shivar.krishimitra.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        MandiCacheEntity::class,
        WeatherCacheEntity::class,
        ScanHistoryEntity::class,
        FarmPlotEntity::class,
        PlotLogEntity::class,
        PlotSaleEntity::class,
        CustomTaskEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class ShivarDatabase : RoomDatabase() {
    abstract fun mandiCacheDao(): MandiCacheDao
    abstract fun weatherCacheDao(): WeatherCacheDao
    abstract fun scanHistoryDao(): ScanHistoryDao
    abstract fun farmPlotDao(): FarmPlotDao
    abstract fun plotLogDao(): PlotLogDao
    abstract fun plotSaleDao(): PlotSaleDao
    abstract fun customTaskDao(): CustomTaskDao

    companion object {
        @Volatile
        private var INSTANCE: ShivarDatabase? = null

        fun getInstance(context: Context): ShivarDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ShivarDatabase::class.java,
                    "shivar_krishimitra.db",
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
