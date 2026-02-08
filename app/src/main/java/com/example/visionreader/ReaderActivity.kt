package com.example.visionreader

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.visionreader.databinding.ActivityReaderBinding
import com.example.visionreader.tts.TtsManager
import java.net.URLEncoder

class ReaderActivity : AppCompatActivity() {
    private lateinit var b: ActivityReaderBinding
    private lateinit var tts: TtsManager
    private var size = 22f
    private var text = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityReaderBinding.inflate(layoutInflater)
        setContentView(b.root)
        tts = TtsManager(this)

        text = intent.getStringExtra(EXTRA_TEXT).orEmpty()
        b.tvText.text = text

        b.btnPlus.setOnClickListener { size += 2; b.tvText.textSize = size }
        b.btnMinus.setOnClickListener { size = (size-2).coerceAtLeast(14f); b.tvText.textSize = size }
        b.btnSpeak.setOnClickListener { if (text.isBlank()) Toast.makeText(this, "لا يوجد نص", Toast.LENGTH_SHORT).show() else tts.speakLongText(text) }
        b.btnStop.setOnClickListener { tts.stopAll() }

        b.btnSearch.setOnClickListener {
            val q = URLEncoder.encode(text.take(200), "UTF-8")
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=$q")))
        }
    }

    override fun onDestroy() { super.onDestroy(); tts.shutdown() }

    companion object {
        const val EXTRA_TEXT = "extra_text"
        fun open(context: android.content.Context, text: String) {
            val i = Intent(context, ReaderActivity::class.java)
            i.putExtra(EXTRA_TEXT, text)
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(i)
        }
    }
}
