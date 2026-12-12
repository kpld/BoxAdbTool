# BoxAdbTool — Android TV & Set-Top Box ADB Manager

[![Android CI](https://github.com/kpld/BoxAdbTool/actions/workflows/android-ci.yml/badge.svg)](https://github.com/kpld/BoxAdbTool/actions/workflows/android-ci.yml)
[![Release](https://img.shields.io/github/v/release/kpld/BoxAdbTool)](https://github.com/kpld/BoxAdbTool/releases/latest)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

English | [中文](README_CN.md)

A lightweight Android companion app written in **Kotlin + Jetpack Compose** for managing LAN-connected Android TV / set-top boxes directly from a phone — without needing a PC. Connect over TCP/IP, stream live `logcat`, run shell commands, push and install local APKs, and inspect or uninstall installed apps by their real localized names.

- **UI framework:** Jetpack Compose + Material 3 (compact single-line marquee top bar, scrollable layout that collapses connection settings once connected, runtime Chinese / English UI switching)
- **Dual ADB engines:** bundled dual-architecture native `adb` binaries (`arm64-v8a` + `armeabi-v7a`) **and** pure-Kotlin [`dadb`](https://github.com/mobile-dev-inc/dadb) protocol client, switchable before connecting
- **Real app labels:** a 2.8 KB helper DEX (`app_lister.dex`) executed via `app_process` on the target box to retrieve real localized application names in ~0.3s
- **Verified on real hardware:** tested on **HK1 BOX S905X3 (Amlogic S905X3, Android 9 / API 28)** over LAN ADB (`IP:5555`) — live `logcat`, shell commands, APK push/install, and real-name app uninstallation all verified end-to-end
- **Download:** grab the ready-to-install APK from **[GitHub Releases (v1.0.0)](https://github.com/kpld/BoxAdbTool/releases/latest)** — no Android Studio required

| Connection & Dual Engine | Live Logcat Workspace |
| :---: | :---: |
| <img src="screenshots/connect.jpg" width="260" alt="Connection and dual ADB engine" /> | <img src="screenshots/logcat.jpg" width="260" alt="Live logcat workspace" /> |

| Shell Command Output (`df -h`) | App Manager & Uninstaller |
| :---: | :---: |
| <img src="screenshots/shell_cmd.jpg" width="260" alt="Shell command execution" /> | <img src="screenshots/uninstall.jpg" width="260" alt="Installed apps list and uninstall dialog" /> |

---

## 1. Dual ADB Engine Comparison

| | Built-in ADB Binary (`libadb.so`) | Kotlin Protocol (`dadb`) |
| --- | --- | --- |
| Implementation | Native ARM/ARM64 `adb` executables packaged under `jniLibs/` | Pure Kotlin TCP client speaking ADB protocol directly to `adbd` |
| Architectures | `arm64-v8a` (4.90 MB) + `armeabi-v7a` (3.57 MB) | Architecture-independent (JVM / ART) |
| Daemon / process | Spawns local `adb` process with isolated `HOME` / `TMPDIR` | No external binary or background daemon |
| Reliability | Auto-detects `device offline` after backgrounding and reconnects; falls back to `push` + `pm install -r` | Direct socket with automatic reconnect on transport errors |
| Best for | Full compatibility with native `adb` behavior & commands | Ultra-lightweight TCP debugging on LAN `IP:5555` devices |

---

## 2. Features

- **Connection & History:** connects to `<IP>:5555` (port defaults to `5555`), persists recently used IPs with a dropdown selector, displays connected model and Android version, and lets you switch between the built-in ADB binary and pure-Kotlin protocol engine.
- **Scrollable Workspace & Marquee Header:** after connecting, the top IP / engine configuration card automatically scrolls out of view so the workspace and log terminal occupy the full screen; pull down anytime to change IP or disconnect. The compact 38 dp top bar uses `basicMarquee` so the full device model, IP, and port remain readable on narrow phone screens.
- **Command Execution & Live Logcat:**
  - Automatically omits `adb` and `shell` prefixes (type `logcat`, `df -h`, or `shell df -h` directly).
  - **Built-in Commands** categorized dialog + horizontal quick-shortcut chips (`Live Logcat`, `Errors Only`, `Clear Logcat`, `Storage`, `Memory`, `Ethernet Speed`, `Device Info`, `Reboot`, etc.).
  - Streaming terminal with stop button, 3,000-line ring buffer, 120 ms UI batching, live keyword filtering, auto-scroll toggle, one-tap copy, clear, and `.txt` log export via `FileProvider`.
- **APK Installation:** pick any `.apk` from phone storage via Android SAF, copy to private cache, and install to the set-top box (`install -r` with automatic offline recovery and `push` + `pm install -r` fallback).
- **App Uninstallation:** opens a searchable app manager listing real localized app names alongside package names, defaults to **3rd-Party** apps (with an **All Apps** toggle), and asks for confirmation before uninstalling.
- **Bilingual UI:** switch between Chinese and English at runtime from the top-right `EN` / `中文` button (persisted across restarts).

---

## 3. Technical Highlights

### 3.1 Executing Bundled Native `adb` on Android 10+ (W^X Compliance)
Android 10 (API 29+) enforces W^X and blocks executing binaries extracted to `filesDir`. BoxAdbTool packages the prebuilt ARM64 and ARM32 `adb` executables as `jniLibs/arm64-v8a/libadb.so` and `jniLibs/armeabi-v7a/libadb.so` with `packaging { jniLibs { useLegacyPackaging = true } }`, executing them directly from `applicationInfo.nativeLibraryDir` while redirecting `HOME` and `TMPDIR` to app-private directories.

### 3.2 Automatic Recovery from `device offline`
When the user leaves the app to pick an APK in the system file chooser or stops a long-running `logcat` stream, Android OEM power management can cause the bundled `adb` daemon connection to transition to `offline`. `BinaryAdbClient` checks `adb devices` before critical operations, automatically runs `disconnect` + `connect` on `offline` / `not found` errors, and falls back to `push` + `shell pm install -r` if direct `adb install` fails.

### 3.3 Fetching Real Localized App Names in ~0.3s (`app_lister.dex`)
Standard `pm list packages` only outputs package names (e.g. `com.xiaodianshi.tv.yst`), which makes it hard to identify apps before uninstalling. BoxAdbTool bundles a tiny **2.8 KB** DEX (`app/src/main/assets/app_lister.dex`, built from `remote-lister/.../AppLister.java`). When opening the uninstall dialog, it pushes the DEX to `/data/local/tmp/app_lister.dex` and invokes:

```bash
CLASSPATH=/data/local/tmp/app_lister.dex app_process /system/bin com.box.adbtool.remote.AppLister
```

This queries the target device's own `PackageManager.getApplicationLabel()` directly without root and returns `APP\t<package>\t<isSystem>\t<label>` for every installed app. If `app_process` is unavailable on a device, it falls back gracefully to `pm list packages`.

---

## 4. Project Structure

```text
BoxAdbTool/
├── settings.gradle.kts                             # Gradle repositories & module setup
├── build.gradle.kts                                # Top-level AGP / Kotlin Compose plugins
├── gradle.properties                               # JVM & HTTP timeout settings
├── README.md                                       # English documentation
├── README_CN.md                                    # Chinese documentation
├── remote-lister/
│   └── com/box/adbtool/remote/AppLister.java       # Source for the 2.8 KB app_lister.dex helper
└── app/
    ├── build.gradle.kts                            # App dependencies (Compose, dadb, legacy jniLibs)
    └── src/main/
        ├── AndroidManifest.xml                     # INTERNET permission & FileProvider
        ├── assets/
        │   └── app_lister.dex                      # Compiled helper DEX for reading real app labels
        ├── jniLibs/
        │   ├── arm64-v8a/libadb.so                 # 64-bit ARM native adb binary
        │   └── armeabi-v7a/libadb.so               # 32-bit ARM native adb binary
        ├── res/
        │   ├── values/                             # App name & theme
        │   └── xml/file_paths.xml                  # FileProvider paths for .txt log export
        └── java/com/box/adbtool/
            ├── MainActivity.kt                     # Single-activity Compose entry point
            ├── data/
            │   ├── BinaryAdbClient.kt              # Native libadb.so client + offline auto-reconnect
            │   ├── AdbManager.kt                   # Pure-Kotlin dadb client + dual-engine facade
            │   ├── BuiltinCommands.kt              # Preset & shortcut commands + prefix normalizer
            │   └── DeviceHistoryStore.kt           # Recent IP history & UI language persistence
            └── ui/
                ├── AppStrings.kt                   # Runtime Chinese / English string tables
                ├── MainViewModel.kt                # StateFlow, log batching, install/uninstall flows
                ├── BoxAdbApp.kt                    # Scrollable workspace, marquee bar, compact inputs
                ├── components/
                │   ├── ConnectionBar.kt            # IP input, history dropdown, engine switcher
                │   ├── BuiltinCommandDialog.kt     # Categorized preset command picker
                │   └── UninstallAppDialog.kt       # Searchable app list with real names & confirm dialog
                └── theme/Theme.kt                  # Material 3 light/dark color schemes
```

---

## 5. Build & Run

### Prerequisites
- **JDK 17**
- **Android SDK** (Platform 35 / Build-Tools 34+)

### Steps
1. Create `local.properties` in the project root pointing to your Android SDK:
   ```properties
   sdk.dir=D\:\\Android\\AndroidSDK
   ```
2. Build the Debug APK using the included Gradle Wrapper (no global Gradle installation needed):
   ```bash
   # macOS / Linux
   ./gradlew assembleDebug

   # Windows
   gradlew.bat assembleDebug
   ```
3. Install `app/build/outputs/apk/debug/app-debug.apk` on your Android phone, enter your set-top box's LAN IP (e.g. `192.168.0.159`), and tap **Connect**.

---

## 6. License

This project is licensed under the [MIT License](LICENSE).
