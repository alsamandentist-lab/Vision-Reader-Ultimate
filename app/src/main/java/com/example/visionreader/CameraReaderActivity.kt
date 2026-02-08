package com.example.visionreader

import android.net.Uri
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import com.example.visionreader.reader.ImageTextReader
import java.io.File

class CameraReaderActivity : AppCompatActivity() {
    private var uri: Uri? = null
    private val take = registerForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val u = uri
        if (!ok || u == null) { finish(); return@registerForActivityResult }
        ImageTextReader.readTextFromImage(this, u) { ReaderActivity.open(this, it.ifBlank { "لم أجد نصًا واضحًا" }); finish() }
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val f = File.createTempFile("vr_", ".jpg", cacheDir)
        uri = FileProvider.getUriForFile(this, "${packageName}.fileprovider", f)
        // TakePicture() requires a non-null Uri. Use a local val to avoid smart-cast issues.
        val u = uri
        if (u == null) {
            finish()
            return
        }
        take.launch(u)
    }
}
