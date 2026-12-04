---
name: aurora-deploy
description: 用 android CLI 构建、安装并启动 Aurora，抓截图与 logcat。需要在本机模拟器/真机做启动冒烟、安装验证或获取运行日志时使用。
---

# Aurora 部署与冒烟

## 常量

| 项 | 值 |
| --- | --- |
| 应用 ID | `com.dawn.aurora` |
| 主 Activity | `com.dawn.aurora.MainActivityV2` |
| Debug APK | `app/build/outputs/apk/debug/Aurora-v{version}.apk` |

## 步骤

1. 构建并部署（`android` CLI 在 PATH，支持增量安装）：

   ```bash
   ./gradlew assembleDebug
   android run app/build/outputs/apk/debug/Aurora-v*.apk --activity com.dawn.aurora.MainActivityV2
   ```

   多设备时加 `--device=<serial>`（`adb devices` 查看）。

2. 等待启动完成（启动动效 1–3 秒），截图：

   ```bash
   android screen capture -o /tmp/flux-launch.png
   ```

   **必须实际查看 PNG** 后再描述结果。

3. 检查崩溃与关键日志：

   ```bash
   adb logcat -d -t 400 | grep -iE "FATAL EXCEPTION|Process: com.dawn.aurora|ANR in com.makise"
   ```

4. 需要定位控件时用 `android layout --pretty`，不要只凭截图猜坐标。

## 注意

- 测试系统级设置（`font_scale`、`cmd uimode night`、`user_rotation`）后要恢复原值。
- 未登录时首页会显示登录引导；点「随便看看」可匿名浏览动态，但仍无法验证需要登录的回复/消息链路。
- 透明主题当前没有 UI 入口（见 `AGENTS.md` / 计划 4.10），不要尝试从设置页寻找。
- 模拟器为 API 37 时，`dumpsys` 里的 `fontScale` 是 Activity 配置值；应用自身字号由 `AppPreferences.fontScale` 控制，需通过应用内「字体大小」页面验证。