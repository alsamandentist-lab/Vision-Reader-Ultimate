package com.example.visionreader.util

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LangUtilTest {
    @Test fun arabicTextDetected() {
        assertTrue(LangUtil.isArabic("مرحبا بالعالم"))
    }

    @Test fun englishTextNotArabic() {
        assertFalse(LangUtil.isArabic("Hello world"))
    }

    @Test fun mixedTextDetected() {
        assertTrue(LangUtil.isArabic("VisionReader قراءة"))
    }

    @Test fun emptyAndWhitespaceNotArabic() {
        assertFalse(LangUtil.isArabic(""))
        assertFalse(LangUtil.isArabic("   "))
    }
}
