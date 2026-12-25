package com.shivar.krishimitra.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MandiCacheDao {
    @Query("SELECT * FROM mandi_cache WHERE crop = :crop LIMIT 1")
    suspend fun get(crop: String): MandiCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: MandiCacheEntity)
}

@Dao
interface WeatherCacheDao {
    @Query("SELECT * FROM weather_cache WHERE lang = :lang LIMIT 1")
    suspend fun get(lang: String): WeatherCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: WeatherCacheEntity)
}

@Dao
interface ScanHistoryDao {
    @Query("SELECT * FROM scan_history ORDER BY createdAt DESC LIMIT 30")
    fun observeAll(): Flow<List<ScanHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: ScanHistoryEntity)

    @Query("DELETE FROM scan_history WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM scan_history")
    suspend fun clearAll()
}

@Dao
interface FarmPlotDao {
    @Query("SELECT * FROM farm_plots ORDER BY sowingTs DESC")
    fun observeAll(): Flow<List<FarmPlotEntity>>

    @Query("SELECT * FROM farm_plots ORDER BY sowingTs DESC")
    suspend fun getAll(): List<FarmPlotEntity>

    @Query("SELECT * FROM farm_plots WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): FarmPlotEntity?

    @Query("SELECT COUNT(*) FROM farm_plots")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: FarmPlotEntity)

    @Query("DELETE FROM farm_plots WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface PlotLogDao {
    @Query("SELECT * FROM plot_logs WHERE plotId = :plotId ORDER BY ts DESC")
    fun observeForPlot(plotId: String): Flow<List<PlotLogEntity>>

    @Query("SELECT * FROM plot_logs WHERE plotId = :plotId ORDER BY ts DESC")
    suspend fun getAllForPlot(plotId: String): List<PlotLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: PlotLogEntity)

    @Query("DELETE FROM plot_logs WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface PlotSaleDao {
    @Query("SELECT * FROM plot_sales WHERE plotId = :plotId ORDER BY ts DESC")
    fun observeForPlot(plotId: String): Flow<List<PlotSaleEntity>>

    @Query("SELECT * FROM plot_sales WHERE plotId = :plotId ORDER BY ts DESC")
    suspend fun getAllForPlot(plotId: String): List<PlotSaleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: PlotSaleEntity)

    @Query("DELETE FROM plot_sales WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface CustomTaskDao {
    @Query("SELECT * FROM custom_tasks WHERE plotId = :plotId ORDER BY done ASC, dueTs ASC")
    fun observeForPlot(plotId: String): Flow<List<CustomTaskEntity>>

    @Query("SELECT * FROM custom_tasks WHERE plotId = :plotId ORDER BY done ASC, dueTs ASC")
    suspend fun getAllForPlot(plotId: String): List<CustomTaskEntity>

    @Query("SELECT * FROM custom_tasks WHERE done = 0 ORDER BY dueTs ASC")
    fun observeAllPending(): Flow<List<CustomTaskEntity>>

    @Query("SELECT * FROM custom_tasks WHERE done = 0 ORDER BY dueTs ASC")
    suspend fun getAllPending(): List<CustomTaskEntity>

    @Query("SELECT * FROM custom_tasks WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): CustomTaskEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CustomTaskEntity)

    @Query("DELETE FROM custom_tasks WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface PriceAlertDao {
    @Query("SELECT * FROM price_alerts ORDER BY enabled DESC, createdAt DESC")
    fun observeAll(): Flow<List<PriceAlertEntity>>

    @Query("SELECT * FROM price_alerts WHERE crop = :crop AND enabled = 1")
    suspend fun getEnabledForCrop(crop: String): List<PriceAlertEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: PriceAlertEntity)

    @Query("UPDATE price_alerts SET enabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: String, enabled: Boolean)

    @Query("UPDATE price_alerts SET lastTriggeredAt = :ts, lastTriggeredPrice = :price WHERE id = :id")
    suspend fun markTriggered(id: String, ts: Long, price: Double)

    @Query("DELETE FROM price_alerts WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface KnowledgePackDao {
    @Query("SELECT * FROM knowledge_pack WHERE lang = :lang LIMIT 1")
    suspend fun get(lang: String): KnowledgePackEntity?

    @Query("SELECT * FROM knowledge_pack WHERE lang = :lang LIMIT 1")
    fun observe(lang: String): Flow<KnowledgePackEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: KnowledgePackEntity)
}

@Dao
interface SchemesCacheDao {
    @Query("SELECT * FROM schemes_cache WHERE lang = :lang LIMIT 1")
    suspend fun get(lang: String): SchemesCacheEntity?

    @Query("SELECT * FROM schemes_cache WHERE lang = :lang LIMIT 1")
    fun observe(lang: String): Flow<SchemesCacheEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: SchemesCacheEntity)
}

@Dao
interface SoilRainfallCacheDao {
    @Query("SELECT * FROM soil_rainfall_cache WHERE lang = :lang LIMIT 1")
    suspend fun get(lang: String): SoilRainfallCacheEntity?

    @Query("SELECT * FROM soil_rainfall_cache WHERE lang = :lang LIMIT 1")
    fun observe(lang: String): Flow<SoilRainfallCacheEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: SoilRainfallCacheEntity)
}

@Dao
interface ChatMessageDao {
    @Query("SELECT * FROM chat_messages ORDER BY createdAt ASC")
    fun observeAll(): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages ORDER BY createdAt DESC LIMIT :limit")
    suspend fun getRecent(limit: Int): List<ChatMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: ChatMessageEntity)

    @Query("DELETE FROM chat_messages WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM chat_messages")
    suspend fun clearAll()
}
