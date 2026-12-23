package com.reyad.remind.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class DigitStyleTest {
    @Test
    fun `default is western and unknown keys resolve to western`() {
        assertEquals(DigitStyle.WESTERN, DigitStyle.DEFAULT)
        assertEquals(DigitStyle.WESTERN, DigitStyle.fromStorageKey(null))
        assertEquals(DigitStyle.WESTERN, DigitStyle.fromStorageKey("unknown"))
        assertEquals(DigitStyle.EASTERN_ARABIC, DigitStyle.fromStorageKey("eastern_arabic"))
    }

    @Test
    fun `western leaves digits unchanged`() {
        assertEquals("0123456789", DigitStyle.WESTERN.format("0123456789"))
        assertEquals("05:42 · 1/3", DigitStyle.WESTERN.format("05:42 · 1/3"))
        assertEquals("9", DigitStyle.WESTERN.format(9))
    }

    @Test
    fun `eastern arabic maps ascii digits while preserving punctuation and text`() {
        assertEquals("٠١٢٣٤٥٦٧٨٩", DigitStyle.EASTERN_ARABIC.format("0123456789"))
        assertEquals("٠٥:٤٢ · ١/٣", DigitStyle.EASTERN_ARABIC.format("05:42 · 1/3"))
        assertEquals("٩", DigitStyle.EASTERN_ARABIC.format(9))
        assertEquals("صف ٣ عمود ٧", DigitStyle.EASTERN_ARABIC.format("صف 3 عمود 7"))
    }
}
