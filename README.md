# 随身 AI 智能体（Android）

一个可在 Android Studio 中打开、并可通过 GitHub Actions 自动构建 APK 的 Kotlin + Jetpack Compose 示例项目。

## 当前功能

- **手机 AI 助手**：中文多轮对话，兼容 OpenAI Chat Completions 格式的 API。
- **自动化 AI 智能体**：把自然语言需求转换成 JSON 动作计划；用户可逐项勾选后执行。
- **代码审阅**：粘贴 Kotlin、Java、Python、JavaScript 等代码，让 AI 检查 Bug、安全、性能和可维护性。
- **本机便笺**：自动化动作可把文本保存到应用本地。
- **GitHub APK 构建**：仓库内置 GitHub Actions 工作流，推送代码或手动运行即可生成 debug APK。

## 自动化能力边界

目前只开放三个可见、可确认的动作：`open_url`（打开 HTTP/HTTPS 网页）、`save_note`（保存本地便笺）、`copy_text`（复制文本）。没有加入 AccessibilityService、后台模拟点击或对其他应用静默操作。模型只能提出计划，应用会过滤白名单外动作，用户还必须在界面勾选后执行。

## 构建 APK

仓库内置 `.github/workflows/android-ci.yml`。推送到 `main` / `master` 或手动运行 **Android CI** 工作流即可构建 Debug APK。成功后从 Actions 运行记录的 Artifacts 下载 `pocket-ai-debug-apk`，解压得到 `app-debug.apk`。

本地构建需要 Android Studio、JDK 17、Android SDK Platform 36 和 Gradle 9.6.0。在项目根目录运行：

```bash
gradle assembleDebug
```

## 配置 AI 服务

在应用“设置”中填写 API Base URL（例如 `https://api.openai.com/v1`）、API Key 和模型名称。接口须兼容 HTTPS `POST /chat/completions`。程序会把 API Key 保存在应用私有 SharedPreferences 中；正式发布建议使用自己的服务端代理，不要把共享密钥写进 APK。

## 项目结构

```text
.github/workflows/android-ci.yml
app/build.gradle.kts
app/src/main/AndroidManifest.xml
app/src/main/java/com/pocketai/agent/MainActivity.kt
app/src/main/java/com/pocketai/agent/data/
build.gradle.kts
gradle.properties
settings.gradle.kts
```

## 技术栈

Kotlin 2.5.0、Android Gradle Plugin 9.4.1、Gradle 9.6.0、Jetpack Compose BOM 2026.12.00、Material 3、kotlinx-coroutines-android。

## 隐私提示

对话内容、代码片段和自动化请求会发送到你配置的 AI 服务商。请勿输入密码、验证码、访问令牌、个人隐私或未获授权的源代码。
