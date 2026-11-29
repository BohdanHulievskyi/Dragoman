package com.iliyabrook.dragoman

import com.iliyabrook.dragoman.ui.utils.LanguageCatalog
import com.iliyabrook.dragoman.ui.utils.SamplePhrases
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class LanguageCatalogTest {

    @Test
    fun codesAreUnique() {
        val codes = LanguageCatalog.all.map { it.code }
        assertEquals(codes.size, codes.distinct().size)
    }

    @Test
    fun exactlySevenVoiceLanguages() {
        assertEquals(7, LanguageCatalog.speechLanguages.size)
        assertTrue(LanguageCatalog.speechLanguages.all { it.speechReady })
        assertEquals(
            listOf("en", "ru", "es", "de", "fr", "zh", "ko").sorted(),
            LanguageCatalog.speechLanguages.map { it.code }.sorted()
        )
    }

    @Test
    fun everyVoiceLanguageHasASample() {
        LanguageCatalog.speechLanguages.forEach { language ->
            val sample = SamplePhrases.inLanguage(language.code)
            assertTrue("Missing sample for ${language.code}", sample.isNotBlank())
        }
    }

    @Test
    fun aliasesNormalize() {
        assertEquals("he", LanguageCatalog.normalize("iw"))
        assertEquals("id", LanguageCatalog.normalize("in"))
        assertEquals("tl", LanguageCatalog.normalize("fil"))
        assertEquals("zh", LanguageCatalog.normalize("zh-Hans"))
    }

    @Test
    fun hebrewUsesMlKitLegacyCode() {
        assertEquals("iw", LanguageCatalog.mlKitCode("he"))
        assertEquals("ru", LanguageCatalog.mlKitCode("ru"))
    }

    @Test
    fun defaultPairForEnglishDevice() {
        val (source, target) = LanguageCatalog.defaultPair(Locale.US)
        assertEquals("en", source)
        assertTrue(target != source)
    }

    @Test
    fun defaultPairForRussianDevice() {
        val (source, target) = LanguageCatalog.defaultPair(Locale("ru", "RU"))
        assertEquals("ru", source)
        assertTrue(target != source)
    }

    @Test
    fun defaultPairForUkrainianDeviceUsesSpeechFallback() {
        val (source, target) = LanguageCatalog.defaultPair(Locale("uk", "UA"))
        assertEquals("en", source)
        assertEquals("uk", target)
    }

    @Test
    fun alternateTargetNeverEqualsSource() {
        LanguageCatalog.all.forEach { language ->
            val target = LanguageCatalog.alternateTarget(language.code, language.code)
            assertTrue(target != language.code)
            assertNotNull(LanguageCatalog.find(target))
        }
    }

    @Test
    fun chineseHasAConcreteTtsLocale() {
        assertEquals(Locale.SIMPLIFIED_CHINESE, LanguageCatalog.ttsLocale("zh"))
    }
}
