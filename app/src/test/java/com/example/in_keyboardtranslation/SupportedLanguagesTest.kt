package com.example.in_keyboardtranslation

import com.example.in_keyboardtranslation.data.SupportedLanguages
import com.google.mlkit.nl.translate.TranslateLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SupportedLanguagesTest {
    @Test
    fun allTargetLanguages_containsMajorLanguagesAndNonEmptyMetadata() {
        val all = SupportedLanguages.allTargetLanguages
        assertTrue(all.size >= 50)
        assertTrue(all.any { it.code == TranslateLanguage.ENGLISH })
        assertTrue(all.any { it.code == TranslateLanguage.CHINESE })
        assertTrue(all.any { it.code == TranslateLanguage.SPANISH })
        assertTrue(all.any { it.code == TranslateLanguage.JAPANESE })
        assertTrue(all.all { it.displayName.isNotBlank() && it.nativeName.isNotBlank() })
        assertFalse(all.any { it.code == SupportedLanguages.AUTO_DETECT_CODE })
    }

    @Test
    fun findByCode_resolvesAutoDetectAndKnownLanguages() {
        val auto = SupportedLanguages.findByCode(SupportedLanguages.AUTO_DETECT_CODE)
        assertEquals("Auto-detect", auto.displayName)

        val chinese = SupportedLanguages.findByCode(TranslateLanguage.CHINESE)
        assertEquals("Chinese", chinese.displayName)
        assertEquals("中文", chinese.nativeName)
    }

    @Test
    fun nepali_isSelectableButHasNoOfflinePack() {
        val nepali = SupportedLanguages.findByCode(SupportedLanguages.NEPALI_CODE)
        assertEquals("Nepali", nepali.displayName)
        assertEquals("नेपाली", nepali.nativeName)
        assertTrue(nepali in SupportedLanguages.allTargetLanguages)
        assertFalse(nepali.code in SupportedLanguages.offlineLanguageCodes)
    }
}
