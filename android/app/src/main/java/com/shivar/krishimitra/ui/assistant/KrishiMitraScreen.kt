package com.shivar.krishimitra.ui.assistant

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AddTask
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.shivar.krishimitra.core.i18n.AppLanguage
import com.shivar.krishimitra.core.i18n.AppStrings
import com.shivar.krishimitra.core.tts.LocalShivarTts
import com.shivar.krishimitra.core.voice.VoiceMicButton
import com.shivar.krishimitra.core.voice.rememberVoiceInputLauncher
import com.shivar.krishimitra.data.model.ChatAssistantResponse
import com.shivar.krishimitra.data.model.ChatLiveCard
import com.shivar.krishimitra.data.model.ChatMessage
import com.shivar.krishimitra.data.model.ChatPlantAssessment
import com.shivar.krishimitra.data.model.ChatSuggestedAction
import com.shivar.krishimitra.data.model.CropType
import com.shivar.krishimitra.data.model.PlannerCrop
import com.shivar.krishimitra.data.model.SourceCitation
import com.shivar.krishimitra.data.repository.ShivarRepository
import com.shivar.krishimitra.ui.components.AppHeader
import com.shivar.krishimitra.ui.components.ShivarCard
import com.shivar.krishimitra.ui.knowledge.AskAgronomistSheet
import com.shivar.krishimitra.ui.navigation.ShivarTab
import com.shivar.krishimitra.ui.scan.ProcessedScanImage
import com.shivar.krishimitra.ui.scan.ScanImageProcessor
import com.shivar.krishimitra.ui.scan.ScanViewfinderCard
import com.shivar.krishimitra.ui.scan.rememberScanCameraState
import com.shivar.krishimitra.ui.theme.LexendFontFamily
import com.shivar.krishimitra.ui.theme.LocalShivarColors
import com.shivar.krishimitra.ui.theme.ShivarMotion
import com.shivar.krishimitra.ui.theme.ShivarRadius
import com.shivar.krishimitra.ui.theme.ShivarSpace
import com.shivar.krishimitra.ui.theme.fontFamilyFor
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun KrishiMitraScreen(
    repo: ShivarRepository,
    lang: AppLanguage,
    onLangChange: (AppLanguage) -> Unit,
    onNavigateTab: (ShivarTab) -> Unit,
    onSelectMarketCrop: (CropType) -> Unit,
    onOpenSchemes: (initialTab: Int, schemeId: String?) -> Unit,
    initialLaunchCamera: Boolean = false,
    onConsumedLaunchCamera: () -> Unit = {},
    initialAutoPrompt: String? = null,
    onConsumedAutoPrompt: () -> Unit = {},
) {
    val colors = LocalShivarColors.current
    val strings = AppStrings.forLang(lang)
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0
    val tts = LocalShivarTts.current
    val isSpeaking by (tts?.isSpeaking?.collectAsState() ?: remember { mutableStateOf(false) })
    val listState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }

    val messages by remember(repo) { repo.observeChatMessages() }.collectAsState(initial = emptyList())
    val plots by remember(repo) { repo.observePlots() }.collectAsState(initial = emptyList())
    val knowledgePack by remember(repo, lang) { repo.observeKnowledgePack(lang) }.collectAsState(initial = emptyList())

    var draftText by remember { mutableStateOf("") }
    var stagedPhoto by remember { mutableStateOf<ProcessedScanImage?>(null) }
    var isSending by remember { mutableStateOf(false) }
    var showCameraModal by remember { mutableStateOf(false) }
    var showGuidesSheet by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var addedTaskKeys by remember { mutableStateOf<Set<String>>(emptySet()) }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }

    val fallbackCameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview(),
    ) { bitmap ->
        if (bitmap != null) {
            scope.launch {
                runCatching { ScanImageProcessor.processBitmap(context, bitmap) }
                    .onSuccess { stagedPhoto = it }
            }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasCameraPermission = granted
        if (granted) {
            showCameraModal = true
        } else {
            runCatching { fallbackCameraLauncher.launch(null) }
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching { ScanImageProcessor.processUri(context, uri) }
                    .onSuccess { stagedPhoto = it }
            }
        }
    }

    val openCameraFlow: () -> Unit = {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        if (hasCameraPermission) {
            showCameraModal = true
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    LaunchedEffect(initialLaunchCamera) {
        if (initialLaunchCamera) {
            onConsumedLaunchCamera()
            openCameraFlow()
        }
    }

    LaunchedEffect(messages.size, isSending) {
        val total = messages.size + (if (isSending) 1 else 0)
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
    }

    fun sendNow(overrideText: String? = null) {
        if (isSending) return
        val textToSend = (overrideText ?: draftText).trim()
        val photo = if (overrideText == null) stagedPhoto else null
        if (textToSend.isEmpty() && photo == null) return

        focusManager.clearFocus()
        if (overrideText == null) {
            draftText = ""
            stagedPhoto = null
        }
        isSending = true
        scope.launch {
            repo.sendChatMessage(
                message = textToSend,
                imageBase64 = photo?.base64,
                imagePath = photo?.localPath,
                lang = lang,
            )
            isSending = false
        }
    }

    LaunchedEffect(initialAutoPrompt) {
        val prompt = initialAutoPrompt?.trim().orEmpty()
        if (prompt.isNotEmpty() && !isSending) {
            onConsumedAutoPrompt()
            sendNow(overrideText = prompt)
        }
    }

    val startVoiceInput = rememberVoiceInputLauncher(
        lang = lang,
        prompt = when (lang) {
            AppLanguage.MR -> "कृषी मित्राला प्रश्न विचारा"
            AppLanguage.HI -> "कृषि मित्र से प्रश्न पूछें"
            AppLanguage.EN -> "Ask KrishiMitra anything"
        },
    ) { spoken ->
        draftText = spoken.take(800)
    }

    fun handleAction(action: ChatSuggestedAction, key: String) {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        when (action.type) {
            "add_planner_task" -> {
                if (key in addedTaskKeys) return
                scope.launch {
                    val ok = repo.executeSuggestedPlannerTask(action, lang)
                    if (ok) {
                        addedTaskKeys = addedTaskKeys + key
                        val msg = when (lang) {
                            AppLanguage.MR -> "नियोजनात काम जोडले गेले."
                            AppLanguage.HI -> "योजना में काम जोड़ दिया गया।"
                            AppLanguage.EN -> "Added reminder to Planner."
                        }
                        val openLbl = when (lang) {
                            AppLanguage.MR -> "पहा"
                            AppLanguage.HI -> "देखें"
                            AppLanguage.EN -> "Open"
                        }
                        val res = snackbarHostState.showSnackbar(
                            message = msg,
                            actionLabel = openLbl,
                            duration = SnackbarDuration.Short,
                        )
                        if (res == SnackbarResult.ActionPerformed) {
                            onNavigateTab(ShivarTab.PLANNER)
                        }
                    }
                }
            }
            "open_markets" -> {
                val crop = runCatching { CropType.fromWire(action.crop) }.getOrDefault(CropType.BANANA)
                onSelectMarketCrop(crop)
            }
            "open_weather" -> onNavigateTab(ShivarTab.WEATHER)
            "open_planner" -> onNavigateTab(ShivarTab.PLANNER)
            "open_schemes" -> onOpenSchemes(0, action.schemeId.takeIf { it.isNotBlank() })
            "open_url" -> {
                if (action.url.startsWith("https://")) {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(action.url)))
                    }
                }
            }
        }
    }

    val starterCards = remember(lang) {
        when (lang) {
            AppLanguage.MR -> listOf(
                Triple(
                    Icons.Rounded.WbSunny,
                    "आज फवारणी करू का?",
                    "आज वाडे परिसरात हवामान फवारणीसाठी योग्य आहे का आणि माझ्या केळीला जवळचा बाजारभाव किती आहे?",
                ),
                Triple(
                    Icons.Rounded.Eco,
                    "केळी सिगाटोका करपा",
                    "केळीच्या पानांवर पिवळे काळे डाग पडले आहेत, ICAR नुसार नेमकी फवारणी सांगा.",
                ),
                Triple(
                    Icons.Rounded.AccountBalance,
                    "ठिबक व पीएम-किसान योजना",
                    "केळीसाठी महाडीबीटी ठिबक सिंचन अनुदान किती मिळते आणि कागदपत्रे काय लागतात?",
                ),
                Triple(
                    Icons.Rounded.Layers,
                    "चाळीसगाव माती व खते",
                    "चाळीसगावच्या काळ्या मातीचा सामू किती आहे आणि कोणती सूक्ष्म अन्नद्रव्ये द्यावीत?",
                ),
            )
            AppLanguage.HI -> listOf(
                Triple(
                    Icons.Rounded.WbSunny,
                    "आज छिड़काव करूं क्या?",
                    "क्या आज वाडे में मौसम छिड़काव के लिए सही है और मेरे केले का नजदीकी मंडी भाव क्या है?",
                ),
                Triple(
                    Icons.Rounded.Eco,
                    "केला सिगाटोका धब्बा",
                    "केले की पत्तियों पर पीले-काले धब्बे हैं, ICAR अनुसार सही छिड़काव बताएं।",
                ),
                Triple(
                    Icons.Rounded.AccountBalance,
                    "ड्रिप सब्सिडी व योजनाएं",
                    "महाडीबीटी ड्रिप सिंचाई पर कितना अनुदान मिलता है और आवेदन कैसे करें?",
                ),
                Triple(
                    Icons.Rounded.Layers,
                    "चालीसगांव मिट्टी व खाद",
                    "चालीसगांव की काली मिट्टी का pH कितना है और कौन से सूक्ष्म पोषक तत्व दें?",
                ),
            )
            AppLanguage.EN -> listOf(
                Triple(
                    Icons.Rounded.WbSunny,
                    "Spray today & rates?",
                    "Is today safe for spraying in Wade and what is the nearest live rate for my banana plot?",
                ),
                Triple(
                    Icons.Rounded.Eco,
                    "Banana Sigatoka spot",
                    "Yellow and black streaks on banana leaves — what ICAR-recommended spray should I use?",
                ),
                Triple(
                    Icons.Rounded.AccountBalance,
                    "Drip subsidy & schemes",
                    "How much subsidy is available under MahaDBT Drip Irrigation and what documents are needed?",
                ),
                Triple(
                    Icons.Rounded.Layers,
                    "Chalisgaon soil profile",
                    "What is the pH and nutrient profile of Chalisgaon black cotton soil?",
                ),
            )
        }
    }

    val activePlot = plots.firstOrNull()
    val contextLabel = remember(activePlot, lang) {
        if (activePlot != null) {
            val cropName = strings.plannerCropLabel(activePlot.crop)
            "$cropName · ${activePlot.acres} ac"
        } else {
            when (lang) {
                AppLanguage.MR -> "ICAR · योजना · हवामान · बाजार"
                AppLanguage.HI -> "ICAR · योजना · मौसम · मंडी"
                AppLanguage.EN -> "ICAR · Schemes · Live Farm"
            }
        }
    }

    val bottomClearance = if (isImeVisible) 0.dp else 120.dp

    Scaffold(
        containerColor = colors.bg,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = if (isImeVisible) 8.dp else 126.dp),
            ) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = colors.obsidian,
                    contentColor = Color.White,
                    actionColor = colors.dockActiveDot,
                    shape = RoundedCornerShape(ShivarRadius.input),
                )
            }
        },
        topBar = {
            AppHeader(
                lang = lang,
                onLangChange = onLangChange,
                subtitle = when (lang) {
                    AppLanguage.MR -> "कृषी मित्र AI सल्लागार"
                    AppLanguage.HI -> "कृषि मित्र AI सलाहकार"
                    AppLanguage.EN -> "KrishiMitra AI Companion"
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding())
                .imePadding(),
        ) {
            // Compact Companion Context & Action Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ShivarSpace.lg, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(ShivarRadius.pill),
                    color = colors.accentTint,
                    modifier = Modifier.weight(1f, fill = false),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = contextLabel,
                            color = colors.accent,
                            fontFamily = fontFamilyFor(lang),
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(ShivarRadius.pill))
                        .clickable { showGuidesSheet = true },
                    shape = RoundedCornerShape(ShivarRadius.pill),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.border),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                            contentDescription = null,
                            tint = colors.text,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = when (lang) {
                                AppLanguage.MR -> if (knowledgePack.isNotEmpty()) "मार्गदर्शिका (${knowledgePack.size})" else "मार्गदर्शिका"
                                AppLanguage.HI -> if (knowledgePack.isNotEmpty()) "गाइड (${knowledgePack.size})" else "गाइड"
                                AppLanguage.EN -> if (knowledgePack.isNotEmpty()) "Guides (${knowledgePack.size})" else "Guides"
                            },
                            color = colors.text,
                            fontFamily = fontFamilyFor(lang),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.5.sp,
                        )
                    }
                }

                if (messages.isNotEmpty()) {
                    Surface(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .clickable { showClearConfirm = true },
                        shape = CircleShape,
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.border),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Clear chat",
                                tint = colors.textMuted,
                                modifier = Modifier.size(17.dp),
                            )
                        }
                    }
                }
            }

            // Conversation Feed
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(
                    horizontal = ShivarSpace.lg,
                    vertical = 8.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (messages.isEmpty() && !isSending) {
                    item(key = "welcome") {
                        WelcomeCompanionPanel(
                            lang = lang,
                            starters = starterCards,
                            onCameraClick = openCameraFlow,
                            onGalleryClick = {
                                galleryLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                )
                            },
                            onStarterClick = { prompt -> sendNow(prompt) },
                        )
                    }
                } else {
                    itemsIndexed(messages, key = { _, msg -> msg.id }) { idx, msg ->
                        Box(
                            modifier = Modifier.animateItem(
                                fadeInSpec = tween(200, easing = ShivarMotion.EaseOut),
                                placementSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMedium,
                                ),
                                fadeOutSpec = tween(ShivarMotion.ExitMs, easing = ShivarMotion.EaseOut),
                            ),
                        ) {
                            if (msg.role == "user") {
                                UserChatBubble(message = msg, lang = lang)
                            } else {
                                val isLatest = idx == messages.lastIndex
                                AssistantCompanionBubble(
                                    message = msg,
                                    lang = lang,
                                    isLatest = isLatest,
                                    isSpeaking = isSpeaking,
                                    addedTaskKeys = addedTaskKeys,
                                    onToggleSpeak = {
                                        if (isSpeaking) {
                                            tts?.stop()
                                        } else {
                                            val resp = msg.response
                                            val script = buildList {
                                                resp?.plantAssessment?.let { pa ->
                                                    add("${pa.cropName}. ${pa.diagnosis}. ${pa.whyItHappened}")
                                                }
                                                add(resp?.answer ?: msg.text)
                                                resp?.actionSteps?.takeIf { it.isNotEmpty() }?.let {
                                                    add(it.joinToString(". "))
                                                }
                                                resp?.safetyNote?.takeIf { it.isNotBlank() }?.let { add(it) }
                                            }.joinToString(". ")
                                            tts?.speak(script, lang)
                                        }
                                    },
                                    onActionClick = { act, actIdx ->
                                        handleAction(act, "${msg.id}-$actIdx")
                                    },
                                    onFollowUpClick = { follow -> sendNow(follow) },
                                    onOpenUrl = { url ->
                                        if (url.startsWith("https://")) {
                                            runCatching {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                            }
                                        }
                                    },
                                )
                            }
                        }
                    }
                    if (isSending) {
                        item(key = "thinking") {
                            Box(
                                modifier = Modifier.animateItem(
                                    fadeInSpec = tween(200, easing = ShivarMotion.EaseOut),
                                    placementSpec = spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMedium,
                                    ),
                                    fadeOutSpec = tween(ShivarMotion.ExitMs, easing = ShivarMotion.EaseOut),
                                ),
                            ) {
                                ThinkingBubble(lang = lang)
                            }
                        }
                    }
                }
            }

            // Staged Photo Preview Pill + Multimodal Composer
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.bg)
                    .padding(horizontal = 12.dp)
                    .padding(top = 6.dp, bottom = if (isImeVisible) 8.dp else 6.dp)
                    .then(if (isImeVisible) Modifier.navigationBarsPadding() else Modifier),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AnimatedVisibility(
                    visible = stagedPhoto != null,
                    enter = expandVertically(tween(200, easing = ShivarMotion.EaseOut)) +
                        fadeIn(tween(180, easing = ShivarMotion.EaseOut)),
                    exit = shrinkVertically(tween(ShivarMotion.ExitMs, easing = ShivarMotion.EaseOut)) +
                        fadeOut(tween(140, easing = ShivarMotion.EaseOut)),
                ) {
                    stagedPhoto?.let { photo ->
                        Surface(
                            shape = RoundedCornerShape(ShivarRadius.input),
                            color = colors.surface,
                            border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.4f)),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                AsyncImage(
                                    model = File(photo.localPath),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(10.dp)),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = when (lang) {
                                            AppLanguage.MR -> "फोटो जोडला आहे"
                                            AppLanguage.HI -> "फोटो जोड़ा गया है"
                                            AppLanguage.EN -> "Photo attached"
                                        },
                                        color = colors.text,
                                        fontFamily = fontFamilyFor(lang),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                    )
                                    Text(
                                        text = when (lang) {
                                            AppLanguage.MR -> "ऐच्छिक प्रश्न लिहा किंवा थेट पाठवा"
                                            AppLanguage.HI -> "प्रश्न लिखें या सीधे भेजें"
                                            AppLanguage.EN -> "Add an optional note or tap Send"
                                        },
                                        color = colors.textMuted,
                                        fontFamily = fontFamilyFor(lang),
                                        fontSize = 11.5.sp,
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(colors.surfaceSubtle)
                                        .clickable { stagedPhoto = null },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = strings.close,
                                        tint = colors.text,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // Main Composer Bar
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(colors.accentTint)
                                .clickable(enabled = !isSending, onClick = openCameraFlow),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = "Camera",
                                tint = colors.accent,
                                modifier = Modifier.size(19.dp),
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .clickable(enabled = !isSending) {
                                    galleryLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                    )
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoLibrary,
                                contentDescription = "Gallery",
                                tint = colors.textMuted,
                                modifier = Modifier.size(19.dp),
                            )
                        }

                        OutlinedTextField(
                            value = draftText,
                            onValueChange = { if (it.length <= 800) draftText = it },
                            maxLines = 3,
                            placeholder = {
                                Text(
                                    text = when (lang) {
                                        AppLanguage.MR -> "पीक, भाव, हवामान, योजना विचारा..."
                                        AppLanguage.HI -> "फसल, भाव, मौसम, योजना पूछें..."
                                        AppLanguage.EN -> "Ask about crops, rates, weather..."
                                    },
                                    color = colors.textMuted,
                                    fontFamily = fontFamilyFor(lang),
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            textStyle = TextStyle(
                                color = colors.text,
                                fontFamily = fontFamilyFor(lang),
                                fontSize = 14.sp,
                                lineHeight = 20.sp,
                            ),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = { sendNow() }),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                focusedBorderColor = Color.Transparent,
                                unfocusedBorderColor = Color.Transparent,
                            ),
                            modifier = Modifier.weight(1f),
                        )

                        VoiceMicButton(
                            onClick = startVoiceInput,
                            contentDescription = "Voice input",
                            modifier = Modifier.size(36.dp),
                        )

                        val canSend = !isSending && (draftText.trim().isNotEmpty() || stagedPhoto != null)
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(if (canSend) colors.accent else colors.surfaceSubtle)
                                .clickable(enabled = canSend) { sendNow() },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isSending) {
                                CircularProgressIndicator(
                                    color = colors.accent,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp),
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = "Send",
                                    tint = if (canSend) Color.White else colors.textMuted,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }

            if (bottomClearance > 0.dp) {
                Spacer(modifier = Modifier.height(bottomClearance))
            }
        }
    }

    // Live CameraX Modal
    if (showCameraModal) {
        CameraCaptureDialog(
            lang = lang,
            hasCameraPermission = hasCameraPermission,
            onDismiss = { showCameraModal = false },
            onRequestPermission = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
            onImageCaptured = { processed ->
                showCameraModal = false
                stagedPhoto = processed
            },
            onFallbackCamera = {
                showCameraModal = false
                runCatching { fallbackCameraLauncher.launch(null) }
            },
            onPickGallery = {
                showCameraModal = false
                galleryLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
            },
        )
    }

    if (showGuidesSheet) {
        AskAgronomistSheet(
            repo = repo,
            lang = lang,
            initialTab = 1,
            onDismiss = { showGuidesSheet = false },
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = colors.surface,
            title = {
                Text(
                    text = when (lang) {
                        AppLanguage.MR -> "नवीन संवाद सुरू करायचा?"
                        AppLanguage.HI -> "नई बातचीत शुरू करें?"
                        AppLanguage.EN -> "Start a new chat?"
                    },
                    fontFamily = fontFamilyFor(lang),
                    fontWeight = FontWeight.Bold,
                    color = colors.text,
                )
            },
            text = {
                Text(
                    text = when (lang) {
                        AppLanguage.MR -> "सध्याची सर्व चॅट हिस्ट्री काढून टाकली जाईल. तुमचे स्कॅन केलेले फोटो अहवाल सुरक्षित राहतील."
                        AppLanguage.HI -> "वर्तमान चैट इतिहास हटाया जाएगा। आपकी स्कैन रिपोर्ट सुरक्षित रहेंगी।"
                        AppLanguage.EN -> "Current chat messages will be cleared. Your saved plant scan history remains safe."
                    },
                    fontFamily = fontFamilyFor(lang),
                    color = colors.textMuted,
                    fontSize = 14.sp,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearConfirm = false
                        scope.launch { repo.clearChatHistory() }
                    },
                ) {
                    Text(
                        text = when (lang) {
                            AppLanguage.MR -> "होय, साफ करा"
                            AppLanguage.HI -> "हां, साफ करें"
                            AppLanguage.EN -> "Clear"
                        },
                        color = colors.neg,
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text(
                        text = strings.close,
                        color = colors.textMuted,
                        fontFamily = fontFamilyFor(lang),
                    )
                }
            },
        )
    }
}

