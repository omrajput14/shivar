package com.shivar.krishimitra

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as ShivarApplication
        setContent {
            ShivarApp(
                repository = app.repository,
                languageStore = app.languageStore,
                themeStore = app.themeStore,
                tts = app.tts,
                authManager = app.authManager,
            )
        }
    }
}
