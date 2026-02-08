package com.example.visionreader.util
object LangUtil {
    fun isArabic(text: String): Boolean = text.any { ch ->
        val c = ch.code
        (c in 0x0600..0x06FF) || (c in 0x0750..0x077F) || (c in 0x08A0..0x08FF)
    }
}
