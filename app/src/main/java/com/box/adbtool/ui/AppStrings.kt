package com.box.adbtool.ui

import androidx.compose.runtime.staticCompositionLocalOf
import com.box.adbtool.data.AdbEngineType
import com.box.adbtool.data.BuiltinCommand

enum class AppLanguage {
    ZH, EN
}

data class AppStrings(
    val appTitle: String,
    val langToggleLabel: String,
    val ipFieldLabel: String,
    val historyDesc: String,
    val deleteDesc: String,
    val connect: String,
    val disconnect: String,
    val engineLabel: String,
    val engineNative: String,
    val engineKotlin: String,
    val statusConnectedPrefix: String,
    val statusConnecting: String,
    val statusDisconnected: String,
    val btnBuiltinCmds: String,
    val btnInstallApk: String,
    val btnUninstallApp: String,
    val cmdPlaceholder: String,
    val btnRun: String,
    val btnStop: String,
    val filterPlaceholder: String,
    val autoScrollDesc: String,
    val btnCopy: String,
    val exportDesc: String,
    val clearDesc: String,
    val noOutput: String,
    val dialogBuiltinTitle: String,
    val dialogClose: String,
    val dialogCancel: String,
    val dialogInstalledTitle: (Int) -> String,
    val refreshDesc: String,
    val searchPkgPlaceholder: String,
    val chipAllApps: String,
    val chipThirdPartyOnly: String,
    val noMatchingApps: String,
    val tagSystemApp: String,
    val tagThirdPartyApp: String,
    val uninstallDesc: String,
    val confirmUninstallTitle: String,
    val confirmUninstallBody: (String, Boolean) -> String,
    val confirmUninstallAction: String,
    val initialHintLog: String,
    val toastConnectFirst: String,
    val toastFilledConnectFirst: String,
    val toastEnterIp: String,
    val toastEnterCmd: String,
    val toastInstallingWait: String,
    val toastNoLogsExport: String,
    val toastCopiedLines: (Int) -> String,
    val toastConnected: (String) -> String,
    val toastConnectFailed: (String) -> String,
    val toastInstallSuccess: (String) -> String,
    val toastInstallFailed: (String) -> String,
    val toastLoadAppsFailed: (String) -> String,
    val toastUninstallSuccess: (String) -> String,
    val toastUninstallFailed: (String) -> String,
    val toastExportFailed: (String) -> String,
    val shareChooserTitle: String
)

val ZhStrings = AppStrings(
    appTitle = "BoxAdbTool",
    langToggleLabel = "EN",
    ipFieldLabel = "机顶盒 IP（默认 :5555）",
    historyDesc = "历史记录",
    deleteDesc = "删除",
    connect = "连接",
    disconnect = "断开",
    engineLabel = "引擎：",
    engineNative = "内置 ADB",
    engineKotlin = "Kotlin 协议",
    statusConnectedPrefix = "已连接：",
    statusConnecting = "正在通过 ADB 协议握手...",
    statusDisconnected = "未连接机顶盒",
    btnBuiltinCmds = "内置命令",
    btnInstallApk = "安装APK",
    btnUninstallApp = "卸载App",
    cmdPlaceholder = "输入 logcat、df -h 等（可省去 shell）",
    btnRun = "执行",
    btnStop = "停止",
    filterPlaceholder = "过滤关键词...",
    autoScrollDesc = "自动滚到底部",
    btnCopy = "复制",
    exportDesc = "导出日志",
    clearDesc = "清屏",
    noOutput = "暂无输出",
    dialogBuiltinTitle = "内置命令",
    dialogClose = "关闭",
    dialogCancel = "取消",
    dialogInstalledTitle = { count -> "机顶盒已安装 App ($count)" },
    refreshDesc = "刷新",
    searchPkgPlaceholder = "搜索应用名或包名...",
    chipAllApps = "全部应用",
    chipThirdPartyOnly = "仅第三方",
    noMatchingApps = "没有匹配的应用",
    tagSystemApp = "系统应用",
    tagThirdPartyApp = "第三方应用",
    uninstallDesc = "卸载",
    confirmUninstallTitle = "确认卸载",
    confirmUninstallBody = { pkg, isSystem ->
        buildString {
            append("确定要从机顶盒卸载以下应用吗？\n\n")
            append(pkg)
            if (isSystem) {
                append("\n\n注意：这是系统应用，卸载可能失败或影响系统功能。")
            }
        }
    },
    confirmUninstallAction = "确认卸载",
    initialHintLog = "[提示] 请输入机顶盒 IP（默认端口 5555）并点击连接。",
    toastConnectFirst = "请先连接机顶盒",
    toastFilledConnectFirst = "已填入命令，请先连接机顶盒",
    toastEnterIp = "请输入机顶盒 IP 地址",
    toastEnterCmd = "请输入要执行的命令",
    toastInstallingWait = "正在安装中，请稍候",
    toastNoLogsExport = "当前没有可导出的日志",
    toastCopiedLines = { n -> "已复制 $n 行日志" },
    toastConnected = { m -> "已连接 $m" },
    toastConnectFailed = { e -> "连接失败: $e" },
    toastInstallSuccess = { f -> "安装成功: $f" },
    toastInstallFailed = { e -> "安装失败: $e" },
    toastLoadAppsFailed = { e -> "获取应用列表失败: $e" },
    toastUninstallSuccess = { p -> "已卸载 $p" },
    toastUninstallFailed = { e -> "卸载失败: $e" },
    toastExportFailed = { e -> "导出失败: $e" },
    shareChooserTitle = "导出日志"
)

