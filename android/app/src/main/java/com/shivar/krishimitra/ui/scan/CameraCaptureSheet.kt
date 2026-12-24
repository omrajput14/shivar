package com.shivar.krishimitra.ui.scan

import android.content.Context
import android.view.ViewGroup
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.FlipCameraAndroid
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.shivar.krishimitra.core.i18n.AppLanguage
import com.shivar.krishimitra.core.i18n.AppStrings
import com.shivar.krishimitra.ui.theme.LocalShivarColors
import com.shivar.krishimitra.ui.theme.ShivarRadius
import com.shivar.krishimitra.ui.theme.fontFamilyFor
import java.io.File

private val AmberBracketColor = Color(0xFFF59E0B)

@Stable
class ScanCameraState {
    var imageCapture by mutableStateOf<ImageCapture?>(null)
    var camera by mutableStateOf<Camera?>(null)
    var isCameraBound by mutableStateOf(false)
    var cameraUnavailable by mutableStateOf(false)
    var torchEnabled by mutableStateOf(false)
    var useFrontCamera by mutableStateOf(false)
    var hasMultipleCameras by mutableStateOf(false)

    fun toggleTorch() {
        val cam = camera ?: return
        if (!cam.cameraInfo.hasFlashUnit()) return
        val next = !torchEnabled
        cam.cameraControl.enableTorch(next)
        torchEnabled = next
    }

    fun toggleLens() {
        if (!hasMultipleCameras) return
        torchEnabled = false
        useFrontCamera = !useFrontCamera
    }

    fun captureToFile(
        context: Context,
        onCaptured: (File) -> Unit,
        onError: (Throwable) -> Unit,
    ) {
        val capture = imageCapture
        if (capture == null || !isCameraBound) {
            onError(IllegalStateException("CameraX not ready"))
            return
        }
        val outputFile = ScanImageProcessor.createTempCaptureFile(context)
        val outputOptions = ImageCapture.OutputFileOptions.Builder(outputFile).build()
        capture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                    onCaptured(outputFile)
                }

                override fun onError(exception: ImageCaptureException) {
                    runCatching { outputFile.delete() }
                    onError(exception)
                }
            },
        )
    }
}

@Composable
fun rememberScanCameraState(): ScanCameraState = remember { ScanCameraState() }

/**
 * Halide-style Deep Botanical Pine camera instrument card with live CameraX preview,
 * crisp amber corner framing brackets, torch/lens toggles, and accessible control deck.
 */
