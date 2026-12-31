package com.localpasswordmanager.app

import android.app.Application
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import local.passwordmanager.vault.EntryInput
import local.passwordmanager.vault.VaultEntry
import local.passwordmanager.vault.VaultRepository
import local.passwordmanager.vault.VaultSession
import local.passwordmanager.vault.VaultException
import local.passwordmanager.vault.VaultFailure

enum class Page { AUTH, LIST, ADD, EDIT, DETAIL, HELP }

enum class InputField { MASTER, CONFIRM, TITLE, USERNAME, PASSWORD, URL, NOTES }

// 每次校验单独发出。连续两次提交同一项错误时，仍要重新定位。
class FieldError(val field: InputField, val text: String)

data class VaultUi(
    val page: Page = Page.AUTH,
    val exists: Boolean = false,
    val epoch: Long = 0,
    val busy: Boolean = false,
    val entries: List<VaultEntry> = emptyList(),
    val selected: VaultEntry? = null,
    val query: String = "",
    val error: String? = null,
    val fieldError: FieldError? = null,
    val message: String? = null,
    val waitSeconds: Int = 0,
) {
    val invalidField get() = fieldError?.field
    fun errorFor(field: InputField) = fieldError?.takeIf { it.field == field }

    fun navigate(to: Page, entry: VaultEntry? = null) =
        copy(page = to, selected = entry, error = null, fieldError = null, message = null)
}

class VaultViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = VaultRepository(File(application.noBackupFilesDir, "vault/vault.kdbx"), directorySync = ::syncVaultDirectory)
    private var session: VaultSession? = null
    private var lastInteraction = SystemClock.elapsedRealtime()
    private val throttle = UnlockThrottle(SystemClock::elapsedRealtime)
    private var authenticationPending = false
    var ui by mutableStateOf(VaultUi(exists = repository.exists()))
        private set

    init {
        viewModelScope.launch {
            while (true) {
                delay(1_000)
                val wait = throttle.remainingSeconds()
                if (ui.page == Page.AUTH && ui.waitSeconds != wait) ui = ui.copy(waitSeconds = wait)
                if (session != null && SystemClock.elapsedRealtime() - lastInteraction >= 300_000) lock()
            }
        }
    }

    fun touch() { lastInteraction = SystemClock.elapsedRealtime() }

    fun correct(field: InputField) {
        touch()
        if (ui.invalidField == field || field == InputField.MASTER && ui.invalidField == InputField.CONFIRM) {
            ui = ui.copy(fieldError = null, error = null)
        }
    }

    private fun reject(field: InputField, reason: String) {
        ui = ui.copy(fieldError = FieldError(field, reason), error = null)
    }

    fun authenticate(password: String, confirmation: String) {
        if (authenticationPending || ui.busy || throttle.remainingSeconds() > 0 || ui.page != Page.AUTH) return
        val creating = !ui.exists
        if (creating && password != confirmation) {
            reject(InputField.CONFIRM, "两次输入的主密码不一致")
            return
        }
        if (creating && password.codePointCount(0, password.length) !in 8..128) {
            reject(InputField.MASTER, "主密码须为 8–128 个字符")
            return
        }
        if (password.isEmpty()) {
            reject(InputField.MASTER, "请输入主密码")
            return
        }
        val epoch = ui.epoch
        val secret = password.toCharArray()
        authenticationPending = true
        ui = ui.copy(busy = true, error = null, fieldError = null, message = null)
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                try { runCatching { if (creating) repository.create(secret) else repository.unlock(secret) } }
                finally { secret.fill('\u0000') }
            }
            authenticationPending = false
            if (!creating && result.isFailure) throttle.failed()
            if (ui.epoch != epoch) {
                result.getOrNull()?.close()
                ui = ui.copy(exists = repository.exists(), busy = false, waitSeconds = throttle.remainingSeconds())
                return@launch
            }
            result.fold(onSuccess = {
                session = it
                throttle.succeeded()
                touch()
                ui = VaultUi(page = Page.LIST, exists = true, epoch = epoch, entries = it.listEntries())
            }, onFailure = { failure ->
                // Underlying exception messages can include decrypted values. Never display or log them.
                val issue = when {
                    !creating -> "主密码有误或文件无法读取。原文件已保留，请核对主密码。"
                    (failure as? VaultException)?.reason == VaultFailure.INVALID_INPUT ->
                        "主密码含无法识别的字符，请重新输入。"
                    else -> null
                }
                ui = ui.copy(
                    busy = false, exists = repository.exists(), waitSeconds = throttle.remainingSeconds(),
                    error = if (issue == null) "创建未完成，请检查可用空间后重试。已有文件不会被覆盖。" else null,
                    fieldError = issue?.let { FieldError(InputField.MASTER, it) },
                )
            })
        }
    }

    fun search(query: String) {
        val active = session ?: return
        touch()
        ui = ui.copy(query = query, entries = active.listEntries(query))
    }

    fun add() {
        if (session != null && !ui.busy) ui = ui.navigate(Page.ADD)
    }

    fun detail(id: String) {
        val active = session ?: return
        if (ui.busy) return
        ui = ui.navigate(Page.DETAIL, active.getEntry(id))
    }

    fun edit() {
        if (session == null || ui.busy || ui.page != Page.DETAIL || ui.selected == null) return
        touch()
        ui = ui.navigate(Page.EDIT, ui.selected)
    }

    fun cancelEdit() {
        if (session == null || ui.busy || ui.page != Page.EDIT || ui.selected == null) return
        ui = ui.navigate(Page.DETAIL, ui.selected)
    }

    fun save(input: EntryInput) {
        val active = session ?: return
        if (ui.busy || ui.page !in setOf(Page.ADD, Page.EDIT)) return
        // Freeze the identity/version before launching IO; an edit must never fall back to insertion.
        val original = if (ui.page == Page.EDIT) ui.selected ?: return else null
        if (original != null && input == EntryInput(original.title, original.username, original.password, original.url, original.notes)) {
            cancelEdit()
            return
        }
        // 与表单顺序一致。只定位第一个错误，保留原值，不把输入拼入提示。
        fun String.exceeds(limit: Int) = codePointCount(0, length) > limit
        when {
            input.title.isEmpty() -> return reject(InputField.TITLE, "请填写名称")
            input.title.exceeds(100) -> return reject(InputField.TITLE, "名称最多 100 个字符")
            input.username.exceeds(256) -> return reject(InputField.USERNAME, "账号最多 256 个字符")
            input.password.isEmpty() -> return reject(InputField.PASSWORD, "请输入或生成密码")
            input.password.exceeds(1024) -> return reject(InputField.PASSWORD, "密码最多 1024 个字符")
            input.url.exceeds(2048) -> return reject(InputField.URL, "网址最多 2048 个字符")
            input.notes.exceeds(10000) -> return reject(InputField.NOTES, "备注最多 10000 个字符")
        }
        val epoch = ui.epoch
        ui = ui.copy(busy = true, error = null, fieldError = null, message = null)
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching { active.saveEntry(input, original?.id, original?.version) }
            }
            if (ui.epoch != epoch) return@launch
            result.fold(onSuccess = {
                ui = ui.copy(page = Page.DETAIL, busy = false, selected = it,
                    entries = active.listEntries(ui.query), message = "已保存")
            }, onFailure = {
                val message = when ((it as? VaultException)?.reason) {
                    VaultFailure.INVALID_INPUT -> "请检查字符和长度后重试。输入已保留。"
                    VaultFailure.CONFLICT -> "密码库已变化，请重新解锁后核对记录。锁定会丢弃未保存的修改。"
                    else -> "保存结果未确认。请检查可用空间，重新解锁后核对记录，未保存再重试。锁定会丢弃未保存的修改。"
                }
                ui = ui.copy(busy = false, error = message)
            })
        }
    }

    fun list() {
        if (session != null && !ui.busy) ui = ui.navigate(Page.LIST)
    }

    fun help() { if (!ui.busy) ui = ui.navigate(Page.HELP) }
    fun leaveHelp() { ui = ui.copy(page = if (session == null) Page.AUTH else Page.LIST) }
    fun clearMessage() { if (ui.message != null) ui = ui.copy(message = null) }

    fun authorized(epoch: Long, id: String, version: Long): Boolean =
        session != null && ui.epoch == epoch && ui.page == Page.DETAIL &&
            ui.selected?.id == id && ui.selected?.version == version

    fun credential(epoch: Long, id: String, version: Long, includePassword: Boolean): String? {
        if (!authorized(epoch, id, version)) return null
        val entry = session?.getEntry(id)?.takeIf { it.version == version } ?: return null
        touch()
        return if (includePassword) entry.password else entry.username
    }

    fun lock() {
        // Revoke UI authorization before any disk operation completes. Old callbacks cannot restore it.
        val active = session
        session = null
        ui = VaultUi(exists = repository.exists(), epoch = ui.epoch + 1,
            busy = authenticationPending, waitSeconds = throttle.remainingSeconds())
        active?.close()
    }

    override fun onCleared() { session?.close() }
}
