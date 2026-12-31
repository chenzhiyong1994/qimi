package com.localpasswordmanager.app

import android.content.ClipboardManager
import android.os.SystemClock
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.ViewModelProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File
import local.passwordmanager.vault.VaultRepository
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.runner.RunWith

/** 每例重建专用模拟器的 Debug 合成库。只通过界面输入和提交，库文件仅用于验证。 */
@RunWith(AndroidJUnit4::class)
class InteractionRefinementTest {
    private val compose = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(DedicatedSyntheticDeviceRule(resetVault = true)).around(compose)

    @Test
    fun revealingOneMasterFieldHidesTheOtherAndExpires() {
        input("master_password", S1UiTest.MASTER)
        input("master_confirm", S1UiTest.MASTER)
        fun visible(tag: String) =
            compose.onNodeWithTag(tag).fetchSemanticsNode().config[SemanticsProperties.EditableText].text == S1UiTest.MASTER
        fun hidden(tag: String) =
            compose.onNodeWithTag(tag).fetchSemanticsNode().config[SemanticsProperties.EditableText].text == "•".repeat(S1UiTest.MASTER.length)
        assertTrue(hidden("master_password") && hidden("master_confirm"))
        tap("master_password_reveal")
        assertTrue(visible("master_password") && hidden("master_confirm"))
        tap("master_confirm_reveal")
        assertTrue(hidden("master_password") && visible("master_confirm"))
        compose.mainClock.advanceTimeBy(10_100)
        assertTrue(hidden("master_password") && hidden("master_confirm"))
        assertFalse(vaultFile().exists())
    }

    @Test
    fun mismatchedConfirmationIsReportedAtTheSecondFieldAndClearsOnCorrection() {
        input("master_password", S1UiTest.MASTER)
        input("master_confirm", S1UiTest.MASTER + "x")
        tap("create_vault")
        val error = errorFor("master_confirm").assertIsDisplayed().assertTextContains("两次输入的主密码不一致")
        val fieldBounds = compose.onNodeWithTag("master_confirm").fetchSemanticsNode().boundsInRoot
        val errorBounds = error.fetchSemanticsNode().boundsInRoot
        assertTrue("The warning should be beside the confirmation field.",
            errorBounds.top >= fieldBounds.top && errorBounds.top <= fieldBounds.bottom + fieldBounds.height / 2)
        assertFalse(vaultFile().exists())

        input("master_confirm", S1UiTest.MASTER)
        errorFor("master_confirm").assertDoesNotExist()
        target("master_confirm").performImeAction()
        awaitTag("new_entry")
        assertTrue(vaultFile().isFile)
    }

