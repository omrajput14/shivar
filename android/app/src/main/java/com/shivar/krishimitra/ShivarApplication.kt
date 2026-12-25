package com.shivar.krishimitra

import android.app.Application
import com.shivar.krishimitra.core.auth.ShivarAuthManager
import com.shivar.krishimitra.core.i18n.LanguageStore
import com.shivar.krishimitra.core.theme.ThemeStore
import com.shivar.krishimitra.core.tts.ShivarTts
import com.shivar.krishimitra.data.local.ShivarDatabase
import com.shivar.krishimitra.data.remote.ShivarApiClient
import com.shivar.krishimitra.data.repository.ShivarRepository
import com.shivar.krishimitra.data.sync.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class ShivarApplication : Application() {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var languageStore: LanguageStore
        private set

    lateinit var themeStore: ThemeStore
        private set

    lateinit var database: ShivarDatabase
        private set

    lateinit var apiClient: ShivarApiClient
        private set

    lateinit var repository: ShivarRepository
        private set

    lateinit var tts: ShivarTts
        private set

    lateinit var authManager: ShivarAuthManager
        private set

    override fun onCreate() {
        super.onCreate()
        languageStore = LanguageStore(this)
        themeStore = ThemeStore(this)
        database = ShivarDatabase.getInstance(this)
        apiClient = ShivarApiClient(cacheDir = cacheDir)
        repository = ShivarRepository(this, database, apiClient)
        tts = ShivarTts(this)
        authManager = ShivarAuthManager(this)

        ReminderScheduler.ensureNotificationChannel(this)
        ReminderScheduler.schedulePeriodicSync(this)

        appScope.launch {
            repository.ensureDefaultPlotSeeded(languageStore.language.value)
        }
    }

    override fun onTerminate() {
        tts.shutdown()
        super.onTerminate()
    }
}
