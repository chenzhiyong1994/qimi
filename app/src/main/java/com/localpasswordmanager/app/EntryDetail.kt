package com.localpasswordmanager.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.localpasswordmanager.app.ui.VaultIconKind
import kotlinx.coroutines.delay

private enum class CopyTarget { USERNAME, PASSWORD }

// 每次点击都重启反馈计时，只保留最近一次操作的类型和结果。
private class CopyResult(val target: CopyTarget, val success: Boolean)

@Composable
internal fun EntryDetail(state: VaultUi, vault: VaultViewModel, clipboard: SensitiveClipboard) {
    val entry = state.selected ?: return
    var seconds by remember { mutableIntStateOf(0) }
    val shown = seconds > 0
    var result by remember { mutableStateOf<CopyResult?>(null) }

    BackHandler { vault.list() }
    LaunchedEffect(shown) {
        while (seconds > 0) {
            delay(1_000)
            seconds--
        }
    }
    LaunchedEffect(result) {
        if (result?.success == true) {
            delay(2_500)
            result = null
        }
    }
    LaunchedEffect(state.message) {
        if (state.message != null) {
            delay(2_500)
            vault.clearMessage()
        }
    }
    fun copy(target: CopyTarget) {
        val value = vault.credential(state.epoch, entry.id, entry.version, target == CopyTarget.PASSWORD) ?: return
        vault.clearMessage()
        result = CopyResult(target, clipboard.copy(value))
    }

    DetailLayout(entry.title, state.message) {
        EntryGroup {
            DetailRow("账号", actions = {
                if (entry.username.isNotEmpty()) {
                    CopyAction(CopyTarget.USERNAME, result, ::copy)
                }
            }) {
                DetailValue(entry.username, Modifier.testTag("detail_username_text"))
            }
            CopyFailure(result, CopyTarget.USERNAME)
            EntryDivider()
            DetailRow("密码", actions = {
                ActionIcon(
                    if (shown) VaultIconKind.EyeOff else VaultIconKind.Eye,
                    if (shown) "隐藏密码" else "显示密码", "show_password",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                ) {
                    if (vault.authorized(state.epoch, entry.id, entry.version)) {
                        vault.touch()
                        seconds = if (shown) 0 else 10
                    }
                }
                CopyAction(CopyTarget.PASSWORD, result, ::copy)
            }) {
                Box(Modifier.heightIn(min = 28.dp), contentAlignment = Alignment.CenterStart) {
                    if (shown) {
                        Text("$seconds 秒后隐藏", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
                    } else {
                        PasswordDots(Modifier.testTag("detail_password_text"), large = true)
                    }
                }
            }
            // 展开后给多行密码留整行宽度，隐藏和复制按钮仍在原位。
            if (shown) RevealInViewport {
                RevealedPassword(
                    entry.password, textTag = "detail_password_text", hintTag = "password_scroll_hint",
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
                )
            }
            CopyFailure(result, CopyTarget.PASSWORD)
        }

        if (entry.url.isNotEmpty() || entry.notes.isNotEmpty()) {
            EntryGroup {
                if (entry.url.isNotEmpty()) DetailRow("网址") { DetailValue(entry.url) }
                if (entry.url.isNotEmpty() && entry.notes.isNotEmpty()) EntryDivider()
                if (entry.notes.isNotEmpty()) DetailRow("备注") { DetailValue(entry.notes) }
            }
        }
    }
}

@Composable
private fun DetailLayout(title: String, message: String?, fields: @Composable () -> Unit) {
    val window = LocalWindowInfo.current.containerSize
    val horizontal = with(LocalDensity.current) { window.height.toDp() < 520.dp && window.width.toDp() >= 580.dp }
    if (horizontal) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            Box(Modifier.weight(0.32f)) { EntryIdentity(title, message, compact = true) }
            Column(Modifier.weight(0.68f), verticalArrangement = Arrangement.spacedBy(14.dp)) { fields() }
        }
    } else {
        EntryIdentity(title, message, compact = false)
        fields()
    }
}

@Composable
private fun EntryIdentity(title: String, message: String?, compact: Boolean) {
    Column(
        Modifier.fillMaxWidth().padding(top = if (compact) 14.dp else 21.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AccountArtwork(title, size = if (compact) 65.dp else 86.dp)
        Spacer(Modifier.height(15.dp))
        Text(
            title, textAlign = TextAlign.Center, style = MaterialTheme.typography.headlineSmall,
            fontSize = if (compact) 20.sp else 25.sp, lineHeight = if (compact) 28.sp else 35.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.semantics { heading() },
        )
        // 复用标题下的留白，保存反馈收起时避免把操作按钮移出手指下方。
        val height = with(LocalDensity.current) { maxOf(25.dp, MaterialTheme.typography.bodySmall.lineHeight.toDp()) }
        Box(Modifier.heightIn(min = height), contentAlignment = Alignment.Center) {
            if (message != null) Text(
                message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}

@Composable
private fun DetailRow(
    label: String,
    actions: (@Composable RowScope.() -> Unit)? = null,
    value: @Composable () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = if (actions == null) 20.dp else 9.dp, top = 20.dp, bottom = 20.dp),
    ) {
        Column(
            Modifier.weight(1f).heightIn(min = 62.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
        ) {
            Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.titleSmall)
            value()
        }
        if (actions != null) {
            Spacer(Modifier.width(6.dp))
            Row(Modifier.heightIn(min = 62.dp), verticalAlignment = Alignment.CenterVertically, content = actions)
        }
    }
}

@Composable
private fun DetailValue(value: String, modifier: Modifier = Modifier) {
    Text(
        value.ifEmpty { "未填写" }, modifier = modifier, style = MaterialTheme.typography.bodyLarge,
        color = if (value.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
        fontSize = 18.sp, lineHeight = 28.sp,
    )
}

@Composable
private fun CopyAction(target: CopyTarget, result: CopyResult?, onCopy: (CopyTarget) -> Unit) {
    val username = target == CopyTarget.USERNAME
    val copied = result?.target == target && result.success
    ActionIcon(
        if (copied) VaultIconKind.Check else VaultIconKind.Copy,
        if (username) "复制账号" else "复制密码", if (username) "copy_username" else "copy_password",
        tint = MaterialTheme.colorScheme.primary, status = if (copied) "已复制" else null,
    ) { onCopy(target) }
}

@Composable
private fun CopyFailure(result: CopyResult?, target: CopyTarget) {
    if (result?.target == target && !result.success) {
        RevealInViewport {
            Box(Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp)) {
                Feedback("未能确认复制成功，请重试。", error = true)
            }
        }
    }
}

// 长标题或大字下操作可能贴着屏幕底部，展开时让新增内容进入可见区。
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun RevealInViewport(content: @Composable () -> Unit) {
    val requester = remember { BringIntoViewRequester() }
    LaunchedEffect(Unit) {
        withFrameNanos { }
        requester.bringIntoView()
    }
    Box(Modifier.fillMaxWidth().bringIntoViewRequester(requester)) { content() }
}