    @Test
    fun firstInvalidFieldIsIdentifiedAndHiddenOptionalInputsReopenWithoutTruncation() {
        openNewEntry()
        val original = vaultFile().readBytes()
        val fields = listOf(
            Field("entry_title", "名称", 100, "栖".repeat(99) + "🌿"),
            Field("entry_username", "账号", 256, S1UiTest.USERNAME),
            Field("entry_password", "密码", 1024, S1UiTest.RAW_ENTRY_FIXTURE),
            Field("entry_url", "网址", 2048, "https://synthetic.example.test/login"),
            Field("entry_notes", "备注", 10000, "  合成备注\n保留换行与空格  "),
        )
        // 每个字段一次替换，避免逐键输入长文本。所有字段同时超限，逐一纠正以验证顺序。
        for (field in fields) {
            if (field.tag == "entry_url") tap("more_info")
            input(field.tag, "x".repeat(field.limit + 1))
        }
        tap("more_info")
        for (field in fields) {
            if (field.tag == "entry_notes") tap("more_info")
            if (field.tag == "entry_url" || field.tag == "entry_notes") {
                compose.onNodeWithTag(field.tag).assertDoesNotExist()
            }
            tap("save_entry")
            awaitValidationLayout()
            val error = errorFor(field.tag).assertIsDisplayed()
            val invalidInput = compose.onNodeWithTag(field.tag).fetchSemanticsNode()
            val hint = error.fetchSemanticsNode()
            assertTrue("Show the entire input with its error: ${field.tag}, ${invalidInput.boundsInRoot.height} / ${invalidInput.size.height}.",
                invalidInput.boundsInRoot.height >= invalidInput.size.height - 1f)
            assertTrue("Show the entire error: ${field.tag}.", hint.boundsInRoot.height >= hint.size.height - 1f)
            error.assertTextContains(field.label, substring = true)
            error.assertTextContains(field.limit.toString(), substring = true)
            for (other in fields) if (other != field) errorFor(other.tag).assertDoesNotExist()
            val shown = compose.onNodeWithTag(field.tag).fetchSemanticsNode().config[SemanticsProperties.EditableText].text
            val character = if (field.tag == "entry_password") "•" else "x"
            assertTrue("Keep the whole input in ${field.tag}.", shown == character.repeat(field.limit + 1))
            assertArrayEquals("Validation must not write the vault.", original, vaultFile().readBytes())

            input(field.tag, field.corrected)
            errorFor(field.tag).assertDoesNotExist()
        }
        tap("save_entry")
        compose.runOnIdle {
            val state = ViewModelProvider(compose.activity)[VaultViewModel::class.java].ui
            assertTrue("Save must start after correction. Page=${state.page}, field=${state.invalidField}, error=${state.error != null}",
                state.busy || state.page == Page.DETAIL)
        }
        awaitTag("show_password")
        val master = S1UiTest.MASTER.toCharArray()
        try {
            VaultRepository(vaultFile()).unlock(master).use { session ->
                val saved = session.listEntries().single()
                assertTrue("The saved values must preserve Unicode, whitespace and line breaks.",
                    listOf(saved.title, saved.username, saved.password, saved.url, saved.notes) == fields.map { it.corrected })
            }
        } finally {
            master.fill('\u0000')
        }
    }

    @Test
    fun longPasswordScrollsOnlyWhileRevealed() {
        val multiline = (1..8).joinToString("\n") { "Synthetic-Line-$it" }
        openNewEntry()
        input("entry_title", S1UiTest.TITLE)
        input("entry_password", multiline)
        tap("save_entry")
        awaitTag("show_password")
        val reveal = compose.onNodeWithTag("show_password").assertContentDescriptionEquals("显示密码")
        val hint = compose.onNodeWithTag("password_scroll_hint")
        hint.assertDoesNotExist()
        tap("show_password")
        val start = compose.mainClock.currentTime
        reveal.assertContentDescriptionEquals("隐藏密码")
        hint.assertIsDisplayed()
        val value = target("detail_password_text")
        val config = value.fetchSemanticsNode().config
        assertTrue("All eight lines accessible", config[SemanticsProperties.Text].single().text == multiline)
        val range = config[SemanticsProperties.VerticalScrollAxisRange]
        assertTrue(range.maxValue() > 0f && range.value() == 0f)
        // 字体和可用宽度决定换行数。短距离仍须一划到底，超过一屏时每次都必须前进。
        val viewport = value.fetchSemanticsNode().size.height
        do {
            val before = range.value()
            value.performTouchInput { swipeUp() }
            compose.waitForIdle()
            hint.assertIsDisplayed()
            assertTrue("A real swipe must advance the password.", range.value() > before)
            if (range.maxValue() <= viewport * 0.8f) {
                assertTrue("A short overflow must fit in one swipe.", range.value() == range.maxValue())
            }
        } while (range.value() < range.maxValue())
        assertTrue("The last line must be reachable.", range.value() == range.maxValue())
        val elapsed = compose.mainClock.currentTime - start
        assertTrue("The end must be reachable before the reveal expires.", elapsed < 10_000)
        compose.mainClock.advanceTimeBy(10_100 - elapsed)
        hint.assertDoesNotExist()
        reveal.assertContentDescriptionEquals("显示密码")
        compose.onNodeWithContentDescription("密码已隐藏").assertIsDisplayed()
    }

