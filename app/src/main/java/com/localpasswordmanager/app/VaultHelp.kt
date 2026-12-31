package com.localpasswordmanager.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

@Composable
internal fun VaultHelp(vault: VaultViewModel) {
    BackHandler { vault.leaveHelp() }

    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(22.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "暂不支持备份与恢复", style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.error, modifier = Modifier.semantics { heading() },
                )
                Text(
                    "卸载或清除应用数据会丢失密码库。安全验证尚未完成，请勿存入真实密码。",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            HorizontalDivider()
            HelpTopic(
                "忘记主密码怎么办？",
                "主密码独立于锁屏密码，无法重置。输错不会删除数据，忘记后无法恢复密码库。",
            )
            HelpTopic(
                "资料存在哪里？",
                "无需注册。资料仅在本机加密保存，不同步到云端。修改记录不会更改网站或应用的密码。",
            )
            HelpTopic(
                "什么时候会锁定？",
                "切到后台或锁屏时立即锁定，闲置约 5 分钟也会锁定。未保存的修改会丢失。保存途中离开，请解锁后核对。",
            )
            HelpTopic(
                "复制后会自动清除吗？",
                "复制约 30 秒后或锁定时，栖密会尝试清除本次复制的内容。系统限制或进程退出可能阻止清除，输入法和其他应用也可能保留副本。",
            )
        }
    }
}

@Composable
private fun HelpTopic(title: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
        Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