@Composable
private fun WelcomeCompanionPanel(
    lang: AppLanguage,
    starters: List<Triple<ImageVector, String, String>>,
    onCameraClick: () -> Unit,
    onGalleryClick: () -> Unit,
    onStarterClick: (String) -> Unit,
) {
    val colors = LocalShivarColors.current
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Editorial Hero Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(ShivarRadius.hero))
                .background(
                    Brush.linearGradient(
                        colors = listOf(colors.obsidian, colors.obsidianSoft),
                    ),
                )
                .padding(20.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(colors.accent),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(23.dp),
                        )
                    }
                    Column {
                        Text(
                            text = when (lang) {
                                AppLanguage.MR -> "नमस्कार! मी तुमचा कृषी मित्र आहे"
                                AppLanguage.HI -> "नमस्ते! मैं आपका कृषि मित्र हूं"
                                AppLanguage.EN -> "Hello! I'm KrishiMitra"
                            },
                            color = Color.White,
                            fontFamily = fontFamilyFor(lang),
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                        )
                        Text(
                            text = when (lang) {
                                AppLanguage.MR -> "वाडे · चाळीसगाव · ICAR व थेट शेती माहिती"
                                AppLanguage.HI -> "वाडे · चालीसगांव · ICAR व लाइव जानकारी"
                                AppLanguage.EN -> "Wade · Chalisgaon · ICAR & Live Data"
                            },
                            color = Color.White.copy(alpha = 0.78f),
                            fontFamily = fontFamilyFor(lang),
                            fontSize = 12.sp,
                        )
                    }
                }
                Text(
                    text = when (lang) {
                        AppLanguage.MR -> "पिकाचा फोटो पाठवा, बोलून विचारा किंवा लिहा — मी रोगनिदान, आजचे हवामान, बाजारभाव, शासकीय योजना आणि तुमच्या प्लॉटचा एकत्रित सल्ला देईन."
                        AppLanguage.HI -> "फसल की फोटो भेजें, बोलें या लिखें — मैं रोग जांच, आज का मौसम, मंडी भाव, योजनाएं और आपके प्लॉट की एक साथ सलाह दूंगा।"
                        AppLanguage.EN -> "Send a crop photo, speak, or type — get unified answers combining plant diagnosis, live weather, mandi rates, govt schemes, and your own plots."
                    },
                    color = Color.White.copy(alpha = 0.9f),
                    fontFamily = fontFamilyFor(lang),
                    fontSize = 13.5.sp,
                    lineHeight = 21.sp,
                )

                // Instant Photo Diagnosis buttons inside Welcome card
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 46.dp)
                            .clip(RoundedCornerShape(ShivarRadius.input))
                            .clickable(onClick = onCameraClick),
                        shape = RoundedCornerShape(ShivarRadius.input),
                        color = colors.accent,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = when (lang) {
                                    AppLanguage.MR -> "फोटो काढा"
                                    AppLanguage.HI -> "फोटो लें"
                                    AppLanguage.EN -> "Take Photo"
                                },
                                color = Color.White,
                                fontFamily = fontFamilyFor(lang),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 46.dp)
                            .clip(RoundedCornerShape(ShivarRadius.input))
                            .clickable(onClick = onGalleryClick),
                        shape = RoundedCornerShape(ShivarRadius.input),
                        color = Color.White.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoLibrary,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = when (lang) {
                                    AppLanguage.MR -> "गॅलरीतून"
                                    AppLanguage.HI -> "गैलरी से"
                                    AppLanguage.EN -> "Gallery"
                                },
                                color = Color.White,
                                fontFamily = fontFamilyFor(lang),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                            )
                        }
                    }
                }
            }
        }

        Text(
            text = when (lang) {
                AppLanguage.MR -> "तुम्ही काय विचारू शकता?"
                AppLanguage.HI -> "आप क्या पूछ सकते हैं?"
                AppLanguage.EN -> "Try asking"
            },
            color = colors.textMuted,
            fontFamily = fontFamilyFor(lang),
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.5.sp,
            modifier = Modifier.padding(horizontal = 2.dp),
        )

        starters.forEach { (icon, title, fullPrompt) ->
            ShivarCard(
                cornerRadius = ShivarRadius.card,
                padding = 14.dp,
                onClick = { onStarterClick(fullPrompt) },
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.accentTint),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = title,
                            color = colors.text,
                            fontFamily = fontFamilyFor(lang),
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                        )
                        Text(
                            text = fullPrompt,
                            color = colors.textMuted,
                            fontFamily = fontFamilyFor(lang),
                            fontSize = 12.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            lineHeight = 17.sp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UserChatBubble(message: ChatMessage, lang: AppLanguage) {
    val colors = LocalShivarColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
    ) {
        Surface(
            shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 4.dp),
            color = colors.obsidian,
            modifier = Modifier.padding(start = 48.dp),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (!message.imagePath.isNullOrBlank()) {
                    AsyncImage(
                        model = File(message.imagePath),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 120.dp, max = 180.dp)
                            .clip(RoundedCornerShape(12.dp)),
                    )
                }
                if (message.text.isNotBlank()) {
                    Text(
                        text = message.text,
                        color = Color.White,
                        fontFamily = fontFamilyFor(lang),
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AssistantCompanionBubble(
    message: ChatMessage,
    lang: AppLanguage,
    isLatest: Boolean,
    isSpeaking: Boolean,
    addedTaskKeys: Set<String>,
    onToggleSpeak: () -> Unit,
    onActionClick: (ChatSuggestedAction, Int) -> Unit,
    onFollowUpClick: (String) -> Unit,
    onOpenUrl: (String) -> Unit,
) {
    val colors = LocalShivarColors.current
    val resp: ChatAssistantResponse? = message.response

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ShivarCard(
            cornerRadius = ShivarRadius.xl,
            padding = 15.dp,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Header row: source tags + Read Aloud button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    FlowRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        val sources = resp?.usedSources.orEmpty()
                        if (message.offlineFallback || "offline" in sources) {
                            SourceBadge(
                                label = when (lang) {
                                    AppLanguage.MR -> "ऑफलाइन"
                                    AppLanguage.HI -> "ऑफ़लाइन"
                                    AppLanguage.EN -> "Offline"
                                },
                                tint = colors.warn,
                                bg = colors.warnBg,
                                icon = Icons.Rounded.CloudOff,
                                lang = lang,
                            )
                        }
                        sources.filter { it != "offline" }.take(4).forEach { src ->
                            SourceBadge(
                                label = sourceChipLabel(src, lang),
                                tint = colors.accent,
                                bg = colors.accentTint,
                                icon = sourceChipIcon(src),
                                lang = lang,
                            )
                        }
                        if (sources.isEmpty() && !message.offlineFallback) {
                            SourceBadge(
                                label = "KrishiMitra",
                                tint = colors.accent,
                                bg = colors.accentTint,
                                icon = Icons.Rounded.AutoAwesome,
                                lang = lang,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    Surface(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onToggleSpeak),
                        shape = CircleShape,
                        color = if (isSpeaking) colors.negBg else colors.surfaceSubtle,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isSpeaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = "Read aloud",
                                tint = if (isSpeaking) colors.neg else colors.accent,
                                modifier = Modifier.size(17.dp),
                            )
                        }
                    }
                }

                // Multimodal Plant Assessment sub-card
                resp?.plantAssessment?.let { pa ->
                    PlantAssessmentSubCard(assessment = pa, lang = lang)
                }

                // Core Grounded Answer
                Text(
                    text = resp?.answer ?: message.text,
                    color = colors.text,
                    fontFamily = fontFamilyFor(lang),
                    fontSize = 14.5.sp,
                    lineHeight = 22.sp,
                )

                // Deterministic Live Data Cards
                val liveCards = resp?.liveCards.orEmpty()
                if (liveCards.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        liveCards.forEach { card ->
                            LiveMetricTile(card = card, lang = lang)
                        }
                    }
                }

                // Numbered Action Steps
                val steps = resp?.actionSteps.orEmpty()
                if (steps.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        steps.forEachIndexed { i, step ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(9.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .size(21.dp)
                                        .clip(CircleShape)
                                        .background(colors.accent),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "${i + 1}",
                                        color = Color.White,
                                        fontFamily = LexendFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                    )
                                }
                                Text(
                                    text = step,
                                    color = colors.text,
                                    fontFamily = fontFamilyFor(lang),
                                    fontSize = 13.5.sp,
                                    lineHeight = 20.sp,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }

                // 1-Tap Suggested Actions
                val actions = resp?.suggestedActions.orEmpty()
                if (actions.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        actions.forEachIndexed { aIdx, action ->
                            val isAdded = "${message.id}-$aIdx" in addedTaskKeys
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(ShivarRadius.pill))
                                    .clickable(enabled = !isAdded) { onActionClick(action, aIdx) },
                                shape = RoundedCornerShape(ShivarRadius.pill),
                                color = if (isAdded) colors.positiveBg else colors.accentTint,
                                border = BorderStroke(1.dp, (if (isAdded) colors.positive else colors.accent).copy(alpha = 0.35f)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = if (isAdded) Icons.Rounded.CheckCircle else actionIcon(action.type),
                                        contentDescription = null,
                                        tint = if (isAdded) colors.positive else colors.accent,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Text(
                                        text = if (isAdded) {
                                            when (lang) {
                                                AppLanguage.MR -> "जोडले गेले"
                                                AppLanguage.HI -> "जोड़ा गया"
                                                AppLanguage.EN -> "Added"
                                            }
                                        } else {
                                            action.label
                                        },
                                        color = if (isAdded) colors.positive else colors.accent,
                                        fontFamily = fontFamilyFor(lang),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                    )
                                }
                            }
                        }
                    }
                }

                // Clickable Source Citations
                val citations = resp?.citations.orEmpty()
                if (citations.isNotEmpty()) {
                    HorizontalDivider(color = colors.border)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = when (lang) {
                                AppLanguage.MR -> "अधिकृत संदर्भ"
                                AppLanguage.HI -> "आधिकारिक संदर्भ"
                                AppLanguage.EN -> "Grounded Sources"
                            },
                            color = colors.textMuted,
                            fontFamily = fontFamilyFor(lang),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.5.sp,
                        )
                        citations.forEach { cite ->
                            CitationMiniRow(cite = cite, lang = lang, onOpenUrl = onOpenUrl)
                        }
                    }
                }

                // Safety note
                resp?.safetyNote?.takeIf { it.isNotBlank() }?.let { note ->
                    Surface(
                        shape = RoundedCornerShape(ShivarRadius.input),
                        color = colors.surfaceSubtle,
                    ) {
                        Text(
                            text = note,
                            color = colors.textMuted,
                            fontFamily = fontFamilyFor(lang),
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }
            }
        }

        // Follow-up chips on latest assistant message
        val followUps = resp?.followUpChips.orEmpty()
        if (isLatest && followUps.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                followUps.forEach { chipText ->
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(ShivarRadius.pill))
                            .clickable { onFollowUpClick(chipText) },
                        shape = RoundedCornerShape(ShivarRadius.pill),
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.3f)),
                    ) {
                        Text(
                            text = chipText,
                            color = colors.accent,
                            fontFamily = fontFamilyFor(lang),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlantAssessmentSubCard(assessment: ChatPlantAssessment, lang: AppLanguage) {
    val colors = LocalShivarColors.current
    val (badgeText, badgeFg, badgeBg, badgeIcon) = when (assessment.plantHealth) {
        "Healthy" -> Quad(
            when (lang) {
                AppLanguage.MR -> "निरोगी"
                AppLanguage.HI -> "स्वस्थ"
                AppLanguage.EN -> "Healthy"
            },
            colors.positive,
            colors.positiveBg,
            Icons.Rounded.CheckCircle,
        )
        "Serious Issue" -> Quad(
            when (lang) {
                AppLanguage.MR -> "गंभीर समस्या"
                AppLanguage.HI -> "गंभीर समस्या"
                AppLanguage.EN -> "Serious Issue"
            },
            colors.neg,
            colors.negBg,
            Icons.Rounded.Error,
        )
        else -> Quad(
            when (lang) {
                AppLanguage.MR -> "सौम्य समस्या"
                AppLanguage.HI -> "हल्की समस्या"
                AppLanguage.EN -> "Mild Issue"
            },
            colors.warn,
            colors.warnBg,
            Icons.Rounded.Warning,
        )
    }

    Surface(
        shape = RoundedCornerShape(ShivarRadius.card),
        color = colors.surfaceSubtle,
        border = BorderStroke(1.dp, badgeFg.copy(alpha = 0.3f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(shape = RoundedCornerShape(ShivarRadius.pill), color = badgeBg) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(badgeIcon, contentDescription = null, tint = badgeFg, modifier = Modifier.size(14.dp))
                        Text(
                            text = badgeText,
                            color = badgeFg,
                            fontFamily = fontFamilyFor(lang),
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp,
                        )
                    }
                }
                Text(
                    text = "${assessment.confidencePct}% · ${assessment.confidenceLevel}",
                    color = colors.textMuted,
                    fontFamily = LexendFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.5.sp,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                )
            }

            if (assessment.cropName.isNotBlank() || assessment.diagnosis.isNotBlank()) {
                Text(
                    text = listOf(assessment.cropName, assessment.diagnosis).filter { it.isNotBlank() }.joinToString(" · "),
                    color = colors.text,
                    fontFamily = fontFamilyFor(lang),
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.5.sp,
                )
            }

            if (assessment.whyItHappened.isNotBlank()) {
                Text(
                    text = assessment.whyItHappened,
                    color = colors.textMuted,
                    fontFamily = fontFamilyFor(lang),
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp,
                )
            }

            if (assessment.waterAdvice.isNotBlank() || assessment.fertilizerAdvice.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (assessment.waterAdvice.isNotBlank()) {
                        MiniAdviceBox(
                            icon = Icons.Rounded.WaterDrop,
                            title = when (lang) {
                                AppLanguage.MR -> "पाणी"
                                AppLanguage.HI -> "पानी"
                                AppLanguage.EN -> "Water"
                            },
                            body = assessment.waterAdvice,
                            lang = lang,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (assessment.fertilizerAdvice.isNotBlank()) {
                        MiniAdviceBox(
                            icon = Icons.Rounded.Eco,
                            title = when (lang) {
                                AppLanguage.MR -> "खत"
                                AppLanguage.HI -> "खाद"
                                AppLanguage.EN -> "Fertilizer"
                            },
                            body = assessment.fertilizerAdvice,
                            lang = lang,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            if (assessment.uncertaintyNote.isNotBlank()) {
                Text(
                    text = assessment.uncertaintyNote,
                    color = colors.textMuted,
                    fontFamily = fontFamilyFor(lang),
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp,
                )
            }
        }
    }
}

private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

@Composable
private fun MiniAdviceBox(
    icon: ImageVector,
    title: String,
    body: String,
    lang: AppLanguage,
    modifier: Modifier = Modifier,
) {
    val colors = LocalShivarColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = colors.surface,
    ) {
        Column(
            modifier = Modifier.padding(9.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(icon, contentDescription = null, tint = colors.accent, modifier = Modifier.size(13.dp))
                Text(
                    text = title,
                    color = colors.accent,
                    fontFamily = fontFamilyFor(lang),
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                )
            }
            Text(
                text = body,
                color = colors.text,
                fontFamily = fontFamilyFor(lang),
                fontSize = 11.5.sp,
                lineHeight = 16.sp,
            )
        }
    }
}

@Composable
private fun LiveMetricTile(card: ChatLiveCard, lang: AppLanguage) {
    val colors = LocalShivarColors.current
    val (accent, bg) = when (card.tone) {
        "positive" -> colors.positive to colors.positiveBg
        "warning" -> colors.warn to colors.warnBg
        "negative" -> colors.neg to colors.negBg
        else -> colors.accent to colors.surfaceSubtle
    }
    val icon = when (card.kind) {
        "weather" -> Icons.Rounded.WbSunny
        "mandi" -> Icons.Rounded.BarChart
        "soil" -> Icons.Rounded.Layers
        else -> Icons.Rounded.CalendarMonth
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .width(176.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
                Text(
                    text = card.title,
                    color = colors.textMuted,
                    fontFamily = fontFamilyFor(lang),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = card.value,
                color = colors.text,
                fontFamily = fontFamilyFor(lang),
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(fontFeatureSettings = "tnum"),
            )
            if (card.subtitle.isNotBlank()) {
                Text(
                    text = card.subtitle,
                    color = colors.textMuted,
                    fontFamily = fontFamilyFor(lang),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                )
            }
        }
    }
}

@Composable
private fun CitationMiniRow(
    cite: SourceCitation,
    lang: AppLanguage,
    onOpenUrl: (String) -> Unit,
) {
    val colors = LocalShivarColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(colors.surfaceSubtle)
            .clickable(enabled = cite.url.startsWith("https://")) { onOpenUrl(cite.url) }
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = cite.sourceOrg,
                color = colors.accent,
                fontFamily = fontFamilyFor(lang),
                fontWeight = FontWeight.Bold,
                fontSize = 10.5.sp,
            )
            Text(
                text = cite.title,
                color = colors.text,
                fontFamily = fontFamilyFor(lang),
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (cite.url.startsWith("https://")) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = null,
                tint = colors.textMuted,
                modifier = Modifier.size(14.dp),
            )
        }
    }
}

@Composable
private fun SourceBadge(
    label: String,
    tint: Color,
    bg: Color,
    icon: ImageVector,
    lang: AppLanguage,
) {
    Surface(shape = RoundedCornerShape(ShivarRadius.pill), color = bg) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(12.dp))
            Text(
                text = label,
                color = tint,
                fontFamily = fontFamilyFor(lang),
                fontWeight = FontWeight.Bold,
                fontSize = 10.5.sp,
            )
        }
    }
}

