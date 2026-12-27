package com.marley.kepler.ui

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

class KeplerTtsManager(context: Context) {
    private var ready = false
    private var tts: TextToSpeech? = null

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val res = tts?.setLanguage(Locale.forLanguageTag("pt-BR"))
                ready = res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED
                tts?.setSpeechRate(1.05f)
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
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
                })
            }
        }
    }

    fun speak(rawMarkdown: String) {
        if (!ready) return
        val clean = sanitizeForSpeech(rawMarkdown)
        if (clean.isBlank()) return
        tts?.speak(clean, TextToSpeech.QUEUE_FLUSH, null, UUID.randomUUID().toString())
    }

    fun stop() {
        tts?.stop()
        _isSpeaking.value = false
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        _isSpeaking.value = false
    }

    companion object {
        private val CODE_BLOCK_RE = Regex("```[\\s\\S]*?```")
        private val LINK_RE = Regex("\\[([^\\]]+)]\\(([^)]+)\\)")
        private val URL_RE = Regex("https?://\\S+")
        private val FORMAT_RE = Regex("[*_`#>~]")

        fun sanitizeForSpeech(text: String): String {
            return text
                .replace(CODE_BLOCK_RE, " bloco de código na tela ")
                .replace(LINK_RE, "$1")
                .replace(URL_RE, "")
                .replace(FORMAT_RE, "")
                .replace(Regex("\\s+"), " ")
                .trim()
        }
    }
}
