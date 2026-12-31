package com.smartnote.app.ui

import org.junit.Assert.*
import org.junit.Test

class ChatPromptTest {
    @Test fun usesOnlyMostRecentExchange() {
        val prompt = chatPrompt("", listOf("old" to "secret", "new" to "reply"), "Viết câu hỏi")
        assertFalse(prompt.contains("secret"))
        assertTrue(prompt.contains("reply"))
        assertTrue(prompt.contains("Viết câu hỏi"))
        assertFalse(prompt.contains("Ghi chú tham khảo"))
    }

    @Test fun boundsLongContextButKeepsRequest() {
        val prompt = chatPrompt("a".repeat(1500) + "tail", emptyList(), "Dịch sang tiếng Anh")
        assertFalse(prompt.contains("tail"))
        assertTrue(prompt.contains("Dịch sang tiếng Anh"))
    }
}
