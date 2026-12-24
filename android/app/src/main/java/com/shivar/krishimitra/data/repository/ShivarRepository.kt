package com.shivar.krishimitra.data.repository

import android.content.Context
import com.shivar.krishimitra.core.i18n.AppLanguage
import com.shivar.krishimitra.data.local.CustomTaskEntity
import com.shivar.krishimitra.data.local.FarmPlotEntity
import com.shivar.krishimitra.data.local.KnowledgePackEntity
import com.shivar.krishimitra.data.local.MandiCacheEntity
import com.shivar.krishimitra.data.local.PlotLogEntity
import com.shivar.krishimitra.data.local.PlotSaleEntity
import com.shivar.krishimitra.data.local.PriceAlertEntity
import com.shivar.krishimitra.data.local.ScanHistoryEntity
import com.shivar.krishimitra.data.local.SchemesCacheEntity
import com.shivar.krishimitra.data.local.ShivarDatabase
import com.shivar.krishimitra.data.local.SoilRainfallCacheEntity
import com.shivar.krishimitra.data.local.WeatherCacheEntity
import com.shivar.krishimitra.data.model.AskAgronomistResponse
import com.shivar.krishimitra.data.model.CropType
import com.shivar.krishimitra.data.model.CustomTask
import com.shivar.krishimitra.data.model.FarmPlot
import com.shivar.krishimitra.data.model.GovtScheme
import com.shivar.krishimitra.data.model.KnowledgeArticle
import com.shivar.krishimitra.data.model.KnowledgePackResponse
import com.shivar.krishimitra.data.model.LogKind
import com.shivar.krishimitra.data.model.MandiHistoryResponse
import com.shivar.krishimitra.data.model.MandiRecord
import com.shivar.krishimitra.data.model.MandiResponse
import com.shivar.krishimitra.data.model.PlannerCrop
import com.shivar.krishimitra.data.model.PlantScanResult
import com.shivar.krishimitra.data.model.PlotLogEntry
import com.shivar.krishimitra.data.model.PlotSaleEntry
import com.shivar.krishimitra.data.model.PriceAlert
import com.shivar.krishimitra.data.model.SavedScan
import com.shivar.krishimitra.data.model.SchemesResponse
import com.shivar.krishimitra.data.model.SoilRainfallResponse
import com.shivar.krishimitra.data.model.SortMode
import com.shivar.krishimitra.data.model.WeatherResponse
import com.shivar.krishimitra.data.remote.ShivarApiClient
import com.shivar.krishimitra.data.sync.PriceAlertChecker
import com.shivar.krishimitra.data.sync.PriceAlertHit
import com.shivar.krishimitra.data.sync.ReminderScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import java.util.UUID

