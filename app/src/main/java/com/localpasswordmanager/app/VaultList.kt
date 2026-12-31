package com.localpasswordmanager.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.localpasswordmanager.app.ui.VaultIcon
import com.localpasswordmanager.app.ui.VaultIconKind

@Composable
internal fun VaultList(state: VaultUi, vault: VaultViewModel, position: LazyListState, modifier: Modifier) {
    val focus = LocalFocusManager.current
    fun add() {
        focus.clearFocus()
        vault.add()
    }
    fun search(query: String) {
        // 过滤结果不能继承旧列表深处的位置。正常打开详情和返回不重置位置。
        if (query != state.query) position.requestScrollToItem(0)
        vault.search(query)
    }
    fun reset() {
        focus.clearFocus()
        search("")
    }
    BackHandler(enabled = state.query.isNotEmpty(), onBack = ::reset)
    val emptyVault = state.query.isEmpty() && state.entries.isEmpty()
    val colors = MaterialTheme.colorScheme
    BoxWithConstraints(modifier) {
        val compact = maxHeight < 600.dp
        val short = maxHeight < 260.dp
        val dockSize = if (short) 48.dp else 60.dp
        val roomForArt = maxHeight >= 340.dp
        val side = if (maxWidth < 350.dp) 18.dp else 23.dp
        val tile = if (maxWidth < 350.dp) 46.dp else 53.dp
        val dockWidth = if (emptyVault) 0.dp else maxWidth * 0.54f
        ContentWithActions(Modifier.fillMaxSize(), dockWidth, content = {
            LazyColumn(
                modifier = Modifier.fillMaxSize().testTag("vault_list"), state = position,
                contentPadding = PaddingValues(top = if (compact) 0.dp else 5.dp, bottom = 6.dp),
                verticalArrangement = if (state.entries.isEmpty())
                    Arrangement.spacedBy(0.dp, BiasAlignment.Vertical(-0.27f)) else Arrangement.Top,
            ) {
                if (state.entries.isEmpty()) {
                    item(key = "empty") { EmptyLibrary(emptyVault, roomForArt, short, ::add) }
                } else {
                    itemsIndexed(state.entries, key = { _, entry -> entry.id }) { index, entry ->
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth().testTag("entry_row_${entry.id}")
                                    .clickable(role = Role.Button, onClickLabel = "查看详情") {
                                        focus.clearFocus()
                                        vault.detail(entry.id)
                                    }.semantics { contentDescription = entry.title }
                                    .heightIn(min = if (compact) 82.dp else 95.dp)
                                    .padding(horizontal = side, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                            ) {
                                AccountArtwork(entry.title, tile)
                                Column(
                                    Modifier.weight(1f).padding(bottom = 3.dp),
                                    verticalArrangement = Arrangement.spacedBy(9.dp),
                                ) {
                                    Text(
                                        entry.title, style = MaterialTheme.typography.titleMedium,
                                        maxLines = 2, overflow = TextOverflow.Ellipsis,
                                    )
                                    PasswordDots()
                                }
                                VaultIcon(VaultIconKind.ChevronRight, null, Modifier.size(19.dp), colors.outline)
                            }
                            if (index != state.entries.lastIndex) {
                                HorizontalDivider(
                                    Modifier.padding(start = side + tile + 16.dp, end = side),
                                    color = colors.outlineVariant,
                                )
                            }
                        }
                    }
                }
            }
        }) {
            if (!emptyVault) {
                // 输入法和系统导航栏由外层处理。底栏独占空间，始终不盖住最后一条。
                Row(
                    Modifier.fillMaxWidth().padding(
                        start = side - 2.dp, end = side - 2.dp,
                        top = if (short) 4.dp else if (compact) 8.dp else 18.dp,
                        bottom = if (short) 4.dp else if (compact) 10.dp else 17.dp,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SearchBox(state.query, state.entries.size, ::search, ::reset, dockSize, Modifier.weight(1f))
                    AddAccount(dockSize, ::add)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddAccount(size: Dp, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    TooltipBox(
        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
        tooltip = { PlainTooltip { Text("新增账号") } },
        state = rememberTooltipState(),
    ) {
        FilledIconButton(
            onClick = onClick, shape = CircleShape,
            modifier = Modifier.size(size).dropShadow(
                CircleShape,
                Shadow(radius = 13.dp, color = colors.primary.copy(alpha = 0.20f), offset = DpOffset(0.dp, 6.dp)),
            ).testTag("new_entry"),
        ) {
            VaultIcon(VaultIconKind.Add, "新增账号", Modifier.size(32.dp), colors.onPrimary)
        }
    }
}

@Composable
private fun SearchBox(
    query: String, count: Int, onSearch: (String) -> Unit, clear: () -> Unit, height: Dp, modifier: Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val focus = LocalFocusManager.current
    var active by remember { mutableStateOf(false) }
    val hint = "搜索名称、账号或域名"
    val outline = if (active) colors.primary else colors.outlineVariant
    val large = LocalDensity.current.fontScale > 1.25f
    BasicTextField(
        value = query, onValueChange = onSearch, singleLine = true,
        modifier = modifier.dropShadow(
            CircleShape, Shadow(radius = 15.dp, color = Color(0x16213B60), offset = DpOffset(0.dp, 5.dp)),
        ).background(colors.surface, CircleShape).border(1.dp, outline, CircleShape)
            .onFocusChanged { active = it.isFocused }.testTag("search")
            .semantics { contentDescription = hint },
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface),
        cursorBrush = SolidColor(colors.primary),
        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
        decorationBox = { edit ->
            Row(
                Modifier.fillMaxWidth().heightIn(min = height).padding(start = 18.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                VaultIcon(VaultIconKind.Search, null, Modifier.size(23.dp))
                Spacer(Modifier.width(11.dp))
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        Text(
                            if (active && !large) "名称、账号或域名" else "搜索账号",
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                            color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                    edit()
                }
                if (query.isNotEmpty()) {
                    if (!large) {
                        Text(
                            "$count", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant,
                            modifier = Modifier.padding(start = 5.dp).semantics { contentDescription = "找到 $count 个账号" },
                        )
                    }
                    ActionIcon(VaultIconKind.Close, "清空搜索", "clear_search", tint = colors.onSurfaceVariant, onClick = clear)
                }
            }
        },
    )
}

@Composable
private fun EmptyLibrary(firstRun: Boolean, roomForArt: Boolean, short: Boolean, add: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = if (short) 2.dp else 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (roomForArt) Surface(shape = MaterialTheme.shapes.extraLarge, color = colors.primaryContainer) {
            VaultIcon(
                if (firstRun) VaultIconKind.Key else VaultIconKind.Search, null,
                Modifier.padding(24.dp).size(40.dp), colors.primary,
            )
        }
        Text(
            if (firstRun) "还没有账号" else "没有匹配的账号",
            style = if (short) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = if (roomForArt) 10.dp else 0.dp).semantics { heading() },
        )
        if (!short) Text(
            if (firstRun) "只需填写名称和密码。" else "换个名称、账号或域名试试。",
            style = MaterialTheme.typography.bodyLarge, color = colors.onSurfaceVariant, textAlign = TextAlign.Center,
        )
        if (firstRun) {
            if (!short) Spacer(Modifier.height(6.dp))
            Button(
                onClick = add, shape = CircleShape, contentPadding = PaddingValues(horizontal = 25.dp, vertical = 14.dp),
                modifier = Modifier.heightIn(min = 54.dp).testTag("new_entry"),
            ) {
                VaultIcon(VaultIconKind.Add, null, Modifier.size(22.dp), colors.onPrimary)
                Spacer(Modifier.width(7.dp))
                Text("新增账号")
            }
        }
    }
}
