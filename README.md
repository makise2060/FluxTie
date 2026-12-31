<p align="center">
  <img src="docs/images/logo.png?v=4.1.0" width="112" alt="FluxTie Logo" />
</p>

<h1 align="center">FluxTie</h1>

<p align="center">
  <strong>为兴趣而生，也为阅读留白。</strong><br />
  融合 Material 秩序与 Liquid Glass 质感的第三方百度贴吧 Android 客户端
</p>

<p align="center">
  <a href="https://github.com/makise2060/FluxTie/releases/latest"><img src="https://img.shields.io/github/v/release/makise2060/FluxTie?color=365f92&label=%E7%A8%B3%E5%AE%9A%E7%89%88" alt="最新稳定版" /></a>
  <a href="https://github.com/makise2060/FluxTie/releases"><img src="https://img.shields.io/github/v/release/makise2060/FluxTie?include_prereleases&color=557698&label=%E5%90%AB%20Beta" alt="最新版本（含 Beta）" /></a>
  <a href="https://developer.android.com/about/versions/marshmallow"><img src="https://img.shields.io/badge/Android-6.0%2B-365f92?logo=android&logoColor=white" alt="Android 6.0+" /></a>
  <a href="https://kotlinlang.org"><img src="https://img.shields.io/badge/Kotlin-2.3-6c5ce7?logo=kotlin&logoColor=white" alt="Kotlin 2.3" /></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-GPL--3.0-557698" alt="GPL-3.0" /></a>
</p>

<p align="center">
  <a href="#核心亮点">核心亮点</a> ·
  <a href="#界面预览">界面预览</a> ·
  <a href="#下载与安装">下载安装</a> ·
  <a href="#构建与技术栈">构建指南</a> ·
  <a href="#linuxdo-致谢">Linux.do 致谢</a> ·
  <a href="#致谢">致谢</a>
</p>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/images/showcase_hero_dark.png" />
    <img src="docs/images/showcase_hero.png" alt="FluxTie 界面概览" />
  </picture>
</p>

