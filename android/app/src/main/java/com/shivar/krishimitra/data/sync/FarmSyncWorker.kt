package com.shivar.krishimitra.data.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.shivar.krishimitra.core.i18n.LanguageStore
import com.shivar.krishimitra.data.local.ShivarDatabase
import com.shivar.krishimitra.data.model.CropType
import com.shivar.krishimitra.data.model.SortMode
import com.shivar.krishimitra.data.remote.ShivarApiClient
import com.shivar.krishimitra.data.repository.ShivarRepository

class FarmSyncWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val db = ShivarDatabase.getInstance(applicationContext)
        val repo = ShivarRepository(applicationContext, db, ShivarApiClient())
        val lang = LanguageStore(applicationContext).language.value

        var anySuccess = false
        if (repo.getWeather(lang, forceRefresh = true).isSuccess) {
            anySuccess = true
        }
        if (repo.syncKnowledgePack(lang, forceRefresh = false).isSuccess) {
            anySuccess = true
        }
        if (repo.syncSchemes(lang, forceRefresh = false).isSuccess) {
            anySuccess = true
        }
        if (repo.syncSoilRainfall(lang, forceRefresh = false).isSuccess) {
            anySuccess = true
        }
        CropType.entries.forEach { crop ->
            val result = repo.getMandi(crop, SortMode.PRICE, forceRefresh = true)
            if (result.isSuccess) {
                anySuccess = true
                result.getOrNull()?.records?.let { records ->
                    repo.checkAndNotifyPriceAlerts(crop, records, lang)
                }
            }
        }
        return if (anySuccess) Result.success() else Result.retry()
    }
}
