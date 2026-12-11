package com.example.visionreader.reader

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions

object ImageTextReader {
    fun readTextFromImage(context: Context, uri: Uri, onDone: (String) -> Unit) {
        val image = try { InputImage.fromFilePath(context, uri) } catch (_: Exception) { onDone(""); return }
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        recognizer.process(image)
            .addOnSuccessListener { onDone(it.text ?: "") }
            .addOnFailureListener { onDone("") }
            .addOnCompleteListener { recognizer.close() }
    }
}
