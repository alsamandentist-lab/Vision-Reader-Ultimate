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
