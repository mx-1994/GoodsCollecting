# GoodsCollecting

> 面向个人自用的轻量化、纯离线、Android 17 原生卡片游戏风格攒钱激励应用。
> **核心双引擎**：钱可以靠一笔笔克制冲动消费省出来，也可以通过完成自定义自律行为赢得自律值并 1:1 兑换奖励。

## 核心特性（v1.0.0）

- **纯离线 · 零敏感权限**：不申请 `INTERNET` 与存储权限，不上传任何个人数据；支持系统 SAF 导出/导入 JSON 备份（含合并导入与覆盖恢复）。
- **卡片游戏交互体验**：暗黑牌桌主题、按目标价自动分级四档稀有度边框、8 款纯 `Canvas` 矢量纹章 + 相册圆形裁切自定义图标、3D 翻卡破封结算仪式与藏品卡册战绩榜。
- **严谨账本设计**：全链路 `Long` 整数分金额（零浮点误差）、纯 `YYYY-MM-DD` 日期、Room SQL `SUM` 单一事实来源。
- **自律奖池与无损流转**：支持废弃心愿卡蓄能转移（溢出自动精确拆分入奖池）、删除进行中心愿卡蓄能自动保底转入奖池、自定义自律行为打卡与 1:1 兑换奖池奖金。
- **极速轻量**：纯 Kotlin + Jetpack Compose + Material 3 + Room，Release APK 仅 **3.01 MB**（R8 Full Mode + 资源压缩）。

## 文档导航

| 文档 | 说明 |
| :--- | :--- |
| [docs/PRD.md](docs/PRD.md) | 1.0 产品需求基线、核心流程与业务规则不变量 |
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | 系统架构、目录结构、Room v4 Schema 与内部接口契约 |
| [docs/CHANGELOG.md](docs/CHANGELOG.md) | `v1.0.0` 正式发版日志与遗留技术债清单 |
| [progress.md](progress.md) | 当前迭代工作台（仅记录在途任务、阻塞点与本轮待办） |
| [AGENTS.md](AGENTS.md) | 项目工程红线与 Agent 协作约束 |

---

## 环境要求

| 组件 | 最低要求 | 说明 |
| :--- | :--- | :--- |
| **JDK** | JDK `21` | `app/build.gradle.kts` 指定 `JavaVersion.VERSION_21` |
| **Android SDK Platforms** | `platforms;android-37.0` 及 `platforms;android-37.1` | `minSdk = 37`, `targetSdk = 37`, `compileSdk = 37.1` |
| **Android SDK Build-Tools** | `build-tools;37.0.0` | 用于 APK 打包与 `aapt2` 产物校验 |
| **Android Platform-Tools** | 最新版 `adb` | 真机/模拟器安装与调试 |
| **运行设备** | Android 17（API 37）真机或模拟器 | 本地默认测试 AVD：`GoodsCollecting_API37` |

> 构建工具 Gradle `9.4.1` 由仓库内置 Wrapper（`gradlew` / `gradlew.bat`）自动拉取，无需手动安装。

---

## 环境变量与本地配置说明

> **重要声明**：GoodsCollecting 为 100% 纯离线客户端，**不依赖任何后端服务，不需要配置 `.env` 文件或任何运行时 API Key / Token**。以下仅列出本地编译、镜像访问与模拟器调试涉及的环境变量及配置文件。

