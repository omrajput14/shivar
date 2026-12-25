package com.shivar.krishimitra.ui.markets

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shivar.krishimitra.core.i18n.AppLanguage
import com.shivar.krishimitra.core.i18n.AppStrings
import com.shivar.krishimitra.data.model.CropType
import com.shivar.krishimitra.data.model.PriceAlert
import com.shivar.krishimitra.data.model.formatInr
import com.shivar.krishimitra.ui.theme.LexendFontFamily
import com.shivar.krishimitra.ui.theme.LocalShivarColors
import com.shivar.krishimitra.ui.theme.ShivarRadius
import com.shivar.krishimitra.ui.theme.fontFamilyFor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PriceAlertsSheet(
    alerts: List<PriceAlert>,
    defaultCrop: CropType,
    lang: AppLanguage,
    onCreateAlert: (crop: CropType, marketEn: String, marketDisplay: String, state: String, target: Double) -> Unit,
    onToggleAlert: (id: String, enabled: Boolean) -> Unit,
    onDeleteAlert: (id: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalShivarColors.current
    val strings = AppStrings.forLang(lang)
    val haptics = LocalHapticFeedback.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var showComposer by remember { mutableStateOf(alerts.isEmpty()) }
    var draftCrop by remember { mutableStateOf(defaultCrop) }
    var anyMarket by remember { mutableStateOf(true) }
    var marketInput by remember { mutableStateOf("") }
    var targetInput by remember { mutableStateOf("") }

    val sheetTitle = when (lang) {
        AppLanguage.MR -> "भाव अलर्ट"
        AppLanguage.HI -> "भाव अलर्ट"
        AppLanguage.EN -> "Price Alerts"
    }
    val subtitle = when (lang) {
        AppLanguage.MR -> "तुमच्या लक्ष्याचा भाव गाठताच नोटिफिकेशन मिळेल"
        AppLanguage.HI -> "लक्ष्य भाव पहुँचते ही नोटिफिकेशन मिलेगा"
        AppLanguage.EN -> "Get notified automatically when rates hit your target"
    }
    val newAlertLabel = when (lang) {
        AppLanguage.MR -> "नवीन अलर्ट"
        AppLanguage.HI -> "नया अलर्ट"
        AppLanguage.EN -> "New Alert"
    }
    val anyMarketLabel = when (lang) {
        AppLanguage.MR -> "सर्व बाजार"
        AppLanguage.HI -> "सभी मंडी"
        AppLanguage.EN -> "Any Market"
    }
    val marketPh = when (lang) {
        AppLanguage.MR -> "बाजाराचे नाव (उदा. Yawal, Lasalgaon)"
        AppLanguage.HI -> "मंडी का नाम (उदा. Yawal, Lasalgaon)"
        AppLanguage.EN -> "Market name (e.g. Yawal, Lasalgaon)"
    }
    val targetPh = when (lang) {
        AppLanguage.MR -> "लक्ष्य भाव (₹/qtl)"
        AppLanguage.HI -> "लक्ष्य भाव (₹/qtl)"
        AppLanguage.EN -> "Target modal price (₹/qtl)"
    }
    val saveLabel = when (lang) {
        AppLanguage.MR -> "अलर्ट सेव्ह करा"
        AppLanguage.HI -> "अलर्ट सेव करें"
        AppLanguage.EN -> "Save Alert"
    }
    val emptyText = when (lang) {
        AppLanguage.MR -> "अजून कोणताही भाव अलर्ट नाही. वरून नवीन अलर्ट जोडा."
        AppLanguage.HI -> "अभी कोई भाव अलर्ट नहीं है। ऊपर से नया अलर्ट जोड़ें।"
        AppLanguage.EN -> "No price alerts yet. Add one below to track target rates."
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
                    Text(
                        text = subtitle,
                        color = colors.textMuted,
                        fontFamily = fontFamilyFor(lang),
                        fontSize = 12.5.sp,
                        lineHeight = 17.sp,
                    )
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

            // Toggle inline composer button
            if (!showComposer) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(ShivarRadius.pill))
                        .clickable { showComposer = true },
                    shape = RoundedCornerShape(ShivarRadius.pill),
                    color = colors.accentTint,
                    border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.25f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = newAlertLabel,
                            color = colors.accent,
                            fontFamily = fontFamilyFor(lang),
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                        )
                    }
                }
            }

            // Inline Composer
            AnimatedVisibility(visible = showComposer) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(ShivarRadius.card),
                    color = colors.surfaceSubtle,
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
                            Text(
                                text = newAlertLabel,
                                color = colors.text,
                                fontFamily = fontFamilyFor(lang),
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                            )
                            if (alerts.isNotEmpty()) {
                                IconButton(
                                    onClick = { showComposer = false },
                                    modifier = Modifier.size(32.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = strings.close,
                                        tint = colors.textMuted,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }

                        // Crop selector
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CropType.entries.forEach { crop ->
                                val active = crop == draftCrop
                                Surface(
                                    modifier = Modifier
                                        .heightIn(min = 40.dp)
                                        .clip(RoundedCornerShape(ShivarRadius.pill))
                                        .clickable {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            draftCrop = crop
                                        },
                                    shape = RoundedCornerShape(ShivarRadius.pill),
                                    color = if (active) colors.obsidian else colors.surface,
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = strings.cropLabel(crop),
                                            color = if (active) colors.obsidianText else colors.text,
                                            fontFamily = fontFamilyFor(lang),
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                            fontSize = 12.5.sp,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }

                        // Any market switch
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(ShivarRadius.input))
                                .background(colors.surface)
                                .clickable { anyMarket = !anyMarket }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = anyMarketLabel,
                                color = colors.text,
                                fontFamily = fontFamilyFor(lang),
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                            )
                            Switch(
                                checked = anyMarket,
                                onCheckedChange = { anyMarket = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = colors.accent,
                                ),
                            )
                        }

                        AnimatedVisibility(visible = !anyMarket) {
                            OutlinedTextField(
                                value = marketInput,
                                onValueChange = { marketInput = it },
                                singleLine = true,
                                placeholder = {
                                    Text(
                                        text = marketPh,
                                        color = colors.textMuted,
                                        fontFamily = fontFamilyFor(lang),
                                        fontSize = 13.sp,
                                    )
                                },
                                textStyle = TextStyle(
                                    color = colors.text,
                                    fontFamily = fontFamilyFor(lang),
                                    fontSize = 14.sp,
                                ),
                                shape = RoundedCornerShape(ShivarRadius.input),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = colors.surface,
                                    unfocusedContainerColor = colors.surface,
                                    focusedBorderColor = colors.accent,
                                    unfocusedBorderColor = colors.border,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        OutlinedTextField(
                            value = targetInput,
                            onValueChange = { targetInput = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            singleLine = true,
                            placeholder = {
                                Text(
                                    text = targetPh,
                                    color = colors.textMuted,
                                    fontFamily = fontFamilyFor(lang),
                                    fontSize = 13.sp,
                                )
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            textStyle = TextStyle(
                                color = colors.text,
                                fontFamily = LexendFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                fontFeatureSettings = "tnum",
                            ),
                            shape = RoundedCornerShape(ShivarRadius.input),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = colors.surface,
                                unfocusedContainerColor = colors.surface,
                                focusedBorderColor = colors.accent,
                                unfocusedBorderColor = colors.border,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )

                        val parsedTarget = targetInput.toDoubleOrNull()
                        val validMarket = anyMarket || marketInput.trim().isNotEmpty()
                        val canSave = parsedTarget != null && parsedTarget > 0.0 && validMarket

                        Button(
                            onClick = {
                                val tgt = parsedTarget ?: return@Button
                                val mktEn = if (anyMarket) "*" else marketInput.trim()
                                val mktDisp = if (anyMarket) anyMarketLabel else marketInput.trim()
                                onCreateAlert(draftCrop, mktEn, mktDisp, "", tgt)
                                marketInput = ""
                                targetInput = ""
                                showComposer = false
                            },
                            enabled = canSave,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accent,
                                contentColor = Color.White,
                            ),
                            shape = RoundedCornerShape(ShivarRadius.pill),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                        ) {
                            Text(
                                text = saveLabel,
                                fontFamily = fontFamilyFor(lang),
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                            )
                        }
                    }
                }
            }

            if (alerts.isNotEmpty()) {
                HorizontalDivider(color = colors.border, thickness = 1.dp)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    alerts.forEach { alert ->
                        PriceAlertRow(
                            alert = alert,
                            lang = lang,
                            onToggle = { enabled -> onToggleAlert(alert.id, enabled) },
                            onDelete = { onDeleteAlert(alert.id) },
                        )
                    }
                }
            } else {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(ShivarRadius.card),
                    color = colors.surfaceSubtle,
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsNone,
                            contentDescription = null,
                            tint = colors.textMuted,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = emptyText,
                            color = colors.textMuted,
                            fontFamily = fontFamilyFor(lang),
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PriceAlertRow(
    alert: PriceAlert,
    lang: AppLanguage,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit,
) {
    val colors = LocalShivarColors.current
    val strings = AppStrings.forLang(lang)
    val anyMarketLabel = when (lang) {
        AppLanguage.MR -> "सर्व बाजार"
        AppLanguage.HI -> "सभी मंडी"
        AppLanguage.EN -> "Any Market"
    }
    val displayMarket = if (alert.marketEn == "*") anyMarketLabel else alert.marketDisplay.ifBlank { alert.marketEn }
    val hitPrice = alert.lastTriggeredPrice

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(ShivarRadius.card),
        color = colors.surfaceSubtle,
        border = if (hitPrice != null) {
            BorderStroke(1.dp, colors.positive.copy(alpha = 0.35f))
        } else {
            null
        },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 13.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(if (alert.enabled) colors.accentTint else colors.surface),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (alert.enabled) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsNone,
                    contentDescription = null,
                    tint = if (alert.enabled) colors.accent else colors.textMuted,
                    modifier = Modifier.size(19.dp),
                )
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(ShivarRadius.tag))
                            .background(colors.surface)
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = strings.cropLabel(alert.crop),
                            color = colors.accent,
                            fontFamily = fontFamilyFor(lang),
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.5.sp,
                        )
                    }
                    Text(
                        text = displayMarket,
                        color = colors.text,
                        fontFamily = fontFamilyFor(lang),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Text(
                    text = "≥ ${formatInr(alert.targetModalInr)} /qtl",
                    style = TextStyle(
                        fontFamily = LexendFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        fontFeatureSettings = "tnum",
                    ),
                    color = if (alert.enabled) colors.text else colors.textMuted,
                )

                if (hitPrice != null) {
                    val hitText = when (lang) {
                        AppLanguage.MR -> "लक्ष्य पूर्ण · ${formatInr(hitPrice)}"
                        AppLanguage.HI -> "लक्ष्य पूरा · ${formatInr(hitPrice)}"
                        AppLanguage.EN -> "Triggered · ${formatInr(hitPrice)}"
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = colors.positive,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = hitText,
                            color = colors.positive,
                            fontFamily = fontFamilyFor(lang),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                        )
                    }
                }
            }

            Switch(
                checked = alert.enabled,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = colors.accent,
                ),
            )

            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(36.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    tint = colors.textMuted,
                    modifier = Modifier.size(19.dp),
                )
            }
        }
    }
}
