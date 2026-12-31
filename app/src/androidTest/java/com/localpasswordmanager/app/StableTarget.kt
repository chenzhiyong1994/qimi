package com.localpasswordmanager.app

import android.graphics.Rect
import android.os.SystemClock
import android.view.inspector.WindowInspector
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.performScrollTo
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

/** 实际点击前等待目标完整进入窗口。键盘动画不受 Compose 测试时钟控制。 */
internal fun AndroidComposeTestRule<*, MainActivity>.stableTarget(
    matcher: SemanticsMatcher, timeoutMillis: Long = 120_000L, requireEnabled: Boolean = false,
): SemanticsNodeInteraction {
    var previous: List<Any>? = null
    var stableSince = SystemClock.uptimeMillis()
    waitUntil(timeoutMillis) {
        val semantics = onAllNodes(matcher).fetchSemanticsNodes().singleOrNull()
        if (semantics == null || requireEnabled && semantics.config.contains(SemanticsProperties.Disabled)) {
            previous = null
            return@waitUntil false
        }
        val bounds = semantics.boundsInRoot
        val position = semantics.positionOnScreen
        val size = semantics.size
        val window = runOnIdle {
            val decor = WindowInspector.getGlobalWindowViews().lastOrNull { it.isShown && it.hasWindowFocus() }
                ?: activity.window.decorView
            val insets = ViewCompat.getRootWindowInsets(decor)
            TargetWindow(
                Rect().also(decor::getWindowVisibleDisplayFrame),
                insets?.getInsets(WindowInsetsCompat.Type.ime())?.bottom ?: 0,
                insets?.isVisible(WindowInsetsCompat.Type.ime()) == true,
                decor.width, decor.height, decor.isLayoutRequested, decor.hasWindowFocus(),
            )
        }
        val fullyVisible = onNode(matcher).isDisplayed() &&
            bounds.width >= size.width - 1f && bounds.height >= size.height - 1f &&
            position.x >= window.visible.left - 1f && position.y >= window.visible.top - 1f &&
            position.x + size.width <= window.visible.right + 1f &&
            position.y + size.height <= window.visible.bottom + 1f
        if (!fullyVisible) {
            previous = null
            // 固定底部操作没有滚动祖先；其可见性要等待窗口布局，不能伪造滚动或点击。
            if (generateSequence(semantics.parent) { it.parent }.any { it.config.contains(SemanticsActions.ScrollBy) }) {
                onNode(matcher).performScrollTo()
            }
            return@waitUntil false
        }
        val snapshot = listOf(bounds, position, size, window)
        val now = SystemClock.uptimeMillis()
        if (snapshot != previous || window.layoutPending || !window.focused) {
            previous = snapshot
            stableSince = now
            false
        } else now - stableSince >= 250
    }
    return onNode(matcher).assertIsDisplayed()
}

private data class TargetWindow(val visible: Rect, val imeBottom: Int, val imeVisible: Boolean,
    val width: Int, val height: Int, val layoutPending: Boolean, val focused: Boolean)
