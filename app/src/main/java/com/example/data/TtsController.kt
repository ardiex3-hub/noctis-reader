package com.example.data

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

data class TtsUiState(
    val isReady: Boolean = false,
    val isAvailable: Boolean = true,
    val isPlaying: Boolean = false,
    val currentIndex: Int = -1,
    val rate: Float = 1.0f,
    val pitch: Float = 1.0f,
    val sleepMinutesLeft: Int = 0,
    val statusMessage: String = ""
)

class TtsController(
    context: Context,
    private val scope: CoroutineScope
) : TextToSpeech.OnInitListener {

    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null
    @Volatile private var isInitializing: Boolean = false
    @Volatile private var queueItems: List<String> = emptyList()
    @Volatile private var activeIndex: Int = 0
    @Volatile private var pendingPlayIndex: Int? = null
    private var sleepJob: Job? = null

    private val _state = MutableStateFlow(TtsUiState())
    val state: StateFlow<TtsUiState> = _state.asStateFlow()

    /**
     * Lazy TTS initialization: avoids binding Google TTS (~40-80MB RAM & 300-800ms cold start)
     * until the user explicitly requests audio narration.
     */
    private fun ensureEngineInitialized() {
        if (tts != null || isInitializing) return
        isInitializing = true
        try {
            tts = TextToSpeech(appContext, this)
        } catch (_: Exception) {
            isInitializing = false
            tts = null
            _state.update {
                it.copy(
                    isReady = false,
                    isAvailable = false,
                    statusMessage = "Mesin Text-to-Speech tidak tersedia di perangkat ini."
                )
            }
        }
    }

    fun hasQueue(): Boolean = queueItems.isNotEmpty()

    override fun onInit(status: Int) {
        isInitializing = false
        if (status == TextToSpeech.SUCCESS) {
            val engine = tts ?: return
            val idLocale = Locale.forLanguageTag("id-ID")
            val result = engine.setLanguage(idLocale)
            val msg = if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                engine.setLanguage(Locale.getDefault())
                "Suara bawaan sistem aktif"
            } else {
                // Select highest-quality natural Indonesian voice when available
                val naturalVoice = engine.voices
                    ?.filter { it.locale.language.equals("id", ignoreCase = true) && !it.isNetworkConnectionRequired }
                    ?.maxByOrNull { it.quality }
                if (naturalVoice != null) engine.voice = naturalVoice
                "Suara natural Bahasa Indonesia aktif"
            }
            engine.setSpeechRate(_state.value.rate)
            engine.setPitch(_state.value.pitch)
            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    val idx = utteranceId?.removePrefix("noctis_")?.toIntOrNull() ?: return
                    _state.update { it.copy(isPlaying = true, currentIndex = idx) }
                }

                override fun onDone(utteranceId: String?) {
                    val finishedIdx = utteranceId?.removePrefix("noctis_")?.toIntOrNull() ?: return
                    val next = finishedIdx + 1
                    val items = queueItems
                    if (_state.value.isPlaying && next < items.size) {
                        activeIndex = next
                        speakCurrent()
                    } else {
                        _state.update { it.copy(isPlaying = false) }
                    }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    _state.update { it.copy(isPlaying = false, statusMessage = "Gagal memutar audio TTS.") }
                }
            })
            _state.update { it.copy(isReady = true, isAvailable = true, statusMessage = msg) }
            val queuedStart = pendingPlayIndex
            if (queuedStart != null && queueItems.isNotEmpty()) {
                pendingPlayIndex = null
                playFrom(queuedStart)
            }
        } else {
            pendingPlayIndex = null
            tts = null
            _state.update {
                it.copy(
                    isReady = false,
                    isAvailable = false,
                    statusMessage = "Mesin Text-to-Speech tidak tersedia di perangkat ini."
                )
            }
        }
    }

    fun setQueue(items: List<String>, startIndex: Int = 0) {
        queueItems = items
        activeIndex = startIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0))
        val queuedStart = pendingPlayIndex
        if (_state.value.isReady && queuedStart != null && items.isNotEmpty()) {
            pendingPlayIndex = null
            playFrom(queuedStart)
        }
    }

    fun playFrom(index: Int) {
        val items = queueItems
        if (!_state.value.isReady || items.isEmpty()) {
            pendingPlayIndex = index.coerceAtLeast(0)
            ensureEngineInitialized()
            return
        }
        pendingPlayIndex = null
        activeIndex = index.coerceIn(0, items.lastIndex)
        _state.update { it.copy(isPlaying = true, currentIndex = activeIndex) }
        speakCurrent()
    }

    fun togglePlayPause() {
        val targetIdx = if (_state.value.currentIndex >= 0) _state.value.currentIndex else activeIndex
        if (!_state.value.isReady) {
            if (queueItems.isNotEmpty()) {
                pendingPlayIndex = targetIdx.coerceAtLeast(0)
                ensureEngineInitialized()
            }
            return
        }
        if (queueItems.isEmpty()) return
        if (_state.value.isPlaying) {
            pause()
        } else {
            playFrom(targetIdx)
        }
    }

    fun pause() {
        pendingPlayIndex = null
        tts?.stop()
        _state.update { it.copy(isPlaying = false) }
    }

    fun clearQueue() {
        pause()
        sleepJob?.cancel()
        queueItems = emptyList()
        activeIndex = 0
        _state.update { it.copy(isPlaying = false, currentIndex = -1, sleepMinutesLeft = 0) }
    }

    fun next() {
        val items = queueItems
        if (items.isEmpty()) return
        playFrom((activeIndex + 1).coerceAtMost(items.lastIndex))
    }

    fun previous() {
        if (queueItems.isEmpty()) return
        playFrom((activeIndex - 1).coerceAtLeast(0))
    }

    fun updateRate(rate: Float) {
        val clamped = rate.coerceIn(0.6f, 1.8f)
        tts?.setSpeechRate(clamped)
        _state.update { it.copy(rate = clamped) }
    }

    fun updatePitch(pitch: Float) {
        val clamped = pitch.coerceIn(0.7f, 1.3f)
        tts?.setPitch(clamped)
        _state.update { it.copy(pitch = clamped) }
    }

    fun setSleepTimer(minutes: Int) {
        sleepJob?.cancel()
        if (minutes <= 0) {
            _state.update { it.copy(sleepMinutesLeft = 0) }
            return
        }
        _state.update { it.copy(sleepMinutesLeft = minutes) }
        sleepJob = scope.launch {
            var remaining = minutes
            while (remaining > 0) {
                delay(60_000L)
                remaining--
                _state.update { it.copy(sleepMinutesLeft = remaining) }
            }
            pause()
        }
    }

    private fun speakCurrent() {
        val engine = tts ?: return
        val text = queueItems.getOrNull(activeIndex)?.take(3900) ?: return
        val params = Bundle()
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, params, "noctis_$activeIndex")
    }

    fun release() {
        pendingPlayIndex = null
        sleepJob?.cancel()
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
