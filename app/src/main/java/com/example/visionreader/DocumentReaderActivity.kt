package com.example.visionreader

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.example.visionreader.reader.DocTextReader

class DocumentReaderActivity : AppCompatActivity() {
    private val pick = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        uri ?: run { finish(); return@registerForActivityResult }
        try { contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) {}
        DocTextReader.readText(this, uri) { ReaderActivity.open(this, it.ifBlank { "لم أستطع قراءة المستند" }); finish() }
    }
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); pick.launch(arrayOf("*/*")) }
}
