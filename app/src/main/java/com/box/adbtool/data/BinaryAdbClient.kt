package com.box.adbtool.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.util.concurrent.atomic.AtomicReference

enum class AdbEngineType(val displayName: String) {
    NATIVE_BINARY("内置 ADB"),
    KOTLIN_DADB("Kotlin 协议")
}

interface AdbClient {
    val isConnected: Boolean
    suspend fun connect(rawTarget: String): ConnectedDeviceInfo
    fun disconnect()
    fun stopActiveStream()
    suspend fun executeOnce(command: String): ShellCommandResult
    suspend fun executeStreaming(command: String, onLine: (String) -> Unit)
    suspend fun installApk(apkFile: File)
    suspend fun listInstalledApps(): List<InstalledApp>
    suspend fun uninstallApp(packageName: String)
}

class BinaryAdbClient(private val context: Context) : AdbClient {

    @Volatile
    private var currentEndpoint: String? = null

    private val activeProcess = AtomicReference<Process?>(null)

    override val isConnected: Boolean
        get() = currentEndpoint != null

    private fun resolveAdbBinary(): File {
        val binary = File(context.applicationInfo.nativeLibraryDir, "libadb.so")
        if (!binary.exists()) {
            throw IllegalStateException("未找到内置 ADB 二进制文件：${binary.absolutePath}")
        }
        return binary
    }

    private fun createProcessBuilder(vararg args: String): ProcessBuilder {
        val adbPath = resolveAdbBinary().absolutePath
        val pb = ProcessBuilder(listOf(adbPath) + args)
        val env = pb.environment()
        val homeDir = File(context.filesDir, "adb_home").apply { mkdirs() }
        val tmpDir = File(context.cacheDir, "adb_tmp").apply { mkdirs() }
        env["HOME"] = homeDir.absolutePath
        env["TMPDIR"] = tmpDir.absolutePath
        env["LD_LIBRARY_PATH"] = context.applicationInfo.nativeLibraryDir
        pb.redirectErrorStream(true)
        return pb
    }

    private fun runAdbSync(vararg args: String): ShellCommandResult {
        val process = createProcessBuilder(*args).start()
        val output = process.inputStream.bufferedReader().use { it.readText() }
        val exitCode = process.waitFor()
        return ShellCommandResult(exitCode = exitCode, output = output)
    }

    /**
     * 确保当前 endpoint 处于 online (device) 状态。
     * 手机切后台选 APK 或停止 logcat 后，内置 adb daemon 偶尔会变为 offline，这里自动重连恢复。
     */
    private suspend fun ensureOnline(ep: String) {
        val devicesOut = runAdbSync("devices").output
        val isOnline = devicesOut.lineSequence().any { line ->
            val trimmed = line.trim()
            trimmed.startsWith(ep) && trimmed.endsWith("device") && !trimmed.contains("offline")
        }
        if (isOnline) return

        runCatching { runAdbSync("disconnect", ep) }
        delay(150)
        val reconnect = runAdbSync("connect", ep)
        val out = reconnect.output.trim()
        if (reconnect.exitCode != 0 ||
            (!out.contains("connected to", ignoreCase = true) && !out.contains("already connected", ignoreCase = true))
        ) {
            throw IllegalStateException(out.ifEmpty { "自动重连失败 (exit=${reconnect.exitCode})" })
        }
        delay(200)
    }

    private suspend fun runAdbWithRetry(ep: String, vararg args: String): ShellCommandResult {
        ensureOnline(ep)
        var res = runAdbSync(*args)
        if (res.exitCode != 0 && isOfflineError(res.output)) {
            runCatching { runAdbSync("disconnect", ep) }
            delay(200)
            runAdbSync("connect", ep)
            delay(250)
            res = runAdbSync(*args)
        }
        return res
    }

    private fun isOfflineError(output: String): Boolean {
        return output.contains("offline", ignoreCase = true) ||
            output.contains("not found", ignoreCase = true) ||
            output.contains("closed", ignoreCase = true)
    }

    override suspend fun connect(rawTarget: String): ConnectedDeviceInfo = withContext(Dispatchers.IO) {
        disconnect()
        val (host, port) = AdbManager.parseEndpoint(rawTarget)
        val endpoint = "$host:$port"
        val res = runAdbSync("connect", endpoint)
        val out = res.output.trim()
        if (res.exitCode != 0 || (!out.contains("connected to", ignoreCase = true) && !out.contains("already connected", ignoreCase = true))) {
            throw IllegalStateException(out.ifEmpty { "ADB 连接失败 (exit=${res.exitCode})" })
        }
        currentEndpoint = endpoint
        try {
            val model = executeOnce("getprop ro.product.model").output.trim().ifEmpty { "Android Device" }
            val release = executeOnce("getprop ro.build.version.release").output.trim().ifEmpty { "?" }
            ConnectedDeviceInfo(
                host = host,
                port = port,
                model = model,
                androidVersion = release
            )
        } catch (e: Exception) {
            currentEndpoint = null
            throw e
        }
    }

