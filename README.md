<p align="center">
  <img src="docs/images/logo.png?v=1.1.0" width="128" alt="Aurora Logo" />
</p>

<h1 align="center">Aurora</h1>

<p align="center">
  <strong>为兴趣而生</strong> —— 基于 TiebaLite 深度重构的非官方第三方贴吧客户端
</p>

<p align="center">
  <a href="https://github.com/Dawn-515/Aurora/releases"><img src="https://img.shields.io/github/v/release/Dawn-515/Aurora?color=1e88e5&label=Release" alt="Release" /></a>
  <a href="https://developer.android.com/studio/releases/platforms#7.0"><img src="https://img.shields.io/badge/Android-7.0%2B%20(API%2024%2B)-3ddc84?logo=android&logoColor=white" alt="Android" /></a>
  <a href="https://kotlinlang.org"><img src="https://img.shields.io/badge/Kotlin-2.4-7f52ff?logo=kotlin&logoColor=white" alt="Kotlin" /></a>
  <a href="https://developer.android.com/jetpack/compose"><img src="https://img.shields.io/badge/Jetpack%20Compose-MaterialKolor-4285f4?logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" /></a>
  <a href="https://github.com/Dawn-515/Aurora/blob/main/LICENSE"><img src="https://img.shields.io/badge/License-GPL--3.0-red?logo=gnu&logoColor=white" alt="License" /></a>
</p>

> [!WARNING]
> 本项目仅供学习交流，不用于商业用途；它不是百度或贴吧的官方客户端，相关商标与内容权利归其权利人所有。

<p align="center">
  <img src="docs/images/showcase_hero.png?v=1.1.0" alt="Aurora 主视觉" />
</p>

## 项目简介

