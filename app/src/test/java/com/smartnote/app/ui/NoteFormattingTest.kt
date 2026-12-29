package com.smartnote.app.ui

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

class NoteFormattingTest {
    private fun enter(text: String, at: Int = text.length): TextFieldValue =
        continueList(TextFieldValue(text,TextRange(at)),
            TextFieldValue(text.replaceRange(at,at,"\n"),TextRange(at+1)))

    @Test
    fun continuesNumberedAndDashedLists() {
        assertEquals("1.\n2. ",enter("1.").text)
        assertEquals("  9. Mẫu\n  10. ",enter("  9. Mẫu").text)
        assertEquals("- vật liệu\n- ",enter("- vật liệu").text)
        assertEquals("1. a\n2. b",enter("1. ab",4).text)
        assertEquals(8,enter("1. ab",4).selection.start)
    }

    @Test
    fun exitsEmptyListAndIgnoresOrdinaryText() {
        assertEquals("1. A\n",enter("1. A\n2. ").text)
        assertEquals("- A\n",enter("- A\n- ").text)
        for (text in listOf("1.25","-42","Nội dung","")) assertEquals(text+"\n",enter(text).text)
    }

    @Test
    fun boldTypingDoesNotInsertMarkersEvenDuringVietnameseComposition() {
        var body = StyledBody.read("")
        for (value in listOf("a", "â", "ấ", "ấ\n", "ấ\nb")) {
            val old = androidx.compose.ui.text.input.TextFieldValue(body.text, androidx.compose.ui.text.TextRange(body.text.length))
            val next = androidx.compose.ui.text.input.TextFieldValue(value)
            body = StyledBody(value, body.edit(old,next,1))
            assertEquals(value,body.display().text)
            assertEquals(androidx.compose.ui.text.font.FontWeight.Bold,body.display().spanStyles.first().item.fontWeight)
        }
        assertEquals(body.display(),formatNote(body.encode()))
    }

    @Test
    fun combinedFormattingSurvivesSavingAndOpening() {
        val value = StyledBody("ad normal", "\u0007\u0007"+"\u0000".repeat(7))
        assertEquals(value, StyledBody.read(value.encode()))
        assertEquals("ad normal",formatNote(value.encode()).text)
        assertEquals("ad",StyledBody.read("****_<u>ad</u>_").text)
    }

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

