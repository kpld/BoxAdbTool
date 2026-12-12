package com.box.adbtool.data

import android.content.Context
import dadb.AdbKeyPair
import dadb.AdbShellPacket
import dadb.AdbShellStream
import dadb.AdbStream
import dadb.Dadb
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.atomic.AtomicReference

data class ConnectedDeviceInfo(
    val host: String,
    val port: Int,
    val model: String,
    val androidVersion: String
) {
    val endpoint: String get() = "$host:$port"
}

data class InstalledApp(
    val packageName: String,
    val appName: String,
    val isSystem: Boolean
)

data class ShellCommandResult(
    val exitCode: Int,
    val output: String
)

class DadbClient(private val context: Context) : AdbClient {

    @Volatile
    private var dadb: Dadb? = null

    @Volatile
    private var lastHost: String? = null

    @Volatile
    private var lastPort: Int = AdbManager.DEFAULT_ADB_PORT

    private val activeShellStream = AtomicReference<AdbShellStream?>(null)
    private val activeRawStream = AtomicReference<AdbStream?>(null)

    override val isConnected: Boolean
        get() = dadb != null

    private fun getOrCreateKeyPair(): AdbKeyPair {
        val keyDir = File(context.filesDir, "adb_keys").apply { mkdirs() }
        val privateKey = File(keyDir, "adbkey")
        val publicKey = File(keyDir, "adbkey.pub")
        if (!privateKey.exists() || !publicKey.exists()) {
            AdbKeyPair.generate(privateKey, publicKey)
        }
        return AdbKeyPair.read(privateKey, publicKey)
    }

    private fun reconnectIfPossible(): Dadb {
        val host = lastHost ?: throw IllegalStateException("未连接到机顶盒")
        runCatching { dadb?.close() }
        val client = Dadb.create(host, lastPort, getOrCreateKeyPair())
        dadb = client
        return client
    }

    override suspend fun connect(rawTarget: String): ConnectedDeviceInfo = withContext(Dispatchers.IO) {
        disconnect()
        val (host, port) = AdbManager.parseEndpoint(rawTarget)
        val keyPair = getOrCreateKeyPair()
        val client = Dadb.create(host, port, keyPair)
        try {
            val model = client.shell("getprop ro.product.model").output.trim().ifEmpty { "Android Device" }
            val release = client.shell("getprop ro.build.version.release").output.trim().ifEmpty { "?" }
            dadb = client
            lastHost = host
            lastPort = port
            ConnectedDeviceInfo(
                host = host,
                port = port,
                model = model,
                androidVersion = release
            )
        } catch (e: Exception) {
            runCatching { client.close() }
            throw e
        }
    }

    override fun disconnect() {
        stopActiveStream()
        runCatching { dadb?.close() }
        dadb = null
        lastHost = null
    }

    override fun stopActiveStream() {
        activeShellStream.getAndSet(null)?.let { stream ->
            runCatching { stream.close() }
        }
        activeRawStream.getAndSet(null)?.let { stream ->
            runCatching { stream.close() }
        }
    }

    override suspend fun executeOnce(command: String): ShellCommandResult = withContext(Dispatchers.IO) {
        val client = dadb ?: throw IllegalStateException("未连接到机顶盒")
        val response = try {
            client.shell(command)
        } catch (_: Exception) {
            reconnectIfPossible().shell(command)
        }
        ShellCommandResult(
            exitCode = response.exitCode,
            output = response.allOutput
        )
    }

    override suspend fun executeStreaming(
        command: String,
        onLine: (String) -> Unit
    ) = withContext(Dispatchers.IO) {
        val client = dadb ?: throw IllegalStateException("未连接到机顶盒")
        stopActiveStream()

        val usedV2 = runCatching {
            val stream = client.openShell(command)
            activeShellStream.set(stream)
            try {
                val pending = StringBuilder()
                while (isActive) {
                    val packet = stream.read()
                    when (packet) {
                        is AdbShellPacket.StdOut -> emitLines(pending, packet.payload.decodeToString(), onLine)
                        is AdbShellPacket.StdError -> emitLines(pending, packet.payload.decodeToString(), onLine)
                        is AdbShellPacket.Exit -> {
                            if (pending.isNotEmpty()) {
                                onLine(pending.toString())
                                pending.clear()
                            }
                            break
                        }
                    }
                }
            } finally {
                activeShellStream.compareAndSet(stream, null)
                runCatching { stream.close() }
            }
        }

        if (usedV2.isFailure) {
            val stream = client.open("shell:$command")
            activeRawStream.set(stream)
            try {
                val source = stream.source
                while (isActive) {
                    val line = source.readUtf8Line() ?: break
                    onLine(line)
                }
            } finally {
                activeRawStream.compareAndSet(stream, null)
                runCatching { stream.close() }
            }
        }
    }

    private fun emitLines(buffer: StringBuilder, chunk: String, onLine: (String) -> Unit) {
        buffer.append(chunk)
        var newlineIdx = buffer.indexOf("\n")
        while (newlineIdx >= 0) {
            val line = buffer.substring(0, newlineIdx).trimEnd('\r')
            onLine(line)
            buffer.delete(0, newlineIdx + 1)
            newlineIdx = buffer.indexOf("\n")
        }
    }

