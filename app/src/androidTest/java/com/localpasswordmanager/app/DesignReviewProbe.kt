package com.localpasswordmanager.app

import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.view.WindowManager
import android.view.inputmethod.InputMethodManager
import android.view.inspector.WindowInspector
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertContentDescriptionContains
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.ViewModelProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import local.passwordmanager.vault.EntryInput
import local.passwordmanager.vault.VaultEntry
import local.passwordmanager.vault.VaultRepository
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith

/**
 * 独立视觉验收。专用回归 AVD 上，designReviewFixture=1 重建合成库，
 * designReviewFixture=existing 只读复查六条已知记录。缺少明确模式时拒绝执行。
 * 只绘制本应用的安全窗口。截图前验证已知夹具和密码遮罩，不调用系统截图或改变安全标志。
 */
@RunWith(AndroidJUnit4::class)
class DesignReviewProbe {
    private val compose = createAndroidComposeRule<MainActivity>()
    private val fixtureMode = InstrumentationRegistry.getArguments().getString("designReviewFixture")
    private val rebuild = fixtureMode == "1"
    private val reviewDevice = object : ExternalResource() {
        override fun before() {
            check(rebuild || fixtureMode == "existing") { "Specify designReviewFixture=1 or existing." }
            check(InstrumentationRegistry.getInstrumentation().targetContext.packageName == "com.localpasswordmanager.app.dev")
            val avd = shell("getprop ro.boot.qemu.avd_name").ifEmpty { shell("getprop ro.kernel.qemu.avd_name") }
            check(avd in setOf("qimi_design_review", "local_password_manager_ui_regression")) {
                "Select the dedicated design review or UI regression emulator."
            }
        }
    }

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(reviewDevice)
        .around(DedicatedSyntheticDeviceRule(resetVault = rebuild)).around(compose)

    @Test fun light() = review(dark = false)
    @Test fun darkLarge() = review(dark = true)

    private fun review(dark: Boolean) {
        val file = File(compose.activity.noBackupFilesDir, "vault/vault.kdbx")
        // 只读模式先校验全部五字段，再改变显示设置。未知、缺失或部分夹具都不自动重建。
        val original = if (rebuild) null else verifyFile(file, FIXTURES)
        withLayout(dark) { inspect(dark, file, original) }
    }