    @Test
    fun saveAndUnsavedNoticeRemainVisibleAboveTheKeyboard() {
        openNewEntry()
        input("entry_title", S1UiTest.TITLE)
        tap("entry_password")
        input("entry_password", S1UiTest.RAW_ENTRY_FIXTURE)
        compose.waitUntil(15_000) { keyboardShown() }
        val save = compose.stableTarget(hasTestTag("save_entry"), requireEnabled = true)
        val button = save.fetchSemanticsNode()
        val note = compose.onNodeWithTag("unsaved_notice").assertIsDisplayed().fetchSemanticsNode()
        assertTrue("The notice must be visible without scrolling.", note.boundsInRoot.height >= note.size.height - 1f)
        assertFalse("The action must stay outside the scrolling fields.",
            generateSequence(button.parent) { it.parent }.any { it.config.contains(SemanticsActions.ScrollBy) })
        assertTrue("The keyboard must still be open when saving.", keyboardShown())
        save.performClick()
        awaitTag("show_password")
        compose.onNodeWithTag("unsaved_notice").assertDoesNotExist()
        compose.onNodeWithContentDescription("密码已隐藏").assertIsDisplayed()
    }

    @Test
    fun bottomSearchAndAddStayUsableWithIme() {
        openNewEntry()
        input("entry_title", S1UiTest.TITLE)
        input("entry_password", S1UiTest.RAW_ENTRY_FIXTURE)
        tap("save_entry")
        awaitTag("show_password")
        val saved = vaultFile().readBytes()
        tap("back")
        tap("search")
        input("search", "合成资料")
        compose.waitUntil(15_000) { keyboardShown() }
        input("search", "不存在的合成资料")
        compose.onNodeWithText("没有匹配的账号").assertIsDisplayed()
        assertTrue("A miss must be visible without closing the keyboard.", keyboardShown())
        input("search", "合成资料")
        compose.onNodeWithText(S1UiTest.TITLE).assertIsDisplayed()
        val search = target("search").assertTextContains("合成资料")
        val add = compose.stableTarget(hasTestTag("new_entry"), requireEnabled = true)
        for (action in listOf(search, add)) {
            val node = action.fetchSemanticsNode()
            assertFalse("Search and add must stay outside the scrolling list.",
                generateSequence(node.parent) { it.parent }.any { it.config.contains(SemanticsActions.ScrollBy) })
        }
        assertTrue("The keyboard must still be open when adding.", keyboardShown())
        add.performClick()
        awaitTag("save_entry")
        tap("back")
        target("search").assertTextContains("合成资料")
        tap("clear_search")
        compose.onNodeWithTag("clear_search").assertDoesNotExist()
        compose.onNodeWithText(S1UiTest.TITLE).assertIsDisplayed()
        assertArrayEquals(saved, vaultFile().readBytes())
    }

    @Test
    fun longPressExplainsCopyWithoutReleasingPassword() {
        openNewEntry()
        input("entry_title", S1UiTest.TITLE)
        input("entry_password", S1UiTest.RAW_ENTRY_FIXTURE)
        tap("save_entry")
        awaitTag("copy_password")
        fun clipId() = compose.runOnIdle {
            compose.activity.getSystemService(ClipboardManager::class.java)
                .primaryClipDescription?.extras?.getString(SensitiveClipboard.CLIP_ID)
        }
        val before = clipId()
        val copy = compose.stableTarget(hasTestTag("copy_password"), requireEnabled = true)
        copy.performTouchInput { longClick(durationMillis = 750) }
        compose.onNodeWithText("复制密码", useUnmergedTree = true).assertIsDisplayed()
        assertTrue("A tooltip must not copy.", before == clipId())
        assertFalse("A tooltip must not report a copy.",
            copy.fetchSemanticsNode().config.contains(SemanticsProperties.StateDescription))
        compose.onNodeWithTag("show_password").assertContentDescriptionEquals("显示密码")
        compose.onNodeWithContentDescription("密码已隐藏").assertIsDisplayed()
    }

