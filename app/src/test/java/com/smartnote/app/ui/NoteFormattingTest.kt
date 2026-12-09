package com.smartnote.app.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class NoteFormattingTest {
    @Test
    fun formatsSupportedMarkupAndPreservesUnfinishedMarkers() {
        val result = formatNote("Mở **đậm**, _nghiêng_, `code`\n**chưa đóng")
        assertEquals("Mở đậm, nghiêng, code\n**chưa đóng", result.text)
        assertEquals(listOf(3 to 6, 8 to 15, 17 to 21), result.spanStyles.map { it.start to it.end })
    }
}
