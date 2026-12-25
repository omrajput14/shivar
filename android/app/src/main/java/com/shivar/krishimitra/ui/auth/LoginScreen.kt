package com.shivar.krishimitra.ui.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shivar.krishimitra.core.auth.ShivarAuthManager
import com.shivar.krishimitra.core.i18n.AppLanguage
import com.shivar.krishimitra.core.i18n.AppStrings
import com.shivar.krishimitra.ui.components.ShivarMark
import com.shivar.krishimitra.ui.theme.LexendFontFamily
import com.shivar.krishimitra.ui.theme.LocalShivarColors
import com.shivar.krishimitra.ui.theme.ShivarRadius
import com.shivar.krishimitra.ui.theme.fontFamilyFor
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(
    authManager: ShivarAuthManager,
    lang: AppLanguage,
    onLangChange: (AppLanguage) -> Unit,
) {
    val colors = LocalShivarColors.current
    val strings = AppStrings.forLang(lang)
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var signingIn by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val isConfigured = remember(authManager) { authManager.isFirebaseConfigured }

    val heroTitle = when (lang) {
        AppLanguage.MR -> "शिवार · कृषी मित्र"
        AppLanguage.HI -> "शिवार · कृषि मित्र"
        AppLanguage.EN -> "Shivar · KrishiMitra"
    }
    val heroTagline = when (lang) {
        AppLanguage.MR -> "वाडे व चाळीसगाव शेतकऱ्यांचा मोफत, विश्वासार्ह आणि मराठीत बोलणारा शेती साथीदार."
        AppLanguage.HI -> "वाडे व चालीसगांव के किसानों का मुफ़्त, भरोसेमंद और सरल खेती साथी।"
        AppLanguage.EN -> "A free, trusted farming companion built for smallholder farmers in Wade & Chalisgaon."
    }
    val ctaLabel = when (lang) {
        AppLanguage.MR -> "Google ने सुरू ठेवा"
        AppLanguage.HI -> "Google से जारी रखें"
        AppLanguage.EN -> "Continue with Google"
    }
    val signingInLabel = when (lang) {
        AppLanguage.MR -> "खाते जोडत आहे..."
        AppLanguage.HI -> "खाता जुड़ रहा है..."
        AppLanguage.EN -> "Signing in..."
    }
    val privacyLine = when (lang) {
        AppLanguage.MR -> "तुमची शेतीची माहिती व प्लॉट्स पूर्णपणे सुरक्षित राहतात. कोणतीही फी नाही."
        AppLanguage.HI -> "आपकी खेती की जानकारी व प्लॉट पूरी तरह सुरक्षित रहते हैं। कोई शुल्क नहीं।"
        AppLanguage.EN -> "Secured by Google & Firebase Auth. Free and open-source for farmers."
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // Top Bar: Location Pill + Language Switcher
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(ShivarRadius.pill))
                    .background(colors.surfaceSubtle)
                    .padding(horizontal = 11.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocationOn,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(13.dp),
                )
                Text(
                    text = strings.subtitle,
                    color = colors.text,
                    fontFamily = fontFamilyFor(lang),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                )
            }

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(ShivarRadius.pill))
                    .background(colors.surfaceSubtle)
                    .padding(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppLanguage.entries.forEach { code ->
                    val active = code == lang
                    Box(
                        modifier = Modifier
                            .heightIn(min = 32.dp)
                            .widthIn(min = 38.dp)
                            .then(
                                if (active) {
                                    Modifier
                                        .shadow(
                                            elevation = 2.dp,
                                            shape = RoundedCornerShape(ShivarRadius.pill),
                                            ambientColor = Color.Black.copy(alpha = 0.08f),
                                            spotColor = Color.Black.copy(alpha = 0.08f),
                                        )
                                        .background(colors.surface, RoundedCornerShape(ShivarRadius.pill))
                                } else {
                                    Modifier
                                },
                            )
                            .clip(RoundedCornerShape(ShivarRadius.pill))
                            .semantics { selected = active }
                            .clickable(role = Role.Tab) {
                                if (!active) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onLangChange(code)
                                }
                            }
                            .padding(horizontal = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = code.compactLabel,
                            color = if (active) colors.text else colors.textMuted,
                            fontFamily = fontFamilyFor(code),
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 11.5.sp,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Editorial Deep Botanical Pine Hero Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 16.dp,
                    shape = RoundedCornerShape(ShivarRadius.hero),
                    ambientColor = colors.obsidian.copy(alpha = 0.28f),
                    spotColor = colors.obsidian.copy(alpha = 0.28f),
                )
                .clip(RoundedCornerShape(ShivarRadius.hero))
                .background(
                    Brush.linearGradient(
                        colors = listOf(colors.obsidian, Color(0xFF143523)),
                    ),
                )
                .padding(24.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                ShivarMark(sizeDp = 54)

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = heroTitle,
                        color = Color.White,
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 27.sp,
                        lineHeight = 34.sp,
                        letterSpacing = if (lang == AppLanguage.EN) (-0.5).sp else 0.sp,
                    )
                    Text(
                        text = heroTagline,
                        color = Color.White.copy(alpha = 0.86f),
                        fontFamily = fontFamilyFor(lang),
                        fontSize = 14.sp,
                        lineHeight = 21.sp,
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
                    FeatureHighlightRow(
                        icon = Icons.Rounded.BarChart,
                        title = when (lang) {
                            AppLanguage.MR -> "थेट बाजारभाव (APMC)"
                            AppLanguage.HI -> "लाइव मंडी भाव (APMC)"
                            AppLanguage.EN -> "Live Mandi Rates"
                        },
                        subtitle = when (lang) {
                            AppLanguage.MR -> "यावल, लासलगाव, बुरहानपूर व जवळच्या मंडईंचे भाव व अलर्ट"
                            AppLanguage.HI -> "यावल, लासलगांव, बुरहानपुर के भाव और प्राइस अलर्ट"
                            AppLanguage.EN -> "Compare Yawal, Lasalgaon, Burhanpur & set price alerts"
                        },
                        lang = lang,
                    )
                    FeatureHighlightRow(
                        icon = Icons.Rounded.WbSunny,
                        title = when (lang) {
                            AppLanguage.MR -> "७ दिवसांचे हवामान व फवारणी सल्ला"
                            AppLanguage.HI -> "7 दिनों का मौसम व छिड़काव सलाह"
                            AppLanguage.EN -> "7-Day Spray Weather"
                        },
                        subtitle = when (lang) {
                            AppLanguage.MR -> "वाऱ्याचा वेग, पाऊस आणि फवारणीसाठी योग्य वेळ"
                            AppLanguage.HI -> "हवा की गति, बारिश और छिड़काव का सही समय"
                            AppLanguage.EN -> "Rain, wind drift warnings & soil moisture insights"
                        },
                        lang = lang,
                    )
                    FeatureHighlightRow(
                        icon = Icons.Rounded.AutoAwesome,
                        title = when (lang) {
                            AppLanguage.MR -> "कृषी मित्र AI आणि योजना"
                            AppLanguage.HI -> "कृषि मित्र AI और योजनाएं"
                            AppLanguage.EN -> "KrishiMitra AI & Schemes"
                        },
                        subtitle = when (lang) {
                            AppLanguage.MR -> "फोटो रोगनिदान, ICAR मार्गदर्शन, शासकीय योजना व प्लॉट हिशोब"
                            AppLanguage.HI -> "फोटो रोग जांच, ICAR सलाह, योजनाएं व प्लॉट हिसाब"
                            AppLanguage.EN -> "Photo diagnosis, ICAR guides, govt subsidies & plot tracker"
                        },
                        lang = lang,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Sign-In Action Area
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (!isConfigured) {
                Surface(
                    shape = RoundedCornerShape(ShivarRadius.card),
                    color = colors.warnBg,
                    border = BorderStroke(1.dp, colors.warn.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(13.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = colors.warn,
                            modifier = Modifier
                                .padding(top = 1.dp)
                                .size(18.dp),
                        )
                        Text(
                            text = when (lang) {
                                AppLanguage.MR -> "लॉगिन सुरू करण्यासाठी Firebase Console मधून android/app/google-services.json फाइल जोडा."
                                AppLanguage.HI -> "लॉगिन चालू करने के लिए Firebase Console से android/app/google-services.json जोड़ें।"
                                AppLanguage.EN -> "Setup pending: add android/app/google-services.json from Firebase Console to activate Google Sign-In."
                            },
                            color = colors.warn,
                            fontFamily = fontFamilyFor(lang),
                            fontSize = 12.5.sp,
                            lineHeight = 18.sp,
                        )
                    }
                }
            }

            errorMessage?.let { err ->
                Surface(
                    shape = RoundedCornerShape(ShivarRadius.card),
                    color = colors.negBg,
                    border = BorderStroke(1.dp, colors.neg.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(13.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = colors.neg,
                            modifier = Modifier
                                .padding(top = 1.dp)
                                .size(18.dp),
                        )
                        Text(
                            text = err,
                            color = colors.neg,
                            fontFamily = fontFamilyFor(lang),
                            fontSize = 12.5.sp,
                            lineHeight = 18.sp,
                        )
                    }
                }
            }

            // Crisp Google Sign-In Button
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .shadow(
                        elevation = 6.dp,
                        shape = RoundedCornerShape(ShivarRadius.pill),
                        ambientColor = Color.Black.copy(alpha = 0.12f),
                        spotColor = Color.Black.copy(alpha = 0.12f),
                    )
                    .clip(RoundedCornerShape(ShivarRadius.pill))
                    .clickable(enabled = !signingIn, role = Role.Button) {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        errorMessage = null
                        signingIn = true
                        scope.launch {
                            val res = authManager.signInWithGoogle(context, lang)
                            signingIn = false
                            res.onFailure { err ->
                                errorMessage = err.message
                            }
                        }
                    },
                shape = RoundedCornerShape(ShivarRadius.pill),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.border),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    if (signingIn) {
                        CircularProgressIndicator(
                            color = colors.accent,
                            strokeWidth = 2.2.dp,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = signingInLabel,
                            color = colors.text,
                            fontFamily = fontFamilyFor(lang),
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                        )
                    } else {
                        GoogleGMark(modifier = Modifier.size(21.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = ctaLabel,
                            color = colors.text,
                            fontFamily = fontFamilyFor(lang),
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.5.sp,
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.padding(top = 4.dp, bottom = 6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = colors.textMuted,
                    modifier = Modifier.size(13.dp),
                )
                Text(
                    text = privacyLine,
                    color = colors.textMuted,
                    fontFamily = fontFamilyFor(lang),
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun FeatureHighlightRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    lang: AppLanguage,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(Color.White.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color(0xFF4ADE80),
                modifier = Modifier.size(20.dp),
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                color = Color.White,
                fontFamily = fontFamilyFor(lang),
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
            )
            Text(
                text = subtitle,
                color = Color.White.copy(alpha = 0.78f),
                fontFamily = fontFamilyFor(lang),
                fontSize = 12.sp,
                lineHeight = 17.sp,
            )
        }
    }
}

/** Crisp 4-color Google "G" emblem drawn natively on Compose Canvas. */
@Composable
private fun GoogleGMark(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = size.width * 0.21f
        val inset = stroke / 2f
        val arcSize = Size(size.width - stroke, size.height - stroke)
        val topLeft = Offset(inset, inset)
        // Blue
        drawArc(
            color = Color(0xFF4285F4),
            startAngle = -15f,
            sweepAngle = 60f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt),
        )
        // Green
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 45f,
            sweepAngle = 100f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt),
        )
        // Yellow
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 145f,
            sweepAngle = 80f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt),
        )
        // Red
        drawArc(
            color = Color(0xFFEA4335),
            startAngle = 225f,
            sweepAngle = 92f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt),
        )
        // Horizontal crossbar
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(size.width * 0.50f, size.height * 0.50f),
            end = Offset(size.width * 0.96f, size.height * 0.50f),
            strokeWidth = stroke * 0.95f,
            cap = StrokeCap.Butt,
        )
    }
}
