package com.localpasswordmanager.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error as describeError
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.localpasswordmanager.app.ui.VaultIcon
import com.localpasswordmanager.app.ui.VaultIconKind

/** 图标与提示使用同一操作名。反馈仅报告状态，避免把字段内容写入描述。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ActionIcon(
    icon: VaultIconKind, label: String, tag: String, modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurface, enabled: Boolean = true,
    status: String? = null, onClick: () -> Unit,
) {
    TooltipBox(
        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
        tooltip = { PlainTooltip { Text(label) } },
        state = rememberTooltipState(),
    ) {
        IconButton(
            onClick = onClick, enabled = enabled,
            modifier = modifier.size(48.dp).testTag(tag).semantics {
                contentDescription = label
                if (status != null) {
                    stateDescription = status
                    liveRegion = LiveRegionMode.Polite
                }
            },
        ) {
            VaultIcon(icon, null, tint = if (enabled) tint else tint.copy(alpha = 0.38f))
        }
    }
}

/** 密码长度与绘制无关。固定八点在不同系统字体下保持相同节奏。 */
@Composable
internal fun PasswordDots(
    modifier: Modifier = Modifier, large: Boolean = false, description: String = "密码已隐藏",
) {
    val colors = MaterialTheme.colorScheme
    val ink = if (large) colors.onSurface else colors.outline
    val diameter = if (large) 5.dp else 4.dp
    val step = if (large) 10.dp else 8.5.dp
    Canvas(modifier.size(step * 7 + diameter, 8.dp).semantics { contentDescription = description }) {
        val r = diameter.toPx() / 2f
        repeat(8) { i -> drawCircle(ink, r, Offset(r + step.toPx() * i, center.y)) }
    }
}

/** 仅在主动显示期间组合。隐藏时一并释放文字和滚动位置，再次显示从开头读起。 */
@Composable
internal fun RevealedPassword(
    password: String, textTag: String, hintTag: String, modifier: Modifier = Modifier,
) {
    val scroll = remember { ScrollState(0) }
    val limit = 128.dp
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            password, style = MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Monospace),
            modifier = Modifier.weight(1f).heightIn(max = limit).testTag(textTag).verticalScroll(scroll),
        )
        if (scroll.canScrollForward || scroll.canScrollBackward) {
            Column(Modifier.height(limit).testTag(hintTag), verticalArrangement = Arrangement.SpaceBetween) {
                if (scroll.canScrollBackward) VaultIcon(VaultIconKind.ChevronDown, null, Modifier.size(18.dp).rotate(180f))
                else Spacer(Modifier.height(18.dp))
                if (scroll.canScrollForward) VaultIcon(VaultIconKind.ChevronDown, null, Modifier.size(18.dp))
                else Spacer(Modifier.height(18.dp))
            }
        }
    }
}

