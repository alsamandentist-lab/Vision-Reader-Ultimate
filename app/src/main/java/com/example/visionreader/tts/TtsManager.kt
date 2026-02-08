package com.example.visionreader.tts

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.example.visionreader.util.LangUtil
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

class TtsManager(context: Context) : TextToSpeech.OnInitListener {
    private val tts = TextToSpeech(context.applicationContext, this)
    private val ready = AtomicBoolean(false)

    @Volatile private var chunks: List<String> = emptyList()
    @Volatile private var idx = 0
    @Volatile private var paused = false
    @Volatile private var chunkMode = false

    override fun onInit(status: Int) {
        ready.set(status == TextToSpeech.SUCCESS)
        if (ready.get()) {
            tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {}
                override fun onDone(utteranceId: String?) { if (chunkMode && !paused) speakNext() }
                override fun onError(utteranceId: String?) { if (chunkMode && !paused) speakNext() }
            })
        }
    }

    fun speakAuto(text: String) {
        if (!ready.get()) return
        setLocale(text)
        chunkMode = false
        paused = false
        tts.stop()
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "u_${System.currentTimeMillis()}")
    }

    fun speakLongText(text: String) {
        if (!ready.get()) return
        setLocale(text)
        chunks = split(text, 280)
        idx = 0
        paused = false
        chunkMode = true
        tts.stop()
        speakNext()
    }

    fun pause() { if (!ready.get()) return; paused = true; tts.stop() }
    fun resume() { if (!ready.get() || !chunkMode || !paused) return; paused = false; speakNext() }
    fun restart() { if (!ready.get() || !chunkMode) return; idx = 0; paused = false; tts.stop(); speakNext() }
    fun stopAll() { if (!ready.get()) return; paused = false; chunkMode = false; tts.stop() }

    fun isPaused() = paused
    fun isChunkMode() = chunkMode

    private fun speakNext() {
        if (!ready.get() || paused) return
        if (idx >= chunks.size) { chunkMode = false; return }
        val part = chunks[idx].trim(); idx += 1
        if (part.isBlank()) { speakNext(); return }
        tts.speak(part, TextToSpeech.QUEUE_FLUSH, null, "c_${idx}_${System.currentTimeMillis()}")
    }

    private fun setLocale(text: String) {
        tts.language = if (LangUtil.isArabic(text)) Locale("ar") else Locale.US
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

    fun shutdown() { try { tts.shutdown() } catch (_: Exception) {} }
}
