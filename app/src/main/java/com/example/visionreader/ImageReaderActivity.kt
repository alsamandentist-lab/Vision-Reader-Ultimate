package com.example.visionreader

import android.net.Uri
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.example.visionreader.reader.ImageTextReader

class ImageReaderActivity : AppCompatActivity() {
    private val pick = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri ?: run { finish(); return@registerForActivityResult }
        ImageTextReader.readTextFromImage(this, uri) { ReaderActivity.open(this, it.ifBlank { "لم أجد نصًا واضحًا" }); finish() }
    }
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); pick.launch("image/*") }
}
