package com.smartnote.app.ui

import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.longClick
import androidx.core.content.IntentCompat
import androidx.test.espresso.intent.Intents
import androidx.test.espresso.intent.matcher.IntentMatchers.hasAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.lifecycle.Lifecycle
import com.smartnote.app.MainActivity
import com.smartnote.app.data.local.database.SmartNoteDatabase
import java.io.DataInputStream
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NoteFlowTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun offlineChatControlsFitPortrait() {
        checkOfflineChatLayout(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT, Configuration.ORIENTATION_PORTRAIT)
    }

    @Test
    fun offlineChatControlsFitLandscape() {
        checkOfflineChatLayout(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE, Configuration.ORIENTATION_LANDSCAPE)
    }

    private fun checkOfflineChatLayout(requested: Int, orientation: Int) {
        compose.activityRule.scenario.onActivity { it.requestedOrientation = requested }
        try {
            compose.waitUntil(15_000) {
                runCatching { compose.activity.resources.configuration.orientation == orientation }.getOrDefault(false)
            }
            compose.onNodeWithText("Tạo ghi chú").performClick()
            compose.onNodeWithText("Chat với AI trên máy").performScrollTo().performClick()
            compose.onNodeWithText("Chat ngoại tuyến").assertIsDisplayed()
            compose.onNodeWithText("Đóng").assertIsDisplayed()
            if (ChatModel.ready(compose.activity)) {
                val input = compose.onNode(hasSetTextAction() and hasAnyAncestor(isDialog()))
                input.assertIsDisplayed().performClick().performTextInput("Xin chào")
                compose.onNodeWithText("Gửi").assertIsDisplayed()
                compose.onNodeWithText("Đóng").assertIsDisplayed()
            } else {
                compose.onNodeWithText("Tải mô hình • 614 MB").assertIsDisplayed()
            }
            compose.onNodeWithText("Đóng").performClick()
        } finally {
            compose.activityRule.scenario.onActivity {
                it.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
    }

    @Test
    fun createsPinsSearchesAndRestoresNote() {
        val title = "SafeNote ${System.currentTimeMillis()}"
        compose.onNodeWithText("Tạo ghi chú").performClick()
        compose.onNodeWithText("Tiêu đề").performTextInput(title)
        compose.onNodeWithText("Nội dung ghi chú").performTextInput("Nội dung mẫu")
        compose.onNodeWithText("Màu, danh mục và ghim").performScrollTo().performClick()
        compose.onNodeWithText("Ghim ghi chú").performScrollTo().performClick()
        compose.onNodeWithText("Lưu", substring = false).performClick()
        waitForCard(title)
        val database = compose.activity.getDatabasePath(SmartNoteDatabase.DATABASE_NAME)
        val databaseHeader = ByteArray(16)
        DataInputStream(database.inputStream()).use { it.readFully(databaseHeader) }
        assertNotEquals("SQLite format 3\u0000", databaseHeader.decodeToString())

        val search = compose.onNodeWithContentDescription("Tìm ghi chú")
        search.performTextInput("Không khớp $title")
        waitForText("Không tìm thấy ghi chú")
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
        compose.onNodeWithContentDescription("Quay lại").performClick()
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
        compose.onNodeWithContentDescription("Quay lại").performClick()

        compose.onNodeWithText("Tạo ghi chú").performClick()
        compose.onNodeWithText("Tiêu đề").performTextInput(title)
        compose.onNodeWithText("Nội dung ghi chú").performTextInput("**Nội dung đậm**")
        compose.onNodeWithText("Xem trước").assertDoesNotExist()
        compose.onNodeWithText("Màu, danh mục và ghim").performScrollTo().performClick()
        compose.onNodeWithText("Vàng").performScrollTo().performClick()
        compose.onNodeWithText("Hồng").performScrollTo().performClick()
        compose.onNodeWithText(category).performScrollTo().performClick()
        compose.onNodeWithText("Lưu", substring = false).performClick()
        waitForCard(title)
        compose.onNode(hasText(category) and hasClickAction() and androidx.compose.ui.test.hasAnySibling(hasText("Tất cả"))).performScrollTo().performClick()
        waitForCard(title)

        compose.onNode(hasClickAction() and hasText(title)).performClick()
        compose.onNodeWithContentDescription("Sửa ghi chú").performClick()
        val edited = "$title đã sửa"
        compose.onNode(hasSetTextAction() and hasText(title)).performTextReplacement(edited)
        compose.onNodeWithText("Lưu", substring = false).performClick()
        waitForText(edited)
        val saved = runBlocking { compose.activity.notes.searchNotes(edited).first().single() }
        assertEquals("#FFD6E7", saved.colorHex)
        assertEquals(listOf(category), saved.categories.map { it.name })
        Intents.init()
        try {
            Intents.intending(hasAction(Intent.ACTION_CHOOSER))
                .respondWith(Instrumentation.ActivityResult(Activity.RESULT_CANCELED, null))
            compose.onNodeWithContentDescription("Chia sẻ").performClick()
            val chooser = Intents.getIntents().single { it.action == Intent.ACTION_CHOOSER }
            val shared = requireNotNull(IntentCompat.getParcelableExtra(chooser, Intent.EXTRA_INTENT, Intent::class.java))
            assertEquals(Intent.ACTION_SEND, shared.action)
            assertEquals("text/plain", shared.type)
            assertEquals("$edited\n\nNội dung đậm", shared.getStringExtra(Intent.EXTRA_TEXT))
        } finally {
            Intents.release()
        }
        compose.onNodeWithContentDescription("Quay lại").performClick()
        compose.onNodeWithContentDescription("Chế độ danh sách").performClick()
        waitForCard(edited)
        compose.onNodeWithContentDescription("Chế độ lưới").performClick()
        waitForCard(edited)

        openMenu("Danh mục")
        val renamed = "$category đã đổi tên"
        compose.onNodeWithText("Sửa", substring = false).performClick()
        compose.onNode(hasSetTextAction()).performTextReplacement(renamed)
        compose.onNodeWithText("Lưu", substring = false).performClick()
        waitForText(renamed)
        compose.onNodeWithText("Xóa", substring = false).performClick()
        compose.onNodeWithText("Xóa danh mục $renamed?").assertIsDisplayed()
        compose.onNode(hasText("Xóa", substring = false) and hasAnyAncestor(isDialog())).performClick()
        waitForText("Chưa có danh mục")
        compose.onNodeWithContentDescription("Quay lại").performClick()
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

    @Test
    fun longClickOnNoteShowsMenuAndActions() {
        val title = "SafeNote LongClick ${System.currentTimeMillis()}"
        compose.onNodeWithText("Tạo ghi chú").performClick()
        compose.onNodeWithText("Tiêu đề").performTextInput(title)
        compose.onNodeWithText("Nội dung ghi chú").performTextInput("Nội dung ấn giữ")
        compose.onNodeWithText("Lưu", substring = false).performClick()
        waitForCard(title)

        compose.onNode(hasClickAction() and hasText(title) and !hasSetTextAction()).performTouchInput { longClick() }
        compose.onNodeWithText("Xem ghi chú").assertIsDisplayed()
        compose.onNodeWithText("Chỉnh sửa").assertIsDisplayed()
        compose.onNodeWithText("Ghim").assertIsDisplayed()
        compose.onNodeWithText("Chia sẻ").assertIsDisplayed()
        compose.onNodeWithText("Chuyển vào thùng rác").assertIsDisplayed()

        compose.onNodeWithText("Chỉnh sửa").performClick()
        waitForText("Ghi chú")
        compose.onNodeWithText("Lưu", substring = false).assertIsDisplayed()
    }

    private fun enterPin(label: String, pin: String) {
        compose.onNodeWithText(label, substring = false).performTextInput(pin)
    }

    private fun openMenu(item: String) {
        compose.onNodeWithContentDescription("Menu").performClick()
        compose.onNode(hasText(item, substring = false) and hasClickAction() and hasAnyAncestor(isPopup()))
            .performClick()
    }

    private fun waitForCard(title: String) {
        compose.waitUntil(timeoutMillis = 10_000) {
            compose.onAllNodes(hasClickAction() and hasText(title) and !hasSetTextAction()).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun waitForText(text: String) {
        compose.waitUntil(timeoutMillis = 10_000) {
            compose.onAllNodes(hasText(text, substring = false) and !hasSetTextAction())
                .fetchSemanticsNodes().isNotEmpty()
        }
    }
}
