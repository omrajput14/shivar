package com.shivar.krishimitra

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.shivar.krishimitra.core.auth.AuthState
import com.shivar.krishimitra.core.auth.LocalOnOpenAccount
import com.shivar.krishimitra.core.auth.LocalShivarUser
import com.shivar.krishimitra.core.auth.ShivarAuthManager
import com.shivar.krishimitra.core.i18n.LanguageStore
import com.shivar.krishimitra.core.tts.LocalShivarTts
import com.shivar.krishimitra.core.tts.ShivarTts
import com.shivar.krishimitra.data.repository.ShivarRepository
import com.shivar.krishimitra.ui.auth.AccountSheet
import com.shivar.krishimitra.ui.auth.LoginScreen
import com.shivar.krishimitra.ui.components.ShivarMark
import com.shivar.krishimitra.ui.navigation.ShivarNavGraph
import com.shivar.krishimitra.ui.theme.LocalShivarColors
import com.shivar.krishimitra.ui.theme.ShivarTheme
import kotlinx.coroutines.launch

@Composable
fun ShivarApp(
    repository: ShivarRepository,
    languageStore: LanguageStore,
    tts: ShivarTts,
    authManager: ShivarAuthManager,
) {
    val lang by languageStore.language.collectAsState()
    val authState by authManager.authState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showAccountSheet by remember { mutableStateOf(false) }

    val signedInUser = (authState as? AuthState.SignedIn)?.user

    CompositionLocalProvider(
        LocalShivarTts provides tts,
        LocalShivarUser provides signedInUser,
        LocalOnOpenAccount provides if (signedInUser != null) ({ showAccountSheet = true }) else null,
    ) {
        ShivarTheme(lang = lang) {
            when (val state = authState) {
                AuthState.Loading -> {
                    val colors = LocalShivarColors.current
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(colors.bg),
                        contentAlignment = Alignment.Center,
                    ) {
                        ShivarMark(sizeDp = 56)
                    }
                }

                AuthState.SignedOut -> {
                    showAccountSheet = false
                    LoginScreen(
                        authManager = authManager,
                        lang = lang,
                        onLangChange = { languageStore.setLanguage(it) },
                    )
                }

                is AuthState.SignedIn -> {
                    ShivarNavGraph(
                        repo = repository,
                        lang = lang,
                        onLangChange = { languageStore.setLanguage(it) },
                    )

                    if (showAccountSheet) {
                        AccountSheet(
                            user = state.user,
                            lang = lang,
                            onDismiss = { showAccountSheet = false },
                            onSignOut = {
                                showAccountSheet = false
                                scope.launch {
                                    authManager.signOut(context)
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}