@Composable
fun ScanViewfinderCard(
    lang: AppLanguage,
    cameraState: ScanCameraState,
    hasCameraPermission: Boolean,
    selectedImagePath: String?,
    analyzing: Boolean,
    hasNote: Boolean,
    onTakePhotoClick: () -> Unit,
    onPickGalleryClick: () -> Unit,
    onFocusNoteClick: () -> Unit,
    onRequestPermissionClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalShivarColors.current
    val strings = AppStrings.forLang(lang)
    val showLiveCamera = hasCameraPermission && !analyzing && !cameraState.cameraUnavailable
    val viewfinderHeight by animateDpAsState(
        targetValue = if (showLiveCamera) 254.dp else 192.dp,
        animationSpec = tween(durationMillis = 260),
        label = "viewfinderHeight",
    )

    val enableCamLabel = when (lang) {
        AppLanguage.MR -> "लाइव्ह कॅमेरा सुरू करा"
        AppLanguage.HI -> "लाइव कैमरा चालू करें"
        AppLanguage.EN -> "Enable live camera"
    }
    val noteShortLabel = when (lang) {
        AppLanguage.MR -> "टीप"
        AppLanguage.HI -> "नोट"
        AppLanguage.EN -> "Note"
    }
    val liveLabel = when (lang) {
        AppLanguage.MR -> "लाइव्ह"
        AppLanguage.HI -> "लाइव"
        AppLanguage.EN -> "LIVE"
    }
    val emulatorFallbackHint = when (lang) {
        AppLanguage.MR -> "कॅमेरा उपलब्ध नाही — खालील बटनावरून फोटो काढा किंवा गॅलरीतून निवडा."
        AppLanguage.HI -> "कैमरा उपलब्ध नहीं — नीचे के बटन से फोटो लें या गैलरी से चुनें।"
        AppLanguage.EN -> "Live preview unavailable — tap Take Photo or choose from Gallery."
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 14.dp,
                shape = RoundedCornerShape(ShivarRadius.hero),
                ambientColor = Color.Black.copy(alpha = 0.25f),
                spotColor = Color.Black.copy(alpha = 0.25f),
            ),
        shape = RoundedCornerShape(ShivarRadius.hero),
        color = colors.obsidian,
        border = BorderStroke(1.dp, colors.obsidianBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .animateContentSize(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Viewfinder window
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(viewfinderHeight)
                    .clip(RoundedCornerShape(ShivarRadius.card))
                    .background(Color(0xFF09140E)),
                contentAlignment = Alignment.Center,
            ) {
                when {
                    analyzing && !selectedImagePath.isNullOrBlank() -> {
                        AsyncImage(
                            model = File(selectedImagePath),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            alpha = 0.7f,
                            modifier = Modifier.fillMaxSize(),
                        )
                        ScanSweepOverlay(accentColor = colors.dockActiveDot)
                    }

                    showLiveCamera -> {
                        CameraXLivePreview(
                            cameraState = cameraState,
                            modifier = Modifier.fillMaxSize(),
                        )
                        // Subtle edge scrim for bracket/chip legibility
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Black.copy(alpha = 0.28f),
                                            Color.Transparent,
                                            Color.Black.copy(alpha = 0.35f),
                                        ),
                                    ),
                                ),
                        )
                        // Top bar inside live viewfinder: LIVE pill + torch/lens toggles
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 18.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(ShivarRadius.pill))
                                    .background(Color.Black.copy(alpha = 0.48f))
                                    .padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(colors.dockActiveDot),
                                )
                                Text(
                                    text = liveLabel,
                                    color = Color.White,
                                    fontFamily = fontFamilyFor(lang),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    letterSpacing = 0.6.sp,
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (cameraState.camera?.cameraInfo?.hasFlashUnit() == true) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (cameraState.torchEnabled) AmberBracketColor
                                                else Color.Black.copy(alpha = 0.48f),
                                            )
                                            .clickable { cameraState.toggleTorch() },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = if (cameraState.torchEnabled) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                                            contentDescription = null,
                                            tint = if (cameraState.torchEnabled) Color.Black else Color.White,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                                if (cameraState.hasMultipleCameras) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.48f))
                                            .clickable { cameraState.toggleLens() },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.FlipCameraAndroid,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }

                        // Whole-plant framing hint along bottom of viewfinder
                        Text(
                            text = strings.scanTip,
                            color = Color.White.copy(alpha = 0.88f),
                            fontFamily = fontFamilyFor(lang),
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = 24.dp, vertical = 18.dp),
                        )
                    }

                    else -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Eco,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.55f),
                                modifier = Modifier.size(34.dp),
                            )
                            Text(
                                text = if (cameraState.cameraUnavailable) emulatorFallbackHint else strings.scanTip,
                                color = Color.White.copy(alpha = 0.78f),
                                fontFamily = fontFamilyFor(lang),
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.5.sp,
                                lineHeight = 18.sp,
                                textAlign = TextAlign.Center,
                            )
                            if (!hasCameraPermission && !analyzing) {
                                Surface(
                                    shape = RoundedCornerShape(ShivarRadius.pill),
                                    color = Color.White.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, AmberBracketColor.copy(alpha = 0.7f)),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(ShivarRadius.pill))
                                        .clickable(onClick = onRequestPermissionClick),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CameraAlt,
                                            contentDescription = null,
                                            tint = AmberBracketColor,
                                            modifier = Modifier.size(15.dp),
                                        )
                                        Text(
                                            text = enableCamLabel,
                                            color = Color.White,
                                            fontFamily = fontFamilyFor(lang),
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.sp,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Crisp amber Halide corner brackets drawn over viewfinder
                AmberFramingBrackets(
                    color = if (analyzing) colors.dockActiveDot else AmberBracketColor,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            // Halide-style bottom camera control deck
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Gallery button
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = if (analyzing) 0.06f else 0.12f))
                            .clickable(enabled = !analyzing, onClick = onPickGalleryClick),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoLibrary,
                            contentDescription = strings.uploadGallery,
                            tint = Color.White.copy(alpha = if (analyzing) 0.4f else 1f),
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    // Primary Monsoon Emerald Shutter Ring
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .border(3.dp, Color.White.copy(alpha = if (analyzing) 0.4f else 1f), CircleShape)
                            .clickable(enabled = !analyzing, onClick = onTakePhotoClick),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .clip(CircleShape)
                                .background(
                                    if (analyzing) colors.accent.copy(alpha = 0.55f)
                                    else colors.accent,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = strings.takePhoto,
                                tint = Color.White,
                                modifier = Modifier.size(25.dp),
                            )
                        }
                    }

                    // Note shortcut button
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.12f))
                            .clickable(onClick = onFocusNoteClick),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EditNote,
                            contentDescription = strings.scanNoteLabel,
                            tint = if (hasNote) AmberBracketColor else Color.White,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }

                // Clear localized labels beneath each deck control
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = strings.uploadGallery,
                        color = Color.White.copy(alpha = 0.72f),
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = FontWeight.Medium,
                        fontSize = 10.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.width(96.dp),
                    )
                    Text(
                        text = strings.takePhoto,
                        color = Color.White,
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.width(104.dp),
                    )
                    Text(
                        text = noteShortLabel,
                        color = if (hasNote) AmberBracketColor else Color.White.copy(alpha = 0.72f),
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = FontWeight.Medium,
                        fontSize = 10.5.sp,
                        maxLines = 1,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.width(96.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun CameraXLivePreview(
    cameraState: ScanCameraState,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember {
        PreviewView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }

    DisposableEffect(lifecycleOwner, cameraState.useFrontCamera) {
        val executor = ContextCompat.getMainExecutor(context)
        val future = ProcessCameraProvider.getInstance(context)
        var providerRef: ProcessCameraProvider? = null

        future.addListener(
            {
                runCatching {
                    val provider = future.get()
                    providerRef = provider
                    val hasBack = runCatching { provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) }
                        .getOrDefault(false)
                    val hasFront = runCatching { provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) }
                        .getOrDefault(false)

                    cameraState.hasMultipleCameras = hasBack && hasFront

                    val selector = when {
                        cameraState.useFrontCamera && hasFront -> CameraSelector.DEFAULT_FRONT_CAMERA
                        hasBack -> CameraSelector.DEFAULT_BACK_CAMERA
                        hasFront -> CameraSelector.DEFAULT_FRONT_CAMERA
                        else -> {
                            cameraState.isCameraBound = false
                            cameraState.cameraUnavailable = true
                            return@runCatching
                        }
                    }

                    val preview = Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }
                    val imageCapture = ImageCapture.Builder()
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                        .build()

                    provider.unbindAll()
                    val boundCamera = provider.bindToLifecycle(
                        lifecycleOwner,
                        selector,
                        preview,
                        imageCapture,
                    )
                    cameraState.camera = boundCamera
                    cameraState.imageCapture = imageCapture
                    cameraState.isCameraBound = true
                    cameraState.cameraUnavailable = false
                }.onFailure {
                    cameraState.isCameraBound = false
                    cameraState.cameraUnavailable = true
                }
            },
            executor,
        )

        onDispose {
            runCatching { providerRef?.unbindAll() }
            cameraState.isCameraBound = false
            cameraState.camera = null
            cameraState.imageCapture = null
            cameraState.torchEnabled = false
        }
    }

    AndroidView(
        factory = { previewView },
        modifier = modifier,
    )
}

