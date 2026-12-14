package com.example.visionreader.tts

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.example.visionreader.util.LangUtil
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

class TtsManager(context: Context) : TextToSpeech.OnInitListener {
    private val appContext = context.applicationContext
    private val ready = AtomicBoolean(false)
    private var pending: Pair<String, Boolean>? = null
    @Volatile private var closed = false
    private var initFailed = false
    private val handler = android.os.Handler(android.os.Looper.getMainLooper())
    private val tts = TextToSpeech(context.applicationContext, this)

    @Volatile private var chunks: List<String> = emptyList()
    @Volatile private var idx = 0
    @Volatile private var paused = false
    @Volatile private var chunkMode = false
    private var activeId: String? = null
    private var sequence = 0L

    override fun onInit(status: Int) { handler.post { finishInit(status) } }

    @Synchronized private fun finishInit(status: Int) {
        if (closed) return
        initFailed = status != TextToSpeech.SUCCESS
        ready.set(status == TextToSpeech.SUCCESS)
        if (ready.get()) {
            tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {}
                override fun onDone(utteranceId: String?) { complete(utteranceId, true) }
                override fun onError(utteranceId: String?) { complete(utteranceId, false) }
            })
            val request = pending
            pending = null
            if (request != null) {
                if (request.second) speakLongText(request.first) else speakAuto(request.first)
            }
        } else pending = null
    }

    @Synchronized fun speakAuto(text: String) {
        if (closed || initFailed) return
        if (!ready.get()) { pending = text to false; return }
        chunkMode = false
        paused = false
        activeId = null
        tts.stop()
        if (!setLocale(text)) return
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "u_${System.currentTimeMillis()}")
    }

    @Synchronized fun speakLongText(text: String) {
        if (closed || initFailed) return
        if (!ready.get()) { pending = text to true; return }
        activeId = null
        chunks = split(text, 280)
        idx = 0
        paused = false
        chunkMode = true
        tts.stop()
        speakNext()
    }

    @Synchronized fun pause() { if (!ready.get()) return; paused = true; activeId = null; tts.stop() }
    @Synchronized fun resume() { if (!ready.get() || !chunkMode || !paused) return; paused = false; speakNext() }
    @Synchronized fun restart() { if (!ready.get() || !chunkMode) return; idx = 0; paused = false; activeId = null; tts.stop(); speakNext() }
    @Synchronized fun stopAll() { pending = null; if (!ready.get()) return; paused = false; chunkMode = false; activeId = null; tts.stop() }

    fun isPaused() = paused
    fun isChunkMode() = chunkMode

    private fun speakNext() {
        if (!ready.get() || paused) return
        if (idx >= chunks.size) { chunkMode = false; return }
        val part = chunks[idx].trim()
        if (part.isBlank()) { idx += 1; speakNext(); return }
        if (!setLocale(part)) { paused = true; return }
        val id = "c_${++sequence}"
        activeId = id
        if (tts.speak(part, TextToSpeech.QUEUE_FLUSH, null, id) == TextToSpeech.ERROR) {
            activeId = null
            paused = true
        }
    }

    @Synchronized private fun complete(id: String?, success: Boolean) {
        if (id == null || id != activeId || !chunkMode || paused) return
        activeId = null
        if (!success) { paused = true; return }
        idx += 1
        speakNext()
    }

    private fun setLocale(text: String): Boolean {
        val prefs = appContext.getSharedPreferences("reader_voice", Context.MODE_PRIVATE)
        val language = prefs.getString("language", "auto")
        val locale = when (language) {
            "ar" -> Locale("ar")
            "en" -> Locale.US
            else -> if (LangUtil.isArabic(text)) Locale("ar") else Locale.US
        }
        tts.setSpeechRate(prefs.getFloat("rate", 1f).coerceIn(0.5f, 2f))
        tts.setPitch(prefs.getFloat("pitch", 1f).coerceIn(0.5f, 2f))
        val localVoices = tts.voices.orEmpty().filter {
            it.locale.language == locale.language &&
                !it.isNetworkConnectionRequired &&
                !it.features.orEmpty().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED)
        }.sortedWith(compareByDescending<android.speech.tts.Voice> { it.locale == locale }
            .thenByDescending { it.quality }.thenBy { it.name })
        val preferred = prefs.getString("voice_${locale.language}", null)
        val orderedVoices = localVoices.sortedByDescending { it.name == preferred }
        for (voice in orderedVoices) {
            if (tts.setVoice(voice) == TextToSpeech.SUCCESS) return true
        }
        // Never send screen or document text to a network-dependent voice.
        handler.post {
            if (!closed) android.widget.Toast.makeText(appContext,
                if (locale.language == "ar") "ثبّت صوتاً عربياً محلياً من إعدادات تحويل النص إلى كلام"
                else "Install an offline English text-to-speech voice",
                android.widget.Toast.LENGTH_LONG).show()
        }
        return false
    }

    private fun split(text: String, maxLen: Int): List<String> {
        val cleaned = text.replace("\u00A0", " ").replace("\\s+".toRegex(), " ").trim()
        if (cleaned.length <= maxLen) return listOf(cleaned)
        val out = mutableListOf<String>()
        var start = 0
        while (start < cleaned.length) {
            val end = (start + maxLen).coerceAtMost(cleaned.length)
            var cut = end
            val window = cleaned.substring(start, end)
            val lastBreak = window.lastIndexOfAny(charArrayOf('.', '؟', '?', '!', '،', ',', ';', '؛', ' '))
            if (lastBreak > maxLen * 0.5) cut = start + lastBreak + 1
            out.add(cleaned.substring(start, cut))
            start = cut
        }
        return out
    }

    @Synchronized fun shutdown() { closed = true; pending = null; activeId = null; ready.set(false); chunkMode = false; try { tts.shutdown() } catch (_: Exception) {} }
}