@Composable
private fun ThinkingBubble(lang: AppLanguage) {
    val colors = LocalShivarColors.current
    val pulse by rememberInfiniteTransition(label = "thinkPulse").animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
        label = "alpha",
    )
    ShivarCard(cornerRadius = ShivarRadius.xl, padding = 14.dp) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.alpha(pulse),
        ) {
            CircularProgressIndicator(
                color = colors.accent,
                strokeWidth = 2.dp,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = when (lang) {
                    AppLanguage.MR -> "हवामान, बाजारभाव, योजना व ICAR संदर्भ तपासत आहे..."
                    AppLanguage.HI -> "मौसम, मंडी भाव, योजनाएं व ICAR संदर्भ देख रहे हैं..."
                    AppLanguage.EN -> "Checking ICAR guides, weather, rates & your plots..."
                },
                color = colors.textMuted,
                fontFamily = fontFamilyFor(lang),
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
            )
        }
    }
}

@Composable
private fun CameraCaptureDialog(
    lang: AppLanguage,
    hasCameraPermission: Boolean,
    onDismiss: () -> Unit,
    onRequestPermission: () -> Unit,
    onImageCaptured: (ProcessedScanImage) -> Unit,
    onFallbackCamera: () -> Unit,
    onPickGallery: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cameraState = rememberScanCameraState()
    val colors = LocalShivarColors.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.72f))
                .padding(16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = when (lang) {
                            AppLanguage.MR -> "पिकाचा स्पष्ट फोटो काढा"
                            AppLanguage.HI -> "फसल का साफ फोटो लें"
                            AppLanguage.EN -> "Capture Plant Photo"
                        },
                        color = Color.White,
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                    )
                    Surface(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onDismiss),
                        shape = CircleShape,
                        color = colors.obsidian,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
                        }
                    }
                }

                ScanViewfinderCard(
                    lang = lang,
                    cameraState = cameraState,
                    hasCameraPermission = hasCameraPermission,
                    selectedImagePath = null,
                    analyzing = false,
                    hasNote = false,
                    onTakePhotoClick = {
                        if (cameraState.isCameraBound) {
                            cameraState.captureToFile(
                                context = context,
                                onCaptured = { file ->
                                    scope.launch {
                                        runCatching { ScanImageProcessor.processFile(context, file) }
                                            .onSuccess { onImageCaptured(it) }
                                    }
                                },
                                onError = { onFallbackCamera() },
                            )
                        } else {
                            onFallbackCamera()
                        }
                    },
                    onPickGalleryClick = onPickGallery,
                    onFocusNoteClick = onDismiss,
                    onRequestPermissionClick = onRequestPermission,
                )
            }
        }
    }
}

