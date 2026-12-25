package com.shivar.krishimitra.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "mandi_cache")
data class MandiCacheEntity(
    @PrimaryKey val crop: String,
    val jsonPayload: String,
    val fetchedAt: Long,
)

@Entity(tableName = "weather_cache")
data class WeatherCacheEntity(
    @PrimaryKey val lang: String,
    val jsonPayload: String,
    val fetchedAt: Long,
)

@Entity(tableName = "scan_history")
data class ScanHistoryEntity(
    @PrimaryKey val id: String,
    val createdAt: Long,
    val imagePath: String?,
    val note: String,
    val lang: String,
    val resultJson: String,
)

@Entity(tableName = "farm_plots")
data class FarmPlotEntity(
    @PrimaryKey val id: String,
    val crop: String,
    val name: String,
    val acres: Double,
    val sowingTs: Long,
    val doneStageIdsCsv: String,
)

@Entity(
    tableName = "plot_logs",
    foreignKeys = [
        ForeignKey(
            entity = FarmPlotEntity::class,
            parentColumns = ["id"],
            childColumns = ["plotId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("plotId")],
)
data class PlotLogEntity(
    @PrimaryKey val id: String,
    val plotId: String,
    val ts: Long,
    val kind: String,
    val note: String,
    val costInr: Double,
)

@Entity(
    tableName = "plot_sales",
    foreignKeys = [
        ForeignKey(
            entity = FarmPlotEntity::class,
            parentColumns = ["id"],
            childColumns = ["plotId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("plotId")],
)
data class PlotSaleEntity(
    @PrimaryKey val id: String,
    val plotId: String,
    val ts: Long,
    val qtlSold: Double,
    val ratePerQtl: Double,
    val marketName: String,
)

@Entity(
    tableName = "custom_tasks",
    foreignKeys = [
        ForeignKey(
            entity = FarmPlotEntity::class,
            parentColumns = ["id"],
            childColumns = ["plotId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("plotId")],
)
data class CustomTaskEntity(
    @PrimaryKey val id: String,
    val plotId: String,
    val title: String,
    val dueTs: Long,
    val done: Boolean,
    val isSpray: Boolean,
    val notificationId: String?,
)

@Entity(tableName = "price_alerts")
data class PriceAlertEntity(
    @PrimaryKey val id: String,
    val crop: String,
    val marketEn: String,
    val marketDisplay: String,
    val state: String,
    val targetModalInr: Double,
    val enabled: Boolean,
    val createdAt: Long,
    val lastTriggeredAt: Long?,
    val lastTriggeredPrice: Double?,
)

@Entity(tableName = "knowledge_pack")
data class KnowledgePackEntity(
    @PrimaryKey val lang: String,
    val corpusHash: String,
    val jsonPayload: String,
    val fetchedAt: Long,
)

@Entity(tableName = "schemes_cache")
data class SchemesCacheEntity(
    @PrimaryKey val lang: String,
    val jsonPayload: String,
    val fetchedAt: Long,
)

@Entity(tableName = "soil_rainfall_cache")
data class SoilRainfallCacheEntity(
    @PrimaryKey val lang: String,
    val jsonPayload: String,
    val fetchedAt: Long,
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey val id: String,
    val createdAt: Long,
    val role: String,
    val text: String,
    val imagePath: String?,
    val lang: String,
    val responseJson: String?,
    val offlineFallback: Boolean,
)
