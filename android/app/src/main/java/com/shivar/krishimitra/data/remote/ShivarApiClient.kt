package com.shivar.krishimitra.data.remote

import com.shivar.krishimitra.BuildConfig
import com.shivar.krishimitra.core.i18n.AppLanguage
import com.shivar.krishimitra.data.model.ApiErrorPayload
import com.shivar.krishimitra.data.model.AskAgronomistResponse
import com.shivar.krishimitra.data.model.ChatAssistantResponse
import com.shivar.krishimitra.data.model.ChatHistoryTurn
import com.shivar.krishimitra.data.model.CropType
import com.shivar.krishimitra.data.model.FarmContextPayload
import com.shivar.krishimitra.data.model.KnowledgePackResponse
import com.shivar.krishimitra.data.model.MandiHistoryResponse
import com.shivar.krishimitra.data.model.MandiResponse
import com.shivar.krishimitra.data.model.PlantScanResult
import com.shivar.krishimitra.data.model.SchemesResponse
import com.shivar.krishimitra.data.model.SoilRainfallResponse
import com.shivar.krishimitra.data.model.SortMode
import com.shivar.krishimitra.data.model.WeatherResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.put
import okhttp3.Cache
import okhttp3.CacheControl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

class ShivarApiException(
    override val message: String,
    val statusCode: Int = 0,
    val errorCode: String = "network",
) : IOException(message)

