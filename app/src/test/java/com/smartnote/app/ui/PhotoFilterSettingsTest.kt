package com.smartnote.app.ui

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class PhotoFilterSettingsTest {
    @Test
    fun eachFilterStartsAtFullStrengthAndRestoresItsOwnAdjustment() {
        val mono = PhotoFilterSettings().select(PhotoFilter.MONO).adjust(0.35f)
        val warm = mono.select(PhotoFilter.WARM)
        assertEquals(1f, warm.strength, 0f)
        val cool = warm.adjust(0.7f).select(PhotoFilter.COOL)
        assertEquals(1f, cool.strength, 0f)
        val adjusted = cool.adjust(0.15f)
        assertEquals(0.35f, adjusted.select(PhotoFilter.MONO).strength, 0f)
        assertEquals(0.7f, adjusted.select(PhotoFilter.WARM).strength, 0f)
        assertEquals(0.15f, adjusted.select(PhotoFilter.COOL).strength, 0f)
        assertEquals(1f, adjusted.select(PhotoFilter.ORIGINAL).strength, 0f)
    }

    @Test
    fun zeroStrengthProducesOriginalAndAdjustmentsAreClamped() {
        assertArrayEquals(PhotoFilter.ORIGINAL.matrix(1f), PhotoFilter.WARM.matrix(0f), 0.00001f)
        val warm = PhotoFilterSettings().select(PhotoFilter.WARM)
        assertEquals(0f, warm.adjust(-1f).strength, 0f)
        assertEquals(1f, warm.adjust(2f).strength, 0f)
    }
}
