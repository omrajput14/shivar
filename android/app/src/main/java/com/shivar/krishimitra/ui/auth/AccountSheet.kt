package com.shivar.krishimitra.ui.auth

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.shivar.krishimitra.core.auth.ShivarUser
import com.shivar.krishimitra.core.i18n.AppLanguage
import com.shivar.krishimitra.core.i18n.AppStrings
import com.shivar.krishimitra.core.theme.ThemePreference
import com.shivar.krishimitra.ui.theme.LexendFontFamily
import com.shivar.krishimitra.ui.theme.LocalShivarColors
import com.shivar.krishimitra.ui.theme.ShivarMotion
import com.shivar.krishimitra.ui.theme.ShivarRadius
import com.shivar.krishimitra.ui.theme.fontFamilyFor
import com.shivar.krishimitra.ui.theme.shivarPressScale

@Composable
fun UserAvatarButton(
    user: ShivarUser,
    onClick: (() -> Unit)? = null,
    size: Dp = 34.dp,
    modifier: Modifier = Modifier,
) {
    val colors = LocalShivarColors.current
    Surface(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = CircleShape,
        color = colors.accent,
        border = BorderStroke(1.5.dp, colors.accent.copy(alpha = 0.35f)),
    ) {
        if (!user.photoUrl.isNullOrBlank()) {
            AsyncImage(
                model = user.photoUrl,
                contentDescription = user.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.clip(CircleShape),
            )
        } else {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = user.initials,
                    color = Color.White,
                    fontFamily = LexendFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountSheet(
    user: ShivarUser,
    lang: AppLanguage,
    themePreference: ThemePreference = ThemePreference.SYSTEM,
    onThemeChange: (ThemePreference) -> Unit = {},
    onDismiss: () -> Unit,
    onSignOut: () -> Unit,
) {
    val colors = LocalShivarColors.current
    val strings = AppStrings.forLang(lang)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showConfirm by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        contentColor = colors.text,
        shape = RoundedCornerShape(topStart = ShivarRadius.hero, topEnd = ShivarRadius.hero),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            UserAvatarButton(
                user = user,
                onClick = null,
                size = 68.dp,
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = user.displayName.ifBlank { user.firstName },
                    color = colors.text,
                    fontFamily = fontFamilyFor(lang),
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (user.email.isNotBlank()) {
                    Text(
                        text = user.email,
                        color = colors.textMuted,
                        fontFamily = LexendFontFamily,
                        fontSize = 13.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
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
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = when (lang) {
                                AppLanguage.MR -> "Google खात्याने सुरक्षित लॉगिन"
                                AppLanguage.HI -> "Google खाते से सुरक्षित लॉगिन"
                                AppLanguage.EN -> "Signed in with Google"
                            },
                            color = colors.accent,
                            fontFamily = fontFamilyFor(lang),
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp,
                        )
                    }
                }
            }

            // Display / Theme selector (lets farmers force bright Light mode in midday sun)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = when (lang) {
                        AppLanguage.MR -> "स्क्रीन थीम"
                        AppLanguage.HI -> "स्क्रीन थीम"
                        AppLanguage.EN -> "Display Theme"
                    },
                    color = colors.textMuted,
                    fontFamily = fontFamilyFor(lang),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.5.sp,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(ShivarRadius.pill))
                        .background(colors.surfaceSubtle)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    val options = listOf(
                        Triple(
                            ThemePreference.SYSTEM,
                            Icons.Rounded.BrightnessAuto,
                            when (lang) {
                                AppLanguage.MR -> "ऑटो"
                                AppLanguage.HI -> "ऑटो"
                                AppLanguage.EN -> "System"
                            },
                        ),
                        Triple(
                            ThemePreference.LIGHT,
                            Icons.Rounded.WbSunny,
                            when (lang) {
                                AppLanguage.MR -> "उजळ"
                                AppLanguage.HI -> "लाइट"
                                AppLanguage.EN -> "Light"
                            },
                        ),
                        Triple(
                            ThemePreference.DARK,
                            Icons.Rounded.DarkMode,
                            when (lang) {
                                AppLanguage.MR -> "गडद"
                                AppLanguage.HI -> "डार्क"
                                AppLanguage.EN -> "Dark"
                            },
                        ),
                    )
                    options.forEach { (pref, icon, label) ->
                        val active = themePreference == pref
                        val interaction = remember { MutableInteractionSource() }
                        val bg by animateColorAsState(
                            targetValue = if (active) {
                                if (colors.isDark) colors.obsidianSoft else colors.surface
                            } else {
                                Color.Transparent
                            },
                            animationSpec = tween(180, easing = ShivarMotion.EaseInOut),
                            label = "themeSegBg",
                        )
                        val fg by animateColorAsState(
                            targetValue = if (active) colors.text else colors.textMuted,
                            animationSpec = tween(180, easing = ShivarMotion.EaseInOut),
                            label = "themeSegFg",
                        )
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 42.dp)
                                .shivarPressScale(enabled = true, interactionSource = interaction)
                                .clip(RoundedCornerShape(ShivarRadius.pill))
                                .background(bg)
                                .semantics { selected = active }
                                .clickable(
                                    interactionSource = interaction,
                                    indication = null,
                                    role = Role.RadioButton,
                                ) {
                                    onThemeChange(pref)
                                }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = fg,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = label,
                                color = fg,
                                fontFamily = fontFamilyFor(lang),
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 12.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            Button(
                onClick = { showConfirm = true },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.negBg,
                    contentColor = colors.neg,
                ),
                shape = RoundedCornerShape(ShivarRadius.pill),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = when (lang) {
                        AppLanguage.MR -> "लॉग आउट करा"
                        AppLanguage.HI -> "लॉग आउट करें"
                        AppLanguage.EN -> "Sign Out"
                    },
                    fontFamily = fontFamilyFor(lang),
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.5.sp,
                )
            }
        }
    }

    if (showConfirm) {
        AlertDialog(
            onDismissRequest = { showConfirm = false },
            containerColor = colors.surface,
            title = {
                Text(
                    text = when (lang) {
                        AppLanguage.MR -> "लॉग आउट करायचे का?"
                        AppLanguage.HI -> "लॉग आउट करना चाहते हैं?"
                        AppLanguage.EN -> "Sign out?"
                    },
                    fontFamily = fontFamilyFor(lang),
                    fontWeight = FontWeight.Bold,
                    color = colors.text,
                )
            },
            text = {
                Text(
                    text = when (lang) {
                        AppLanguage.MR -> "तुमचे स्थानिक प्लॉट्स आणि चॅट फोनवर सुरक्षित राहतील. पुन्हा वापरण्यासाठी Google ने लॉगिन करावे लागेल."
                        AppLanguage.HI -> "आपके स्थानीय प्लॉट व चैट सुरक्षित रहेंगे। दोबारा उपयोग के लिए Google से लॉगिन करना होगा।"
                        AppLanguage.EN -> "Your local plots and history stay safe on this phone. You'll need to sign back in with Google to continue."
                    },
                    fontFamily = fontFamilyFor(lang),
                    color = colors.textMuted,
                    fontSize = 14.sp,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showConfirm = false
                        onSignOut()
                    },
                ) {
                    Text(
                        text = when (lang) {
                            AppLanguage.MR -> "लॉग आउट"
                            AppLanguage.HI -> "लॉग आउट"
                            AppLanguage.EN -> "Sign Out"
                        },
                        color = colors.neg,
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirm = false }) {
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
