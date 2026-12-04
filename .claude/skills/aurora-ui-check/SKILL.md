---
name: aurora-ui-check
description: 用 android layout / screen / input 对 Aurora 的 Compose 页面做 UI 巡检或按 journey 验收。需要验证页面元素、导航、开关、返回栈等交互时使用。
---

# Aurora UI 巡检

## 工具顺序

1. `android layout --pretty`：拿到 `text` / `content-desc` / `center` / `interactions`；
2. `android screen capture -o <png>`：需要看图像或 WebView 时；
3. `android screen capture --annotate` + `android screen resolve --string "#N"`：元素在 layout 中定位不到时；
4. `android input tap/scroll/swipe/text`：按 `center` 或 bounds 操作。

## 流程

1. 确认应用在前台（`android layout` 能拿到当前页面）；
2. 等待内容加载后再取 layout（内容接口可能需要数秒）；
3. 元素缺失时先滚动（`SCROLLABLE`），再截图确认；
4. 每次交互后重新取 layout 验证状态，不要只依赖操作前的截图；
5. 结束时检查 logcat 是否有崩溃/ANR。

## 项目要点

- **未登录首页**：显示「你还未登录」、`去登录`、`随便看看`；匿名浏览走「随便看看」→ 动态流。
- **底部 Dock**：首页/动态/消息/我；帖子页会隐藏 Dock。
- **返回行为**：首页根返回退出应用；帖子页返回上一级 Tab。验证时用 `adb shell input keyevent 4`。
- **消息/回复面板**：需要登录，匿名状态无法验收。
- **透明主题**：入口不可达（计划 4.10），不要把它列为 UI 缺陷。
- 模拟器可直接验证深色、字号、旋转；动效流畅度与 Dock 光学效果不可作为结论。

## 报告

按 journey 格式输出：每个动作 ✅/❌、执行的命令、截图路径与失败原因；不要把「未验证」写成「通过」。