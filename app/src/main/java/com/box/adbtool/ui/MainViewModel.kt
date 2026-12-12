package com.box.adbtool.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.box.adbtool.data.AdbEngineType
import com.box.adbtool.data.AdbManager
import com.box.adbtool.data.BuiltinCommands
import com.box.adbtool.data.ConnectedDeviceInfo
import com.box.adbtool.data.DeviceHistoryStore
import com.box.adbtool.data.InstalledApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentLinkedQueue

data class MainUiState(
    val language: AppLanguage = AppLanguage.ZH,
    val ipInput: String = DeviceHistoryStore.DEFAULT_IP,
    val ipHistory: List<String> = listOf(DeviceHistoryStore.DEFAULT_IP),
    val engineType: AdbEngineType = AdbEngineType.NATIVE_BINARY,
    val isConnecting: Boolean = false,
    val connectedDevice: ConnectedDeviceInfo? = null,
    val commandInput: String = "logcat -v time",
    val isRunningCommand: Boolean = false,
    val isStreaming: Boolean = false,
    val isInstallingApk: Boolean = false,
    val logFilter: String = "",
    val autoScroll: Boolean = true,
    val logs: List<String> = listOf("[提示] 请输入机顶盒 IP（默认端口 5555）并点击连接。"),
    val showBuiltinDialog: Boolean = false,
    val showUninstallDialog: Boolean = false,
    val isLoadingApps: Boolean = false,
    val isUninstalling: Boolean = false,
    val installedApps: List<InstalledApp> = emptyList(),
    val appSearchQuery: String = "",
    val showSystemApps: Boolean = false
) {
    val isConnected: Boolean get() = connectedDevice != null
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val adbManager = AdbManager(appContext)
    private val historyStore = DeviceHistoryStore(appContext)

    private val initialLang = if (historyStore.getLanguageCode() == "en") AppLanguage.EN else AppLanguage.ZH

    private val _uiState = MutableStateFlow(
        MainUiState(
            language = initialLang,
            ipInput = historyStore.getLastTarget(),
            ipHistory = historyStore.getHistory(),
            logs = listOf(stringsFor(initialLang).initialHintLog)
        )
    )
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private val strings: AppStrings
        get() = stringsFor(_uiState.value.language)

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    private val _shareEvents = MutableSharedFlow<Intent>(extraBufferCapacity = 2)
    val shareEvents: SharedFlow<Intent> = _shareEvents.asSharedFlow()

    private var commandJob: Job? = null
    private var flushJob: Job? = null
    private val pendingLogQueue = ConcurrentLinkedQueue<String>()

    fun onIpInputChanged(value: String) {
        _uiState.update { it.copy(ipInput = value) }
    }

    fun toggleLanguage() {
        val next = if (_uiState.value.language == AppLanguage.ZH) AppLanguage.EN else AppLanguage.ZH
        historyStore.saveLanguageCode(if (next == AppLanguage.EN) "en" else "zh")
        _uiState.update { it.copy(language = next) }
    }

    fun onEngineChanged(type: AdbEngineType) {
        if (_uiState.value.isConnected || _uiState.value.isConnecting) return
        adbManager.setEngine(type)
        _uiState.update { it.copy(engineType = type) }
        appendLogImmediate("[引擎] 已切换为 ${type.displayName}")
    }

    fun onSelectHistoryIp(ip: String) {
        _uiState.update { it.copy(ipInput = ip) }
    }

    fun onRemoveHistoryIp(ip: String) {
        historyStore.removeTarget(ip)
        _uiState.update { it.copy(ipHistory = historyStore.getHistory()) }
    }

    fun onCommandInputChanged(value: String) {
        _uiState.update { it.copy(commandInput = value) }
    }

    fun onLogFilterChanged(value: String) {
        _uiState.update { it.copy(logFilter = value) }
    }

    fun onToggleAutoScroll() {
        _uiState.update { it.copy(autoScroll = !it.autoScroll) }
    }

    fun onClearLogs() {
        pendingLogQueue.clear()
        _uiState.update { it.copy(logs = emptyList()) }
    }

    fun setBuiltinDialogVisible(visible: Boolean) {
        _uiState.update { it.copy(showBuiltinDialog = visible) }
    }

    fun openUninstallDialog() {
        if (!_uiState.value.isConnected) {
            emitToast(strings.toastConnectFirst)
            return
        }
        _uiState.update {
            it.copy(
                showUninstallDialog = true,
                appSearchQuery = "",
                showSystemApps = false
            )
        }
        refreshInstalledApps()
    }

    fun closeUninstallDialog() {
        _uiState.update { it.copy(showUninstallDialog = false) }
    }

    fun onAppSearchChanged(query: String) {
        _uiState.update { it.copy(appSearchQuery = query) }
    }

    fun onToggleShowSystemApps(show: Boolean) {
        _uiState.update { it.copy(showSystemApps = show) }
    }

    fun connectOrDisconnect() {
        if (_uiState.value.isConnected) {
            disconnect()
        } else {
            connect()
        }
    }

    private fun connect() {
        val target = _uiState.value.ipInput.trim()
        if (target.isEmpty()) {
            emitToast(strings.toastEnterIp)
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isConnecting = true) }
            appendLogImmediate("[Connect] $target ...")
            try {
                val info = adbManager.connect(target)
                historyStore.saveTarget(target)
                _uiState.update {
                    it.copy(
                        isConnecting = false,
                        connectedDevice = info,
                        ipHistory = historyStore.getHistory()
                    )
                }
                appendLogImmediate("[连接成功] ${info.model} (Android ${info.androidVersion}) @ ${info.endpoint}")
                emitToast(strings.toastConnected(info.model))
            } catch (e: Exception) {
                _uiState.update { it.copy(isConnecting = false, connectedDevice = null) }
                val msg = e.message ?: e.javaClass.simpleName
                appendLogImmediate("[连接失败] $msg")
                emitToast(strings.toastConnectFailed(msg))
            }
        }
    }

    private fun disconnect() {
        stopCommand()
        viewModelScope.launch(Dispatchers.IO) {
            adbManager.disconnect()
            _uiState.update {
                it.copy(
                    connectedDevice = null,
                    installedApps = emptyList(),
                    showUninstallDialog = false
                )
            }
            appendLogImmediate("[断开] 已断开机顶盒连接")
        }
    }

    fun runCommand(rawCommand: String = _uiState.value.commandInput) {
        if (!_uiState.value.isConnected) {
            emitToast(strings.toastConnectFirst)
            return
        }
        val normalized = BuiltinCommands.normalizeShellCommand(rawCommand)
        if (normalized.isEmpty()) {
            emitToast(strings.toastEnterCmd)
            return
        }

        _uiState.update { it.copy(commandInput = normalized) }

        stopCommand()
        val streaming = BuiltinCommands.isStreamingCommand(normalized)
        appendLogImmediate("$ $normalized")

        commandJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isRunningCommand = true,
                    isStreaming = streaming
                )
            }
            if (streaming) {
                startLogFlusher()
                try {
                    adbManager.executeStreaming(normalized) { line ->
                        pendingLogQueue.add(line)
                    }
                    flushPendingLogs()
                    appendLogImmediate("[结束] 命令输出已停止")
                } catch (e: Exception) {
                    flushPendingLogs()
                    if (isActive) {
                        appendLogImmediate("[错误] ${e.message ?: e.javaClass.simpleName}")
                    }
                } finally {
                    stopLogFlusher()
                    _uiState.update { it.copy(isRunningCommand = false, isStreaming = false) }
                }
            } else {
                try {
                    val result = adbManager.executeOnce(normalized)
                    val lines = result.output.trimEnd().lines().filter { it.isNotEmpty() }
                    if (lines.isEmpty()) {
                        appendLogImmediate("[完成] (exit=${result.exitCode}，无文本输出)")
                    } else {
                        appendLogsImmediate(lines)
                        if (result.exitCode != 0) {
                            appendLogImmediate("[退出码] ${result.exitCode}")
                        }
                    }
                } catch (e: Exception) {
                    appendLogImmediate("[错误] ${e.message ?: e.javaClass.simpleName}")
                } finally {
                    _uiState.update { it.copy(isRunningCommand = false, isStreaming = false) }
                }
            }
        }
    }

    fun stopCommand() {
        adbManager.stopActiveStream()
        commandJob?.cancel()
        commandJob = null
        stopLogFlusher()
        flushPendingLogs()
        if (_uiState.value.isRunningCommand) {
            _uiState.update { it.copy(isRunningCommand = false, isStreaming = false) }
            appendLogImmediate("[已停止] 用户终止了当前命令")
        }
    }

    fun installApkFromUri(uri: Uri) {
        if (!_uiState.value.isConnected) {
            emitToast(strings.toastConnectFirst)
            return
        }
        if (_uiState.value.isInstallingApk) {
            emitToast(strings.toastInstallingWait)
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isInstallingApk = true) }
            val displayName = resolveDisplayName(uri) ?: "selected.apk"
            appendLogImmediate("[APK] $displayName ...")
            val tempFile = File(appContext.cacheDir, "install_${System.currentTimeMillis()}.apk")
            try {
                withContext(Dispatchers.IO) {
                    appContext.contentResolver.openInputStream(uri)?.use { input ->
                        tempFile.outputStream().use { output ->
                            input.copyTo(output)
                        }
                    } ?: throw IllegalStateException("Cannot open selected APK")
                }
                val sizeMb = String.format(Locale.US, "%.2f MB", tempFile.length() / (1024.0 * 1024.0))
                appendLogImmediate("[APK] $sizeMb -> installing...")
                adbManager.installApk(tempFile)
                appendLogImmediate("[安装成功] $displayName")
                emitToast(strings.toastInstallSuccess(displayName))
            } catch (e: Exception) {
                val msg = e.message ?: e.javaClass.simpleName
                appendLogImmediate("[安装失败] $msg")
                emitToast(strings.toastInstallFailed(msg))
            } finally {
                runCatching { tempFile.delete() }
                _uiState.update { it.copy(isInstallingApk = false) }
            }
        }
    }

    fun refreshInstalledApps() {
        if (!_uiState.value.isConnected) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingApps = true) }
            try {
                val apps = adbManager.listInstalledApps()
                _uiState.update { it.copy(isLoadingApps = false, installedApps = apps) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoadingApps = false) }
                val msg = e.message ?: e.javaClass.simpleName
                appendLogImmediate("[错误] $msg")
                emitToast(strings.toastLoadAppsFailed(msg))
            }
        }
    }

    fun uninstallPackage(packageName: String) {
        if (!_uiState.value.isConnected) {
            emitToast(strings.toastConnectFirst)
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isUninstalling = true) }
            appendLogImmediate("[Uninstall] $packageName ...")
            try {
                adbManager.uninstallApp(packageName)
                appendLogImmediate("[卸载成功] $packageName")
                emitToast(strings.toastUninstallSuccess(packageName))
                _uiState.update { state ->
                    state.copy(
                        isUninstalling = false,
                        installedApps = state.installedApps.filterNot { it.packageName == packageName }
                    )
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isUninstalling = false) }
                val msg = e.message ?: e.javaClass.simpleName
                appendLogImmediate("[卸载失败] $packageName -> $msg")
                emitToast(strings.toastUninstallFailed(msg))
            }
        }
    }

    fun getFilteredLogsText(): String {
        val state = _uiState.value
        val filter = state.logFilter.trim()
        val lines = if (filter.isEmpty()) {
            state.logs
        } else {
            state.logs.filter { it.contains(filter, ignoreCase = true) }
        }
        return lines.joinToString("\n")
    }

    fun exportLogsToTxt() {
        val content = getFilteredLogsText()
        if (content.isBlank()) {
            emitToast(strings.toastNoLogsExport)
            return
        }
        viewModelScope.launch {
            try {
                val file = withContext(Dispatchers.IO) {
                    val dir = File(appContext.cacheDir, "logs").apply { mkdirs() }
                    val ts = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
                    File(dir, "box_log_$ts.txt").apply { writeText(content) }
                }
                val uri = FileProvider.getUriForFile(
                    appContext,
                    "${appContext.packageName}.fileprovider",
                    file
                )
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, file.name)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                _shareEvents.tryEmit(Intent.createChooser(shareIntent, strings.shareChooserTitle))
            } catch (e: Exception) {
                emitToast(strings.toastExportFailed(e.message ?: "unknown"))
            }
        }
    }

    private fun startLogFlusher() {
        stopLogFlusher()
        flushJob = viewModelScope.launch {
            while (isActive) {
                delay(120)
                flushPendingLogs()
            }
        }
    }

    private fun stopLogFlusher() {
        flushJob?.cancel()
        flushJob = null
    }

    private fun flushPendingLogs() {
        if (pendingLogQueue.isEmpty()) return
        val batch = ArrayList<String>(256)
        while (true) {
            val item = pendingLogQueue.poll() ?: break
            batch.add(item)
            if (batch.size >= 500) break
        }
        if (batch.isNotEmpty()) {
            appendLogsImmediate(batch)
        }
    }

    private fun appendLogImmediate(line: String) {
        appendLogsImmediate(listOf(line))
    }

    private fun appendLogsImmediate(newLines: List<String>) {
        _uiState.update { state ->
            val combined = if (state.logs.size + newLines.size <= MAX_LOG_LINES) {
                state.logs + newLines
            } else {
                val dropCount = (state.logs.size + newLines.size) - MAX_LOG_LINES
                if (dropCount >= state.logs.size) {
                    newLines.takeLast(MAX_LOG_LINES)
                } else {
                    state.logs.subList(dropCount, state.logs.size) + newLines
                }
            }
            state.copy(logs = combined)
        }
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return runCatching {
            appContext.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        }.getOrNull()
    }

    private fun emitToast(message: String) {
        _toastEvents.tryEmit(message)
    }

    override fun onCleared() {
        super.onCleared()
        adbManager.disconnect()
    }

    companion object {
        private const val MAX_LOG_LINES = 3000
    }
}
