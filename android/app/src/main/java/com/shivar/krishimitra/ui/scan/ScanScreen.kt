package com.shivar.krishimitra.ui.scan

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.shivar.krishimitra.core.i18n.AppLanguage
import com.shivar.krishimitra.core.i18n.AppStrings
import com.shivar.krishimitra.core.voice.VoiceMicButton
import com.shivar.krishimitra.core.voice.rememberVoiceInputLauncher
import com.shivar.krishimitra.data.model.SavedScan
import com.shivar.krishimitra.data.remote.ShivarApiException
import com.shivar.krishimitra.data.repository.ShivarRepository
import com.shivar.krishimitra.ui.components.AppHeader
import com.shivar.krishimitra.ui.components.ShivarCard
import com.shivar.krishimitra.ui.theme.LexendFontFamily
import com.shivar.krishimitra.ui.theme.LocalShivarColors
import com.shivar.krishimitra.ui.theme.ShivarRadius
import com.shivar.krishimitra.ui.theme.ShivarSpace
import com.shivar.krishimitra.ui.theme.fontFamilyFor
import kotlinx.coroutines.launch
import java.io.File
import java.text.DateFormat
import java.util.Date

@Composable
fun ScanScreen(
    repo: ShivarRepository,
    lang: AppLanguage,
    onLangChange: (AppLanguage) -> Unit,
    onNavigateToPlanner: () -> Unit,
) {
    val colors = LocalShivarColors.current
    val strings = AppStrings.forLang(lang)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val noteFocusRequester = remember { FocusRequester() }
    val listState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }
    val cameraState = rememberScanCameraState()

    val history by repo.observeScanHistory().collectAsState(initial = emptyList())

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }

    var note by remember { mutableStateOf("") }
    var analyzing by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var lastProcessedImage by remember { mutableStateOf<ProcessedScanImage?>(null) }
    var activeScan by remember { mutableStateOf<SavedScan?>(null) }
    var activeFromHistory by remember { mutableStateOf(false) }
    var addedScanIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showClearConfirm by remember { mutableStateOf(false) }

    val quickChips = remember(lang) {
        when (lang) {
            AppLanguage.MR -> listOf("३ दिवसांपूर्वी पाणी दिले", "पिवळे डाग", "पावसानंतर")
            AppLanguage.HI -> listOf("3 दिन पहले पानी दिया", "पीले धब्बे", "बारिश के बाद")
            AppLanguage.EN -> listOf("Watered 3 days ago", "Yellow spots", "After rain")
        }
    }

    val openPlannerActionLabel = when (lang) {
        AppLanguage.MR -> "पहा"
        AppLanguage.HI -> "देखें"
        AppLanguage.EN -> "Open"
    }

    fun executeScan(processed: ProcessedScanImage, noteText: String) {
        focusManager.clearFocus()
        lastProcessedImage = processed
        errorMessage = null
        analyzing = true
        activeScan = null
        activeFromHistory = false

        scope.launch {
            val res = repo.scanPlant(
                imageBase64 = processed.base64,
                imagePath = processed.localPath,
                note = noteText.trim(),
                lang = lang,
            )
            analyzing = false
            res.onSuccess { saved ->
                activeScan = saved
                activeFromHistory = false
                errorMessage = null
            }.onFailure { err ->
                errorMessage = when (err) {
                    is ShivarApiException -> when {
                        err.statusCode in 400..599 && err.message.isNotBlank() &&
                            !err.message.startsWith("HTTP ") -> err.message
                        err.errorCode == "timeout" -> strings.scanTimeout
                        err.errorCode == "network" -> strings.scanNetworkError
                        else -> err.message.ifBlank { strings.scanErrorDefault }
                    }
                    else -> strings.scanErrorDefault
                }
            }
        }
    }

    // System camera preview fallback (no FileProvider required) for emulators/devices where CameraX cannot bind
    val fallbackCameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview(),
    ) { bitmap ->
        if (bitmap != null) {
            scope.launch {
                runCatching { ScanImageProcessor.processBitmap(context, bitmap) }
                    .onSuccess { executeScan(it, note) }
                    .onFailure { errorMessage = strings.scanErrorDefault }
            }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasCameraPermission = granted
        if (!granted) {
            errorMessage = strings.permCameraDenied
        } else {
            errorMessage = null
        }
    }

    // Photo picker (modern Android PickVisualMedia, falls back smoothly on API 26+)
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            errorMessage = null
            scope.launch {
                runCatching { ScanImageProcessor.processUri(context, uri) }
                    .onSuccess { executeScan(it, note) }
                    .onFailure { errorMessage = strings.scanErrorDefault }
            }
        }
    }

    val handleTakePhoto: () -> Unit = {
        if (!analyzing) {
            errorMessage = null
            if (!hasCameraPermission) {
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            } else if (cameraState.isCameraBound) {
                cameraState.captureToFile(
                    context = context,
                    onCaptured = { rawFile ->
                        scope.launch {
                            runCatching { ScanImageProcessor.processFile(context, rawFile) }
                                .onSuccess { executeScan(it, note) }
                                .onFailure { errorMessage = strings.scanErrorDefault }
                        }
                    },
                    onError = {
                        // Graceful fallback to system camera intent if CameraX capture fails
                        runCatching { fallbackCameraLauncher.launch(null) }
                            .onFailure { errorMessage = strings.scanErrorDefault }
                    },
                )
            } else {
                // Emulator / no CameraX device fallback
                runCatching { fallbackCameraLauncher.launch(null) }
                    .onFailure { errorMessage = strings.scanErrorDefault }
            }
        }
    }

    val handlePickGallery: () -> Unit = {
        if (!analyzing) {
            errorMessage = null
            runCatching {
                galleryLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
            }.onFailure {
                errorMessage = strings.permGalleryDenied
            }
        }
    }

    if (showClearConfirm) {
        val confirmBody = when (lang) {
            AppLanguage.MR -> "सर्व सेव्ह केलेले स्कॅन कायमचे काढायचे का?"
            AppLanguage.HI -> "क्या सभी सेव किए गए स्कैन हटाना चाहते हैं?"
            AppLanguage.EN -> "Delete all saved offline plant scans?"
        }
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = colors.surface,
            titleContentColor = colors.text,
            textContentColor = colors.textMuted,
            title = {
                Text(
                    text = strings.clearHistory,
                    fontFamily = fontFamilyFor(lang),
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Text(
                    text = confirmBody,
                    fontFamily = fontFamilyFor(lang),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearConfirm = false
                        scope.launch {
                            repo.clearScanHistory()
                            if (activeFromHistory) {
                                activeScan = null
                                activeFromHistory = false
                            }
                        }
                    },
                ) {
                    Text(
                        text = strings.clearHistory,
                        color = colors.neg,
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text(
                        text = strings.cancel,
                        color = colors.textMuted,
                        fontFamily = fontFamilyFor(lang),
                    )
                }
            },
        )
    }

    Scaffold(
        containerColor = colors.bg,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = ShivarSpace.dockClearance),
            ) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = colors.obsidian,
                    contentColor = colors.obsidianText,
                    actionColor = colors.dockActiveDot,
                    shape = RoundedCornerShape(ShivarRadius.input),
                )
            }
        },
    ) { _ ->
        Column(modifier = Modifier.fillMaxSize()) {
            AppHeader(
                lang = lang,
                onLangChange = onLangChange,
                title = strings.scanTitle,
            )

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 18.dp,
                    end = 18.dp,
                    top = 8.dp,
                    bottom = ShivarSpace.dockClearance,
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // 1. Halide-Style Deep Botanical Pine Viewfinder Card
                item(key = "viewfinder") {
                    ScanViewfinderCard(
                        lang = lang,
                        cameraState = cameraState,
                        hasCameraPermission = hasCameraPermission,
                        selectedImagePath = lastProcessedImage?.localPath,
                        analyzing = analyzing,
                        hasNote = note.isNotBlank(),
                        onTakePhotoClick = handleTakePhoto,
                        onPickGalleryClick = handlePickGallery,
                        onFocusNoteClick = { noteFocusRequester.requestFocus() },
                        onRequestPermissionClick = {
                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        },
                    )
                }

                // 2. Farmer Note Input + Quick-fill Context Chips
                item(key = "note_input") {
                    val startVoiceNote = rememberVoiceInputLauncher(
                        lang = lang,
                        prompt = strings.scanNotePlaceholder,
                    ) { spoken ->
                        note = if (note.isBlank()) {
                            spoken.take(500)
                        } else {
                            "$note, $spoken".take(500)
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = note,
                            onValueChange = { if (it.length <= 500) note = it },
                            singleLine = true,
                            placeholder = {
                                Text(
                                    text = strings.scanNotePlaceholder,
                                    color = colors.textMuted,
                                    fontFamily = fontFamilyFor(lang),
                                    fontSize = 13.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Description,
                                    contentDescription = null,
                                    tint = colors.textMuted,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            trailingIcon = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(end = 6.dp),
                                ) {
                                    if (note.isNotEmpty()) {
                                        IconButton(onClick = { note = "" }) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = null,
                                                tint = colors.textMuted,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                    VoiceMicButton(
                                        onClick = startVoiceNote,
                                        contentDescription = when (lang) {
                                            AppLanguage.MR -> "बोलून टीप लिहा"
                                            AppLanguage.HI -> "बोलकर नोट लिखें"
                                            AppLanguage.EN -> "Voice note"
                                        },
                                        modifier = Modifier.size(36.dp),
                                    )
                                }
                            },
                            textStyle = TextStyle(
                                color = colors.text,
                                fontFamily = fontFamilyFor(lang),
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.5.sp,
                            ),
                            shape = RoundedCornerShape(ShivarRadius.input),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = colors.surface,
                                unfocusedContainerColor = colors.surface,
                                focusedBorderColor = colors.accent,
                                unfocusedBorderColor = colors.border,
                                cursorColor = colors.accent,
                            ),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(noteFocusRequester),
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            quickChips.forEach { chipText ->
                                val active = note.contains(chipText, ignoreCase = true)
                                Surface(
                                    shape = RoundedCornerShape(ShivarRadius.pill),
                                    color = if (active) colors.accentTint else colors.surface,
                                    border = BorderStroke(
                                        1.dp,
                                        if (active) colors.accent else colors.border,
                                    ),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(ShivarRadius.pill))
                                        .clickable {
                                            note = if (active) {
                                                note.replace(chipText, "")
                                                    .replace(Regex(",\\s*,"), ",")
                                                    .trim(',', ' ')
                                            } else if (note.isBlank()) {
                                                chipText
                                            } else {
                                                "$note, $chipText".take(500)
                                            }
                                        },
                                ) {
                                    Text(
                                        text = chipText,
                                        color = if (active) colors.accent else colors.textMuted,
                                        fontFamily = fontFamilyFor(lang),
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. Inline Error Banner with Retry / New Photo actions
                item(key = "error_banner") {
                    AnimatedVisibility(visible = errorMessage != null) {
                        val msg = errorMessage.orEmpty()
                        Surface(
                            shape = RoundedCornerShape(ShivarRadius.card),
                            color = colors.negBg,
                            border = BorderStroke(1.dp, colors.neg.copy(alpha = 0.25f)),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Error,
                                    contentDescription = null,
                                    tint = colors.neg,
                                    modifier = Modifier
                                        .padding(top = 1.dp)
                                        .size(20.dp),
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Text(
                                        text = msg,
                                        color = colors.text,
                                        fontFamily = fontFamilyFor(lang),
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                        lineHeight = 19.sp,
                                    )
                                    val cachedImage = lastProcessedImage
                                    if (cachedImage != null) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Surface(
                                                shape = RoundedCornerShape(ShivarRadius.pill),
                                                color = colors.neg,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(ShivarRadius.pill))
                                                    .clickable { executeScan(cachedImage, note) },
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Refresh,
                                                        contentDescription = null,
                                                        tint = Color.White,
                                                        modifier = Modifier.size(14.dp),
                                                    )
                                                    Text(
                                                        text = strings.retry,
                                                        color = Color.White,
                                                        fontFamily = fontFamilyFor(lang),
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 12.sp,
                                                    )
                                                }
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(ShivarRadius.pill),
                                                color = colors.surface,
                                                border = BorderStroke(1.dp, colors.border),
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(ShivarRadius.pill))
                                                    .clickable {
                                                        errorMessage = null
                                                        lastProcessedImage = null
                                                    },
                                            ) {
                                                Text(
                                                    text = strings.retakePhoto,
                                                    color = colors.text,
                                                    fontFamily = fontFamilyFor(lang),
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.sp,
                                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. Analyzing Skeleton State
                if (analyzing) {
                    item(key = "analyzing") {
                        AnalyzingCard(lang = lang)
                    }
                }

                // 5. Active 12-Field Agronomy Dossier
                val shownScan = activeScan
                if (shownScan != null && !analyzing) {
                    item(key = "result_${shownScan.id}") {
                        ScanResultCard(
                            scan = shownScan,
                            lang = lang,
                            offlineSaved = activeFromHistory,
                            addedToPlanner = shownScan.id in addedScanIds,
                            onAddToPlanner = {
                                scope.launch {
                                    val r = shownScan.result
                                    val step = r.treatmentSteps.getOrNull(1)
                                        ?: r.treatmentSteps.firstOrNull()
                                        ?: ""
                                    val ok = repo.appendScanTaskToPlanner(
                                        cropName = r.cropName,
                                        diagnosis = r.diagnosis.ifBlank { r.problem },
                                        treatmentStep = step,
                                        daysOffset = 10,
                                        lang = lang,
                                    )
                                    if (ok) {
                                        addedScanIds = addedScanIds + shownScan.id
                                        val snackRes = snackbarHostState.showSnackbar(
                                            message = strings.addedToPlanner,
                                            actionLabel = openPlannerActionLabel,
                                            duration = SnackbarDuration.Short,
                                        )
                                        if (snackRes == SnackbarResult.ActionPerformed) {
                                            onNavigateToPlanner()
                                        }
                                    }
                                }
                            },
                            onNavigateToPlanner = onNavigateToPlanner,
                        )
                    }
                }

                // 6. Offline Room Scan History
                item(key = "history_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = null,
                                tint = colors.textMuted,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = strings.recentScans,
                                color = colors.text,
                                fontFamily = fontFamilyFor(lang),
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.5.sp,
                            )
                            if (history.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(ShivarRadius.pill))
                                        .background(colors.surfaceSubtle)
                                        .padding(horizontal = 7.dp, vertical = 2.dp),
                                ) {
                                    Text(
                                        text = "${history.size}",
                                        color = colors.textMuted,
                                        style = TextStyle(
                                            fontFamily = LexendFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            fontFeatureSettings = "tnum",
                                        ),
                                    )
                                }
                            }
                        }

                        if (history.isNotEmpty()) {
                            Text(
                                text = strings.clearHistory,
                                color = colors.neg,
                                fontFamily = fontFamilyFor(lang),
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.5.sp,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(ShivarRadius.pill))
                                    .clickable { showClearConfirm = true }
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }

                if (history.isEmpty() && shownScan == null && !analyzing) {
                    item(key = "history_empty") {
                        ShivarCard(cornerRadius = ShivarRadius.card, padding = 18.dp) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(ShivarRadius.input))
                                        .background(colors.accentTint),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Eco,
                                        contentDescription = null,
                                        tint = colors.accent,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Text(
                                    text = strings.noHistory,
                                    color = colors.textMuted,
                                    fontFamily = fontFamilyFor(lang),
                                    fontWeight = FontWeight.Normal,
                                    fontSize = 13.sp,
                                    lineHeight = 19.sp,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }

                items(items = history, key = { it.id }) { item ->
                    ScanHistoryRow(
                        scan = item,
                        lang = lang,
                        selected = activeScan?.id == item.id,
                        onOpen = {
                            activeScan = item
                            activeFromHistory = true
                            errorMessage = null
                            scope.launch {
                                listState.animateScrollToItem(index = 0)
                            }
                        },
                        onDelete = {
                            scope.launch {
                                repo.deleteScan(item.id)
                                if (activeScan?.id == item.id) {
                                    activeScan = null
                                    activeFromHistory = false
                                }
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun AnalyzingCard(lang: AppLanguage) {
    val colors = LocalShivarColors.current
    val strings = AppStrings.forLang(lang)
    val pulse by rememberInfiniteTransition(label = "skeletonPulse").animateFloat(
        initialValue = 0.45f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
        label = "pulseAlpha",
    )

    ShivarCard(cornerRadius = ShivarRadius.xl, padding = 16.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(ShivarRadius.input))
                        .background(colors.accentTint),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier
                            .size(20.dp)
                            .alpha(pulse),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.analyzingTitle,
                        color = colors.text,
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                    )
                    Text(
                        text = strings.analyzingDesc,
                        color = colors.textMuted,
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = FontWeight.Normal,
                        fontSize = 12.5.sp,
                        lineHeight = 17.sp,
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .alpha(pulse)
                    .clip(RoundedCornerShape(ShivarRadius.input))
                    .background(colors.surfaceSubtle),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .alpha(pulse)
                    .clip(RoundedCornerShape(ShivarRadius.input))
                    .background(colors.surfaceSubtle),
            )
        }
    }
}

@Composable
private fun ScanHistoryRow(
    scan: SavedScan,
    lang: AppLanguage,
    selected: Boolean,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = LocalShivarColors.current
    val healthDotColor = when {
        scan.result.isHealthy -> colors.positive
        scan.result.isSerious -> colors.neg
        else -> colors.amber
    }
    val dateStr = remember(scan.createdAt, lang) {
        DateFormat.getDateInstance(DateFormat.MEDIUM, lang.locale).format(Date(scan.createdAt))
    }

    ShivarCard(
        cornerRadius = ShivarRadius.card,
        backgroundColor = if (selected) colors.accentTint else colors.surface,
        borderColor = if (selected) colors.accent.copy(alpha = 0.5f) else colors.border,
        padding = 10.dp,
        onClick = onOpen,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val file = scan.imagePath?.let { File(it) }?.takeIf { it.exists() }
            if (file != null) {
                AsyncImage(
                    model = file,
                    contentDescription = scan.result.cropName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(ShivarRadius.input)),
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(ShivarRadius.input))
                        .background(colors.surfaceSubtle),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Eco,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = scan.result.diagnosis.ifBlank { scan.result.cropName },
                    color = colors.text,
                    fontFamily = fontFamilyFor(lang),
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(healthDotColor),
                    )
                    Text(
                        text = "${scan.result.cropName} · $dateStr",
                        color = colors.textMuted,
                        style = TextStyle(
                            fontFamily = LexendFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            fontFeatureSettings = "tnum",
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(36.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    tint = colors.textMuted,
                    modifier = Modifier.size(18.dp),
                )
            }

            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = colors.textMuted,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
