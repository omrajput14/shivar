package com.shivar.krishimitra.ui.knowledge

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shivar.krishimitra.core.i18n.AppLanguage
import com.shivar.krishimitra.core.i18n.AppStrings
import com.shivar.krishimitra.core.tts.LocalShivarTts
import com.shivar.krishimitra.core.voice.VoiceMicButton
import com.shivar.krishimitra.core.voice.rememberVoiceInputLauncher
import com.shivar.krishimitra.data.model.AskAgronomistResponse
import com.shivar.krishimitra.data.model.KnowledgeArticle
import com.shivar.krishimitra.data.model.PlannerCrop
import com.shivar.krishimitra.data.model.SourceCitation
import com.shivar.krishimitra.data.repository.ShivarRepository
import com.shivar.krishimitra.ui.theme.LexendFontFamily
import com.shivar.krishimitra.ui.theme.LocalShivarColors
import com.shivar.krishimitra.ui.theme.ShivarRadius
import com.shivar.krishimitra.ui.theme.fontFamilyFor
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AskAgronomistSheet(
    repo: ShivarRepository,
    lang: AppLanguage,
    initialTab: Int = 0,
    onDismiss: () -> Unit,
) {
    val colors = LocalShivarColors.current
    val strings = AppStrings.forLang(lang)
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val tts = LocalShivarTts.current
    val isSpeaking by (tts?.isSpeaking?.collectAsState() ?: remember { mutableStateOf(false) })
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var activeTab by remember { mutableIntStateOf(initialTab.coerceIn(0, 1)) }
    var selectedCrop by remember { mutableStateOf<String>("all") }
    var question by remember { mutableStateOf("") }
    var isAsking by remember { mutableStateOf(false) }
    var askResponse by remember { mutableStateOf<AskAgronomistResponse?>(null) }
    var offlineMatches by remember { mutableStateOf<List<KnowledgeArticle>>(emptyList()) }
    var usedOfflineFallback by remember { mutableStateOf(false) }
    var askError by remember { mutableStateOf<String?>(null) }

    var guideSearch by remember { mutableStateOf("") }
    var guideCrop by remember { mutableStateOf("all") }
    var expandedArticleId by remember { mutableStateOf<String?>(null) }
    var isSyncingPack by remember { mutableStateOf(false) }

    val offlineArticles by remember(repo, lang) {
        repo.observeKnowledgePack(lang)
    }.collectAsState(initial = emptyList())

    LaunchedEffect(lang) {
        if (offlineArticles.isEmpty()) {
            isSyncingPack = true
            repo.syncKnowledgePack(lang, forceRefresh = false)
            isSyncingPack = false
        }
    }

    val starterQuestions = remember(lang) {
        when (lang) {
            AppLanguage.MR -> listOf(
                "केळीच्या सिगाटोका करप्यावर काय फवारणी करावी?" to "banana",
                "कांद्यावरील फुलकिडे कसे रोखावे?" to "onion",
                "कापसावरील लाल्या व बोंडअळी नियंत्रण" to "cotton",
                "मक्यावरील लष्करी अळी उपाय काय?" to "maize",
            )
            AppLanguage.HI -> listOf(
                "केले में सिगाटोका धब्बे पर क्या छिड़कें?" to "banana",
                "प्याज में थ्रिप्स कैसे रोकें?" to "onion",
                "कपास की लाली व गुलाबी सुंडी उपाय" to "cotton",
                "मक्का में फॉल आर्मीवर्म नियंत्रण" to "maize",
            )
            AppLanguage.EN -> listOf(
                "What to spray for Banana Sigatoka leaf spot?" to "banana",
                "How to control Onion Thrips effectively?" to "onion",
                "Cotton Laleya reddening and Pink Bollworm IPM" to "cotton",
                "Fall Armyworm treatment in Maize whorl" to "maize",
            )
        }
    }

    fun submitQuestion(qText: String, cropOverride: String? = null) {
        val clean = qText.trim()
        if (clean.length < 3 || isAsking) return
        val cropKey = (cropOverride ?: selectedCrop).takeIf { it != "all" }
        focusManager.clearFocus()
        isAsking = true
        askError = null
        usedOfflineFallback = false
        offlineMatches = emptyList()

        scope.launch {
            val res = repo.askAgronomist(question = clean, crop = cropKey, lang = lang)
            isAsking = false
            res.onSuccess { ans ->
                askResponse = ans
                usedOfflineFallback = false
            }.onFailure {
                val fallback = OfflineKnowledgeSearch.filterArticles(
                    articles = offlineArticles,
                    cropFilter = cropKey,
                    query = clean,
                ).take(3)
                if (fallback.isNotEmpty()) {
                    askResponse = null
                    offlineMatches = fallback
                    usedOfflineFallback = true
                } else {
                    askError = when (lang) {
                        AppLanguage.MR -> "उत्तर मिळाले नाही. इंटरनेट तपासा किंवा ऑफलाइन मार्गदर्शिका पहा."
                        AppLanguage.HI -> "उत्तर नहीं मिल सका। इंटरनेट जांचें या ऑफ़लाइन गाइड देखें।"
                        AppLanguage.EN -> "Could not reach the server. Check connection or browse Offline Guides."
                    }
                }
            }
        }
    }

    val startVoiceQuestion = rememberVoiceInputLauncher(
        lang = lang,
        prompt = when (lang) {
            AppLanguage.MR -> "तुमचा शेतीविषयक प्रश्न विचारा"
            AppLanguage.HI -> "अपना खेती का प्रश्न पूछें"
            AppLanguage.EN -> "Ask your farming question"
        },
    ) { spoken ->
        question = spoken.take(500)
    }

    val startVoiceGuideSearch = rememberVoiceInputLauncher(
        lang = lang,
        prompt = when (lang) {
            AppLanguage.MR -> "मार्गदर्शिका शोधा"
            AppLanguage.HI -> "गाइड खोजें"
            AppLanguage.EN -> "Search offline guides"
        },
    ) { spoken ->
        guideSearch = spoken
    }

    val sheetTitle = when (lang) {
        AppLanguage.MR -> "कृषी मित्र सल्लागार"
        AppLanguage.HI -> "कृषि मित्र सलाहकार"
        AppLanguage.EN -> "Ask KrishiMitra"
    }
    val sheetSub = when (lang) {
        AppLanguage.MR -> "ICAR · MPKV राहुरी · KVK जळगाव संदर्भित"
        AppLanguage.HI -> "ICAR · MPKV राहुरी · KVK जलगांव संदर्भित"
        AppLanguage.EN -> "Grounded in ICAR · MPKV Rahuri · KVK Jalgaon"
    }
    val askTabLabel = when (lang) {
        AppLanguage.MR -> "कृषी प्रश्न"
        AppLanguage.HI -> "कृषि प्रश्न"
        AppLanguage.EN -> "Ask AI"
    }
    val guidesTabLabel = when (lang) {
        AppLanguage.MR -> "ऑफलाइन मार्गदर्शिका"
        AppLanguage.HI -> "ऑफ़लाइन गाइड"
        AppLanguage.EN -> "Offline Guides"
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        contentColor = colors.text,
        shape = RoundedCornerShape(topStart = ShivarRadius.hero, topEnd = ShivarRadius.hero),
        dragHandle = {
            Box(
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(top = 12.dp, bottom = 6.dp)
                    .size(width = 40.dp, height = 5.dp)
                    .clip(RoundedCornerShape(ShivarRadius.pill))
                    .background(colors.border),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = sheetTitle,
                        color = colors.text,
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = FontWeight.Bold,
                        fontSize = 21.sp,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = sheetSub,
                            color = colors.textMuted,
                            fontFamily = fontFamilyFor(lang),
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceSubtle)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = strings.close,
                        tint = colors.text,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            // 2-Way Segmented Switcher
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(ShivarRadius.pill))
                    .background(colors.surfaceSubtle)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                listOf(askTabLabel to Icons.Rounded.AutoAwesome, guidesTabLabel to Icons.AutoMirrored.Rounded.MenuBook)
                    .forEachIndexed { idx, (label, icon) ->
                        val active = activeTab == idx
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 42.dp)
                                .clip(RoundedCornerShape(ShivarRadius.pill))
                                .clickable {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    activeTab = idx
                                },
                            shape = RoundedCornerShape(ShivarRadius.pill),
                            color = if (active) colors.surface else Color.Transparent,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (active) colors.accent else colors.textMuted,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = label,
                                    color = if (active) colors.text else colors.textMuted,
                                    fontFamily = fontFamilyFor(lang),
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
            }

            if (activeTab == 0) {
                // Crop filter pills
                CropFilterRow(
                    selected = selectedCrop,
                    lang = lang,
                    onSelect = { selectedCrop = it },
                )

                // Question input with Voice Mic
                OutlinedTextField(
                    value = question,
                    onValueChange = { if (it.length <= 500) question = it },
                    minLines = 2,
                    maxLines = 3,
                    placeholder = {
                        Text(
                            text = when (lang) {
                                AppLanguage.MR -> "उदा. केळीच्या पानांवर पिवळे डाग आले आहेत, काय करावे?"
                                AppLanguage.HI -> "उदा. केले की पत्तियों पर पीले धब्बे हैं, क्या करें?"
                                AppLanguage.EN -> "e.g. Yellow spots on banana leaves, what should I spray?"
                            },
                            color = colors.textMuted,
                            fontFamily = fontFamilyFor(lang),
                            fontSize = 13.sp,
                        )
                    },
                    trailingIcon = {
                        VoiceMicButton(
                            onClick = startVoiceQuestion,
                            contentDescription = "Voice question",
                            modifier = Modifier
                                .padding(end = 6.dp)
                                .size(38.dp),
                        )
                    },
                    textStyle = TextStyle(
                        color = colors.text,
                        fontFamily = fontFamilyFor(lang),
                        fontSize = 14.sp,
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { submitQuestion(question) }),
                    shape = RoundedCornerShape(ShivarRadius.input),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = colors.surfaceSubtle,
                        unfocusedContainerColor = colors.surfaceSubtle,
                        focusedBorderColor = colors.accent,
                        unfocusedBorderColor = colors.border,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )

                Button(
                    onClick = { submitQuestion(question) },
                    enabled = question.trim().length >= 3 && !isAsking,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = Color.White,
                    ),
                    shape = RoundedCornerShape(ShivarRadius.pill),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                ) {
                    if (isAsking) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = when (lang) {
                                AppLanguage.MR -> "संदर्भ शोधून उत्तर तयार होत आहे..."
                                AppLanguage.HI -> "संदर्भ खोजकर उत्तर बन रहा है..."
                                AppLanguage.EN -> "Searching ICAR/MPKV guides..."
                            },
                            fontFamily = fontFamilyFor(lang),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = when (lang) {
                                AppLanguage.MR -> "सल्ला विचारा"
                                AppLanguage.HI -> "सलाह पूछें"
                                AppLanguage.EN -> "Get Grounded Answer"
                            },
                            fontFamily = fontFamilyFor(lang),
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.5.sp,
                        )
                    }
                }

                // 1-tap starter questions
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text(
                        text = when (lang) {
                            AppLanguage.MR -> "वारंवार विचारले जाणारे प्रश्न"
                            AppLanguage.HI -> "अक्सर पूछे जाने वाले प्रश्न"
                            AppLanguage.EN -> "Quick Questions"
                        },
                        color = colors.textMuted,
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                    )
                    starterQuestions.forEach { (q, cropKey) ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(ShivarRadius.input))
                                .clickable(enabled = !isAsking) {
                                    question = q
                                    selectedCrop = cropKey
                                    submitQuestion(q, cropOverride = cropKey)
                                },
                            shape = RoundedCornerShape(ShivarRadius.input),
                            color = colors.surfaceSubtle,
                            border = BorderStroke(1.dp, colors.border),
                        ) {
                            Text(
                                text = q,
                                color = colors.text,
                                fontFamily = fontFamilyFor(lang),
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                            )
                        }
                    }
                }

                // Grounded AI Answer
                askResponse?.let { ans ->
                    AskAnswerCard(
                        response = ans,
                        lang = lang,
                        isSpeaking = isSpeaking,
                        onToggleSpeak = {
                            if (isSpeaking) {
                                tts?.stop()
                            } else {
                                val script = buildList {
                                    add(ans.answer)
                                    if (ans.actionSteps.isNotEmpty()) {
                                        add(ans.actionSteps.joinToString(". "))
                                    }
                                    if (ans.safetyNote.isNotBlank()) add(ans.safetyNote)
                                }.joinToString(". ")
                                tts?.speak(script, lang)
                            }
                        },
                        onOpenUrl = { url ->
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                            }
                        },
                    )
                }

                // Automatic offline fallback results
                if (usedOfflineFallback && offlineMatches.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(ShivarRadius.input),
                        color = colors.warnBg,
                        border = BorderStroke(1.dp, colors.warn.copy(alpha = 0.3f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudOff,
                                contentDescription = null,
                                tint = colors.warn,
                                modifier = Modifier.size(17.dp),
                            )
                            Text(
                                text = when (lang) {
                                    AppLanguage.MR -> "ऑफलाइन मोड — सेव्ह केलेल्या अधिकृत मार्गदर्शिकांमधील जुळणारे सल्ले:"
                                    AppLanguage.HI -> "ऑफ़लाइन मोड — सेव की गई आधिकारिक गाइड से मिलते सुझाव:"
                                    AppLanguage.EN -> "Offline mode — showing matching guides from your local pack:"
                                },
                                color = colors.warn,
                                fontFamily = fontFamilyFor(lang),
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                            )
                        }
                    }
                    offlineMatches.forEach { article ->
                        KnowledgeArticleCard(
                            article = article,
                            expanded = true,
                            lang = lang,
                            onToggleExpand = {},
                            onSpeak = {
                                if (isSpeaking) tts?.stop()
                                else tts?.speak("${article.title}. ${article.summary}. ${article.actions.joinToString(". ")}", lang)
                            },
                            onOpenUrl = { url ->
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                }
                            },
                        )
                    }
                }

                askError?.let { err ->
                    Surface(
                        shape = RoundedCornerShape(ShivarRadius.input),
                        color = colors.negBg,
                    ) {
                        Text(
                            text = err,
                            color = colors.neg,
                            fontFamily = fontFamilyFor(lang),
                            fontSize = 13.sp,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            } else {
                // Offline Knowledge Pack Tab
                val filteredGuides = remember(offlineArticles, guideCrop, guideSearch) {
                    OfflineKnowledgeSearch.filterArticles(offlineArticles, guideCrop, guideSearch)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Surface(
                        shape = RoundedCornerShape(ShivarRadius.pill),
                        color = colors.accentTint,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudDone,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = when (lang) {
                                    AppLanguage.MR -> "ऑफलाइन सेव्ह · ${offlineArticles.size} मार्गदर्शिका"
                                    AppLanguage.HI -> "ऑफ़लाइन सेव · ${offlineArticles.size} गाइड"
                                    AppLanguage.EN -> "Saved Offline · ${offlineArticles.size} guides"
                                },
                                color = colors.accent,
                                fontFamily = fontFamilyFor(lang),
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            if (!isSyncingPack) {
                                scope.launch {
                                    isSyncingPack = true
                                    repo.syncKnowledgePack(lang, forceRefresh = true)
                                    isSyncingPack = false
                                }
                            }
                        },
                    ) {
                        if (isSyncingPack) {
                            CircularProgressIndicator(
                                color = colors.accent,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Refresh guides",
                                tint = colors.accent,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = guideSearch,
                    onValueChange = { guideSearch = it },
                    singleLine = true,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = colors.textMuted,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                    trailingIcon = {
                        VoiceMicButton(
                            onClick = startVoiceGuideSearch,
                            contentDescription = "Voice search guides",
                            modifier = Modifier
                                .padding(end = 6.dp)
                                .size(36.dp),
                        )
                    },
                    placeholder = {
                        Text(
                            text = when (lang) {
                                AppLanguage.MR -> "रोग, कीड किंवा पीक शोधा..."
                                AppLanguage.HI -> "रोग, कीट या फसल खोजें..."
                                AppLanguage.EN -> "Search disease, pest, or crop..."
                            },
                            color = colors.textMuted,
                            fontFamily = fontFamilyFor(lang),
                            fontSize = 13.sp,
                        )
                    },
                    shape = RoundedCornerShape(ShivarRadius.input),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = colors.surfaceSubtle,
                        unfocusedContainerColor = colors.surfaceSubtle,
                        focusedBorderColor = colors.accent,
                        unfocusedBorderColor = colors.border,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )

                CropFilterRow(
                    selected = guideCrop,
                    lang = lang,
                    onSelect = { guideCrop = it },
                )

                if (filteredGuides.isEmpty()) {
                    Text(
                        text = when (lang) {
                            AppLanguage.MR -> "जुळणारी मार्गदर्शिका सापडली नाही."
                            AppLanguage.HI -> "कोई मिलती हुई गाइड नहीं मिली।"
                            AppLanguage.EN -> "No matching guides found."
                        },
                        color = colors.textMuted,
                        fontFamily = fontFamilyFor(lang),
                        fontSize = 13.sp,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        filteredGuides.forEach { article ->
                            KnowledgeArticleCard(
                                article = article,
                                expanded = expandedArticleId == article.id,
                                lang = lang,
                                onToggleExpand = {
                                    expandedArticleId = if (expandedArticleId == article.id) null else article.id
                                },
                                onSpeak = {
                                    if (isSpeaking) tts?.stop()
                                    else tts?.speak("${article.title}. ${article.summary}. ${article.actions.joinToString(". ")}", lang)
                                },
                                onOpenUrl = { url ->
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun knowledgeCropLabel(cropWire: String, lang: AppLanguage, strings: com.shivar.krishimitra.core.i18n.ShivarStrings): String =
    when (cropWire.lowercase()) {
        "soybean" -> when (lang) {
            AppLanguage.MR -> "सोयाबीन"
            AppLanguage.HI -> "सोयाबीन"
            AppLanguage.EN -> "Soybean"
        }
        "gram" -> when (lang) {
            AppLanguage.MR -> "हरभरा"
            AppLanguage.HI -> "चना"
            AppLanguage.EN -> "Gram"
        }
        "pomegranate" -> when (lang) {
            AppLanguage.MR -> "डाळिंब"
            AppLanguage.HI -> "अनार"
            AppLanguage.EN -> "Pomegranate"
        }
        else -> strings.plannerCropLabel(PlannerCrop.fromWire(cropWire))
    }

@Composable
private fun CropFilterRow(
    selected: String,
    lang: AppLanguage,
    onSelect: (String) -> Unit,
) {
    val colors = LocalShivarColors.current
    val strings = AppStrings.forLang(lang)
    val options = remember(lang) {
        listOf(
            "all" to when (lang) {
                AppLanguage.MR -> "सर्व"
                AppLanguage.HI -> "सभी"
                AppLanguage.EN -> "All"
            },
            "banana" to strings.plannerCropLabel(PlannerCrop.BANANA),
            "onion" to strings.plannerCropLabel(PlannerCrop.ONION),
            "tomato" to strings.plannerCropLabel(PlannerCrop.TOMATO),
            "cotton" to strings.plannerCropLabel(PlannerCrop.COTTON),
            "maize" to strings.plannerCropLabel(PlannerCrop.MAIZE),
            "soybean" to knowledgeCropLabel("soybean", lang, strings),
            "gram" to knowledgeCropLabel("gram", lang, strings),
            "pomegranate" to knowledgeCropLabel("pomegranate", lang, strings),
        )
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        options.forEach { (key, label) ->
            val active = selected == key
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(ShivarRadius.pill))
                    .clickable { onSelect(key) },
                shape = RoundedCornerShape(ShivarRadius.pill),
                color = if (active) colors.obsidian else colors.surfaceSubtle,
                border = BorderStroke(1.dp, if (active) colors.obsidian else colors.border),
            ) {
                Text(
                    text = label,
                    color = if (active) colors.obsidianText else colors.text,
                    fontFamily = fontFamilyFor(lang),
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 12.5.sp,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                )
            }
        }
    }
}

@Composable
private fun AskAnswerCard(
    response: AskAgronomistResponse,
    lang: AppLanguage,
    isSpeaking: Boolean,
    onToggleSpeak: () -> Unit,
    onOpenUrl: (String) -> Unit,
) {
    val colors = LocalShivarColors.current
    val strings = AppStrings.forLang(lang)
    val modeLabel = if (response.retrievalMode == "hybrid") {
        when (lang) {
            AppLanguage.MR -> "हायब्रिड संदर्भित"
            AppLanguage.HI -> "हाइब्रिड संदर्भित"
            AppLanguage.EN -> "Hybrid RAG"
        }
    } else {
        when (lang) {
            AppLanguage.MR -> "संदर्भित उत्तर"
            AppLanguage.HI -> "संदर्भित उत्तर"
            AppLanguage.EN -> "Grounded"
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(ShivarRadius.card),
        color = colors.accentTint,
        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.25f)),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(
                    shape = RoundedCornerShape(ShivarRadius.pill),
                    color = colors.obsidian,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = null,
                            tint = colors.dockActiveDot,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = modeLabel,
                            color = colors.obsidianText,
                            fontFamily = fontFamilyFor(lang),
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.5.sp,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(ShivarRadius.pill),
                    color = colors.surface,
                    modifier = Modifier
                        .clip(RoundedCornerShape(ShivarRadius.pill))
                        .clickable(onClick = onToggleSpeak),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = if (isSpeaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = if (isSpeaking) strings.stopReading else strings.listen,
                            color = colors.accent,
                            fontFamily = fontFamilyFor(lang),
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp,
                        )
                    }
                }
            }

            Text(
                text = response.answer,
                color = colors.text,
                fontFamily = fontFamilyFor(lang),
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
                lineHeight = 20.5.sp,
            )

            if (response.actionSteps.isNotEmpty()) {
                HorizontalDivider(color = colors.accent.copy(alpha = 0.2f), thickness = 1.dp)
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    response.actionSteps.forEachIndexed { idx, step ->
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(colors.accent),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "${idx + 1}",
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
                                fontSize = 13.sp,
                                lineHeight = 18.5.sp,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            if (response.safetyNote.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(ShivarRadius.input),
                    color = colors.warnBg,
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = colors.warn,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = response.safetyNote,
                            color = colors.text,
                            fontFamily = fontFamilyFor(lang),
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                        )
                    }
                }
            }

            if (response.citations.isNotEmpty()) {
                Text(
                    text = when (lang) {
                        AppLanguage.MR -> "संदर्भ (ICAR / MPKV / KVK)"
                        AppLanguage.HI -> "संदर्भ (ICAR / MPKV / KVK)"
                        AppLanguage.EN -> "Source References"
                    },
                    color = colors.accentDark,
                    fontFamily = fontFamilyFor(lang),
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.5.sp,
                )
                response.citations.forEach { cite ->
                    CitationPillRow(cite = cite, lang = lang, onOpenUrl = onOpenUrl)
                }
            }
        }
    }
}

@Composable
private fun CitationPillRow(
    cite: SourceCitation,
    lang: AppLanguage,
    onOpenUrl: (String) -> Unit,
) {
    val colors = LocalShivarColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(ShivarRadius.input))
            .clickable(enabled = cite.url.isNotBlank()) { onOpenUrl(cite.url) },
        shape = RoundedCornerShape(ShivarRadius.input),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(ShivarRadius.tag))
                    .background(colors.accentTint)
                    .padding(horizontal = 7.dp, vertical = 3.dp),
            ) {
                Text(
                    text = cite.sourceOrg,
                    color = colors.accent,
                    fontFamily = LexendFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    maxLines = 1,
                )
            }
            Text(
                text = cite.title,
                color = colors.text,
                fontFamily = fontFamilyFor(lang),
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (cite.url.isNotBlank()) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = null,
                    tint = colors.textMuted,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}

@Composable
private fun KnowledgeArticleCard(
    article: KnowledgeArticle,
    expanded: Boolean,
    lang: AppLanguage,
    onToggleExpand: () -> Unit,
    onSpeak: () -> Unit,
    onOpenUrl: (String) -> Unit,
) {
    val colors = LocalShivarColors.current
    val strings = AppStrings.forLang(lang)
    val cropLabel = knowledgeCropLabel(article.crop, lang, strings)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(ShivarRadius.card))
            .clickable(onClick = onToggleExpand),
        shape = RoundedCornerShape(ShivarRadius.card),
        color = colors.surfaceSubtle,
        border = BorderStroke(1.dp, colors.border),
    ) {
        Column(
            modifier = Modifier.padding(13.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(ShivarRadius.tag))
                                .background(colors.accentTint)
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = article.sourceOrg,
                                color = colors.accent,
                                fontFamily = LexendFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                            )
                        }
                        Text(
                            text = cropLabel,
                            color = colors.textMuted,
                            fontFamily = fontFamilyFor(lang),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp,
                        )
                    }
                    Text(
                        text = article.title,
                        color = colors.text,
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        lineHeight = 19.sp,
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = colors.textMuted,
                    modifier = Modifier.size(22.dp),
                )
            }

            Text(
                text = article.summary,
                color = colors.textMuted,
                fontFamily = fontFamilyFor(lang),
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
            )

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HorizontalDivider(color = colors.border, thickness = 1.dp)
                    article.actions.forEachIndexed { idx, step ->
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(colors.accent),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "${idx + 1}",
                                    color = Color.White,
                                    fontFamily = LexendFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.5.sp,
                                )
                            }
                            Text(
                                text = step,
                                color = colors.text,
                                fontFamily = fontFamilyFor(lang),
                                fontSize = 12.5.sp,
                                lineHeight = 18.sp,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    if (article.dosageNote.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(ShivarRadius.input),
                            color = colors.warnBg,
                        ) {
                            Text(
                                text = article.dosageNote,
                                color = colors.text,
                                fontFamily = fontFamilyFor(lang),
                                fontSize = 11.5.sp,
                                lineHeight = 16.sp,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 40.dp)
                                .clip(RoundedCornerShape(ShivarRadius.pill))
                                .clickable(onClick = onSpeak),
                            shape = RoundedCornerShape(ShivarRadius.pill),
                            color = colors.surface,
                            border = BorderStroke(1.dp, colors.border),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = strings.listen,
                                    color = colors.text,
                                    fontFamily = fontFamilyFor(lang),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                )
                            }
                        }
                        if (article.url.isNotBlank()) {
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 40.dp)
                                    .clip(RoundedCornerShape(ShivarRadius.pill))
                                    .clickable { onOpenUrl(article.url) },
                                shape = RoundedCornerShape(ShivarRadius.pill),
                                color = colors.surface,
                                border = BorderStroke(1.dp, colors.border),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                        contentDescription = null,
                                        tint = colors.accent,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = article.sourceOrg,
                                        color = colors.text,
                                        fontFamily = LexendFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.5.sp,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
