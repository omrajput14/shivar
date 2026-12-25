package com.shivar.krishimitra

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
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
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.shivar.krishimitra.ui.components.ShivarLogoMark
import com.shivar.krishimitra.ui.navigation.ShivarNavGraph
import com.shivar.krishimitra.ui.splash.ShivarSplashScreen
import com.shivar.krishimitra.ui.theme.LocalShivarColors
import com.shivar.krishimitra.ui.theme.ShivarMotion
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
    var splashDone by rememberSaveable { mutableStateOf(false) }

    val signedInUser = (authState as? AuthState.SignedIn)?.user

    CompositionLocalProvider(
        LocalShivarTts provides tts,
        LocalShivarUser provides signedInUser,
        LocalOnOpenAccount provides if (signedInUser != null) ({ showAccountSheet = true }) else null,
    ) {
        ShivarTheme(lang = lang) {
            Box(modifier = Modifier.fillMaxSize()) {
                when (val state = authState) {
                    AuthState.Loading -> {
                        val colors = LocalShivarColors.current
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(colors.bg),
                            contentAlignment = Alignment.Center,
                        ) {
                            ShivarLogoMark(sizeDp = 64)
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

                // Cold-start launch reveal overlaid seamlessly over initial screen
                AnimatedVisibility(
                    visible = !splashDone,
                    exit = fadeOut(tween(durationMillis = 180, easing = ShivarMotion.EaseOut)) +
                        scaleOut(
                            tween(durationMillis = 180, easing = ShivarMotion.EaseOut),
                            targetScale = 0.99f,
                        ),
                ) {
                    ShivarSplashScreen(
                        lang = lang,
                        onFinished = { splashDone = true },
                    )
                }
            }
        }
    }
}
