package com.shivar.krishimitra.core.voice

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.shivar.krishimitra.core.i18n.AppLanguage
import com.shivar.krishimitra.ui.theme.LocalShivarColors

fun voiceUnavailableMessage(lang: AppLanguage): String = when (lang) {
    AppLanguage.MR -> "या फोनवर व्हॉइस टायपिंग उपलब्ध नाही"
    AppLanguage.HI -> "इस फोन पर वॉइस टाइपिंग उपलब्ध नहीं है"
    AppLanguage.EN -> "Voice typing is unavailable on this device"
}

@Composable
fun rememberVoiceInputLauncher(
    lang: AppLanguage,
    prompt: String,
    onResult: (String) -> Unit,
): () -> Unit {
    val context = LocalContext.current
    val currentOnResult by rememberUpdatedState(onResult)
    val currentLang by rememberUpdatedState(lang)
    val currentPrompt by rememberUpdatedState(prompt)

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull { !it.isNullOrBlank() }
                ?.trim()
            if (!spoken.isNullOrBlank()) {
                currentOnResult(spoken)
            }
        }
    }

    return {
        val tag = currentLang.locale.toLanguageTag()
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, tag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, tag)
            putExtra(RecognizerIntent.EXTRA_PROMPT, currentPrompt)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        val canResolve = runCatching {
            intent.resolveActivity(context.packageManager) != null
        }.getOrDefault(false)
        if (!canResolve) {
            Toast.makeText(context, voiceUnavailableMessage(currentLang), Toast.LENGTH_SHORT).show()
        } else {
            runCatching { launcher.launch(intent) }.onFailure {
                Toast.makeText(context, voiceUnavailableMessage(currentLang), Toast.LENGTH_SHORT).show()
            }
        }
    }
}

@Composable
fun VoiceMicButton(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    tint: Color = LocalShivarColors.current.accent,
) {
    val colors = LocalShivarColors.current
    val haptics = LocalHapticFeedback.current
    Box(
        modifier = modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(colors.accentTint)
            .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.Mic,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(20.dp),
        )
    }
}
