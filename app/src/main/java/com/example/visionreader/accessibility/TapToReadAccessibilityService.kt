package com.example.visionreader.accessibility

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.example.visionreader.ReaderActivity
import com.example.visionreader.tts.TtsManager

class TapToReadAccessibilityService : AccessibilityService() {
    private lateinit var tts: TtsManager

    override fun onCreate() { super.onCreate(); current = this }
    override fun onServiceConnected() { super.onServiceConnected(); if (::tts.isInitialized) tts.shutdown(); tts = TtsManager(this) }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        event ?: return
        if (enabled != true || !::tts.isInitialized || event.isPassword) return
        if (event.eventType == AccessibilityEvent.TYPE_VIEW_CLICKED || event.eventType == AccessibilityEvent.TYPE_VIEW_FOCUSED) {
            val node = event.source ?: return
            val text = try { extractText(node) } finally { node.recycle() }
            if (text.isNotBlank()) tts.speakAuto(text)
        }
    }
    override fun onInterrupt() { if (::tts.isInitialized) tts.stopAll() }

    override fun onDestroy() {
        if (current === this) current = null
        if (::tts.isInitialized) tts.shutdown()
        super.onDestroy()
    }

    private fun readable(node: AccessibilityNodeInfo): Boolean =
        node.isVisibleToUser && !node.isPassword &&
            (android.os.Build.VERSION.SDK_INT < 34 || !node.isAccessibilityDataSensitive)

    private fun extractText(node: AccessibilityNodeInfo): String {
        if (!readable(node)) return ""
        node.text?.toString()?.trim()?.let { if (it.isNotBlank()) return it }
        node.contentDescription?.toString()?.trim()?.let { if (it.isNotBlank()) return it }
        val sb = StringBuilder()
        for (i in 0 until node.childCount) {
            val c = node.getChild(i) ?: continue
            try {
                if (readable(c)) {
                    val t = c.text?.toString()?.trim().orEmpty()
                    if (t.isNotBlank()) sb.append(t).append('\n')
                }
            } finally { c.recycle() }
        }
        return sb.toString().trim()
    }

    private fun collectAll(node: AccessibilityNodeInfo?, out: StringBuilder) {
        node ?: return
        if (!readable(node)) return
        val t = node.text?.toString()?.trim().orEmpty()
        if (t.isNotBlank()) out.append(t).append('\n')
        val cd = node.contentDescription?.toString()?.trim().orEmpty()
        if (cd.isNotBlank() && cd != t) out.append(cd).append('\n')
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            try { collectAll(child, out) } finally { child.recycle() }
        }
    }

    private fun screenText(): String {
        val root = rootInActiveWindow ?: return ""
        val sb = StringBuilder()
        try { collectAll(root, sb) } finally { root.recycle() }
        return sb.toString().replace("\n{2,}".toRegex(), "\n").trim()
    }

    fun readPage() { if (!::tts.isInitialized) return; val t = screenText(); if (t.isNotBlank()) tts.speakLongText(t) else tts.speakAuto("لا يوجد نص") }
    fun pauseResume() { if (!::tts.isInitialized) return; if (!tts.isChunkMode()) { readPage(); return }; if (tts.isPaused()) tts.resume() else tts.pause() }
    fun restart() { if (!::tts.isInitialized) return; if (tts.isChunkMode()) tts.restart() else readPage() }
    fun openBigText() { ReaderActivity.open(this, screenText()) }

    companion object {
        @Volatile var enabled: Boolean? = true
        @Volatile private var current: TapToReadAccessibilityService? = null
        fun get() = current
    }
}