@Composable
private fun AmberFramingBrackets(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val inset = 12.dp.toPx()
        val len = 24.dp.toPx()
        val stroke = 2.6.dp.toPx()
        val w = size.width
        val h = size.height

        // Top-left
        drawLine(color, Offset(inset, inset), Offset(inset + len, inset), stroke, StrokeCap.Round)
        drawLine(color, Offset(inset, inset), Offset(inset, inset + len), stroke, StrokeCap.Round)
        // Top-right
        drawLine(color, Offset(w - inset - len, inset), Offset(w - inset, inset), stroke, StrokeCap.Round)
        drawLine(color, Offset(w - inset, inset), Offset(w - inset, inset + len), stroke, StrokeCap.Round)
        // Bottom-left
        drawLine(color, Offset(inset, h - inset), Offset(inset + len, h - inset), stroke, StrokeCap.Round)
        drawLine(color, Offset(inset, h - inset - len), Offset(inset, h - inset), stroke, StrokeCap.Round)
        // Bottom-right
        drawLine(color, Offset(w - inset - len, h - inset), Offset(w - inset, h - inset), stroke, StrokeCap.Round)
        drawLine(color, Offset(w - inset, h - inset - len), Offset(w - inset, h - inset), stroke, StrokeCap.Round)
    }
}

@Composable
private fun ScanSweepOverlay(accentColor: Color) {
    val infiniteTransition = rememberInfiniteTransition(label = "scanSweep")
    val progress by infiniteTransition.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "sweepLineY",
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val y = size.height * progress
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.Transparent,
                    accentColor.copy(alpha = 0.24f),
                    Color.Transparent,
                ),
                startY = (y - 34.dp.toPx()).coerceAtLeast(0f),
                endY = (y + 34.dp.toPx()).coerceAtMost(size.height),
            ),
        )
        drawLine(
            color = accentColor,
            start = Offset(14.dp.toPx(), y),
            end = Offset(size.width - 14.dp.toPx(), y),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }
}
