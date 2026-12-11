package com.example.visionreader

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.appcompat.app.AppCompatActivity
import com.example.visionreader.databinding.ActivityMainBinding
import com.example.visionreader.overlay.FloatingWidgetService
import com.example.visionreader.tts.TtsManager

class MainActivity : AppCompatActivity() {
    private lateinit var b: ActivityMainBinding
    private lateinit var tts: TtsManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityMainBinding.inflate(layoutInflater)
        setContentView(b.root)
        tts = TtsManager(this)

        val panel = (b.root as android.widget.ScrollView).getChildAt(0) as android.widget.LinearLayout
        fun tile(label: String, symbol: String, action: () -> Unit): android.widget.Button {
            return android.widget.Button(this).apply {
                text = "$symbol\n$label"
                textSize = 18f
                isAllCaps = false
                setTextColor(android.graphics.Color.WHITE)
                minHeight = (112 * resources.displayMetrics.density).toInt()
                backgroundTintList = android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#203B53"))
                setOnClickListener { action() }
            }
        }
        fun launch(type: Class<*>) = startActivity(Intent(this, type))
        fun notice(message: String) {
            android.widget.Toast.makeText(this, message, android.widget.Toast.LENGTH_LONG).show()
            tts.speakAuto(message)
        }
        val tools = listOf<Pair<String, () -> Unit>>(
            "قراءة الشاشة" to { b.btnOverlay.performClick() },
            "الكاميرا الذكية" to { launch(CameraReaderActivity::class.java) },
            "قراءة الصور" to { launch(ImageReaderActivity::class.java) },
            "المستندات" to { launch(DocumentReaderActivity::class.java) },
            "المكبر الذكي" to { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) },
            "المساعد الذكي — قريباً" to { notice("المساعد الذكي قيد التطوير") },
            "تحويل الكلام إلى نص" to { launch(SpeechToTextActivity::class.java) },
            "الإعدادات" to { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        )
        val symbols = listOf("▤", "◉", "▧", "▣", "⊕", "✦", "♪", "⚙")
        val columns = if (resources.configuration.fontScale >= 1.6f) 1 else 2
        val dp = resources.displayMetrics.density
        tools.chunked(columns).forEachIndexed { rowIndex, items ->
            val row = android.widget.LinearLayout(this).apply { orientation = android.widget.LinearLayout.HORIZONTAL }
            items.forEachIndexed { index, item ->
                val button = tile(item.first, symbols[rowIndex * columns + index], item.second)
                row.addView(button, android.widget.LinearLayout.LayoutParams(0, -2, 1f).apply {
                    setMargins((4*dp).toInt(), (4*dp).toInt(), (4*dp).toInt(), (4*dp).toInt())
                })
            }
            panel.addView(row, android.widget.LinearLayout.LayoutParams(-1, -2))
        }
        b.btnOverlayPerm.setOnClickListener {
            val i = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)
            i.data = Uri.parse("package:$packageName")
            startActivity(i)
        }
        b.btnAccessibility.setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        b.btnOverlay.setOnClickListener {
            if (!Settings.canDrawOverlays(this)) {
                tts.speakAuto("فعّل صلاحية الظهور فوق التطبيقات")
                val i = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)
                i.data = Uri.parse("package:$packageName")
                startActivity(i)
                return@setOnClickListener
            }
            startService(Intent(this, FloatingWidgetService::class.java))
            tts.speakAuto("تم تشغيل الفقاعة")
        }
    }
    override fun onDestroy() { super.onDestroy(); tts.shutdown() }
}
