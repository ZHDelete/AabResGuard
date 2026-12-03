# AabResGuard — 现代化 fork（ZHDelete）

> **本仓库是 [bytedance/AabResGuard](https://github.com/bytedance/AabResGuard) 的现代化 fork。**
> 原项目自 2020 年 4 月停更（AGP 4.1 / Gradle 6.7.1 / Bundletool 0.10），社区 fork [martinloren/AabResGuard](https://github.com/martinloren/AabResGuard) 仅做了小升级（AGP 4.2 / Bundletool 0.12），且使用时被发现强制要求 `com.google.android.material:material:1.6.0`，否则 aabResGuard 任务报错。
>
> 本 fork 把工具链整体推到 **AGP 8.x / Gradle 8.x / Bundletool 1.15** ，**不再受 material 1.6.0 限制**（实测 sample 用 `material:1.10.0` 跑通混淆任务，包大小 4.4MB → 4.2MB）。

## 0.2.1：支持 AGP 9（2026-12-03）

- 修复：AGP 9 上 `Failed to apply plugin 'com.bytedance.android.aabResGuard'`（`ApplicationExtensionImpl cannot be cast to AppExtension`）。插件改成只用 AGP 公开接口（`AndroidComponentsExtension`、`Variant.artifacts`、DSL），不再强转旧的 `AppExtension`，也不再反射 AGP 内部字段。
- 实测通过：AGP 9.4.1 + Gradle 9.6、AGP 8.10.0 + Gradle 8.11.1。
- 不再支持 AGP 7 以下；需要的话继续用 0.2.0 或更早版本。
- 不再要求 AGP 出现在根工程 classpath 里（旧版靠读 classpath 判断 AGP 版本，现在不需要）。
- 已知限制：混淆任务暂不兼容 Gradle 配置缓存。项目开着配置缓存时，打 AAB 的那次构建会打印一大段“configuration cache entry discarded”报告并跳过缓存，构建本身照常成功。

## 本次改动总览（2026-05-08，0.2.0）

### 工具链升级
| 组件 | 原版 | 本 fork |
|---|---|---|
| Gradle Wrapper | 6.7.1 | **8.7** |
| Android Gradle Plugin | 4.1.0 | **8.5.2**（0.2.1 起 8.x、9.x 通用） |
| Kotlin | 1.3.61 | **1.9.24** |
| Bundletool | 0.10.0 | **1.15.6** |
| aapt2-proto | 0.4.0 | **8.5.2-11315950** |
| Java target | 8 | **11** |
| compileSdk / targetSdk | 28 | **34** |
| minSdk | 15 | **21** |
| Support 库 | `com.android.support:*` 28.0.0 | **AndroidX**（`androidx.appcompat:1.7.0` 等） |
| Shadow 插件 | 4.0.4 | **8.1.1** |
| Guava / commons-io / dom4j | 旧版 | 33.0.0-jre / 2.15.1 / 2.1.4 |

### 代码层面适配
- **plugin 模块**：删除已被 AGP 8 移除的私有 API `VariantScope` import；用公开接口 `ModuleComponentIdentifier` 替换私有的 `DefaultModuleComponentIdentifier`；为 `AabResGuardTask` 所有属性加 `@get:Internal` 注解（满足 Gradle 8 严格 task 校验）。
- **core 模块**：适配 bundletool 0.10 → 1.15 的 API 变更：
  - `InMemoryModuleEntry.ofFile()` → `ModuleEntry.builder().setPath().setContent(ByteSource.wrap()).build()`
  - `withMessage(...)` → `withInternalMessage(...)`（共 14 处）
  - `BundleMetadata.getFileDataMap` → `getFileContentMap`（返回 `ImmutableMap<ZipPath, ByteSource>`）
  - `BufferedIo.inputStream(ZipFile, ZipEntry)` 重载已移除，改用 `zipFile.getInputStream(entry)` + `BufferedInputStream`
- 借鉴 martinloren fork 的修复：`ResourcesObfuscator` 在 `resources-mapping.txt` 已存在时**自动覆盖**，而不是抛 `File already exists` 异常。
- **sample 模块**：迁移到 AndroidX，`compileSdk/targetSdk = 34`，`minSdk = 21`；加入 `material:1.10.0` 用于验证旧版 1.6.0 限制已解除。
- **构建脚本**：移除已停服的 `jcenter()`、`bintray`、`digital.wup.android-maven-publish`；统一改用 Gradle 内置 `maven-publish`。

### 发布坐标变更
为兼容 JitPack 的多模块发布规范，maven 坐标从 `com.bytedance.android:aabresguard-plugin` 改为：

| 旧坐标 | 新坐标 |
|---|---|
| `com.bytedance.android:aabresguard-plugin:0.1.9` | `com.github.ZHDelete.AabResGuard:plugin:0.2.0` |
| `com.bytedance.android:aabresguard-core:0.1.9` | `com.github.ZHDelete.AabResGuard:core:0.2.0` |

### 已知限制
- core 模块的单元测试因 `Aapt2Command` 包路径变更等深层 API 差异未适配，PoC 阶段已禁用 `compileTestJava` 和 `test` 任务。后续单独修复。
- 仅在 macOS 14 / JDK 17 / Gradle 8.7 / AGP 8.5.2 环境下验证通过。

## 通过 JitPack 在你的 Android 项目中使用本 fork

### 1. 环境前置要求

| 组件 | 最低要求 |
|---|---|
| JDK | 17 |
| Gradle | 8.x（推荐 8.7+） |
| AGP | 8.0+（已验证 8.10.0、9.4.1） |
| compileSdk | 34+ |
| minSdk | 21+ |

### 2. 根 `build.gradle` 添加 JitPack 仓库 + classpath 依赖

```gradle
buildscript {
    repositories {
        google()
        mavenCentral()
        maven { url 'https://jitpack.io' }
    }
    dependencies {
        classpath 'com.android.tools.build:gradle:8.5.2'
        classpath 'com.github.ZHDelete.AabResGuard:plugin:0.2.0'
    }
}

allprojects {
    repositories {
        google()
        mavenCentral()
        maven { url 'https://jitpack.io' }
    }
}
```

### 3. app 模块 `build.gradle` 应用插件

```gradle
apply plugin: 'com.android.application'
apply plugin: 'com.bytedance.android.aabResGuard'

android {
    namespace 'com.your.package'
    compileSdk 34
    defaultConfig {
        minSdk 21
        targetSdk 34
        // ...
    }
}

aabResGuard {
    enableObfuscate = true
    // mappingFile = file("mapping.txt").toPath()  // 可选：增量混淆
    whiteList = [
        "*.R.raw.*",
        "*.R.drawable.icon",
        // Firebase / Google Services 必加白名单
        "*.R.string.google_app_id",
        "*.R.string.gcm_defaultSenderId",
        "*.R.string.default_web_client_id",
        "*.R.string.firebase_database_url",
        "*.R.string.google_api_key",
    ]
    obfuscatedBundleFileName = "obfuscated-app.aab"
    mergeDuplicatedRes = true
    enableFilterFiles = false
    filterList = []
    enableFilterStrings = false
    languageWhiteList = ["en", "zh"]
}
```

### 4. 执行混淆打包

```bash
./gradlew clean :app:bundleRelease --stacktrace
```

混淆产物会出现在 `app/build/outputs/bundle/release/`：
- `obfuscated-app.aab`：混淆后的 AAB
- `resources-mapping.txt`：资源混淆映射（保留以备增量混淆 / 调试）

验证混淆是否生效：
```bash
unzip -l app/build/outputs/bundle/release/obfuscated-app.aab | head -40
# 看到大量 base/res/a/a.xml、base/res/b/b.xml 这种短名 = 成功
```

---

# AabResGuard（原 README）
<h1 align="center">
  <img src="wiki/images/logo.png" height="220" width="460"/>
  <p align="center" style="font-size: 0.3em">The tool of obfuscated aab resources</p>
</h1>

[ ![Download](https://api.bintray.com/packages/yeoh/maven/aabresguard-core/images/download.svg) ](https://bintray.com/yeoh/maven/aabresguard-plugin/)
[![License](https://img.shields.io/badge/license-Apache2.0-brightgreen)](LICENSE)
[![Bundletool](https://img.shields.io/badge/Dependency-Bundletool/0.10.0-blue)](https://github.com/google/bundletool)

**[English](README.md)** | [简体中文](wiki/zh-cn/README.md)

> Powered by bytedance douyin android team.

## Features
> The tool of obfuscated aab resources.

- **Merge duplicated resources:** Consolidate duplicate resource files to reduce package size.
- **Filter bundle files:** Support for filtering files in the `bundle` package. Currently only supports filtering in the `MATE-INFO/` and `lib/` paths.
- **White list:** The resources in the whitelist are not to be obfuscated.
- **Incremental obfuscation:** Input the `mapping` file to support incremental obfuscation.
- **Remove string:** Input the unused file splits by lines to support remove strings.
- **???:** Looking ahead, there will be more feature support, welcome to submit PR & issue.

## [Data of size savings](wiki/en/DATA.md)
**AabResGuard** is a resource obfuscation tool powered by the douyin Android team. It has been launched at the end of July 2018 in several overseas products, such as **Tiktok, Vigo**, etc. 
There is no feedback on related resource issues. 
For more data details, please go to **[Data of size savings](wiki/en/DATA.md)**.

## Quick start
- **Command tool:** Support command line.
- **Gradle plugin:** Support for `gradle plugin`, using the original packaging command to execute obfuscation.

### Gradle plugin
Configured in `build.gradle(root project)`
```gradle
buildscript {
  repositories {
    mavenCentral()
    jcenter()
    google()
   }
  dependencies {
    classpath "com.bytedance.android:aabresguard-plugin:0.1.0"
  }
}
```

Configured in `build.gradle(application)`
```gradle
apply plugin: "com.bytedance.android.aabResGuard"
aabResGuard {
    mappingFile = file("mapping.txt").toPath() // Mapping file used for incremental obfuscation
    whiteList = [ // White list rules
        "*.R.raw.*",
        "*.R.drawable.icon"
    ]
    obfuscatedBundleFileName = "duplicated-app.aab" // Obfuscated file name, must end with '.aab'
    mergeDuplicatedRes = true // Whether to allow the merge of duplicate resources
    enableFilterFiles = true // Whether to allow filter files
    filterList = [ // file filter rules
        "*/arm64-v8a/*",
        "META-INF/*"
    ]
    
    enableFilterStrings = false // switch of filter strings
    unusedStringPath = file("unused.txt").toPath() // strings will be filtered in this file
    languageWhiteList = ["en", "zh"] // keep en,en-xx,zh,zh-xx etc. remove others.
}
```

The `aabResGuard plugin` intrudes the `bundle` packaging process and can be obfuscated by executing the original packaging commands.
```cmd
./gradlew clean :app:bundleDebug --stacktrace
```

Get the obfuscated `bundle` file path by `gradle` .
```groovy
def aabResGuardPlugin = project.tasks.getByName("aabresguard${VARIANT_NAME}")
Path bundlePath = aabResGuardPlugin.getObfuscatedBundlePath()
```

### [Whitelist](wiki/en/WHITELIST.md)
The resources that can not be confused. Welcome PR your configs which is not included in [WHITELIST](wiki/en/WHITELIST.md)

### [Command line](wiki/en/COMMAND.md)
**AabResGuard** provides a `jar` file that can be executed directly from the command line. More details, please go to **[Command Line](wiki/en/COMMAND.md)**.

### [Output](wiki/en/OUTPUT.md)
After the packaging is completed, the obfuscated file and the log files will be output. More details, please go to **[Output File](wiki/en/OUTPUT.md)**.
- **resources-mapping.txt:** Resource obfuscation mapping, which can be used as the next obfuscation input to achieve incremental obfuscate.
- **aab:** Optimized aab file.
- **-duplicated.txt:** duplicated file logging.

## [Change log](wiki/en/CHANGELOG.md)
Version change log. More details, please go to **[Change Log](wiki/en/CHANGELOG.md)** .

## [Contribute](wiki/en/CONTRIBUTOR.md)
Read the details to learn how to participate in the improvement **AabResGuard**.

### Contributor
* [JingYeoh](https://github.com/JingYeoh)
* [Jun Li]()
* [Zilai Jiang](https://github.com/Zzzia)
* [Zhiqian Yang](https://github.com/yangzhiqian)
* [Xiaoshuang Bai (Designer)](https://www.behance.net/shawnpai)

## Thanks
* [AndResGuard](https://github.com/shwenzhang/AndResGuard/)
* [BundleTool](https://github.com/google/bundletool)
