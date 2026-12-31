package com.localpasswordmanager.app

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.localpasswordmanager.app.ui.VaultIcon
import com.localpasswordmanager.app.ui.VaultIconKind

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun VaultScreen(vault: VaultViewModel, clipboard: SensitiveClipboard, onBack: () -> Unit) {
    val state = vault.ui
    val density = LocalDensity.current
    val height = with(density) { LocalWindowInfo.current.containerSize.height.toDp() }
    val short = height < 520.dp
    val compactAuth = state.page == Page.AUTH && (short ||
        !state.exists && (height < 620.dp || height < 740.dp && density.fontScale > 1.2f))
    // 极矮窗口中给输入法上方的正文留出空间。关掉键盘即恢复完整导航。
    val editingInShortWindow = short && WindowInsets.isImeVisible
    // 不跨授权代次记忆页面，也不使用可能保留上一页秘密的离场动画。
    val listPosition = remember(state.epoch) { LazyListState() }
    Scaffold(
        containerColor = if (state.page == Page.LIST) MaterialTheme.colorScheme.surface
            else MaterialTheme.colorScheme.background,
        topBar = {
            if (!editingInShortWindow) VaultHeader(state, height < 720.dp, compactAuth, onBack, vault::help, vault::edit) {
                clipboard.clearIfOwned()
                vault.lock()
            }
        },
    ) { padding ->
        Box(
            Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).imePadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            val body = Modifier.widthIn(max = 600.dp).fillMaxSize()
            key(state.epoch, state.page) {
                when (state.page) {
                    Page.LIST -> VaultList(state, vault, listPosition, body)
                    Page.ADD, Page.EDIT -> key(state.selected?.id, state.selected?.version) {
                        EntryForm(state, vault, body)
                    }
                    Page.AUTH -> ScrollPage(state, body, compactAuth) { AuthForm(state, vault, compactAuth) }
                    Page.DETAIL -> ScrollPage(state, body) { EntryDetail(state, vault, clipboard) }
                    Page.HELP -> ScrollPage(state, body) { VaultHelp(vault) }
                }
            }
        }
    }
}

@Composable
private fun ScrollPage(
    state: VaultUi, modifier: Modifier, compactAuth: Boolean = false, content: @Composable ColumnScope.() -> Unit,
) {
    val scroll = remember { ScrollState(0) }
    LaunchedEffect(state.error) {
        if (state.error != null) scroll.animateScrollTo(0)
    }
    BoxWithConstraints(modifier) {
        // 高屏将解锁操作靠近拇指，键盘打开或横屏时允许整页滚动。
        Column(
            Modifier.fillMaxWidth().verticalScroll(scroll).heightIn(min = maxHeight)
                .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = when {
                compactAuth -> Arrangement.spacedBy(14.dp, BiasAlignment.Vertical(-0.36f))
                state.page == Page.AUTH -> Arrangement.spacedBy(22.dp, BiasAlignment.Vertical(-0.36f))
                else -> Arrangement.spacedBy(18.dp)
            },
        ) {
            state.error?.let { Feedback(it, error = true) }
            content()
        }
    }
}

@Composable
private fun VaultHeader(
    state: VaultUi, compact: Boolean, compactAuth: Boolean,
    onBack: () -> Unit, onHelp: () -> Unit, onEdit: () -> Unit, onLock: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val page = state.page
    val library = page == Page.LIST
    val showBrand = library || compactAuth
    val barHeight = when {
        compact || page == Page.AUTH -> 58.dp
        library || page == Page.DETAIL -> 80.dp
        else -> 70.dp
    }
    Box(
        Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)),
        contentAlignment = Alignment.Center,
    ) {
        Column(Modifier.widthIn(max = 600.dp).fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = barHeight)
                    .padding(start = if (showBrand) 23.dp else 12.dp, end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (showBrand) {
                    Icon(painterResource(R.drawable.brand_mark), null, Modifier.size(33.dp), colors.primary)
                    Spacer(Modifier.width(9.dp))
                    Text(
                        stringResource(R.string.brand_name),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.6).sp),
                        modifier = Modifier.weight(1f).semantics {
                            heading()
                            if (library) {
                                stateDescription = if (state.query.isEmpty()) "共 ${state.entries.size} 个账号"
                                    else "找到 ${state.entries.size} 个账号"
                            }
                        },
                    )
                } else {
                    if (page != Page.AUTH) {
                        ActionIcon(
                            VaultIconKind.ArrowLeft, "返回上一页", "back",
                            enabled = !state.busy, onClick = onBack,
                        )
                    }
                    val title = when (page) {
                        Page.ADD -> "新增账号"
                        Page.EDIT -> "编辑账号"
                        Page.HELP -> "使用帮助"
                        else -> null
                    }
                    if (title != null) {
                        val tag = if (page == Page.HELP) Modifier.testTag("help_title") else Modifier
                        Text(
                            title, style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.padding(start = 6.dp).weight(1f).then(tag).semantics { heading() },
                        )
                    } else Spacer(Modifier.weight(1f))
                }
                if (library || page == Page.AUTH) {
                    ActionIcon(VaultIconKind.Help, "使用帮助", "open_help", enabled = !state.busy, onClick = onHelp)
                }
                if (page == Page.DETAIL) {
                    ActionIcon(VaultIconKind.Edit, "编辑账号", "edit_entry", enabled = !state.busy, onClick = onEdit)
                }
                if (page != Page.AUTH && page != Page.HELP) {
                    ActionIcon(VaultIconKind.Lock, "锁定密码库", "lock_vault", onClick = onLock)
                }
            }
            if (state.busy) {
                LinearProgressIndicator(Modifier.fillMaxWidth().height(2.dp).testTag("operation_busy"))
            }
        }
    }
}
