package io.aronyok.aroneyes

import java.util.Locale
import org.junit.Assert.*
import org.junit.Test

class LanguageTest {
    @Test fun distinctChoices() {
        assertEquals(65,supported.size)
        assertEquals(65,supported.map { it.tag }.distinct().size)
        assertEquals(65,supported.map { it.ocr }.distinct().size)
    }
    @Test fun regionalVariants() {
        assertEquals("zh-Hant",resolveLanguage(Locale.TAIWAN).tag)
        assertEquals("zh-Hans",resolveLanguage(Locale.CHINA).tag)
        assertEquals("pt",resolveLanguage(Locale.forLanguageTag("pt-BR")).tag)
        assertEquals("en",resolveLanguage(Locale.forLanguageTag("und")).tag)
    }
    @Test fun nativeAndEnglishNames() {
        val bengali=supported.single { it.tag=="bn" }
        assertTrue(bengali.matches("বাংলা"))
        assertTrue(bengali.matches("Bengali"))
        assertTrue(bengali.matches("BEN"))
        assertFalse(bengali.matches("Korean"))
    }
    @Test fun handlesRtlLocaleAliases() {
        assertEquals("he",resolveLanguage(Locale.forLanguageTag("iw-IL")).tag)
        assertEquals("ar",resolveLanguage(Locale.forLanguageTag("ar-EG")).tag)
        assertEquals("ur",resolveLanguage(Locale.forLanguageTag("ur-PK")).tag)
    }
}