    private fun inspect(dark: Boolean, file: File, original: ByteArray?) {
        val prefix = if (dark) "dark-large" else "light"
        val vault = compose.runOnIdle { ViewModelProvider(compose.activity)[VaultViewModel::class.java] }
        var verified = original
        fun frame(name: String, page: Page, sheet: Boolean = false) {
            settle()
            check(verified?.contentEquals(file.readBytes()) ?: !file.exists())
            verifyScreen(page, sheet)
            drawWindows("${prefix}-${name}", sheet)
        }

        if (rebuild) {
            awaitTag("create_vault")
            frame("create", Page.AUTH)
            compose.onNodeWithTag("master_password").performTextReplacement(S1UiTest.MASTER)
            compose.onNodeWithTag("master_confirm").performTextReplacement(S1UiTest.MASTER)
            settle()
            tap("create_vault")
            awaitTag("new_entry")
            verified = verifyFile(file, emptyList())
            frame("empty", Page.LIST)
            tap("new_entry")
            frame("add", Page.ADD)
            tap("back")
            awaitTag("new_entry")

            // 批量布置夹具沿用生产 ViewModel 和真实保存流程，不模拟页面或跳过磁盘提交。
            for (entry in FIXTURES) {
                compose.runOnIdle { vault.add(); vault.save(entry) }
                compose.waitUntil(TIMEOUT) { compose.runOnIdle { !vault.ui.busy } }
                compose.runOnIdle {
                    check(vault.ui.page == Page.DETAIL && vault.ui.selected?.fields() == entry)
                    vault.list()
                }
            }
            verified = verifyFile(file, FIXTURES)
        }
        val baseline = checkNotNull(verified)
        try {
            if (rebuild) tap("lock_vault")
            awaitTag("unlock_vault")
            frame("unlock", Page.AUTH)
            tap("unlock_synthetic_vault")
            awaitTag("new_entry")
            frame("list", Page.LIST)
            val (firstId, firstTitle) = compose.runOnIdle {
                check(vault.ui.entries.map { it.fields() }.toSet() == FIXTURES.toSet())
                vault.ui.entries.first().let { it.id to it.title }
            }
            tap("entry_row_$firstId")
            frame("detail", Page.DETAIL)
            if (dark) reveal("copy_password")
            tap("edit_entry", "编辑")
            frame("edit", Page.EDIT)
            tap("open_password_generator")
            awaitTag("generator_candidate")
            frame("generator", Page.EDIT, sheet = true)
            tap("generator_advanced")
            tap("generator_regenerate")
            awaitTag("generator_candidate")
            frame("advanced", Page.EDIT, sheet = true)
            reveal("type_SYMBOLS")
            frame("advanced-types", Page.EDIT, sheet = true)
            tap("generator_close")
            if (dark) reveal("save_entry")
            tap("back")
            awaitTag("show_password")
            tap("back")
            awaitTag("search")
            val config = compose.runOnIdle { Configuration(compose.activity.resources.configuration) }
            if (dark && config.screenWidthDp <= 330 && config.screenHeightDp <= 680) {
                settle()
                val last = compose.runOnIdle { vault.ui.entries.last().id }
                val lastRow = compose.onNodeWithTag("entry_row_$last")
                val dock = listOf("search", "new_entry").associateWith {
                    compose.onNodeWithTag(it).assertIsDisplayed().fetchSemanticsNode().positionOnScreen
                }
                fun checkDock() {
                    val row = lastRow.assertIsDisplayed().fetchSemanticsNode()
                    for ((tag, start) in dock) {
                        val current = compose.onNodeWithTag(tag).assertIsDisplayed().fetchSemanticsNode().positionOnScreen
                        check((current - start).getDistance() < 2f) { "$tag moved with the list." }
                        check(current.y >= row.positionOnScreen.y + row.size.height - 1f) { "$tag covers the last row." }
                    }
                }
                scrollListToBottom()
                frame("scrolled", Page.LIST)
                checkDock()
                val top = lastRow.fetchSemanticsNode().positionOnScreen.y
                openAndCancelNewEntry()
                checkDock()
                check(kotlin.math.abs(lastRow.fetchSemanticsNode().positionOnScreen.y - top) < 2)

                // 先匹配全部六条，排除仅因剩下一条、列表变短而自动回顶的假阳性。
                val search = compose.onNodeWithTag("search")
                search.performTextReplacement("@example.com")
                settle()
                compose.runOnIdle {
                    check(vault.ui.query == "@example.com" && vault.ui.entries.size == FIXTURES.size)
                    check(vault.ui.entries.first().id == firstId)
                }
                val firstRow = compose.onNodeWithTag("entry_row_$firstId").assertIsDisplayed().fetchSemanticsNode()
                check(firstRow.boundsInRoot.height >= firstRow.size.height - 1f)
                search.performTextReplacement(firstTitle)
                settle()
                compose.runOnIdle { check(vault.ui.entries.single().id == firstId) }
                compose.onNodeWithTag("entry_row_$firstId").assertIsDisplayed()
            }
            compose.onNodeWithTag("search").performTextReplacement(NO_MATCH)
            compose.runOnIdle { check(vault.ui.query == NO_MATCH && vault.ui.entries.isEmpty()) }
            frame("no-results", Page.LIST)
            openAndCancelNewEntry()
            compose.onNodeWithTag("search").assertTextContains(NO_MATCH)
            compose.runOnIdle { check(vault.ui.query == NO_MATCH && vault.ui.entries.isEmpty()) }
            tap("clear_search", "清空搜索")
            compose.runOnIdle { check(vault.ui.query.isEmpty() && vault.ui.entries.size == FIXTURES.size) }
            tap("open_help", "帮助")
            awaitTag("help_title")
            frame("help", Page.HELP)
            tap("back", "返回")
            awaitTag("search")
            tap("lock_vault", "锁定")
            awaitTag("unlock_vault")
        } finally {
            check(baseline.contentEquals(file.readBytes())) { "Read-only review must preserve the verified vault." }
        }
    }

    private fun openAndCancelNewEntry() {
        tap("new_entry")
        awaitTag("save_entry")
        tap("back")
        awaitTag("new_entry")
        settle()
    }