private fun sourceChipLabel(src: String, lang: AppLanguage): String = when (src) {
    "weather" -> when (lang) {
        AppLanguage.MR -> "हवामान"
        AppLanguage.HI -> "मौसम"
        AppLanguage.EN -> "Weather"
    }
    "mandi" -> when (lang) {
        AppLanguage.MR -> "बाजारभाव"
        AppLanguage.HI -> "मंडी भाव"
        AppLanguage.EN -> "Rates"
    }
    "soil" -> when (lang) {
        AppLanguage.MR -> "माती"
        AppLanguage.HI -> "मिट्टी"
        AppLanguage.EN -> "Soil"
    }
    "schemes" -> when (lang) {
        AppLanguage.MR -> "योजना"
        AppLanguage.HI -> "योजना"
        AppLanguage.EN -> "Schemes"
    }
    "planner" -> when (lang) {
        AppLanguage.MR -> "नियोजन"
        AppLanguage.HI -> "योजना"
        AppLanguage.EN -> "My Plot"
    }
    else -> "ICAR/MPKV"
}

private fun sourceChipIcon(src: String): ImageVector = when (src) {
    "weather" -> Icons.Rounded.WbSunny
    "mandi" -> Icons.Rounded.BarChart
    "soil" -> Icons.Rounded.Layers
    "schemes" -> Icons.Rounded.AccountBalance
    "planner" -> Icons.Rounded.CalendarMonth
    else -> Icons.Rounded.Verified
}

private fun actionIcon(type: String): ImageVector = when (type) {
    "add_planner_task" -> Icons.Rounded.AddTask
    "open_markets" -> Icons.Rounded.BarChart
    "open_weather" -> Icons.Rounded.WbSunny
    "open_planner" -> Icons.Rounded.CalendarMonth
    "open_schemes" -> Icons.Rounded.AccountBalance
    else -> Icons.AutoMirrored.Rounded.OpenInNew
}
