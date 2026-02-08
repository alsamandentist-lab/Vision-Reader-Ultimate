package com.example.visionreader

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import java.util.Locale

class SpeechToTextActivity : AppCompatActivity() {
    private val reqMic = registerForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) startRec() else { Toast.makeText(this, "يلزم إذن المايك", Toast.LENGTH_SHORT).show(); finish() }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            reqMic.launch(Manifest.permission.RECORD_AUDIO)
        } else startRec()
    }

    private fun startRec() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) { Toast.makeText(this, "غير متاح", Toast.LENGTH_SHORT).show(); finish(); return }
        val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
            putExtra(RecognizerIntent.EXTRA_PROMPT, "تحدث الآن...")
        }
        startActivityForResult(i, 2001)
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 2001) {
            val res = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.joinToString("\n").orEmpty()
            ReaderActivity.open(this, if (res.isBlank()) "لم يتم التقاط صوت" else res)
            finish()
        }
    }
}
