package com.shivar.krishimitra.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        MandiCacheEntity::class,
        WeatherCacheEntity::class,
        ScanHistoryEntity::class,
        FarmPlotEntity::class,
        PlotLogEntity::class,
        PlotSaleEntity::class,
        CustomTaskEntity::class,
        PriceAlertEntity::class,
        KnowledgePackEntity::class,
        SchemesCacheEntity::class,
        SoilRainfallCacheEntity::class,
        ChatMessageEntity::class,
    ],
    version = 5,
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
    abstract fun priceAlertDao(): PriceAlertDao
    abstract fun knowledgePackDao(): KnowledgePackDao
    abstract fun schemesCacheDao(): SchemesCacheDao
    abstract fun soilRainfallCacheDao(): SoilRainfallCacheDao
    abstract fun chatMessageDao(): ChatMessageDao

    companion object {
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS price_alerts (
                        id TEXT NOT NULL PRIMARY KEY,
                        crop TEXT NOT NULL,
                        marketEn TEXT NOT NULL,
                        marketDisplay TEXT NOT NULL,
                        state TEXT NOT NULL,
                        targetModalInr REAL NOT NULL,
                        enabled INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL,
                        lastTriggeredAt INTEGER,
                        lastTriggeredPrice REAL
                    )
                    """.trimIndent(),
                )
            }
        }

        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS knowledge_pack (
                        lang TEXT NOT NULL PRIMARY KEY,
                        corpusHash TEXT NOT NULL,
                        jsonPayload TEXT NOT NULL,
                        fetchedAt INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
            }
        }

        val MIGRATION_3_4: Migration = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS schemes_cache (
                        lang TEXT NOT NULL PRIMARY KEY,
                        jsonPayload TEXT NOT NULL,
                        fetchedAt INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS soil_rainfall_cache (
                        lang TEXT NOT NULL PRIMARY KEY,
                        jsonPayload TEXT NOT NULL,
                        fetchedAt INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
            }
        }

        val MIGRATION_4_5: Migration = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS chat_messages (
                        id TEXT NOT NULL PRIMARY KEY,
                        createdAt INTEGER NOT NULL,
                        role TEXT NOT NULL,
                        text TEXT NOT NULL,
                        imagePath TEXT,
                        lang TEXT NOT NULL,
                        responseJson TEXT,
                        offlineFallback INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
            }
        }

        @Volatile
        private var INSTANCE: ShivarDatabase? = null

        fun getInstance(context: Context): ShivarDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ShivarDatabase::class.java,
                    "shivar_krishimitra.db",
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