| 变量 / 配置项 | 必填 | 用途说明 | 示例值（Windows） |
| :--- | :---: | :--- | :--- |
| `JAVA_HOME` | 是 | 指定 JDK 21 安装目录，供 Gradle 与 Kotlin 编译器使用 | `C:\Program Files\Eclipse Adoptium\jdk-21` |
| `ANDROID_HOME` | 二选一* | Android SDK 根目录，供 Gradle、`adb` 与 `emulator` 定位工具链 | `C:\Users\<User>\AppData\Local\Android\Sdk` |
| `ANDROID_SDK_ROOT` | 二选一* | `ANDROID_HOME` 的旧版等效环境变量（若未设 `ANDROID_HOME` 时生效） | 同上 |
| `local.properties` (`sdk.dir`) | 二选一* | 项目根目录本地文件（已加入 `.gitignore`，禁止提交），AGP 优先读取此处的 SDK 路径 | `sdk.dir=C\:\\Users\\<User>\\AppData\\Local\\Android\\Sdk` |
| `keystore.properties`（或 `GC_KEYSTORE_*` 环境变量） | 仅正式签名需要 | 本地独立 Release 签名配置（参考根目录 `keystore.properties.example`，**已加入 `.gitignore`，严禁入库**）；未配置时 `release` 构建自动回退至 `debug` 签名 | `storeFile` / `storePassword` / `keyAlias` / `keyPassword`（或 `GC_KEYSTORE_FILE` / `GC_KEYSTORE_PASSWORD` / `GC_KEY_ALIAS` / `GC_KEY_PASSWORD`） |
| `HTTP_PROXY` / `HTTPS_PROXY` | 建议清空 | **Windows 本地代理避坑**：`settings.gradle.kts` 已优先配置阿里云镜像；若系统挂有本地代理（如 `127.0.0.1:7890`），TLS 握手可能被中断，调用 Gradle 前应清空这两个变量 | 执行命令前置 `$env:HTTP_PROXY=""; $env:HTTPS_PROXY=""` |
| `GRADLE_USER_HOME` | 可选 | 自定义 Gradle Wrapper 与依赖缓存存储路径（被 `gradle-wrapper.properties` 引用） | 默认 `~/.gradle` |
| `PATH` | 推荐 | 追加 `%ANDROID_HOME%\platform-tools` 与 `%ANDROID_HOME%\emulator`，便于终端直接运行 `adb` / `emulator` | — |

*\*注：`ANDROID_HOME`、`ANDROID_SDK_ROOT` 与 `local.properties` 中的 `sdk.dir` 至少配置其一即可；推荐两者都配置以便同时兼容 Gradle 与命令行 `adb`/`emulator`。*

---

## 安装与初始化步骤

### 1. 克隆仓库并配置 SDK 路径

```powershell
git clone https://github.com/mx-1994/GoodsCollecting.git
cd GoodsCollecting
```

在项目根目录创建 `local.properties`（切勿提交至 Git）：

```properties
sdk.dir=C\:\\Users\\<YourUser>\\AppData\\Local\\Android\\Sdk
```

### 2. 安装 Android 17 SDK 组件（如本机尚未安装）

```powershell
sdkmanager "platforms;android-37.0" "platforms;android-37.1" "build-tools;37.0.0" "platform-tools" "emulator" "system-images;android-37.0;default;x86_64"
```

### 3. 创建本地 Android 17 模拟器（可选）

```powershell
avdmanager create avd -n GoodsCollecting_API37 -k "system-images;android-37.0;default;x86_64" -d pixel_8
```

---

## 本地运行与常用命令

### 1. 运行单元测试与打包（Windows PowerShell 5.1）

```powershell
# 运行全部 33 项 JVM 单元测试 + 构建 Release APK（清空代理避免镜像 TLS 断链）
$env:HTTP_PROXY=""; $env:HTTPS_PROXY=""; .\gradlew.bat testDebugUnitTest assembleRelease --no-daemon --console=plain
```

macOS / Linux：

```bash
HTTP_PROXY="" HTTPS_PROXY="" ./gradlew testDebugUnitTest assembleRelease --no-daemon --console=plain
```

仅构建 Debug APK：

```powershell
$env:HTTP_PROXY=""; $env:HTTPS_PROXY=""; .\gradlew.bat assembleDebug --no-daemon --console=plain
```

### 2. 在 Android 17 模拟器上运行

