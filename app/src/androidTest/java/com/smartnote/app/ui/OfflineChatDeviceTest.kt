package com.smartnote.app.ui

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.semantics.SemanticsActions
import androidx.test.platform.app.InstrumentationRegistry
import android.os.ParcelFileDescriptor
import org.junit.Rule
import org.junit.Test
import org.junit.Assume.assumeTrue
import android.os.SystemClock
import android.util.Log

class OfflineChatDeviceTest {
    @get:Rule val compose = createEmptyComposeRule()
    private fun SemanticsNodeInteraction.press() = performSemanticsAction(SemanticsActions.OnClick)

    @Test fun askThenInsertWithoutSaving() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val ctx = instrumentation.targetContext
        assumeTrue(ChatModel.ready(ctx))
        val fd = instrumentation.uiAutomation.executeShellCommand(
            "am start -W -n ${ctx.packageName}/com.smartnote.app.MainActivity")
        ParcelFileDescriptor.AutoCloseInputStream(fd).use { it.readBytes() }
        compose.waitUntil(15000) { compose.onAllNodesWithContentDescription("Menu").fetchSemanticsNodes().isNotEmpty() }
        // ExtendedFloatingActionButton hides its animated label from the merged tree.
        val fab = hasClickAction() and hasAnyDescendant(hasText("Tạo ghi chú"))
        val named = compose.onAllNodes(fab, useUnmergedTree = true)
        if (named.fetchSemanticsNodes().isNotEmpty()) named[0].press()
        else {
            val buttons = compose.onAllNodes(hasClickAction())
            val bottom = buttons.fetchSemanticsNodes().withIndex().maxBy { it.value.boundsInRoot.bottom }
            buttons[bottom.index].press()
        }
        compose.onNodeWithText("Chat với AI trên máy").performScrollTo().press()
        val input = hasSetTextAction() and hasAnyAncestor(isDialog())
        compose.onNode(input).performTextInput("Thủ đô Việt Nam là gì?")
        val start = SystemClock.elapsedRealtime()
        compose.onNodeWithText("Gửi").press()
        compose.waitUntil(90000) {
            compose.onAllNodesWithText("Chèn vào cuối ghi chú").fetchSemanticsNodes().isNotEmpty()
        }
        Log.i("SafeNoteBench","Chat UI ms=${SystemClock.elapsedRealtime()-start}")
        compose.onNodeWithText("Hà Nội", substring = true).assertExists()
        compose.onNodeWithText("Chèn vào cuối ghi chú").performScrollTo().press()
        compose.onNode(hasText("Hà Nội", substring = true) and hasSetTextAction()).assertExists()
    }
}