Aurora fork 自 [HuanCheng65/TiebaLite](https://github.com/HuanCheng65/TiebaLite)，基于 [zzc10086/TiebaLite](https://github.com/zzc10086/TiebaLite) 的 4.0-dev 分支深度重构，以 Jetpack Compose、MaterialKolor 与现代 Android 工具链重做浏览、主题、动效与更新体验。

- 无自建内容后端，业务数据直连贴吧官方接口；更新检查只走 GitHub Releases，不后台静默下载。
- 应用 ID 为 <code>com.dawn.aurora</code>，可与官方贴吧、原版 TiebaLite 共存；包名不同，不会接管原版数据。

## 核心特性

<p align="center">
  <img src="docs/images/feature_showcase.png?v=1.1.0" alt="Aurora 核心特性" />
</p>

- **双阶段流体启动**：系统启动屏与 Compose 覆盖层衔接，双水滴、贴字与星石组成完整动效；「贴」字图标参考贴吧 12.0 MEUX 字形重构。
- **MaterialKolor 种子配色**：14 个预置种子色、自定义取色、9 种风格、浅色/深色/深邃灰/AMOLED 纯黑，支持 Android 12+ 系统取色。
- **真悬浮底栏**：毛玻璃 Dock 悬浮于内容之上，支持拖拽切换、跟手预览与触感反馈；低版本系统自动降级。
- **个人表情包**：收藏与 DIY 表情云端同步，可在编辑器、帖子与评论中渲染。
- **应用内更新**：检查、更新日志、下载进度、取消、安装与「忽略此版本」；支持检查频率（每次/每天/3/7/14/30 天）、静默下载与复用已下载安装包。
- **设置搜索**：中文/拼音/首字母检索，结果直达目标页并按分组定位。
- **热榜体系**：统一名次徽章（No.1 强调色、2/3 容器色对、4+ 中性）、话题榜单列卡片、详情 Hero 头卡随滚动收成粘性条、首页前三话题横滑直达。
- **吧内热门**：服务端下发热门分区时多一栏「热门」（按热度排序），进吧仍落「最新」；吧规与置顶可折叠为一行。
- **消息与图片**：通知直达「消息」页；Sketch 加载 + 缩略图占位、ZoomImage 大图预览。

## 界面预览

<div align="center">

| 启动屏 | 动态流 | 帖子页 |
| :---: | :---: | :---: |
| <img src="docs/images/preview_splash.png?v=1.1.0" width="240" alt="启动屏" /> | <img src="docs/images/preview_explore.png?v=1.1.0" width="240" alt="动态流" /> | <img src="docs/images/preview_thread.png?v=1.1.0" width="240" alt="帖子页" /> |
| **吧页信息流** | **外观设置** | **设置主页** |
| <img src="docs/images/preview_forum.png?v=1.1.0" width="240" alt="吧页信息流" /> | <img src="docs/images/preview_appearance.png?v=1.1.0" width="240" alt="外观设置" /> | <img src="docs/images/preview_settings.png?v=1.1.0" width="240" alt="设置主页" /> |

</div>

<p align="center">
  <img src="docs/images/bento_grid_showcase.png?v=1.1.0" alt="Aurora 设计看板" />
</p>

## 相对原版的升级

| 维度 | 原版 TiebaLite | Aurora |
| --- | --- | --- |
| 界面方向 | 以 View/XML 为主 | 新 UI 以 Compose 为主，逐步统一页面与组件 |
| 主题系统 | 固定主题列表 | MaterialKolor 种子色引擎，14 个预置色、9 种风格与实时预览 |
| 深色体验 | 基础深色 | 浅色、深色、深邃灰、AMOLED 纯黑及 Android 12+ 系统取色 |
| 底部导航 | 贴底导航栏 | 可开关的悬浮毛玻璃 Dock，支持拖拽切换与动效 |
| 启动体验 | 静态图标、传统淡入 | 系统启动屏 + Compose 覆盖层的双阶段流体动效 |
| 图片体验 | 传统加载与查看 | Sketch 加载、缩略图占位、crossfade、ZoomImage 预览 |
| 表情能力 | 基础表情与收藏 | 收藏/DIY 云端同步、编辑器渲染、长按预览 |
| 应用更新 | 手动下载安装 | GitHub Releases 检查、下载、安装与版本忽略 |
| 工具链 | AGP 8.13、Gradle 8.14、compileSdk 36 | AGP 9.5、Gradle 9.9、Kotlin 2.4、compileSdk 37.2、targetSdk 37 |
| 应用共存 | <code>com.huanchengfly.tieba.post</code> | <code>com.dawn.aurora</code>，可与原版和官方客户端共存 |

签到、多账号、发帖回帖、收藏、屏蔽、浏览记录、内置日志查看器等上游能力继续保留。

## 下载与安装

1. 在 [Releases](https://github.com/Dawn-515/Aurora/releases) 下载最新 APK；最低支持 **Android 7.0（API 24）**。
2. **2.0.0 起应用 ID 改为 `com.dawn.aurora`**：旧版 FluxTie（`com.makise.fluxtie`）无法覆盖升级，可保留旧版或卸载后全新安装，数据不迁移。
3. 与官方贴吧、原版 TiebaLite 包名不同，可直接共存。

CI 基于 <code>v*</code> tag 自动构建并上传 Release。

## 构建

要求 **JDK 17+**、Android SDK 与可执行 Gradle Wrapper：

~~~bash
git clone https://github.com/Dawn-515/Aurora.git
cd Aurora
./gradlew assembleDebug
~~~

产物：<code>app/build/outputs/apk/debug/Aurora-v{version}.apk</code>。SDK 路径写在 <code>local.properties</code> 的 <code>sdk.dir</code>；Release 会启用 R8 与资源收缩。

## 技术栈

- Kotlin 2.4
- Jetpack Compose（Material 2 组件基座 + MaterialKolor 动态配色）
- Hilt、KSP、手写 MVI
- Retrofit、OkHttp、Wire
- Room、DataStore、kotlinx.serialization
- Sketch、ZoomImage
- AGP 9.5、Gradle 9.9、compileSdk 37.2、targetSdk 37

## 开源边界与安全说明

- 不提供贴吧内容镜像，也不收集帖子数据；登录与业务请求由客户端直连官方服务。
- 应用更新、发布说明与安装包均来自 GitHub Releases。
- 请勿用于冒充官方客户端、抓取滥用、骚扰他人或违反服务条款与法律法规的用途；源码按 GPL-3.0 发布，使用/修改/分发需遵守上游协议与第三方许可。

## Linux.do 致谢

<p align="center">
  <img src="docs/images/linuxdo_thanks.png?v=1.1.0" alt="感谢 Linux.do 社区" />
</p>

感谢 [Linux.do](https://linux.do/) 社区分享搞机经验、讨论设计方向、试用开发版并反馈问题，让 Aurora 得以持续完善。

## 致谢

- [HuanCheng65/TiebaLite](https://github.com/HuanCheng65/TiebaLite)：原作。
- [zzc10086/TiebaLite](https://github.com/zzc10086/TiebaLite)：本项目所基于的 4.0-dev 分支。
- [Lingyan000/fluxdo](https://github.com/Lingyan000/fluxdo)：外观与界面设计参考。
- [aiotieba](https://github.com/Starry-OvO/aiotieba) 与 [tbclient.protobuf](https://github.com/n0099/tbclient.protobuf)：贴吧协议研究参考。

## Star History

<p align="center">
  <a href="https://star-history.com/#Dawn-515/Aurora&Date">
    <picture>
      <source media="(prefers-color-scheme: dark)" srcset="https://api.star-history.com/svg?repos=Dawn-515/Aurora&type=Date&theme=dark" />
      <source media="(prefers-color-scheme: light)" srcset="https://api.star-history.com/svg?repos=Dawn-515/Aurora&type=Date" />
      <img alt="Star History Chart" src="https://api.star-history.com/svg?repos=Dawn-515/Aurora&type=Date" />
    </picture>
  </a>
</p>

## License

[GPL-3.0](LICENSE) © 原作者及 Aurora 贡献者。