class ShivarRepository(
    context: Context,
    private val db: ShivarDatabase,
    private val api: ShivarApiClient,
) {
    private val appContext = context.applicationContext
    private val json = api.json

    suspend fun getMandi(
        crop: CropType,
        sort: SortMode = SortMode.PRICE,
        forceRefresh: Boolean = false,
    ): Result<MandiResponse> = withContext(Dispatchers.IO) {
        val cacheDao = db.mandiCacheDao()
        val cachedEntity = cacheDao.get(crop.wireName)
        val cachedFresh = cachedEntity != null &&
            (System.currentTimeMillis() - cachedEntity.fetchedAt) < MANDI_TTL_MS

        if (!forceRefresh && cachedFresh) {
            val decoded = runCatching {
                json.decodeFromString<MandiResponse>(cachedEntity.jsonPayload)
            }.getOrNull()
            if (decoded != null) {
                return@withContext Result.success(
                    sortMandiResponse(decoded.copy(cached = true, offline = false, error = false), sort)
                )
            }
        }

        try {
            val remote = api.fetchMandi(crop, sort)
            val encoded = json.encodeToString(remote)
            cacheDao.upsert(
                MandiCacheEntity(
                    crop = crop.wireName,
                    jsonPayload = encoded,
                    fetchedAt = System.currentTimeMillis(),
                )
            )
            Result.success(sortMandiResponse(remote.copy(offline = false, error = false), sort))
        } catch (e: Exception) {
            if (cachedEntity != null) {
                val decoded = runCatching {
                    json.decodeFromString<MandiResponse>(cachedEntity.jsonPayload)
                }.getOrNull()
                if (decoded != null) {
                    return@withContext Result.success(
                        sortMandiResponse(decoded.copy(offline = true, staleCache = true, error = false), sort)
                    )
                }
            }
            Result.failure(e)
        }
    }

    private fun sortMandiResponse(response: MandiResponse, sort: SortMode): MandiResponse {
        val sortedRecords = when (sort) {
            SortMode.DISTANCE -> response.records.sortedWith(
                compareBy(
                    { it.distanceKm == null },
                    { it.distanceKm ?: Double.MAX_VALUE },
                    { it.stale },
                    { -it.modal },
                )
            )
            SortMode.PRICE -> response.records.sortedWith(
                compareBy({ it.stale }, { -it.modal })
            )
        }
        return response.copy(records = sortedRecords, count = sortedRecords.size)
    }

    suspend fun getMandiHistory(
        crop: CropType,
        marketEn: String,
        state: String? = null,
        varietyKey: String? = null,
        days: Int = 30,
    ): Result<MandiHistoryResponse> = withContext(Dispatchers.IO) {
        runCatching {
            api.fetchMandiHistory(
                crop = crop,
                marketEn = marketEn,
                state = state,
                varietyKey = varietyKey,
                days = days,
            )
        }
    }

    fun observePriceAlerts(): Flow<List<PriceAlert>> =
        db.priceAlertDao().observeAll().map { rows -> rows.map { it.toModel() } }

    suspend fun upsertPriceAlert(
        crop: CropType,
        marketEn: String,
        marketDisplay: String,
        state: String,
        targetModalInr: Double,
        existingId: String? = null,
    ): PriceAlert = withContext(Dispatchers.IO) {
        val alert = PriceAlert(
            id = existingId ?: "alert-${System.currentTimeMillis()}-${UUID.randomUUID().toString().take(6)}",
            crop = crop,
            marketEn = marketEn.trim().ifBlank { "*" },
            marketDisplay = marketDisplay.trim().ifBlank { marketEn.trim().ifBlank { "*" } },
            state = state.trim(),
            targetModalInr = targetModalInr.coerceAtLeast(1.0),
            enabled = true,
            createdAt = System.currentTimeMillis(),
            lastTriggeredAt = null,
            lastTriggeredPrice = null,
        )
        db.priceAlertDao().upsert(
            PriceAlertEntity(
                id = alert.id,
                crop = alert.crop.wireName,
                marketEn = alert.marketEn,
                marketDisplay = alert.marketDisplay,
                state = alert.state,
                targetModalInr = alert.targetModalInr,
                enabled = alert.enabled,
                createdAt = alert.createdAt,
                lastTriggeredAt = alert.lastTriggeredAt,
                lastTriggeredPrice = alert.lastTriggeredPrice,
            ),
        )
        alert
    }

    suspend fun togglePriceAlert(id: String, enabled: Boolean) = withContext(Dispatchers.IO) {
        db.priceAlertDao().setEnabled(id, enabled)
    }

    suspend fun deletePriceAlert(id: String) = withContext(Dispatchers.IO) {
        db.priceAlertDao().deleteById(id)
    }

    suspend fun checkAndNotifyPriceAlerts(
        crop: CropType,
        records: List<MandiRecord>,
        lang: AppLanguage,
    ): List<PriceAlertHit> = withContext(Dispatchers.IO) {
        val alerts = db.priceAlertDao().getEnabledForCrop(crop.wireName).map { it.toModel() }
        if (alerts.isEmpty() || records.isEmpty()) return@withContext emptyList()
        val now = System.currentTimeMillis()
        val hits = PriceAlertChecker.evaluateMatches(alerts, crop, records, nowMs = now)
        hits.forEach { hit ->
            db.priceAlertDao().markTriggered(hit.alert.id, now, hit.record.modal)
        }
        if (hits.isNotEmpty()) {
            PriceAlertChecker.notifyHits(appContext, hits, lang)
        }
        hits
    }

    suspend fun getWeather(
        lang: AppLanguage,
        forceRefresh: Boolean = false,
    ): Result<WeatherResponse> = withContext(Dispatchers.IO) {
        val cacheDao = db.weatherCacheDao()
        val cachedEntity = cacheDao.get(lang.code)
        val cachedFresh = cachedEntity != null &&
            (System.currentTimeMillis() - cachedEntity.fetchedAt) < WEATHER_TTL_MS

        if (!forceRefresh && cachedFresh) {
            val decoded = runCatching {
                json.decodeFromString<WeatherResponse>(cachedEntity.jsonPayload)
            }.getOrNull()
            if (decoded != null) {
                return@withContext Result.success(decoded.copy(cached = true, offline = false, error = false))
            }
        }

        try {
            val remote = api.fetchWeather(lang)
            cacheDao.upsert(
                WeatherCacheEntity(
                    lang = lang.code,
                    jsonPayload = json.encodeToString(remote),
                    fetchedAt = System.currentTimeMillis(),
                )
            )
            Result.success(remote.copy(offline = false, error = false))
        } catch (e: Exception) {
            if (cachedEntity != null) {
                val decoded = runCatching {
                    json.decodeFromString<WeatherResponse>(cachedEntity.jsonPayload)
                }.getOrNull()
                if (decoded != null) {
                    return@withContext Result.success(decoded.copy(offline = true, staleCache = true, error = false))
                }
            }
            Result.failure(e)
        }
    }

    suspend fun scanPlant(
        imageBase64: String,
        imagePath: String?,
        note: String,
        lang: AppLanguage,
    ): Result<SavedScan> = withContext(Dispatchers.IO) {
        runCatching {
            val result = api.scanPlant(imageBase64, note, lang)
            val saved = SavedScan(
                id = "scan-${System.currentTimeMillis()}-${UUID.randomUUID().toString().take(6)}",
                createdAt = System.currentTimeMillis(),
                imagePath = imagePath,
                note = note.trim(),
                lang = lang.code,
                result = result,
            )
            db.scanHistoryDao().insert(
                ScanHistoryEntity(
                    id = saved.id,
                    createdAt = saved.createdAt,
                    imagePath = saved.imagePath,
                    note = saved.note,
                    lang = saved.lang,
                    resultJson = json.encodeToString(result),
                )
            )
            saved
        }
    }

    fun observeScanHistory(): Flow<List<SavedScan>> =
        db.scanHistoryDao().observeAll().map { entities ->
            entities.mapNotNull { entity ->
                val result = runCatching {
                    json.decodeFromString<PlantScanResult>(entity.resultJson)
                }.getOrNull() ?: return@mapNotNull null
                SavedScan(
                    id = entity.id,
                    createdAt = entity.createdAt,
                    imagePath = entity.imagePath,
                    note = entity.note,
                    lang = entity.lang,
                    result = result,
                )
            }
        }

    suspend fun deleteScan(id: String) = withContext(Dispatchers.IO) {
        db.scanHistoryDao().deleteById(id)
    }

    suspend fun clearScanHistory() = withContext(Dispatchers.IO) {
        db.scanHistoryDao().clearAll()
    }

    suspend fun askAgronomist(
        question: String,
        crop: String? = null,
        lang: AppLanguage,
    ): Result<AskAgronomistResponse> = withContext(Dispatchers.IO) {
        runCatching {
            api.askAgronomist(question = question, crop = crop, lang = lang)
        }
    }

    suspend fun syncKnowledgePack(
        lang: AppLanguage,
        forceRefresh: Boolean = false,
    ): Result<KnowledgePackResponse> = withContext(Dispatchers.IO) {
        val dao = db.knowledgePackDao()
        val cached = dao.get(lang.code)
        val fresh = cached != null && (System.currentTimeMillis() - cached.fetchedAt) < KNOWLEDGE_TTL_MS
        if (!forceRefresh && fresh) {
            val decoded = runCatching {
                json.decodeFromString<KnowledgePackResponse>(cached.jsonPayload)
            }.getOrNull()
            if (decoded != null) return@withContext Result.success(decoded)
        }
        try {
            val remote = api.fetchKnowledgePack(lang)
            dao.upsert(
                KnowledgePackEntity(
                    lang = lang.code,
                    corpusHash = remote.corpusHash,
                    jsonPayload = json.encodeToString(remote),
                    fetchedAt = System.currentTimeMillis(),
                ),
            )
            Result.success(remote)
        } catch (e: Exception) {
            if (cached != null) {
                val decoded = runCatching {
                    json.decodeFromString<KnowledgePackResponse>(cached.jsonPayload)
                }.getOrNull()
                if (decoded != null) return@withContext Result.success(decoded)
            }
            Result.failure(e)
        }
    }

    fun observeKnowledgePack(lang: AppLanguage): Flow<List<KnowledgeArticle>> =
        db.knowledgePackDao().observe(lang.code).map { entity ->
            if (entity == null) {
                emptyList()
            } else {
                runCatching {
                    json.decodeFromString<KnowledgePackResponse>(entity.jsonPayload).articles
                }.getOrDefault(emptyList())
            }
        }

    suspend fun syncSchemes(
        lang: AppLanguage,
        forceRefresh: Boolean = false,
    ): Result<SchemesResponse> = withContext(Dispatchers.IO) {
        val dao = db.schemesCacheDao()
        val cached = dao.get(lang.code)
        val fresh = cached != null && (System.currentTimeMillis() - cached.fetchedAt) < KNOWLEDGE_TTL_MS
        if (!forceRefresh && fresh) {
            val decoded = runCatching {
                json.decodeFromString<SchemesResponse>(cached.jsonPayload)
            }.getOrNull()
            if (decoded != null) return@withContext Result.success(decoded)
        }
        try {
            val remote = api.fetchSchemes(lang)
            dao.upsert(
                SchemesCacheEntity(
                    lang = lang.code,
                    jsonPayload = json.encodeToString(remote),
                    fetchedAt = System.currentTimeMillis(),
                ),
            )
            Result.success(remote)
        } catch (e: Exception) {
            if (cached != null) {
                val decoded = runCatching {
                    json.decodeFromString<SchemesResponse>(cached.jsonPayload)
                }.getOrNull()
                if (decoded != null) return@withContext Result.success(decoded)
            }
            Result.failure(e)
        }
    }

    fun observeSchemes(lang: AppLanguage): Flow<List<GovtScheme>> =
        db.schemesCacheDao().observe(lang.code).map { entity ->
            if (entity == null) {
                emptyList()
            } else {
                runCatching {
                    json.decodeFromString<SchemesResponse>(entity.jsonPayload).schemes
                }.getOrDefault(emptyList())
            }
        }

    suspend fun syncSoilRainfall(
        lang: AppLanguage,
        forceRefresh: Boolean = false,
    ): Result<SoilRainfallResponse> = withContext(Dispatchers.IO) {
        val dao = db.soilRainfallCacheDao()
        val cached = dao.get(lang.code)
        val fresh = cached != null && (System.currentTimeMillis() - cached.fetchedAt) < WEATHER_TTL_MS
        if (!forceRefresh && fresh) {
            val decoded = runCatching {
                json.decodeFromString<SoilRainfallResponse>(cached.jsonPayload)
            }.getOrNull()
            if (decoded != null) return@withContext Result.success(decoded.copy(cached = true, offline = false))
        }
        try {
            val remote = api.fetchSoilRainfall(lang)
            dao.upsert(
                SoilRainfallCacheEntity(
                    lang = lang.code,
                    jsonPayload = json.encodeToString(remote),
                    fetchedAt = System.currentTimeMillis(),
                ),
            )
            Result.success(remote.copy(offline = false))
        } catch (e: Exception) {
            if (cached != null) {
                val decoded = runCatching {
                    json.decodeFromString<SoilRainfallResponse>(cached.jsonPayload)
                }.getOrNull()
                if (decoded != null) return@withContext Result.success(decoded.copy(cached = true, offline = true))
            }
            Result.failure(e)
        }
    }

    fun observeSoilRainfall(lang: AppLanguage): Flow<SoilRainfallResponse?> =
        db.soilRainfallCacheDao().observe(lang.code).map { entity ->
            if (entity == null) {
                null
            } else {
                runCatching {
                    json.decodeFromString<SoilRainfallResponse>(entity.jsonPayload)
                }.getOrNull()
            }
        }

    suspend fun ensureDefaultPlotSeeded(lang: AppLanguage = AppLanguage.MR) =
        withContext(Dispatchers.IO) {
            if (db.farmPlotDao().count() > 0) return@withContext
            val defaultName = when (lang) {
                AppLanguage.MR -> "वाडे ग्रँड नैन केळी (उदा.)"
                AppLanguage.HI -> "वाडे ग्रैंड नैन केला (उदा.)"
                AppLanguage.EN -> "Grand Naine Banana — Wade"
            }
            val now = System.currentTimeMillis()
            val seedPlot = FarmPlotEntity(
                id = "seed-banana-wade",
                crop = PlannerCrop.BANANA.wireName,
                name = defaultName,
                acres = 2.0,
                sowingTs = now - 78L * DAY_MS,
                doneStageIdsCsv = "b1,b2",
            )
            db.farmPlotDao().upsert(seedPlot)
        }

    fun observePlots(): Flow<List<FarmPlot>> =
        db.farmPlotDao().observeAll().map { rows -> rows.map { it.toModel() } }

    suspend fun addPlot(
        crop: PlannerCrop,
        name: String,
        acres: Double,
        sowingTs: Long = System.currentTimeMillis(),
    ): FarmPlot = withContext(Dispatchers.IO) {
        val plot = FarmPlot(
            id = "plot-${System.currentTimeMillis()}-${UUID.randomUUID().toString().take(6)}",
            crop = crop,
            name = name.trim().ifBlank { crop.wireName.replaceFirstChar { it.uppercase() } },
            acres = acres.coerceAtLeast(0.25),
            sowingTs = sowingTs,
            doneStageIds = emptyList(),
        )
        db.farmPlotDao().upsert(plot.toEntity())
        plot
    }

    suspend fun deletePlot(id: String) = withContext(Dispatchers.IO) {
        db.farmPlotDao().deleteById(id)
    }

    suspend fun toggleStageComplete(plotId: String, stageId: String) =
        withContext(Dispatchers.IO) {
            val entity = db.farmPlotDao().getById(plotId) ?: return@withContext
            val current = entity.doneStageIdsCsv
                .split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toMutableSet()
            if (!current.add(stageId)) {
                current.remove(stageId)
            }
            db.farmPlotDao().upsert(entity.copy(doneStageIdsCsv = current.joinToString(",")))
        }

    fun observeLogs(plotId: String): Flow<List<PlotLogEntry>> =
        db.plotLogDao().observeForPlot(plotId).map { rows -> rows.map { it.toModel() } }

    suspend fun addLog(
        plotId: String,
        kind: LogKind,
        note: String,
        costInr: Double,
        ts: Long = System.currentTimeMillis(),
    ): PlotLogEntry = withContext(Dispatchers.IO) {
        val entry = PlotLogEntry(
            id = "log-${System.currentTimeMillis()}-${UUID.randomUUID().toString().take(6)}",
            plotId = plotId,
            ts = ts,
            kind = kind,
            note = note.trim(),
            costInr = costInr.coerceAtLeast(0.0),
        )
        db.plotLogDao().upsert(
            PlotLogEntity(
                id = entry.id,
                plotId = entry.plotId,
                ts = entry.ts,
                kind = entry.kind.wireName,
                note = entry.note,
                costInr = entry.costInr,
            )
        )
        entry
    }

    suspend fun deleteLog(id: String) = withContext(Dispatchers.IO) {
        db.plotLogDao().deleteById(id)
    }

    fun observeSales(plotId: String): Flow<List<PlotSaleEntry>> =
        db.plotSaleDao().observeForPlot(plotId).map { rows -> rows.map { it.toModel() } }

    suspend fun addSale(
        plotId: String,
        qtlSold: Double,
        ratePerQtl: Double,
        marketName: String,
        ts: Long = System.currentTimeMillis(),
    ): PlotSaleEntry = withContext(Dispatchers.IO) {
        val sale = PlotSaleEntry(
            id = "sale-${System.currentTimeMillis()}-${UUID.randomUUID().toString().take(6)}",
            plotId = plotId,
            ts = ts,
            qtlSold = qtlSold.coerceAtLeast(0.0),
            ratePerQtl = ratePerQtl.coerceAtLeast(0.0),
            marketName = marketName.trim(),
        )
        db.plotSaleDao().upsert(
            PlotSaleEntity(
                id = sale.id,
                plotId = sale.plotId,
                ts = sale.ts,
                qtlSold = sale.qtlSold,
                ratePerQtl = sale.ratePerQtl,
                marketName = sale.marketName,
            )
        )
        sale
    }

    suspend fun deleteSale(id: String) = withContext(Dispatchers.IO) {
        db.plotSaleDao().deleteById(id)
    }

    fun observeCustomTasks(plotId: String): Flow<List<CustomTask>> =
        db.customTaskDao().observeForPlot(plotId).map { rows -> rows.map { it.toModel() } }

    fun observeAllPendingCustomTasks(): Flow<List<CustomTask>> =
        db.customTaskDao().observeAllPending().map { rows -> rows.map { it.toModel() } }

    suspend fun addCustomTask(
        plotId: String,
        title: String,
        dueTs: Long,
        isSpray: Boolean = false,
        reminderBody: String = "",
    ): CustomTask = withContext(Dispatchers.IO) {
        val cleanTitle = title.trim()
        val notificationId = ReminderScheduler.scheduleFarmReminder(
            context = appContext,
            title = cleanTitle,
            body = reminderBody.ifBlank { cleanTitle },
            dueTs = dueTs,
        )
        val task = CustomTask(
            id = "task-${System.currentTimeMillis()}-${UUID.randomUUID().toString().take(6)}",
            plotId = plotId,
            title = cleanTitle,
            dueTs = dueTs,
            done = false,
            isSpray = isSpray,
            notificationId = notificationId,
        )
        db.customTaskDao().upsert(
            CustomTaskEntity(
                id = task.id,
                plotId = task.plotId,
                title = task.title,
                dueTs = task.dueTs,
                done = task.done,
                isSpray = task.isSpray,
                notificationId = task.notificationId,
            )
        )
        task
    }

    suspend fun toggleCustomTask(id: String) = withContext(Dispatchers.IO) {
        val entity = db.customTaskDao().getById(id) ?: return@withContext
        val newDone = !entity.done
        if (newDone) {
            ReminderScheduler.cancelFarmReminder(appContext, entity.notificationId)
        }
        db.customTaskDao().upsert(entity.copy(done = newDone))
    }

    suspend fun deleteCustomTask(id: String) = withContext(Dispatchers.IO) {
        val entity = db.customTaskDao().getById(id)
        if (entity != null) {
            ReminderScheduler.cancelFarmReminder(appContext, entity.notificationId)
        }
        db.customTaskDao().deleteById(id)
    }

    suspend fun appendScanTaskToPlanner(
        cropName: String,
        diagnosis: String,
        treatmentStep: String,
        daysOffset: Int = 10,
        lang: AppLanguage = AppLanguage.MR,
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val crop = PlannerCrop.infer(cropName)
            val shortDiag = diagnosis.take(38)
            val title = when (lang) {
                AppLanguage.MR -> "फवारणी रिपीट: $shortDiag"
                AppLanguage.HI -> "छिड़काव दोहराएं: $shortDiag"
                AppLanguage.EN -> "Repeat spray: $shortDiag"
            }
            val dueTs = System.currentTimeMillis() + daysOffset.toLong() * DAY_MS
            val existing = db.farmPlotDao().getAll()
            val targetPlotId = existing.firstOrNull { it.crop == crop.wireName }?.id
                ?: existing.firstOrNull()?.id
                ?: run {
                    val starterName = when (lang) {
                        AppLanguage.MR -> "${crop.wireName} #1"
                        AppLanguage.HI -> "${crop.wireName} #1"
                        AppLanguage.EN -> "${crop.wireName.replaceFirstChar { it.uppercase() }} #1"
                    }
                    addPlot(
                        crop = crop,
                        name = starterName,
                        acres = 1.0,
                        sowingTs = System.currentTimeMillis() - 30L * DAY_MS,
                    ).id
                }
            addCustomTask(
                plotId = targetPlotId,
                title = title,
                dueTs = dueTs,
                isSpray = true,
                reminderBody = treatmentStep.ifBlank { diagnosis },
            )
            true
        }.getOrDefault(false)
    }

    private fun FarmPlotEntity.toModel() = FarmPlot(
        id = id,
        crop = PlannerCrop.fromWire(crop),
        name = name,
        acres = acres,
        sowingTs = sowingTs,
        doneStageIds = doneStageIdsCsv
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() },
    )

    private fun FarmPlot.toEntity() = FarmPlotEntity(
        id = id,
        crop = crop.wireName,
        name = name,
        acres = acres,
        sowingTs = sowingTs,
        doneStageIdsCsv = doneStageIds.joinToString(","),
    )

    private fun PlotLogEntity.toModel() = PlotLogEntry(
        id = id,
        plotId = plotId,
        ts = ts,
        kind = LogKind.fromWire(kind),
        note = note,
        costInr = costInr,
    )

    private fun PlotSaleEntity.toModel() = PlotSaleEntry(
        id = id,
        plotId = plotId,
        ts = ts,
        qtlSold = qtlSold,
        ratePerQtl = ratePerQtl,
        marketName = marketName,
    )

    private fun CustomTaskEntity.toModel() = CustomTask(
        id = id,
        plotId = plotId,
        title = title,
        dueTs = dueTs,
        done = done,
        isSpray = isSpray,
        notificationId = notificationId,
    )

    private fun PriceAlertEntity.toModel() = PriceAlert(
        id = id,
        crop = CropType.fromWire(crop),
        marketEn = marketEn,
        marketDisplay = marketDisplay,
        state = state,
        targetModalInr = targetModalInr,
        enabled = enabled,
        createdAt = createdAt,
        lastTriggeredAt = lastTriggeredAt,
        lastTriggeredPrice = lastTriggeredPrice,
    )

    companion object {
        private const val MANDI_TTL_MS = 6L * 3600_000L
        private const val WEATHER_TTL_MS = 3L * 3600_000L
        private const val KNOWLEDGE_TTL_MS = 24L * 3600_000L
        private const val DAY_MS = 86_400_000L
    }
}
