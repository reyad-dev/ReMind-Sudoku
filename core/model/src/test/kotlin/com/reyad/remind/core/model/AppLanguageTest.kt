package com.reyad.remind.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class AppLanguageTest {
    @Test
    fun `stored keys round-trip and unknown keys fall back to Arabic`() {
        AppLanguage.entries.forEach { assertEquals(it, AppLanguage.fromStorageKey(it.storageKey)) }
        assertEquals(AppLanguage.ARABIC, AppLanguage.fromStorageKey(null))
        assertEquals(AppLanguage.ARABIC, AppLanguage.fromStorageKey("fr"))
    }
}
