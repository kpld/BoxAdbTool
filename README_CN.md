# BoxAdbTool — 安卓机顶盒手机端 ADB 管理助手

[![Android CI](https://github.com/kpld/BoxAdbTool/actions/workflows/android-ci.yml/badge.svg)](https://github.com/kpld/BoxAdbTool/actions/workflows/android-ci.yml)
[![Release](https://img.shields.io/github/v/release/kpld/BoxAdbTool)](https://github.com/kpld/BoxAdbTool/releases/latest)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

[English](README.md) | 中文

一款基于 **Kotlin + Jetpack Compose** 开发的手机端轻量级 ADB 管理工具，无需电脑，直接用手机通过局域网连接家里的安卓机顶盒 / Android TV。支持实时查看 `logcat` 日志、执行快捷或自定义 Shell 命令、将手机本地 APK 安装到机顶盒，以及按**真实中文应用名称**搜索和卸载机顶盒软件。

- **界面框架：** Jetpack Compose + Material 3（38 dp 紧凑单行跑马灯顶栏、连接后自动收起配置区的可滑动工作区、实时中英文界面切换）
- **双 ADB 引擎：** 同时集成 **双架构原生 `adb` 二进制（`arm64-v8a` + `armeabi-v7a`）** 与 **纯 Kotlin [`dadb`](https://github.com/mobile-dev-inc/dadb) 协议库**，连接前可一键切换
- **真实应用名称：** 内置仅 2.8 KB 的 `app_lister.dex` 辅助程序，通过 `app_process` 在机顶盒本地约 0.3 秒拉取全部已安装应用的真实中文/英文名称
- **已验证真机：** 已在 **HK1 BOX S905X3（Amlogic S905X3，Android 9 / API 28）** 局域网 `IP:5555` 真机环境下完整验证（实时 `logcat`、Shell 命令、APK 推送安装、真实应用名卸载全部实测通过）
- **直接下载试用：** 前往 **[GitHub Releases (v1.0.0)](https://github.com/kpld/BoxAdbTool/releases/latest)** 下载即装 APK，无需安装 Android Studio 编译

| 连接与双引擎切换 | 实时 Logcat 工作区 |
| :---: | :---: |
| <img src="screenshots/connect.jpg" width="260" alt="连接与双引擎切换" /> | <img src="screenshots/logcat.jpg" width="260" alt="实时 Logcat 工作区" /> |

| Shell 命令执行（`df -h`） | 应用列表与卸载弹窗 |
| :---: | :---: |
| <img src="screenshots/shell_cmd.jpg" width="260" alt="Shell 命令执行" /> | <img src="screenshots/uninstall.jpg" width="260" alt="应用列表与卸载弹窗" /> |

---

## 1. 双 ADB 引擎对比

| | 内置 ADB 二进制 (`libadb.so`) | Kotlin 协议 (`dadb`) |
| --- | --- | --- |
| 实现方式 | 预编译 ARM/ARM64 原生 `adb` 打包在 `jniLibs/` 中 | 纯 Kotlin 通过 TCP Socket 直连机顶盒 `adbd` |
| 架构支持 | `arm64-v8a` (4.90 MB) + `armeabi-v7a` (3.57 MB) | 架构无关（JVM / ART） |
| 进程模型 | 拉起本地 `adb` 进程并隔离 `HOME` / `TMPDIR` | 无需外部可执行文件与后台守护进程 |
| 稳定性机制 | 自动检测切后台后的 `device offline` 并重连；安装失败自动走 `push + pm install -r` 兜底 | 传输异常时自动重连 Socket |
| 适用场景 | 完整兼容原生 `adb` 行为与命令 | 局域网 `IP:5555` 极简轻量化调试 |

---

## 2. 核心功能

- **设备连接与历史记忆：** 支持填写 `IP` 或 `IP:端口`（默认补 `:5555`），自动记住最近连接过的 IP 列表并支持下拉切换/删除；连上后自动显示设备型号与 Android 版本，支持切换“内置 ADB / Kotlin 协议”引擎。
- **可上下滑动的主界面与跑马灯顶栏：** 连上机顶盒后，顶部的 IP / 引擎配置区会自动上滑收起，让下方操作按钮与日志终端占满整屏（随时下滑即可断开或切换 IP）。38 dp 紧凑单行顶栏带 `basicMarquee` 走马灯，在手机窄屏上也能完整看到设备型号、IP 和端口。
- **命令执行与实时 Logcat：**
  - 自动省去 `adb` 和 `shell` 前缀（直接输入 `logcat`、`df -h` 即可执行，习惯性输入 `shell df -h` 也会自动剥离兼容）。
  - 提供 **内置命令** 分类弹窗与横向快捷按钮栏（实时 Logcat、仅错误日志、清空日志缓存、存储空间、内存占用、有线网口速率、设备型号、重启机顶盒等）。
  - 终端日志区支持流式实时输出、随时停止、3000 行环形缓冲防 OOM、120 ms 批量节流刷新、关键词过滤、自动滚底、一键复制、清屏与导出 `.txt` 分享。
- **安装手机本地 APK：** 调起系统文件选择器选取 `.apk`，自动拷贝至缓存目录并覆盖安装到机顶盒。
- **卸载机顶盒 App：** 弹出应用列表框，清晰展示**真实应用名称 + 包名 + 第三方/系统标识**，默认选中**“仅第三方”**（支持切换“全部应用”），支持同时按应用名与包名搜索，二次确认后卸载。
- **中英文实时切换：** 点击顶栏右上角 `EN` / `中文` 按钮，无需重启即可实时切换全部界面文案并本地持久化。

---

## 3. 关键技术实现

### 3.1 Android 10+ 合法内嵌并执行双架构 `adb`（W^X 合规）
Android 10（API 29+）强制启用 W^X 策略，禁止直接执行从 `assets` 拷贝到 `filesDir` 的二进制文件。本项目将 64 位与 32 位 ARM 版 `adb` 重命名为 `libadb.so` 放入 `jniLibs/arm64-v8a/` 与 `jniLibs/armeabi-v7a/`，并启用 `packaging { jniLibs { useLegacyPackaging = true } }`，运行时直接从 `applicationInfo.nativeLibraryDir` 调用，同时注入 App 私有 `HOME` 与 `TMPDIR` 环境变量。

### 3.2 解决手机切后台导致的 `device offline`
在手机上点击“安装 APK”跳转到系统文件选择器，或刚停止 `logcat` 后，内置 `adb` 守护进程连接偶尔会进入 `offline` 状态。`BinaryAdbClient` 在执行关键操作前自动检测 `adb devices` 状态，遇到 `offline` / `not found` 时自动 `disconnect` + `connect` 重连；安装 APK 时若直连 `install -r` 失败，自动切换为更稳定的 `push` + `shell pm install -r` 兜底。

### 3.3 免 Root 秒级获取真实中文应用名（`app_lister.dex`）
普通 `pm list packages` 只能拿到英文包名（如 `com.xiaodianshi.tv.yst`），不便判断具体软件。本项目将 `remote-lister/.../AppLister.java` 编译成仅 **2.8 KB** 的 `app/src/main/assets/app_lister.dex`。打开卸载弹窗时，将其推送到机顶盒 `/data/local/tmp/app_lister.dex` 并执行：

```bash
CLASSPATH=/data/local/tmp/app_lister.dex app_process /system/bin com.box.adbtool.remote.AppLister
```

直接调用机顶盒本地 `PackageManager.getApplicationLabel()`，无需 Root、无需拉取 APK，约 0.3 秒即可返回所有已安装应用的真实中文/英文名称；若极少数设备不支持 `app_process`，则自动降级为 `pm list packages`。

---

## 4. 项目目录结构

```text
BoxAdbTool/
├── settings.gradle.kts                             # Gradle 仓库与模块配置
├── build.gradle.kts                                # 顶层 AGP / Kotlin Compose 插件配置
├── gradle.properties                               # JVM 与网络超时参数
├── README.md                                       # 英文说明文档
├── README_CN.md                                    # 中文说明文档
├── remote-lister/
│   └── com/box/adbtool/remote/AppLister.java       # 2.8 KB app_lister.dex 源码
└── app/
    ├── build.gradle.kts                            # 应用依赖（Compose、dadb、jniLibs 解压配置）
    └── src/main/
        ├── AndroidManifest.xml                     # 网络权限与 FileProvider 配置
        ├── assets/
        │   └── app_lister.dex                      # 读取机顶盒真实应用名称的辅助 DEX
        ├── jniLibs/
        │   ├── arm64-v8a/libadb.so                 # 64 位 ARM 原生 adb 二进制
        │   └── armeabi-v7a/libadb.so               # 32 位 ARM 原生 adb 二进制
        ├── res/
        │   ├── values/                             # 应用名与主题配置
        │   └── xml/file_paths.xml                  # 日志导出 FileProvider 路径配置
        └── java/com/box/adbtool/
            ├── MainActivity.kt                     # 单 Activity Compose 入口
            ├── data/
            │   ├── BinaryAdbClient.kt              # 内置 libadb.so 客户端与自动重连/安装兜底
            │   ├── AdbManager.kt                   # 纯 Kotlin dadb 客户端与双引擎代理
            │   ├── BuiltinCommands.kt              # 内置命令、快捷按钮与命令前缀规范化
            │   └── DeviceHistoryStore.kt           # 历史 IP 与界面语言持久化
            └── ui/
                ├── AppStrings.kt                   # 运行时中英文多语言文案表
                ├── MainViewModel.kt                # StateFlow 状态管理、日志节流、安装/卸载逻辑
                ├── BoxAdbApp.kt                    # 可滑动主界面、跑马灯顶栏、40dp 紧凑输入框
                ├── components/
                │   ├── ConnectionBar.kt            # IP 输入框、历史下拉与引擎切换
                │   ├── BuiltinCommandDialog.kt     # 分类内置命令选择弹窗
                │   └── UninstallAppDialog.kt       # 带真实应用名、搜索与二次确认的卸载弹窗
                └── theme/Theme.kt                  # Material 3 浅色/深色主题
```

---

## 5. 编译与运行

### 环境要求
- **JDK 17**
- **Android SDK**（Platform 35 / Build-Tools 34+）

### 构建步骤
1. 在项目根目录创建 `local.properties`，填写本机 Android SDK 路径：
   ```properties
   sdk.dir=D\:\\Android\\AndroidSDK
   ```
2. 使用项目自带的 Gradle Wrapper 一键编译（无需本机额外安装 Gradle）：
   ```bash
   # macOS / Linux
   ./gradlew assembleDebug

   # Windows
   gradlew.bat assembleDebug
   ```
3. 将生成的 `app/build/outputs/apk/debug/app-debug.apk` 安装到手机，输入机顶盒局域网 IP（如 `192.168.0.159`）点击 **连接** 即可使用。

---

## 6. 开源协议

本项目基于 [MIT License](LICENSE) 开源。