**FluxTie** 基于 [HuanCheng65/TiebaLite](https://github.com/HuanCheng65/TiebaLite)（经 [zzc10086/TiebaLite](https://github.com/zzc10086/TiebaLite) `4.0-dev` 分支）持续深度重构，以 Jetpack Compose、MaterialKolor 动态配色与 Liquid Glass 液态折射交互重塑贴吧日常浏览体验。客户端直连官方接口、无自建内容后端；独立包名 `com.makise.fluxtie`，可与官方客户端及原版共存。

> [!WARNING]
> 本项目为非官方第三方客户端，仅供学习交流使用。第三方发帖与回帖存在失败、触发验证码或账号受限风险，写入操作建议使用官方客户端；相关商标与社区内容归原权利人所有。

## 核心亮点

- **平板、折叠屏与横屏深度适配**：全站信息流（推荐、关注、贴吧、搜索、消息、收藏、历史）自动展开为 **2~4 列错落瀑布流**，旋转竖屏平滑回落单列；看帖、楼中楼与热榜话题详情页采用 **左主内容/辅助工具 + 右双列瀑布流** 沉浸分栏与悬浮双岛顶栏；提供底部居中液态玻璃 Dock、同源可拖拽液态玻璃侧栏（支持一键切换经典非液态侧栏）与右下角动态汉堡菜单，支持在外观设置中通过 **可视化线框缩略图** 一键切换排版；我的、关于、设置与私信同步双栏重构，骨架屏与真实排版 1:1 对齐。
- **现代视觉与跟手交互**：全站统一轻量化顶栏、卡片层次与 `MotionTokens` 动效体系；支持可拖拽液态玻璃悬浮底栏与大屏侧栏（透镜折射、色散与速度形变，低版本自动降级）、全局分段条双向滑切、动态页上滑自动收起顶栏与顶部沉浸式话题页；关于页采用光学陈列馆双形态排版并内置可拖拽、甩动碰撞与重力滚珠互动的 **Liquid Glass 棱镜实验室彩蛋**。
- **增强写回复与表情同步**：回复面板整合 **最近 / 表情 / 收藏表情 / 表情包 / 本地** 5 组标签，支持长按收藏经典黄豆、官方表情包商店 5 分钟缓存同步、WebDAV 本地表情自动同步与右侧直达设置；内置 **搜索用户与 @人** 面板（零延迟列出本帖参与人与关注列表），回复与私信支持 `Ctrl + Enter` 快捷发送。
- **MaterialKolor 色彩与双模图标**：内置 14 套预置种子色、HCT 自由取色、9 种配色风格、深邃灰 / AMOLED 纯黑及 Android 12+ 系统壁纸取色，并提供浅色 / 暗色纯矢量桌面图标切换。
- **高密度首页与无扰签到**：支持紧凑双列与无分割线单列贴吧列表一键切换；每日首次打开后台自动签到，首页顶栏以极简色块比例条与流体波浪动效呈现进度，轻点呼出详情面板管理补签与跳过名单。
- **深度读帖与内容留存**：配备楼层时间轴、帖内查找、楼主连载阅读与悬浮楼层导航；可将帖子生成明暗双模分享海报或导出 Markdown，并支持离线保存正文配图、多分类收藏与分组浏览历史。
- **精准屏蔽与内容过滤**：黑白名单支持关键词、吧名与正则规则（含严格隐藏与跳转拦截），与「不感兴趣」清晰分离；支持按推广、带货、投票、抽奖等类型多选过滤与回帖等级折叠。
- **热榜、消息与多账号**：热榜整合话题榜、紧凑帖子榜与吧榜；消息聚合回复、@我的、点赞通知与贴吧私信（支持富媒体与本地关键词拦截）；支持多账号隔离切换、Cookie 导入与按 UID 查人。
- **自主备份与透明更新**：WebDAV 明确区分「免登录本机配置备份」与「按账号合并的收藏 / 表情同步」，亦支持本地 JSON 与屏蔽规则独立导入导出；设置支持中文 / 拼音 / 首字母检索，内置 GitHub Releases 稳定 / Beta 双渠道更新。

<details>
<summary>图标体系：Material × Liquid Glass 明暗双模</summary>

<p align="center">
  <img src="docs/images/icon_matrix_showcase.png?v=4.1.0" alt="FluxTie 明暗双模图标体系" />
</p>

以「主帖与回帖」对话意象打造纯矢量 2.5D 图标，提供浅色标准与暗色深邃双模直选，外观预览、关于页与系统启动屏全链路复用同一套矢量资源。

</details>

## 界面预览

实机截图随 GitHub 明暗主题自动切换，点开可查看原图细节。

### 平板与折叠屏横屏

<table>
  <tr>
    <th>信息流多列瀑布流</th><th>沉浸式双岛分栏看帖</th>
  </tr>
  <tr>
    <td><picture><source media="(prefers-color-scheme: dark)" srcset="docs/images/screenshots/tablet-explore-dark.png" /><img src="docs/images/screenshots/tablet-explore-light.png" width="420" alt="平板横屏多列瀑布流" /></picture></td>
    <td><picture><source media="(prefers-color-scheme: dark)" srcset="docs/images/screenshots/tablet-thread-dark.png" /><img src="docs/images/screenshots/tablet-thread-light.png" width="420" alt="平板横屏沉浸分栏看帖" /></picture></td>
  </tr>
  <tr>
    <th>热榜话题详情双栏</th><th>双栏设置与可视化布局选择</th>
  </tr>
  <tr>
    <td><picture><source media="(prefers-color-scheme: dark)" srcset="docs/images/screenshots/tablet-topic-dark.png" /><img src="docs/images/screenshots/tablet-topic-light.png" width="420" alt="平板横屏话题详情双栏" /></picture></td>
    <td><picture><source media="(prefers-color-scheme: dark)" srcset="docs/images/screenshots/tablet-settings-dark.png" /><img src="docs/images/screenshots/tablet-settings-light.png" width="420" alt="平板横屏可视化布局设置" /></picture></td>
  </tr>
</table>

### 手机竖屏

<table>
  <tr>
    <th>帖子阅读</th><th>阅读工具</th><th>分享海报</th>
  </tr>
  <tr>
    <td><picture><source media="(prefers-color-scheme: dark)" srcset="docs/images/screenshots/thread-dark.png" /><img src="docs/images/screenshots/thread-light.png" width="240" alt="帖子阅读" /></picture></td>
    <td><picture><source media="(prefers-color-scheme: dark)" srcset="docs/images/screenshots/tools-dark.png" /><img src="docs/images/screenshots/tools-light.png" width="240" alt="阅读工具" /></picture></td>
    <td><picture><source media="(prefers-color-scheme: dark)" srcset="docs/images/screenshots/poster-dark.png" /><img src="docs/images/screenshots/poster-light.png" width="240" alt="帖子分享海报" /></picture></td>
  </tr>
  <tr>
    <th>个人中心</th><th>外观与配色</th><th>设置中心</th>
  </tr>
  <tr>
    <td><picture><source media="(prefers-color-scheme: dark)" srcset="docs/images/screenshots/my-dark.png" /><img src="docs/images/screenshots/my-light.png" width="240" alt="个人中心" /></picture></td>
    <td><picture><source media="(prefers-color-scheme: dark)" srcset="docs/images/screenshots/appearance-dark.png" /><img src="docs/images/screenshots/appearance-light.png" width="240" alt="外观与配色" /></picture></td>
    <td><picture><source media="(prefers-color-scheme: dark)" srcset="docs/images/screenshots/settings-dark.png" /><img src="docs/images/screenshots/settings-light.png" width="240" alt="设置中心" /></picture></td>
  </tr>
  <tr>
    <th>内容屏蔽</th><th>WebDAV 备份</th><th>自动签到设置</th>
  </tr>
  <tr>
    <td><picture><source media="(prefers-color-scheme: dark)" srcset="docs/images/screenshots/block-dark.png" /><img src="docs/images/screenshots/block-light.png" width="240" alt="内容屏蔽" /></picture></td>
    <td><picture><source media="(prefers-color-scheme: dark)" srcset="docs/images/screenshots/webdav-backup-dark.png" /><img src="docs/images/screenshots/webdav-backup-light.png" width="240" alt="WebDAV 备份" /></picture></td>
    <td><picture><source media="(prefers-color-scheme: dark)" srcset="docs/images/screenshots/sign-dark.png" /><img src="docs/images/screenshots/sign-light.png" width="240" alt="自动签到设置" /></picture></td>
  </tr>
</table>

<details>
<summary>更多界面（动态热榜、贴吧、历史、离线、字号与发帖）</summary>

<table>
  <tr>
    <th>动态热榜</th><th>贴吧信息流</th><th>浏览记录</th>
  </tr>
  <tr>
    <td><picture><source media="(prefers-color-scheme: dark)" srcset="docs/images/screenshots/explore-dark.png" /><img src="docs/images/screenshots/explore-light.png" width="240" alt="动态热榜" /></picture></td>
    <td><picture><source media="(prefers-color-scheme: dark)" srcset="docs/images/screenshots/forum-dark.png" /><img src="docs/images/screenshots/forum-light.png" width="240" alt="贴吧信息流" /></picture></td>
    <td><picture><source media="(prefers-color-scheme: dark)" srcset="docs/images/screenshots/history-dark.png" /><img src="docs/images/screenshots/history-light.png" width="240" alt="浏览记录" /></picture></td>
  </tr>
  <tr>
    <th>离线帖子</th><th>字号预览</th><th>楼层时间轴</th>
  </tr>
  <tr>
    <td><picture><source media="(prefers-color-scheme: dark)" srcset="docs/images/screenshots/offline-dark.png" /><img src="docs/images/screenshots/offline-light.png" width="240" alt="离线帖子" /></picture></td>
    <td><picture><source media="(prefers-color-scheme: dark)" srcset="docs/images/screenshots/font-dark.png" /><img src="docs/images/screenshots/font-light.png" width="240" alt="字号预览" /></picture></td>
    <td><img src="docs/images/screenshots/floor-light.png" width="240" alt="楼层时间轴" /></td>
  </tr>
  <tr>
    <th>种子色板</th><th>发帖编辑器</th><th>关于页</th>
  </tr>
  <tr>
    <td><img src="docs/images/screenshots/palette-light.png" width="240" alt="种子色板" /></td>
    <td><img src="docs/images/screenshots/composer-light.png" width="240" alt="发帖编辑器" /></td>
    <td><picture><source media="(prefers-color-scheme: dark)" srcset="docs/images/screenshots/about-dark.png" /><img src="docs/images/screenshots/about-light.png" width="240" alt="关于页" /></picture></td>
  </tr>
</table>

</details>

## 下载与安装

- **正式版**：前往 [Latest Release](https://github.com/makise2060/FluxTie/releases/latest) 获取最新稳定包。
- **预览版**：前往 [All Releases](https://github.com/makise2060/FluxTie/releases) 体验最新 Beta 特性。
- **环境与升级**：要求 **Android 6.0（API 23）及以上**；`v1.0.3` 起采用统一签名支持直接覆盖更新，独立包名可与官方贴吧及原版共存。
- **应用内更新**：可在「设置 → 软件更新」中切换稳定 / Beta 渠道，支持查看更新日志、后台下载与忽略当前版本。

## 构建与技术栈

环境要求：**JDK 21**、**Android SDK 37**，并在本机 `local.properties` 配置 `sdk.dir`。

```bash
git clone https://github.com/makise2060/FluxTie.git
cd FluxTie
./gradlew assembleDebug        # 输出 app/build/outputs/apk/debug/FluxTie-v{version}.apk
./gradlew testDebugUnitTest    # 运行单元测试
```

> Windows 请使用 `gradlew.bat`（建议将 `GRADLE_USER_HOME` 与源码置于同一磁盘）。Release 构建执行 `assembleRelease` 并自行配置签名，请勿提交密钥文件与 `local.properties`。

| 层面 | 技术栈 |
| --- | --- |
| UI 与主题 | Jetpack Compose、MaterialKolor 动态色板、液态玻璃 Dock、统一 `MotionTokens` |
| 架构 | 手写 MVI、Hilt、KSP |
| 网络与协议 | Retrofit、OkHttp、Wire（Protobuf） |
| 数据与图片 | Room v42、DataStore、kotlinx.serialization、Sketch、ZoomImage |
| 工具链 | Kotlin 2.3.21、AGP 9.4、Gradle 9.7、compileSdk / targetSdk 37 |

## 隐私与开源边界

- **直连无中转**：所有贴吧业务请求直连官方服务，更新检查仅访问 GitHub Releases，WebDAV 仅连接你自行配置的 HTTPS 服务器，无自建用户数据收集后端。
- **备份安全边界**：配置备份仅包含白名单设置、屏蔽规则与置顶贴吧，**绝不包含 Cookie、登录凭据、WebDAV 密码或私信内容**；收藏与表情同步采用合并策略，不跨设备传播删除。
- **反馈与规范**：问题反馈与建议请前往 [GitHub Issues](https://github.com/makise2060/FluxTie/issues)（提交日志前请注意脱敏）；请勿用于冒充官方、滥用抓取或违反法律法规的用途。

## Linux.do 致谢

<p align="center">
  <img src="docs/images/linuxdo_thanks.png?v=4.1.0" alt="感谢 Linux.do 社区" />
</p>

FluxTie 的开发与迭代离不开 [Linux.do](https://linux.do/) 社区。感谢分享搞机经验、讨论设计方向、试用开发版并反馈问题的每一位朋友；你们的真诚、友善、团结与专业，让这个项目得以持续完善。

## 致谢

- [HuanCheng65/TiebaLite](https://github.com/HuanCheng65/TiebaLite)：原作。
- [zzc10086/TiebaLite](https://github.com/zzc10086/TiebaLite)：本项目所基于的 `4.0-dev` 分支。
- [Lingyan000/fluxdo](https://github.com/Lingyan000/fluxdo)：外观与界面设计参考。
- [aiotieba](https://github.com/Starry-OvO/aiotieba) 与 [tbclient.protobuf](https://github.com/n0099/tbclient.protobuf)：贴吧协议研究参考。

<details>
<summary>Star History</summary>
<p align="center">
  <a href="https://star-history.com/#makise2060/FluxTie&Date">
    <picture>
      <source media="(prefers-color-scheme: dark)" srcset="https://api.star-history.com/svg?repos=makise2060/FluxTie&type=Date&theme=dark" />
      <source media="(prefers-color-scheme: light)" srcset="https://api.star-history.com/svg?repos=makise2060/FluxTie&type=Date" />
      <img alt="FluxTie Star History" src="https://api.star-history.com/svg?repos=makise2060/FluxTie&type=Date" />
    </picture>
  </a>
</p>
</details>

## License

[GPL-3.0](LICENSE) © 原作者及 FluxTie 贡献者。
