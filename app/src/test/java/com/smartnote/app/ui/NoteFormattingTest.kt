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

    @Test
    fun formatsAdvancedRichTextAndChecklists() {
        val input = "- [ ] Việc 1\n- [x] Việc 2\n- Điểm\n1. Bước 1\n<u>gạch chân</u> và ~~gạch ngang~~"
        val result = formatNote(input)
        assertEquals("☐ Việc 1\n☑ Việc 2\n• Điểm\n1. Bước 1\ngạch chân và gạch ngang", result.text)

        val progress = calculateChecklistProgress(input)
        assertEquals(2, progress.total)
        assertEquals(1, progress.completed)
        assertEquals(0.5f, progress.percentage)
    }
}