class ShivarApiClient(
    private val primaryBaseUrl: String = PRIMARY_BASE_URL,
    private val fallbackBaseUrl: String = FALLBACK_BASE_URL,
    cacheDir: File? = null,
) {
    val json: Json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        isLenient = true
        encodeDefaults = true
    }

    private val defaultClient = OkHttpClient.Builder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .writeTimeout(12, TimeUnit.SECONDS)
        .apply {
            if (cacheDir != null) {
                cache(Cache(File(cacheDir, "http_cache"), HTTP_CACHE_MAX_BYTES))
            }
        }
        .build()

    private val scanClient = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(35, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .callTimeout(45, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun fetchMandi(
        crop: CropType,
        sort: SortMode = SortMode.PRICE,
        bypassCache: Boolean = false,
    ): MandiResponse = withContext(Dispatchers.IO) {
        val path = "/mandi?crop=${crop.wireName}&sort=${sort.wireName}"
        val body = executeWithFallback(defaultClient) { base ->
            Request.Builder()
                .url("$base$path")
                .apply { if (bypassCache) cacheControl(CacheControl.FORCE_NETWORK) }
                .get()
                .build()
        }
        json.decodeFromString<MandiResponse>(body)
    }

    suspend fun fetchMandiHistory(
        crop: CropType,
        marketEn: String,
        state: String? = null,
        varietyKey: String? = null,
        days: Int = 30,
        bypassCache: Boolean = false,
    ): MandiHistoryResponse = withContext(Dispatchers.IO) {
        val params = buildList {
            add("crop=${encodeParam(crop.wireName)}")
            add("market=${encodeParam(marketEn)}")
            add("days=${days.coerceIn(7, 90)}")
            if (!state.isNullOrBlank()) add("state=${encodeParam(state)}")
            if (!varietyKey.isNullOrBlank()) add("variety=${encodeParam(varietyKey)}")
        }.joinToString("&")
        val path = "/mandi/history?$params"
        val body = executeWithFallback(defaultClient) { base ->
            Request.Builder()
                .url("$base$path")
                .apply { if (bypassCache) cacheControl(CacheControl.FORCE_NETWORK) }
                .get()
                .build()
        }
        json.decodeFromString<MandiHistoryResponse>(body)
    }

    private fun encodeParam(value: String): String =
        URLEncoder.encode(value.trim(), "UTF-8")

    suspend fun fetchWeather(
        lang: AppLanguage,
        bypassCache: Boolean = false,
    ): WeatherResponse = withContext(Dispatchers.IO) {
        val path = "/weather?lang=${lang.code}"
        val body = executeWithFallback(defaultClient) { base ->
            Request.Builder()
                .url("$base$path")
                .apply { if (bypassCache) cacheControl(CacheControl.FORCE_NETWORK) }
                .get()
                .build()
        }
        json.decodeFromString<WeatherResponse>(body)
    }

    suspend fun scanPlant(
        imageBase64: String,
        note: String,
        lang: AppLanguage,
    ): PlantScanResult = withContext(Dispatchers.IO) {
        val payloadObj = buildJsonObject {
            put("image_base64", imageBase64)
            put("note", note.trim().take(500))
            put("lang", lang.code)
        }
        val payloadStr = json.encodeToString(payloadObj)
        val body = executeWithFallback(scanClient) { base ->
            Request.Builder()
                .url("$base/api/scan")
                .post(payloadStr.toRequestBody(jsonMediaType))
                .build()
        }
        val parsed = json.decodeFromString<PlantScanResult>(body)
        parsed.copy(
            confidencePct = parsed.confidencePct.coerceIn(0, 100),
            confidenceLevel = parsed.normalizedConfidenceLevel,
            treatmentSteps = parsed.treatmentSteps.filter { it.isNotBlank() },
        )
    }

    suspend fun askAgronomist(
        question: String,
        crop: String? = null,
        lang: AppLanguage,
    ): AskAgronomistResponse = withContext(Dispatchers.IO) {
        val payloadObj = buildJsonObject {
            put("question", question.trim().take(500))
            if (!crop.isNullOrBlank()) put("crop", crop.trim().lowercase())
            put("lang", lang.code)
        }
        val payloadStr = json.encodeToString(payloadObj)
        val body = executeWithFallback(scanClient) { base ->
            Request.Builder()
                .url("$base/api/ask")
                .post(payloadStr.toRequestBody(jsonMediaType))
                .build()
        }
        json.decodeFromString<AskAgronomistResponse>(body)
    }

    suspend fun chatWithKrishiMitra(
        message: String,
        lang: AppLanguage,
        imageBase64: String? = null,
        history: List<ChatHistoryTurn> = emptyList(),
        farmContext: FarmContextPayload? = null,
    ): ChatAssistantResponse = withContext(Dispatchers.IO) {
        val payloadObj = buildJsonObject {
            put("message", message.trim().take(800))
            put("lang", lang.code)
            if (!imageBase64.isNullOrBlank()) {
                put("image_base64", imageBase64)
            }
            if (history.isNotEmpty()) {
                put("history", json.encodeToJsonElement(kotlinx.serialization.builtins.ListSerializer(ChatHistoryTurn.serializer()), history.takeLast(6)))
            }
            if (farmContext != null) {
                put("farm_context", json.encodeToJsonElement(FarmContextPayload.serializer(), farmContext))
            }
        }
        val payloadStr = json.encodeToString(payloadObj)
        val body = executeWithFallback(scanClient) { base ->
            Request.Builder()
                .url("$base/api/chat")
                .post(payloadStr.toRequestBody(jsonMediaType))
                .build()
        }
        json.decodeFromString<ChatAssistantResponse>(body)
    }

    suspend fun fetchKnowledgePack(
        lang: AppLanguage,
        bypassCache: Boolean = false,
    ): KnowledgePackResponse =
        withContext(Dispatchers.IO) {
            val path = "/api/knowledge/pack?lang=${lang.code}"
            val body = executeWithFallback(defaultClient) { base ->
                Request.Builder()
                    .url("$base$path")
                    .apply { if (bypassCache) cacheControl(CacheControl.FORCE_NETWORK) }
                    .get()
                    .build()
            }
            json.decodeFromString<KnowledgePackResponse>(body)
        }

    suspend fun fetchSchemes(
        lang: AppLanguage,
        bypassCache: Boolean = false,
    ): SchemesResponse =
        withContext(Dispatchers.IO) {
            val path = "/api/schemes?lang=${lang.code}"
            val body = executeWithFallback(defaultClient) { base ->
                Request.Builder()
                    .url("$base$path")
                    .apply { if (bypassCache) cacheControl(CacheControl.FORCE_NETWORK) }
                    .get()
                    .build()
            }
            json.decodeFromString<SchemesResponse>(body)
        }

    suspend fun fetchSoilRainfall(
        lang: AppLanguage,
        bypassCache: Boolean = false,
    ): SoilRainfallResponse =
        withContext(Dispatchers.IO) {
            val path = "/api/soil-rainfall?lang=${lang.code}"
            val body = executeWithFallback(defaultClient) { base ->
                Request.Builder()
                    .url("$base$path")
                    .apply { if (bypassCache) cacheControl(CacheControl.FORCE_NETWORK) }
                    .get()
                    .build()
            }
            json.decodeFromString<SoilRainfallResponse>(body)
        }

    private fun executeWithFallback(
        client: OkHttpClient,
        requestFactory: (String) -> Request,
    ): String {
        val useFallback = BuildConfig.DEBUG || primaryBaseUrl.contains("127.0.0.1")
        val bases = if (useFallback) {
            listOf(primaryBaseUrl, fallbackBaseUrl).distinct()
        } else {
            listOf(primaryBaseUrl)
        }
        var lastError: Exception? = null
        for ((index, base) in bases.withIndex()) {
            try {
                client.newCall(requestFactory(base)).execute().use { response ->
                    val bodyStr = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        val errPayload = runCatching {
                            json.decodeFromString<ApiErrorPayload>(bodyStr)
                        }.getOrNull()
                        throw ShivarApiException(
                            message = errPayload?.message?.ifBlank { "HTTP ${response.code}" }
                                ?: "HTTP ${response.code}",
                            statusCode = response.code,
                            errorCode = errPayload?.error ?: "http_${response.code}",
                        )
                    }
                    return bodyStr
                }
            } catch (e: ShivarApiException) {
                // Server responded with an application HTTP error; do not retry fallback URL
                throw e
            } catch (e: IOException) {
                lastError = e
                if (index == bases.lastIndex) break
            }
        }
        throw ShivarApiException(
            message = lastError?.message ?: "network",
            statusCode = 0,
            errorCode = if (lastError?.message?.contains("timeout", ignoreCase = true) == true) {
                "timeout"
            } else {
                "network"
            },
        )
    }

    companion object {
        val PRIMARY_BASE_URL: String = BuildConfig.API_BASE_URL.trimEnd('/')
        const val FALLBACK_BASE_URL = "http://10.0.2.2:8080"
        const val HTTP_CACHE_MAX_BYTES = 10L * 1024L * 1024L
    }
}
