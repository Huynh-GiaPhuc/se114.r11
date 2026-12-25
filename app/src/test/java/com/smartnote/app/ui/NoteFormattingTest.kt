package com.smartnote.app.ui

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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

    @Test
    fun convertsMarkdownToAnnotatedStringAndBack() {
        val markdownInput = "Xin chào **bạn**, _nghiêng_ và <u>gạch chân</u>"
        val annotated = markdownToAnnotatedString(markdownInput)
        assertEquals("Xin chào bạn, nghiêng và gạch chân", annotated.text)

        val reconstructed = annotatedStringToMarkdown(annotated)
        assertEquals(markdownInput, reconstructed)
    }

    @Test
    fun togglesInlineStyleForSelectedText() {
        val initialText = "Xin chào các bạn"
        val initialValue = TextFieldValue(initialText, selection = TextRange(9, 16)) // "các bạn"

        val boldValue = toggleInlineStyleForSelection(initialValue, InlineStyle.BOLD)
        val stylesInBold = getStylesFromAnnotatedString(boldValue.annotatedString, 10)
        assertTrue(stylesInBold.contains(InlineStyle.BOLD))

        val markdown = annotatedStringToMarkdown(boldValue.annotatedString)
        assertEquals("Xin chào **các bạn**", markdown)

        val unboldValue = toggleInlineStyleForSelection(boldValue, InlineStyle.BOLD)
        val stylesInUnbold = getStylesFromAnnotatedString(unboldValue.annotatedString, 10)
        assertTrue(stylesInUnbold.isEmpty())
        assertEquals("Xin chào các bạn", annotatedStringToMarkdown(unboldValue.annotatedString))
    }
}