    private fun scrollListToBottom() {
        val list = compose.onNodeWithTag("vault_list").assertIsDisplayed()
        val range = list.fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange]
        check(range.value() < range.maxValue()) { "Use a shorter viewport so the six review entries overflow." }
        do {
            val start = range.value()
            list.performTouchInput { swipeUp() }
            compose.waitForIdle()
            check(range.value() > start) { "A real swipe must advance the list." }
        } while (range.value() < range.maxValue())
    }

    private fun VaultEntry.fields() = EntryInput(title, username, password, url, notes)

    private fun verifyFile(file: File, expected: List<EntryInput>): ByteArray {
        check(file.isFile) { "Expected a complete synthetic vault." }
        val original = file.readBytes()
        val master = S1UiTest.MASTER.toCharArray()
        try {
            VaultRepository(file).unlock(master).use { session ->
                val actual = session.listEntries().map { it.fields() }
                check(actual.size == expected.size && actual.toSet() == expected.toSet()) {
                    "Refuse images of an unexpected vault."
                }
            }
            check(original.contentEquals(file.readBytes())) { "The vault changed during verification." }
            return original
        } finally { master.fill('\u0000') }
    }

    private fun verifyScreen(page: Page, sheet: Boolean) {
        val state = compose.runOnIdle { ViewModelProvider(compose.activity)[VaultViewModel::class.java].ui }
        check(state.page == page && !state.busy && state.error == null)
        check(state.query.isEmpty() || state.query == NO_MATCH)
        check(state.entries.all { it.fields() in FIXTURES })
        val selected = state.selected?.fields()
        check(selected == null || selected in FIXTURES)
        val allowed = setOf("", NO_MATCH, selected?.title, selected?.username, selected?.url, selected?.notes)
        val forbiddenScreenshotValues = FIXTURES.map { it.password } + S1UiTest.MASTER
        // 可选网址为空时没有可比较的内容。空字符串会匹配所有标题与控件。
        val privateValues = FIXTURES.flatMap { listOf(it.username, it.url, it.notes) }.filter(String::isNotEmpty)
        val unsafe = SemanticsMatcher("unexpected input or visible password") { node ->
            val config = node.config
            val editable = config.getOrNull(SemanticsProperties.EditableText)?.text
            val text = config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } +
                config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() +
                listOfNotNull(config.getOrNull(SemanticsProperties.StateDescription))
            (editable !in allowed && editable?.all { it == '•' } == false) ||
                text.any { value -> forbiddenScreenshotValues.any { value.contains(it) } } ||
                (page == Page.LIST && text.any { value -> privateValues.any { value.contains(it) } })
        }
        check(compose.onAllNodes(unsafe, useUnmergedTree = true).fetchSemanticsNodes().isEmpty())
        if (page == Page.LIST) {
            val add = compose.onNodeWithTag("new_entry").assertIsDisplayed().assertHasClickAction().assertIsEnabled()
            if (state.entries.isNotEmpty() || state.query.isNotEmpty()) {
                compose.onNodeWithTag("search").assertIsDisplayed().assertContentDescriptionContains("搜索", substring = true)
                add.assertContentDescriptionContains("新增账号")
            } else {
                add.assertTextContains("新增账号")
            }
            for (entry in state.entries) {
                val row = compose.onNodeWithTag("entry_row_${entry.id}")
                if (row.isDisplayed()) {
                    row.assertTextContains(entry.title).assertContentDescriptionContains("密码已隐藏", substring = true)
                }
            }
        }
        if (page == Page.DETAIL) compose.onNode(hasContentDescription("密码已隐藏"), useUnmergedTree = true).assertExists()
        if (sheet) {
            val candidate = compose.onNodeWithTag("generator_candidate", useUnmergedTree = true).fetchSemanticsNode().config
            check(candidate.getOrNull(SemanticsProperties.ContentDescription) == listOf("生成的密码已隐藏"))
            check(candidate.getOrNull(SemanticsProperties.Text).isNullOrEmpty())
        }
    }

    private fun drawWindows(name: String, sheet: Boolean) = compose.runOnIdle {
        val activity = compose.activity
        val decor = activity.window.decorView
        val overlays = WindowInspector.getGlobalWindowViews().filter { it.isShown && it !== decor }
        check(if (sheet) overlays.size == 1 && overlays.single().hasWindowFocus() else overlays.isEmpty() && decor.hasWindowFocus())
        val windows = listOf(decor) + overlays
        check(windows.all { view ->
            val flags = (view.layoutParams as WindowManager.LayoutParams).flags
            flags and WindowManager.LayoutParams.FLAG_SECURE != 0 && !view.isLayoutRequested && view.width > 0 && view.height > 0
        })
        val bitmap = Bitmap.createBitmap(decor.width, decor.height, Bitmap.Config.ARGB_8888)
        try {
            val canvas = Canvas(bitmap)
            val origin = IntArray(2).also(decor::getLocationOnScreen)
            for (view in windows) {
                val position = IntArray(2).also(view::getLocationOnScreen)
                canvas.save()
                canvas.translate((position[0] - origin[0]).toFloat(), (position[1] - origin[1]).toFloat())
                view.draw(canvas)
                canvas.restore()
            }
            val colors = mutableSetOf<Int>()
            for (x in 0 until bitmap.width step 17) for (y in 0 until bitmap.height step 19) colors += bitmap.getPixel(x, y)
            check(colors.size > 6)
            val cache = activity.cacheDir.canonicalFile
            val directory = File(cache, "design-review").canonicalFile
            check(directory.parentFile == cache && (directory.isDirectory || directory.mkdir()))
            val output = File(directory, "$name.png").canonicalFile
            check(output.parentFile == directory)
            output.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        } finally { bitmap.recycle() }
    }

    private fun awaitTag(tag: String) = compose.waitUntil(TIMEOUT) {
        compose.onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().size == 1
    }

    private fun tap(tag: String, description: String? = null) {
        reveal(tag)
        val target = compose.onNodeWithTag(tag)
        if (description != null) target.assertContentDescriptionContains(description, substring = true)
        target.performClick()
    }

    private fun reveal(tag: String) {
        val target = compose.onNodeWithTag(tag)
        compose.waitUntil(TIMEOUT) {
            val node = compose.onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().singleOrNull() ?: return@waitUntil false
            val bounds = node.boundsInRoot
            val fits = bounds.height >= node.size.height - 1f && bounds.width >= node.size.width - 1f
            if ((!fits || !target.isDisplayed()) &&
                generateSequence(node.parent) { it.parent }.any { it.config.contains(SemanticsActions.ScrollBy) }) {
                target.performScrollTo()
                return@waitUntil false
            }
            fits && target.isDisplayed()
        }
    }

    private fun settle() {
        compose.runOnIdle {
            val manager = compose.activity.getSystemService(InputMethodManager::class.java)
            for (view in WindowInspector.getGlobalWindowViews()) {
                manager.hideSoftInputFromWindow(view.windowToken, 0)
                view.findFocus()?.clearFocus()
            }
        }
        waitUntilStable {
            val view = WindowInspector.getGlobalWindowViews().singleOrNull { it.isShown && it.hasWindowFocus() }
            view != null && !view.isLayoutRequested &&
                ViewCompat.getRootWindowInsets(view)?.isVisible(WindowInsetsCompat.Type.ime()) != true
        }
    }

    private fun withLayout(dark: Boolean, block: () -> Unit) {
        val original = compose.runOnIdle { Configuration(compose.activity.resources.configuration) }
        val scale = shell("settings get system font_scale")
        check(scale == "null" || scale.matches(Regex("[0-9]+(?:\\.[0-9]+)?")))
        fun night() = Regex("Night mode: (auto|yes|no|custom)").find(shell("cmd uimode night"))?.groupValues?.get(1)
            ?: error("Cannot determine original night mode.")
        val mode = night()
        fun awaitLayout(size: Float, uiMode: Int) = waitUntilStable {
            val activity = compose.activity
            val config = activity.resources.configuration
            !activity.isChangingConfigurations && !activity.window.decorView.isLayoutRequested &&
                kotlin.math.abs(config.fontScale - size) < 0.01f && config.uiMode and Configuration.UI_MODE_NIGHT_MASK == uiMode
        }
        try {
            val size = if (dark) 1.5f else 1f
            shell("settings put system font_scale $size")
            shell(if (dark) "cmd uimode night yes" else "cmd uimode night no")
            awaitLayout(size, if (dark) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO)
            block()
        } finally {
            if (scale == "null") shell("settings delete system font_scale") else shell("settings put system font_scale $scale")
            shell("cmd uimode night $mode")
            awaitLayout(original.fontScale, original.uiMode and Configuration.UI_MODE_NIGHT_MASK)
            check(shell("settings get system font_scale") == scale && night() == mode)
        }
    }

    private fun waitUntilStable(condition: () -> Boolean) {
        var since = SystemClock.uptimeMillis()
        compose.waitUntil(TIMEOUT) {
            if (!compose.runOnIdle(condition)) since = SystemClock.uptimeMillis()
            SystemClock.uptimeMillis() - since >= 250
        }
    }

    private fun shell(command: String): String = ParcelFileDescriptor.AutoCloseInputStream(
        InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand(command),
    ).bufferedReader().use { it.readText().trim() }

    companion object {
        private const val TIMEOUT = 120_000L
        private const val NO_MATCH = "播客"
        private val FIXTURES = listOf(
            EntryInput("个人邮箱", "lin@example.com", "DesignFixture-Mail!26", "https://mail.example.com", "用于日常通信和订阅。"),
            EntryInput("工作空间", "work@example.com", "DesignFixture-Work!26"),
            EntryInput("Mori Studio", "studio@example.com", "DesignFixture-Studio!26"),
            EntryInput("灵感笔记", "notes@example.com", "DesignFixture-Notes!26"),
            EntryInput("旅行相册", "album@example.com", "DesignFixture-Album!26"),
            EntryInput("书签收藏", "books@example.com", "DesignFixture-Books!26"),
        )
    }
}
