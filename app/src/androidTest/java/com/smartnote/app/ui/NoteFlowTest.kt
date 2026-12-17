package com.smartnote.app.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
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
import androidx.lifecycle.Lifecycle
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

    @Test
    fun editsNoteAndKeepsItAfterDeletingItsCategory() {
        val suffix = System.currentTimeMillis()
        val category = "Danh mục $suffix"
        val title = "Ghi chú $suffix"
        openMenu("Danh mục")
        compose.onNodeWithText("+ Danh mục").performClick()
        compose.onNode(hasSetTextAction()).performTextInput(category)
        compose.onNodeWithText("Lưu", substring = false).performClick()
        waitForText(category)
        compose.onNodeWithText("Quay lại").performClick()

        compose.onNodeWithContentDescription("Tạo ghi chú").performClick()
        compose.onNodeWithText("Tiêu đề").performTextInput(title)
        compose.onNodeWithText("Nội dung Markdown").performTextInput("**Nội dung đậm**")
        compose.onNodeWithText("Xem trước").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Hồng").performScrollTo().performClick()
        compose.onNodeWithText(category).performScrollTo().performClick()
        compose.onNodeWithText("Lưu", substring = false).performClick()
        waitForCard(title)
        openMenu(category)
        waitForCard(title)

        compose.onNode(hasClickAction() and hasText(title)).performClick()
        compose.onNodeWithContentDescription("Sửa ghi chú").performClick()
        val edited = "$title đã sửa"
        compose.onNodeWithText("Tiêu đề").performTextReplacement(edited)
        compose.onNodeWithText("Lưu", substring = false).performClick()
        waitForText(edited)
        compose.onNodeWithContentDescription("Quay lại").performClick()
        openMenu("Chế độ danh sách")
        waitForCard(edited)
        openMenu("Chế độ lưới")
        waitForCard(edited)

        openMenu("Danh mục")
        compose.onAllNodes(hasText("Xóa", substring = false) and hasClickAction())[0].performClick()
        compose.onNodeWithText("Xóa danh mục $category?").assertIsDisplayed()
        compose.onNodeWithText("Xóa", substring = false).performClick()
        waitForText("Chưa có danh mục")
        compose.onNodeWithText("Quay lại").performClick()
        waitForCard(edited)
    }

    @Test
    fun setsChangesAndVerifiesPinAfterReturningToForeground() {
        openMenu("Cài đặt")
        try {
            compose.onNodeWithText("Tối").performClick()
            compose.activityRule.scenario.recreate()
            compose.onNodeWithText("Tối").assertIsSelected()
            compose.onNodeWithText("Sáng").performClick()
            compose.onNodeWithText("Thiết lập PIN").performClick()
            enterPin("PIN mới (4–8 chữ số)", "2468")
            enterPin("Nhập lại PIN mới", "2468")
            compose.onNodeWithText("Lưu PIN").performClick()
            compose.onNodeWithText("Đổi PIN").performClick()
            enterPin("PIN hiện tại", "2468")
            enterPin("PIN mới (4–8 chữ số)", "1357")
            enterPin("Nhập lại PIN mới", "1357")
            compose.onNodeWithText("Lưu PIN").performClick()

            compose.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
            compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
            waitForText("Nhập PIN để mở sổ ghi chú")
            enterPin("PIN", "2468")
            compose.onNodeWithText("Mở khóa").performClick()
            compose.onNodeWithText("PIN không đúng").assertIsDisplayed()
            enterPin("PIN", "1357")
            compose.onNodeWithText("Mở khóa").performClick()
            waitForText("Đổi PIN")
        } finally {
            compose.activityRule.scenario.onActivity { it.security.disableAppLock() }
        }
    }

    private fun enterPin(label: String, pin: String) {
        compose.onNodeWithText(label, substring = false).performTextInput(pin)
    }

    private fun openMenu(item: String) {
        compose.onNodeWithContentDescription("Menu").performClick()
        compose.onNodeWithText(item, substring = false).performClick()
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