```powershell
# 1) 启动模拟器窗口（单独开窗口或后台运行）
& "$env:ANDROID_HOME\emulator\emulator.exe" -avd GoodsCollecting_API37 -no-audio

# 2) 等待设备就绪并覆盖安装最新 Release APK（保留已有本地数据）
& "$env:ANDROID_HOME\platform-tools\adb.exe" wait-for-device
& "$env:ANDROID_HOME\platform-tools\adb.exe" install -r app\build\outputs\apk\release\app-release.apk

# 3) 冷启动应用
& "$env:ANDROID_HOME\platform-tools\adb.exe" shell am force-stop com.goodscollecting.app
& "$env:ANDROID_HOME\platform-tools\adb.exe" shell am start -W -n com.goodscollecting.app/.MainActivity

# 4) 查看异常日志（如有需要）
& "$env:ANDROID_HOME\platform-tools\adb.exe" logcat -d -s AndroidRuntime:E SQLiteLog:E

# 5) 优雅关闭模拟器
& "$env:ANDROID_HOME\platform-tools\adb.exe" emu kill
```

### 3. 校验 APK 体积、SDK 版本与零敏感权限

```powershell
$apk = "app\build\outputs\apk\release\app-release.apk"
Get-Item $apk | Select-Object FullName, @{N="SizeMB";E={[math]::Round($_.Length/1MB, 2)}}
& "$env:ANDROID_HOME\build-tools\37.0.0\aapt2.exe" dump badging $apk | Select-String -Pattern "package:|sdkVersion|targetSdkVersion|uses-permission"
```

预期基线：`minSdkVersion:'37'`、`targetSdkVersion:'37'`、体积 `≤ 5 MB`（当前 `3.01 MB`）、无 `INTERNET` 与存储权限。

---

## 生产构建与无线无损更新（保留全部数据）

- **构建产物路径**：
  - Release APK：`app/build/outputs/apk/release/app-release.apk`（R8 Full Mode 混淆压缩 + 资源裁剪）
  - Debug APK：`app/build/outputs/apk/debug/app-debug.apk`
- **固定 Release 签名与自动递增 `versionCode`**：
  - `app/build.gradle.kts` 自动按 `git rev-list --count HEAD` 生成单调递增的 `versionCode`（支持 `-PversionCode=<n>` 覆盖），确保每次提交后均可在 Android 17 真机上直接无损覆盖更新。
  - 复制 [keystore.properties.example](keystore.properties.example) 为 `keystore.properties`（已被 `.gitignore` 忽略，严禁提交）并指向仓库外的个人 `.jks` 签名文件；仓库外备份好 `.jks` 与 `keystore.properties` 后，换机/重装系统也能永久保持签名一致、免卸载覆盖升级。
- **真机无线 ADB 一键覆盖更新（0 传包 / 0 卸载 / 0 导数据）**：
  - 手机与电脑在同一 Wi-Fi 下开启「开发者选项 → 无线调试」：
  ```powershell
  # 首次配对无线调试并安装（只需做一次）
  .\scripts\deploy-phone.ps1 -Pair <手机IP:配对端口> -PairCode <6位配对码> -Connect <手机IP:调试端口>

  # 后续每次改完代码一键编译、保留数据覆盖安装并自动启动（adb install -r）
  .\scripts\deploy-phone.ps1 -Connect <手机IP:调试端口>

  # 已通过 USB 或无线连好时，直接运行：
  .\scripts\deploy-phone.ps1

  # 快速迭代 UI 时可跳过单测，或仅安装已打好的 APK：
  .\scripts\deploy-phone.ps1 -SkipTests
  .\scripts\deploy-phone.ps1 -SkipBuild
  ```
  - **首次从旧 `debug` 签名切换至固定 Release 签名**时，系统会因签名变更提示不兼容（`INSTALL_FAILED_UPDATE_INCOMPATIBLE`），按脚本提示执行**唯一一次**「旧 App 导出 JSON → 卸载旧 App → 重新运行脚本安装 → 覆盖恢复 JSON」，此后永久免卸载直接保留数据更新。