@Composable
internal fun PrimaryAction(
    label: String, tag: String, enabled: Boolean = true, loading: Boolean = false,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick, enabled = enabled, shape = MaterialTheme.shapes.medium,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 13.dp),
        modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp).testTag(tag),
    ) {
        if (loading) {
            CircularProgressIndicator(
                Modifier.size(20.dp), strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.width(9.dp))
        }
        Text(
            label,
            modifier = if (loading) Modifier.semantics { liveRegion = LiveRegionMode.Polite } else Modifier,
        )
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun Field(
    value: String, change: (String) -> Unit, label: String, tag: String,
    secret: Boolean = false, revealed: Boolean = false, enabled: Boolean = true,
    placeholder: String? = null, onReveal: (() -> Unit)? = null, revealDescription: String? = null,
    imeAction: ImeAction = ImeAction.Default, onDone: (() -> Unit)? = null, error: FieldError? = null,
    minLines: Int = 1, maxLines: Int = 3,
) {
    val colors = MaterialTheme.colorScheme
    val field = remember { BringIntoViewRequester() }
    val hint = remember { BringIntoViewRequester() }
    // 点击保存时输入法还可能处于收起动画中。窗口恢复全高后重新核对一次位置。
    val keyboardOpen = error != null && WindowInsets.ime.getBottom(LocalDensity.current) > 0
    LaunchedEffect(error, keyboardOpen) {
        if (error != null) {
            // 等待状态对应的新布局，不强行获取焦点或重新打开键盘。
            withFrameNanos { }
            field.bringIntoView()
            // 横屏下多行输入框可能高过可用窗口，此时至少要看到错误和输入框下缘。
            hint.bringIntoView()
        }
    }
    Column(
        Modifier.fillMaxWidth().bringIntoViewRequester(field),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        val container = colors.surface
        TextField(
            value = value, onValueChange = change, label = { Text(label) }, enabled = enabled,
            modifier = Modifier.fillMaxWidth().testTag(tag).semantics { error?.let { describeError(it.text) } },
            shape = RectangleShape,
            minLines = minLines, maxLines = maxLines, textStyle = MaterialTheme.typography.bodyLarge,
            placeholder = placeholder?.let { example -> { Text(example, color = colors.onSurfaceVariant) } },
            trailingIcon = onReveal?.let { toggle ->
                {
                    ActionIcon(
                        if (revealed) VaultIconKind.EyeOff else VaultIconKind.Eye,
                        revealDescription ?: if (revealed) "隐藏密码" else "显示密码",
                        "${tag}_reveal", tint = colors.onSurfaceVariant, enabled = enabled, onClick = toggle,
                    )
                }
            },
            isError = error != null,
            // 密钥和账号允许多行，切勿用 singleLine 或 trim 改写用户的输入。
            visualTransformation = if (secret && !revealed) PasswordVisualTransformation() else VisualTransformation.None,
            keyboardOptions = KeyboardOptions(
                autoCorrectEnabled = false, keyboardType = if (secret) KeyboardType.Password else KeyboardType.Text,
                imeAction = imeAction,
            ),
            keyboardActions = KeyboardActions(onDone = { onDone?.invoke() }),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = container, unfocusedContainerColor = container,
                disabledContainerColor = container, errorContainerColor = container,
                unfocusedIndicatorColor = Color.Transparent, disabledIndicatorColor = Color.Transparent,
                focusedIndicatorColor = Color.Transparent, errorIndicatorColor = Color.Transparent,
                focusedLabelColor = colors.primary, unfocusedLabelColor = colors.onSurfaceVariant,
            ),
        )
        error?.let {
            Text(
                it.text, color = colors.error, style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 6.dp)
                    .testTag("${tag}_error").bringIntoViewRequester(hint)
                    .semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}

@Composable
internal fun Feedback(message: String, error: Boolean) {
    val colors = MaterialTheme.colorScheme
    val ink = if (error) colors.onErrorContainer else colors.onPrimaryContainer
    Surface(
        color = if (error) colors.errorContainer else colors.primaryContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            VaultIcon(if (error) VaultIconKind.Info else VaultIconKind.Check, null, Modifier.padding(top = 2.dp).size(18.dp), ink)
            Text(message, color = ink, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        }
    }
}

/**
 * 先为操作区留出空间，正文只滚动剩余部分。横屏键盘展开时，操作移至右侧。
 * 两个子树保持在同一组合位置，避免输入法展开途中重建输入框、丢失焦点。
 */
@Composable
internal fun ContentWithActions(
    modifier: Modifier, sideWidth: Dp, content: @Composable () -> Unit, actions: @Composable (Boolean) -> Unit,
) {
    BoxWithConstraints(modifier) {
        val beside = sideWidth > 0.dp && maxWidth >= 480.dp && maxHeight < 180.dp
        Layout(
            content = {
                Box(Modifier.fillMaxWidth()) { content() }
                Box(Modifier.fillMaxWidth()) { actions(beside) }
            },
        ) { children, constraints ->
            val width = constraints.maxWidth
            val height = constraints.maxHeight
            val side = if (beside) sideWidth.roundToPx() else 0
            val action = children[1].measure(constraints.copy(minWidth = 0, maxWidth = if (beside) side else width, minHeight = 0))
            val body = children[0].measure(constraints.copy(
                minWidth = 0, maxWidth = width - side,
                minHeight = 0, maxHeight = if (beside) height else height - action.height,
            ))
            layout(width, height) {
                // 短表单略靠上，保存紧跟字段。填满可用空间的列表始终从顶部开始。
                val top = if (beside) 0 else ((height - body.height - action.height) * 0.16f).toInt()
                body.placeRelative(0, top)
                if (beside) action.placeRelative(width - side, (height - action.height) / 2)
                else action.placeRelative(0, top + body.height)
            }
        }
    }
}
