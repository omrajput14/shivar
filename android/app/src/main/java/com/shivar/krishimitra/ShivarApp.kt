package com.shivar.krishimitra

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.shivar.krishimitra.core.i18n.LanguageStore
import com.shivar.krishimitra.core.tts.LocalShivarTts
import com.shivar.krishimitra.core.tts.ShivarTts
import com.shivar.krishimitra.data.repository.ShivarRepository
import com.shivar.krishimitra.ui.navigation.ShivarNavGraph
import com.shivar.krishimitra.ui.theme.ShivarTheme

@Composable
fun ShivarApp(
    repository: ShivarRepository,
    languageStore: LanguageStore,
    tts: ShivarTts,
) {
    val lang by languageStore.language.collectAsState()

    CompositionLocalProvider(LocalShivarTts provides tts) {
        ShivarTheme(lang = lang) {
            ShivarNavGraph(
                repo = repository,
                lang = lang,
                onLangChange = { languageStore.setLanguage(it) },
            )
        }
    }
}