val EnStrings = AppStrings(
    appTitle = "BoxAdbTool",
    langToggleLabel = "中文",
    ipFieldLabel = "Box IP (default :5555)",
    historyDesc = "History",
    deleteDesc = "Delete",
    connect = "Connect",
    disconnect = "Disconnect",
    engineLabel = "Engine:",
    engineNative = "Built-in ADB",
    engineKotlin = "Kotlin ADB",
    statusConnectedPrefix = "Connected: ",
    statusConnecting = "Connecting via ADB...",
    statusDisconnected = "Disconnected",
    btnBuiltinCmds = "Presets",
    btnInstallApk = "Install APK",
    btnUninstallApp = "Uninstall",
    cmdPlaceholder = "Enter logcat, df -h... (shell optional)",
    btnRun = "Run",
    btnStop = "Stop",
    filterPlaceholder = "Filter logs...",
    autoScrollDesc = "Auto-scroll to bottom",
    btnCopy = "Copy",
    exportDesc = "Export logs",
    clearDesc = "Clear",
    noOutput = "No output",
    dialogBuiltinTitle = "Built-in Commands",
    dialogClose = "Close",
    dialogCancel = "Cancel",
    dialogInstalledTitle = { count -> "Installed Apps ($count)" },
    refreshDesc = "Refresh",
    searchPkgPlaceholder = "Search app name or package...",
    chipAllApps = "All Apps",
    chipThirdPartyOnly = "3rd-Party",
    noMatchingApps = "No matching apps",
    tagSystemApp = "System App",
    tagThirdPartyApp = "User App",
    uninstallDesc = "Uninstall",
    confirmUninstallTitle = "Confirm Uninstall",
    confirmUninstallBody = { pkg, isSystem ->
        buildString {
            append("Uninstall this package from the set-top box?\n\n")
            append(pkg)
            if (isSystem) {
                append("\n\nWarning: This is a system app. Removing it may fail or break system features.")
            }
        }
    },
    confirmUninstallAction = "Uninstall",
    initialHintLog = "[Info] Enter the box IP (default port 5555) and tap Connect.",
    toastConnectFirst = "Please connect to the box first",
    toastFilledConnectFirst = "Command filled. Please connect first.",
    toastEnterIp = "Please enter the box IP address",
    toastEnterCmd = "Please enter a command",
    toastInstallingWait = "Installation in progress...",
    toastNoLogsExport = "No logs to export",
    toastCopiedLines = { n -> "Copied $n log lines" },
    toastConnected = { m -> "Connected to $m" },
    toastConnectFailed = { e -> "Connect failed: $e" },
    toastInstallSuccess = { f -> "Installed: $f" },
    toastInstallFailed = { e -> "Install failed: $e" },
    toastLoadAppsFailed = { e -> "Failed to load apps: $e" },
    toastUninstallSuccess = { p -> "Uninstalled $p" },
    toastUninstallFailed = { e -> "Uninstall failed: $e" },
    toastExportFailed = { e -> "Export failed: $e" },
    shareChooserTitle = "Export Logs"
)

fun stringsFor(language: AppLanguage): AppStrings =
    if (language == AppLanguage.EN) EnStrings else ZhStrings

fun AdbEngineType.label(strings: AppStrings): String = when (this) {
    AdbEngineType.NATIVE_BINARY -> strings.engineNative
    AdbEngineType.KOTLIN_DADB -> strings.engineKotlin
}

fun BuiltinCommand.localizedTitle(language: AppLanguage): String =
    if (language == AppLanguage.EN) titleEn else title

fun BuiltinCommand.localizedCategory(language: AppLanguage): String =
    if (language == AppLanguage.EN) categoryEn else category

fun BuiltinCommand.localizedDescription(language: AppLanguage): String =
    if (language == AppLanguage.EN) descriptionEn else description

val LocalStrings = staticCompositionLocalOf { ZhStrings }
val LocalLanguage = staticCompositionLocalOf { AppLanguage.ZH }
