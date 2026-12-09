package com.smartnote.app.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.smartnote.app.MainActivity
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NoteFlowTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun createsPinsSearchesAndRestoresNote() {
        val title = "SafeNote ${System.currentTimeMillis()}"
        compose.onNodeWithContentDescription("Tạo ghi chú").performClick()
        compose.onNodeWithText("Tiêu đề").performTextInput(title)
        compose.onNodeWithText("Nội dung Markdown").performTextInput("Nội dung mẫu")
        compose.onNodeWithText("Ghim ghi chú").performScrollTo().performClick()
        compose.onNodeWithText("Lưu", substring = false).performClick()
        waitForCard(title)

        val search = compose.onNodeWithContentDescription("Tìm ghi chú")
        search.performTextInput("Không khớp $title")
        waitForText("Chưa có ghi chú phù hợp")
        search.performTextReplacement(title)
        waitForCard(title)
        compose.onNode(hasClickAction() and hasText(title) and !hasSetTextAction()).performClick()
        compose.onNodeWithContentDescription("Bỏ ghim").assertIsDisplayed()
        compose.onNodeWithContentDescription("Chuyển vào thùng rác").performClick()
        compose.onNodeWithText("Chuyển", substring = false).performClick()
        compose.waitUntil(timeoutMillis = 10_000) {
            compose.onAllNodesWithText("Chưa có ghi chú phù hợp").fetchSemanticsNodes().isNotEmpty()
        }

        compose.onNodeWithContentDescription("Menu").performClick()
        compose.onNodeWithText("Thùng rác").performClick()
        waitForText(title)
        compose.onNodeWithContentDescription("Khôi phục ghi chú $title").performClick()
        compose.waitUntil(timeoutMillis = 10_000) {
            compose.onAllNodesWithText(title).fetchSemanticsNodes().isEmpty()
        }
        compose.onNodeWithText("Quay lại").performClick()
        waitForCard(title)
    }

    private fun waitForCard(title: String) {
        compose.waitUntil(timeoutMillis = 10_000) {
            compose.onAllNodes(hasClickAction() and hasText(title) and !hasSetTextAction()).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun waitForText(text: String) {
        compose.waitUntil(timeoutMillis = 10_000) {
            compose.onAllNodesWithText(text, substring = false).fetchSemanticsNodes().isNotEmpty()
        }
    }
}
