package com.example.visionreader.reader

import android.content.Context
import android.net.Uri
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import org.apache.poi.xwpf.usermodel.XWPFDocument

object DocTextReader {
    fun readText(context: Context, uri: Uri, onDone: (String) -> Unit) {
        try {
            val type = context.contentResolver.getType(uri).orEmpty().lowercase()
            val u = uri.toString().lowercase()
            val text = when {
                u.endsWith(".pdf") || type.contains("pdf") -> readPdf(context, uri)
                u.endsWith(".docx") || type.contains("word") || type.contains("officedocument") -> readDocx(context, uri)
                else -> readPlain(context, uri)
            }
            onDone(text)
        } catch (_: Exception) { onDone("") }
    }

    private fun readPlain(context: Context, uri: Uri): String =
        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()

    private fun readDocx(context: Context, uri: Uri): String {
        context.contentResolver.openInputStream(uri).use { ins ->
            if (ins == null) return ""
            return XWPFDocument(ins).use { doc ->
                doc.paragraphs.mapNotNull { it.text?.trim() }.filter { it.isNotBlank() }.joinToString("\n")
            }
        }
    }

    private fun readPdf(context: Context, uri: Uri): String {
        PDFBoxResourceLoader.init(context)
        context.contentResolver.openInputStream(uri).use { ins ->
            if (ins == null) return ""
            return PDDocument.load(ins).use { doc ->
                PDFTextStripper().getText(doc).trim()
            }
        }
    }
}