    override fun disconnect() {
        stopActiveStream()
        val ep = currentEndpoint
        currentEndpoint = null
        if (ep != null) {
            runCatching { runAdbSync("disconnect", ep) }
        }
    }

    override fun stopActiveStream() {
        activeProcess.getAndSet(null)?.let { proc ->
            runCatching { proc.destroy() }
            runCatching { proc.destroyForcibly() }
        }
    }

    override suspend fun executeOnce(command: String): ShellCommandResult = withContext(Dispatchers.IO) {
        val ep = currentEndpoint ?: throw IllegalStateException("未连接到机顶盒")
        runAdbWithRetry(ep, "-s", ep, "shell", command)
    }

    override suspend fun executeStreaming(command: String, onLine: (String) -> Unit) = withContext(Dispatchers.IO) {
        val ep = currentEndpoint ?: throw IllegalStateException("未连接到机顶盒")
        stopActiveStream()
        ensureOnline(ep)
        val process = createProcessBuilder("-s", ep, "shell", command).start()
        activeProcess.set(process)
        try {
            BufferedReader(InputStreamReader(process.inputStream)).use { reader ->
                while (isActive) {
                    val line = reader.readLine() ?: break
                    onLine(line)
                }
            }
        } finally {
            activeProcess.compareAndSet(process, null)
            runCatching { process.destroy() }
            runCatching { process.destroyForcibly() }
        }
    }

    override suspend fun installApk(apkFile: File) = withContext(Dispatchers.IO) {
        val ep = currentEndpoint ?: throw IllegalStateException("未连接到机顶盒")
        // 1. 优先尝试标准 adb install -r（带自动 offline 重连）
        val directRes = runAdbWithRetry(ep, "-s", ep, "install", "-r", apkFile.absolutePath)
        if (directRes.exitCode == 0 && directRes.output.contains("Success", ignoreCase = true)) {
            return@withContext
        }

        // 2. 若失败，使用更稳定的 push + pm install -r 兜底
        val remotePath = "/data/local/tmp/box_adb_install.apk"
        val pushRes = runAdbWithRetry(ep, "-s", ep, "push", apkFile.absolutePath, remotePath)
        if (pushRes.exitCode != 0) {
            throw IllegalStateException(
                pushRes.output.trim().ifEmpty { directRes.output.trim().ifEmpty { "推送 APK 失败" } }
            )
        }
        try {
            val installRes = runAdbWithRetry(ep, "-s", ep, "shell", "pm install -r $remotePath")
            if (installRes.exitCode != 0 || !installRes.output.contains("Success", ignoreCase = true)) {
                throw IllegalStateException(installRes.output.trim().ifEmpty { "安装失败 (exit=${installRes.exitCode})" })
            }
        } finally {
            runCatching { runAdbSync("-s", ep, "shell", "rm -f $remotePath") }
        }
    }

    override suspend fun listInstalledApps(): List<InstalledApp> = withContext(Dispatchers.IO) {
        val ep = currentEndpoint ?: throw IllegalStateException("未连接到机顶盒")

        // 1. 优先通过 2.8KB app_lister.dex 获取机顶盒所有应用的真实名称（中文/英文）
        val dexApps = runCatching {
            val localDex = AdbManager.extractAppListerDex(context)
            val pushRes = runAdbWithRetry(ep, "-s", ep, "push", localDex.absolutePath, AdbManager.REMOTE_LISTER_DEX)
            if (pushRes.exitCode == 0) {
                val listRes = runAdbWithRetry(
                    ep,
                    "-s",
                    ep,
                    "shell",
                    "CLASSPATH=${AdbManager.REMOTE_LISTER_DEX} app_process /system/bin com.box.adbtool.remote.AppLister"
                )
                AdbManager.parseAppListerOutput(listRes.output)
            } else {
                emptyList()
            }
        }.getOrDefault(emptyList())

        if (dexApps.isNotEmpty()) {
            return@withContext dexApps
        }

        // 2. 降级方案：pm list packages
        val allOutput = executeOnce("pm list packages").output
        val thirdPartyOutput = executeOnce("pm list packages -3").output
        val thirdPartySet = AdbManager.parsePackages(thirdPartyOutput).toSet()
        val allPackages = AdbManager.parsePackages(allOutput)
        allPackages.map { pkg ->
            InstalledApp(packageName = pkg, appName = pkg, isSystem = pkg !in thirdPartySet)
        }.sortedWith(compareBy<InstalledApp> { it.isSystem }.thenBy { it.appName.lowercase() })
    }

    override suspend fun uninstallApp(packageName: String) = withContext(Dispatchers.IO) {
        val ep = currentEndpoint ?: throw IllegalStateException("未连接到机顶盒")
        val res = runAdbWithRetry(ep, "-s", ep, "uninstall", packageName)
        if (res.exitCode != 0 || !res.output.contains("Success", ignoreCase = true)) {
            throw IllegalStateException(res.output.trim().ifEmpty { "卸载失败 (exit=${res.exitCode})" })
        }
    }
}
