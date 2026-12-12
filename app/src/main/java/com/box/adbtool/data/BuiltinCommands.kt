package com.box.adbtool.data

data class BuiltinCommand(
    val title: String,
    val titleEn: String,
    val command: String,
    val category: String,
    val categoryEn: String,
    val description: String,
    val descriptionEn: String,
    val isStreaming: Boolean = false
)

object BuiltinCommands {

    val all: List<BuiltinCommand> = listOf(
        // 日志调试
        BuiltinCommand(
            title = "实时 Logcat",
            titleEn = "Live Logcat",
            command = "logcat -v time",
            category = "日志调试",
            categoryEn = "Logs & Debug",
            description = "实时流式查看系统与应用日志",
            descriptionEn = "Stream live system and app logs with timestamps",
            isStreaming = true
        ),
        BuiltinCommand(
            title = "仅错误日志 (Error)",
            titleEn = "Errors Only",
            command = "logcat -v time *:E",
            category = "日志调试",
            categoryEn = "Logs & Debug",
            description = "只输出 Error 及以上级别日志",
            descriptionEn = "Stream Error level and above logs only",
            isStreaming = true
        ),
        BuiltinCommand(
            title = "最近 200 行日志",
            titleEn = "Last 200 Lines",
            command = "logcat -d -t 200 -v time",
            category = "日志调试",
            categoryEn = "Logs & Debug",
            description = "一次性拉取最近 200 行日志并自动结束",
            descriptionEn = "Dump the latest 200 logcat lines and exit"
        ),
        BuiltinCommand(
            title = "清空日志缓存",
            titleEn = "Clear Logcat",
            command = "logcat -c",
            category = "日志调试",
            categoryEn = "Logs & Debug",
            description = "清空机顶盒当前 logcat 缓冲区",
            descriptionEn = "Clear the device logcat buffer"
        ),

        // 系统与硬件
        BuiltinCommand(
            title = "设备型号与系统",
            titleEn = "Device Info",
            command = "echo Model: \$(getprop ro.product.model); echo Android: \$(getprop ro.build.version.release) \\(SDK \$(getprop ro.build.version.sdk)\\); echo ABI: \$(getprop ro.product.cpu.abilist)",
            category = "系统与硬件",
            categoryEn = "System & Hardware",
            description = "查看机顶盒型号、Android 版本与 CPU 架构",
            descriptionEn = "Show model, Android version, and CPU ABI"
        ),
        BuiltinCommand(
            title = "存储空间 (df -h)",
            titleEn = "Storage (df -h)",
            command = "df -h /data / /vendor 2>/dev/null || df -h",
            category = "系统与硬件",
            categoryEn = "System & Hardware",
            description = "查看机身存储各分区容量与剩余空间",
            descriptionEn = "Check partition capacity and free space"
        ),
        BuiltinCommand(
            title = "内存占用",
            titleEn = "Memory Info",
            command = "head -n 5 /proc/meminfo",
            category = "系统与硬件",
            categoryEn = "System & Hardware",
            description = "查看总内存与当前可用内存",
            descriptionEn = "Show total and available RAM"
        ),
        BuiltinCommand(
            title = "有线网口速率",
            titleEn = "Ethernet Speed",
            command = "echo Speed: \$(cat /sys/class/net/eth0/speed 2>/dev/null) Mbps; echo Duplex: \$(cat /sys/class/net/eth0/duplex 2>/dev/null)",
            category = "系统与硬件",
            categoryEn = "System & Hardware",
            description = "查看有线网卡当前协商速率（100/1000 Mbps）",
            descriptionEn = "Check negotiated eth0 link speed and duplex"
        ),
        BuiltinCommand(
            title = "网络接口与 IP",
            titleEn = "Network & IP",
            command = "ip -4 addr show",
            category = "系统与硬件",
            categoryEn = "System & Hardware",
            description = "查看机顶盒各网卡 IPv4 地址",
            descriptionEn = "List IPv4 addresses of network interfaces"
        ),
        BuiltinCommand(
            title = "显示分辨率与 DPI",
            titleEn = "Display & DPI",
            command = "wm size; wm density",
            category = "系统与硬件",
            categoryEn = "System & Hardware",
            description = "查看当前输出分辨率和屏幕密度",
            descriptionEn = "Show current screen resolution and density"
        ),

        // 应用与电源
        BuiltinCommand(
            title = "第三方应用列表",
            titleEn = "3rd-Party Apps",
            command = "pm list packages -3",
            category = "应用与电源",
            categoryEn = "Apps & Power",
            description = "列出机顶盒已安装的第三方应用包名",
            descriptionEn = "List installed third-party package names"
        ),
        BuiltinCommand(
            title = "当前前台界面",
            titleEn = "Current Focus",
            command = "dumpsys window | grep -E 'mCurrentFocus|mFocusedApp'",
            category = "应用与电源",
            categoryEn = "Apps & Power",
            description = "查看当前正在显示的 Activity 名称",
            descriptionEn = "Inspect the foreground Activity window"
        ),
        BuiltinCommand(
            title = "重启机顶盒",
            titleEn = "Reboot Box",
            command = "reboot",
            category = "应用与电源",
            categoryEn = "Apps & Power",
            description = "立即重启机顶盒（连接将断开）",
            descriptionEn = "Reboot the set-top box immediately"
        )
    )

    val quickShortcuts: List<BuiltinCommand> = listOf(
        all[0], // 实时 Logcat
        all[1], // 仅错误日志
        all[3], // 清空日志缓存
        all[5], // 存储空间
        all[6], // 内存占用
        all[7], // 有线网口速率
        all[4]  // 设备型号与系统
    )

    fun normalizeShellCommand(rawInput: String): String {
        var cmd = rawInput.trim()
        if (cmd.startsWith("adb ", ignoreCase = true)) {
            cmd = cmd.removePrefix("adb").trim()
        }
        if (cmd.startsWith("-s ", ignoreCase = true)) {
            val parts = cmd.split(Regex("\\s+"), limit = 3)
            cmd = if (parts.size >= 3) parts[2].trim() else ""
        }
        if (cmd.startsWith("shell ", ignoreCase = true)) {
            cmd = cmd.substring(6).trim()
        }
        return cmd
    }

    fun isStreamingCommand(normalizedCmd: String): Boolean {
        val tokens = normalizedCmd.trim().split(Regex("\\s+"))
        val head = tokens.firstOrNull()?.lowercase() ?: return false
        return when (head) {
            "logcat" -> {
                val oneShotFlags = setOf("-d", "-c", "-g", "--help", "-h")
                tokens.none { it in oneShotFlags }
            }
            "top" -> tokens.none { it == "-n" }
            "dmesg" -> tokens.any { it == "-w" || it == "--follow" }
            else -> false
        }
    }
}