    @Test
    fun copyFeedbackFollowsTheLastActionAndExpires() {
        openNewEntry()
        input("entry_title", S1UiTest.TITLE)
        input("entry_username", S1UiTest.USERNAME)
        input("entry_password", S1UiTest.RAW_ENTRY_FIXTURE)
        tap("save_entry")
        awaitTag("copy_username")
        fun assertCopied(expected: String?) {
            for ((tag, label) in listOf("copy_username" to "复制账号", "copy_password" to "复制密码")) {
                val action = compose.onNodeWithTag(tag).assertContentDescriptionEquals(label)
                    .assertHasClickAction().assertIsEnabled().fetchSemanticsNode()
                val state = action.config.getOrNull(SemanticsProperties.StateDescription)
                val expectedState = if (tag == expected) "已复制" else null
                assertTrue("Unexpected feedback on $tag.", state == expectedState)
            }
        }
        assertCopied(null)
        tap("copy_username")
        assertCopied("copy_username")
        compose.mainClock.advanceTimeBy(1_300)
        tap("copy_password")
        assertCopied("copy_password")
        // 已超过第一次复制的 2.5 秒，但第二次反馈应仍可见。
        compose.mainClock.advanceTimeBy(1_300)
        assertCopied("copy_password")
        compose.mainClock.advanceTimeBy(1_300)
        assertCopied(null)
        tap("lock_vault")
        awaitTag("unlock_vault")
    }

    private fun openNewEntry() {
        input("master_password", S1UiTest.MASTER)
        input("master_confirm", S1UiTest.MASTER)
        tap("create_vault")
        awaitTag("new_entry")
        tap("new_entry")
    }

    private fun vaultFile() = File(compose.activity.noBackupFilesDir, "vault/vault.kdbx")
    private fun awaitValidationLayout() {
        // 只观察窗口，不滚动、不手动关闭输入法。真实键盘和布局稳定后再判断是否裁切。
        var since = SystemClock.uptimeMillis()
        compose.waitUntil(120_000) {
            val ready = compose.runOnIdle {
                val root = compose.activity.window.decorView
                val insets = ViewCompat.getRootWindowInsets(root)
                root.hasWindowFocus() && !root.isLayoutRequested &&
                    insets?.isVisible(WindowInsetsCompat.Type.ime()) == false &&
                    insets.getInsets(WindowInsetsCompat.Type.ime()).bottom == 0
            }
            if (!ready) since = SystemClock.uptimeMillis()
            SystemClock.uptimeMillis() - since >= 250
        }
    }

    private fun errorFor(tag: String) = compose.onNodeWithTag("${tag}_error", useUnmergedTree = true)
    private fun awaitTag(tag: String) = compose.waitUntil(120_000) {
        compose.onAllNodesWithTag(tag).fetchSemanticsNodes().size == 1
    }

    private fun input(tag: String, value: String) = target(tag).performTextReplacement(value)
    private fun tap(tag: String) = compose.stableTarget(hasTestTag(tag), requireEnabled = true).performClick()

    private fun target(tag: String): SemanticsNodeInteraction = compose.stableTarget(hasTestTag(tag))

    private fun keyboardShown() = compose.runOnIdle {
        val insets = ViewCompat.getRootWindowInsets(compose.activity.window.decorView)
        insets?.isVisible(WindowInsetsCompat.Type.ime()) == true &&
            insets.getInsets(WindowInsetsCompat.Type.ime()).bottom > 0
    }

    private data class Field(val tag: String, val label: String, val limit: Int, val corrected: String)
}