    override suspend fun installApk(apkFile: File) = withContext(Dispatchers.IO) {
        val client = dadb ?: throw IllegalStateException("未连接到机顶盒")
        try {
            client.install(apkFile)
        } catch (_: Exception) {
            reconnectIfPossible().install(apkFile)
        }
    }

    override suspend fun listInstalledApps(): List<InstalledApp> = withContext(Dispatchers.IO) {
        val client = dadb ?: throw IllegalStateException("未连接到机顶盒")

        val dexApps = runCatching {
            val localDex = AdbManager.extractAppListerDex(context)
            client.push(localDex, AdbManager.REMOTE_LISTER_DEX)
            val res = client.shell(
                "CLASSPATH=${AdbManager.REMOTE_LISTER_DEX} app_process /system/bin com.box.adbtool.remote.AppLister"
            )
            AdbManager.parseAppListerOutput(res.allOutput)
        }.getOrDefault(emptyList())

        if (dexApps.isNotEmpty()) {
            return@withContext dexApps
        }

        val allOutput = executeOnce("pm list packages").output
        val thirdPartyOutput = executeOnce("pm list packages -3").output

        val thirdPartySet = AdbManager.parsePackages(thirdPartyOutput).toSet()
        val allPackages = AdbManager.parsePackages(allOutput)

        allPackages.map { pkg ->
            InstalledApp(
                packageName = pkg,
                appName = pkg,
                isSystem = pkg !in thirdPartySet
            )
        }.sortedWith(compareBy<InstalledApp> { it.isSystem }.thenBy { it.appName.lowercase() })
    }

    override suspend fun uninstallApp(packageName: String) = withContext(Dispatchers.IO) {
        val client = dadb ?: throw IllegalStateException("未连接到机顶盒")
        try {
            client.uninstall(packageName)
        } catch (_: Exception) {
            reconnectIfPossible().uninstall(packageName)
        }
    }
}

class AdbManager(context: Context) {

    private val binaryClient = BinaryAdbClient(context)
    private val dadbClient = DadbClient(context)

    @Volatile
    var engineType: AdbEngineType = AdbEngineType.NATIVE_BINARY
        private set

    private val activeClient: AdbClient
        get() = when (engineType) {
            AdbEngineType.NATIVE_BINARY -> binaryClient
            AdbEngineType.KOTLIN_DADB -> dadbClient
        }

    fun setEngine(type: AdbEngineType) {
        if (engineType != type) {
            disconnect()
            engineType = type
        }
    }

    suspend fun connect(rawTarget: String): ConnectedDeviceInfo = activeClient.connect(rawTarget)
    fun disconnect() {
        binaryClient.disconnect()
        dadbClient.disconnect()
    }
    fun stopActiveStream() = activeClient.stopActiveStream()
    suspend fun executeOnce(command: String): ShellCommandResult = activeClient.executeOnce(command)
    suspend fun executeStreaming(command: String, onLine: (String) -> Unit) =
        activeClient.executeStreaming(command, onLine)
    suspend fun installApk(apkFile: File) = activeClient.installApk(apkFile)
    suspend fun listInstalledApps(): List<InstalledApp> = activeClient.listInstalledApps()
    suspend fun uninstallApp(packageName: String) = activeClient.uninstallApp(packageName)

    companion object {
        const val DEFAULT_ADB_PORT = 5555
        const val REMOTE_LISTER_DEX = "/data/local/tmp/app_lister.dex"

        fun extractAppListerDex(context: Context): File {
            val outFile = File(context.cacheDir, "app_lister.dex")
            if (!outFile.exists() || outFile.length() == 0L) {
                context.assets.open("app_lister.dex").use { input ->
                    outFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
            }
            return outFile
        }

        fun parseAppListerOutput(raw: String): List<InstalledApp> {
            return raw.lineSequence()
                .map { it.trimEnd('\r', '\n') }
                .filter { it.startsWith("APP\t") }
                .mapNotNull { line ->
                    val parts = line.split('\t', limit = 4)
                    if (parts.size < 3) return@mapNotNull null
                    val pkg = parts[1].trim()
                    val isSys = parts[2].trim() == "1"
                    val label = parts.getOrNull(3)?.trim().orEmpty().ifEmpty { pkg }
                    if (pkg.isEmpty()) null else InstalledApp(pkg, label, isSys)
                }
                .distinctBy { it.packageName }
                .sortedWith(compareBy<InstalledApp> { it.isSystem }.thenBy { it.appName.lowercase() })
                .toList()
        }

        fun parsePackages(raw: String): List<String> {
            return raw.lineSequence()
                .map { it.trim() }
                .filter { it.startsWith("package:") }
                .map { it.removePrefix("package:").trim() }
                .filter { it.isNotEmpty() }
                .distinct()
                .toList()
        }

        fun parseEndpoint(raw: String): Pair<String, Int> {
            val trimmed = raw.trim()
            require(trimmed.isNotEmpty()) { "请输入机顶盒 IP 地址" }
            val idx = trimmed.lastIndexOf(':')
            return if (idx > 0 && idx < trimmed.length - 1) {
                val host = trimmed.substring(0, idx).trim()
                val port = trimmed.substring(idx + 1).trim().toIntOrNull()
                    ?: throw IllegalArgumentException("端口号格式不正确")
                host to port
            } else {
                trimmed to DEFAULT_ADB_PORT
            }
        }
    }
}
