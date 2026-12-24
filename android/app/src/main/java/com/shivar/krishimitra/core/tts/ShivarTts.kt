package com.shivar.krishimitra.core.tts

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.shivar.krishimitra.core.i18n.AppLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

class ShivarTts(context: Context) : TextToSpeech.OnInitListener {
    private val appContext = context.applicationContext
    private var engine: TextToSpeech? = TextToSpeech(appContext, this)
    private var isReady = false
    private var pendingSpeak: Pair<String, AppLanguage>? = null

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    override fun onInit(status: Int) {
        if (status != TextToSpeech.SUCCESS) {
            isReady = false
            return
        }
        isReady = true
        engine?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                _isSpeaking.value = true
            }

            override fun onDone(utteranceId: String?) {
                _isSpeaking.value = false
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                _isSpeaking.value = false
            }

            override fun onStop(utteranceId: String?, interrupted: Boolean) {
                _isSpeaking.value = false
            }
        })
        pendingSpeak?.let { (text, lang) ->
            pendingSpeak = null
            speakInternal(text, lang)
        }
    }

    fun speak(text: String, lang: AppLanguage) {
        if (text.isBlank()) return
        if (!isReady) {
            pendingSpeak = text to lang
            return
        }
        speakInternal(text, lang)
    }

    private fun speakInternal(text: String, lang: AppLanguage) {
        val tts = engine ?: return
        tts.stop()
        val langRes = tts.setLanguage(lang.locale)
        if (langRes == TextToSpeech.LANG_MISSING_DATA || langRes == TextToSpeech.LANG_NOT_SUPPORTED) {
            // Fall back to Indian Hindi or English if Marathi voice pack isn't installed
            val fallback = if (lang == AppLanguage.MR) AppLanguage.HI.locale else AppLanguage.EN.locale
            tts.setLanguage(fallback)
        }
        tts.setSpeechRate(0.92f)
        val utteranceId = UUID.randomUUID().toString()
        _isSpeaking.value = true
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
    }

    fun stop() {
        pendingSpeak = null
        engine?.stop()
        _isSpeaking.value = false
    }

    fun shutdown() {
        pendingSpeak = null
        _isSpeaking.value = false
        engine?.stop()
        engine?.shutdown()
        engine = null
        isReady = false
    }
}
