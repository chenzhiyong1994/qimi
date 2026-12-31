package com.localpasswordmanager.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

@Composable
internal fun AuthForm(state: VaultUi, vault: VaultViewModel, compact: Boolean) {
    var password by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf<InputField?>(null) }
    val focus = LocalFocusManager.current
    val authenticate: (String, String) -> Unit = { value, confirmed ->
        focus.clearFocus()
        visible = null
        vault.authenticate(value, confirmed)
    }

    fun reveal(field: InputField) {
        visible = if (visible == field) null else field
    }

    LaunchedEffect(visible) {
        if (visible != null) {
            delay(10_000)
            visible = null
        }
    }

    if (!compact) VaultBrand()
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                Field(
                    password, { vault.correct(InputField.MASTER); password = it }, "主密码", "master_password",
                    secret = true, revealed = visible == InputField.MASTER, enabled = !state.busy,
                    onReveal = { reveal(InputField.MASTER) },
                    revealDescription = if (visible == InputField.MASTER) "隐藏主密码" else "显示主密码约 10 秒",
                    imeAction = if (state.exists) ImeAction.Done else ImeAction.Next, error = state.errorFor(InputField.MASTER),
                    onDone = { authenticate(password, confirmation) },
                )
                if (!state.exists) {
                    HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                    Field(
                        confirmation, { vault.correct(InputField.CONFIRM); confirmation = it }, "再次输入主密码", "master_confirm",
                        secret = true, revealed = visible == InputField.CONFIRM, enabled = !state.busy,
                        onReveal = { reveal(InputField.CONFIRM) },
                        revealDescription = if (visible == InputField.CONFIRM) "隐藏确认内容" else "显示确认内容约 10 秒",
                        imeAction = ImeAction.Done, error = state.errorFor(InputField.CONFIRM),
                        onDone = { authenticate(password, confirmation) },
                    )
                }
            }
        }
        if (!state.exists) {
            Text(
                "8–128 个字符，保留空格和换行。\n忘记主密码将无法恢复密码库。",
                modifier = Modifier.padding(horizontal = 16.dp),
                style = MaterialTheme.typography.bodySmall.copy(lineBreak = LineBreak.Heading),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        PrimaryAction(
            label = when {
                state.busy -> if (state.exists) "正在解锁…" else "正在创建并验证…"
                state.waitSeconds > 0 -> "${state.waitSeconds} 秒后重试"
                state.exists -> "解锁"
                else -> "创建密码库"
            },
            tag = if (state.exists) "unlock_vault" else "create_vault",
            enabled = !state.busy && state.waitSeconds == 0, loading = state.busy,
            onClick = { authenticate(password, confirmation) },
        )
        DevelopmentUnlockAction(state, authenticate)
    }
}

@Composable
private fun VaultBrand() {
    Column(
        Modifier.fillMaxWidth().padding(bottom = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val shape = RoundedCornerShape(25.dp)
        val blue = Color(0xFF2059F0)
        val gradient = Brush.linearGradient(listOf(Color(0xFF548EFF), blue, Color(0xFF1842CD)))
        Box(
            Modifier.size(84.dp)
                .dropShadow(shape, Shadow(radius = 14.dp, color = blue.copy(alpha = 0.20f), offset = DpOffset(0.dp, 7.dp)))
                .background(gradient, shape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(R.drawable.brand_mark), contentDescription = null, modifier = Modifier.size(52.dp), tint = Color.White)
        }
        Text(
            stringResource(R.string.brand_name), style = MaterialTheme.typography.headlineLarge,
            modifier = Modifier.padding(top = 16.dp).semantics { heading() },
        )
        Text(
            stringResource(R.string.brand_slogan),
            style = MaterialTheme.typography.bodyMedium.copy(lineBreak = LineBreak.Heading),
            modifier = Modifier.padding(top = 5.dp), color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
