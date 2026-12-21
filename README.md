<p align="center">
  <img src="docs/images/logo.png?v=3.0.0" width="132" alt="FluxTie Logo" />
</p>

<h1 align="center">FluxTie</h1>

<p align="center">
  <strong>为兴趣而生</strong> —— 融合 Liquid Glass 与 Material 3 美学的现代第三方贴吧客户端
</p>

<p align="center">
  <a href="https://github.com/makise2060/FluxTie/releases"><img src="https://img.shields.io/github/v/release/makise2060/FluxTie?color=2563eb&label=Release" alt="Release" /></a>
  <a href="https://developer.android.com/studio/releases/platforms#6.0"><img src="https://img.shields.io/badge/Android-6.0%2B%20(API%2023%2B)-14b8a6?logo=android&logoColor=white" alt="Android" /></a>
  <a href="https://kotlinlang.org"><img src="https://img.shields.io/badge/Kotlin-2.3-8b5cf6?logo=kotlin&logoColor=white" alt="Kotlin" /></a>
  <a href="https://developer.android.com/jetpack/compose"><img src="https://img.shields.io/badge/Jetpack%20Compose-MaterialKolor-0ea5e9?logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" /></a>
  <a href="https://github.com/makise2060/FluxTie/blob/main/LICENSE"><img src="https://img.shields.io/badge/License-GPL--3.0-f43f5e?logo=gnu&logoColor=white" alt="License" /></a>
</p>

<p align="center">
  <a href="#图标体系与视觉语言">图标矩阵</a> •
  <a href="#核心特性">核心特性</a> •
  <a href="#界面预览">界面预览</a> •
  <a href="#相对原版的升级">升级对比</a> •
  <a href="#下载与安装">下载安装</a> •
  <a href="#构建指南">构建指南</a> •
  <a href="#致谢">致谢</a>
</p>

> [!WARNING]
> 本项目仅供学习交流，不用于商业用途；它不是百度或贴吧的官方客户端，相关商标与内容权利归其权利人所有。

<p align="center">
  <img src="docs/images/showcase_hero.png?v=3.1.0" alt="FluxTie Liquid Glass × Material 3 主视觉" />
</p>

## 项目简介

**FluxTie** fork 自 [HuanCheng65/TiebaLite](https://github.com/HuanCheng65/TiebaLite)，并以 [zzc10086/TiebaLite](https://github.com/zzc10086/TiebaLite) 的 `4.0-dev` 分支为基础持续深度重构。项目在完整保留贴吧客户端核心能力的基础上，以 **Jetpack Compose**、**MaterialKolor 动态色彩引擎**、**Liquid Glass 液态光学折射交互** 与现代 Android 工具链重新打磨视觉、动效与浏览体验。

- **纯净直连**：无自建内容后端，帖子、图片与私信等业务数据由客户端直连官方接口。
- **独立共存**：应用 ID 为 `com.makise.fluxtie`，可与官方贴吧客户端及原版 TiebaLite 和平共存（因包名独立，从原版迁移需重新登录并按需配置）。
- **透明更新**：应用内更新直连 GitHub Releases，支持更新日志预览、进度条与忽略当前版本，绝不后台静默强装。

## 图标体系与视觉语言

FluxTie 将 **Apple Liquid Glass 光学折射质感** 与 **Material 3 Expressive 多色阶美学** 深度融合，打造出 **几何图形 / 液态文字** 双造型 × **四套融合色阶** × **浅暗双态** 的原生动态桌面图标矩阵，并支持在「外观设置」的实时动画预览舞台中自由搭配：

<p align="center">
  <img src="docs/images/icon_matrix_showcase.png?v=3.1.0" alt="FluxTie 几何图形 × 液态文字多色阶动态图标矩阵" />
</p>

- **双造型自由切换**：
  - **几何图形（默认）**：三层微倾递进的液态玻璃叠卡 + 磨砂社区气泡主卡（内嵌圆润超椭圆头像与错落帖流胶囊），后层色彩透过厚玻璃泛出柔美光学折射。
  - **液态文字**：由三色阶几何液态蓝晶模块构成的现代极简 `F` 棱镜，交叠处呈现清晰折光与底部双色焦散光晕。
- **四套 M3 融合配色**：
  - **极光星云（默认）**：钴蓝 × 冰青 × 鸢尾紫，先锋通透；
  - **破晓流金**：贴吧经典海蓝 × 天青 × 加精琥珀金，冷暖碰撞、活力明快；
  - **冰川极昼**：皇室深蓝 × 电光青 × 翡翠薄荷，清冽纯净；
  - **动态莫奈**：双造型均原生适配 Material You 动态取色，跟随系统壁纸实时联动。
- **浅色跟随 / 常驻暗色水晶 & 同步启动动画**：默认跟随系统深浅色自动切换，也可一键开启「常驻暗色水晶」（曜石黑丝绒底 + 熏黑蓝宝石透光厚水晶）；每次切换图标后，冷启动动画（叠卡扇形展开 / 棱镜破光折流）与「为兴趣而生」流光徽章均 100% 跟随所选图标实时同步，零随机、零跳闪。

## 核心特性

<p align="center">
  <img src="docs/images/feature_showcase.png?v=3.1.0" alt="FluxTie 核心特性" />
</p>

- **图标与启动动画 100% 同步**：切换「几何图形 / 液态文字」、四套色阶或「常驻暗色水晶」后，冷启动专属分层展开动效（叠卡扇形展开 / 棱镜破光折流）与「为兴趣而生」三色阶流光徽章即时同步，并在设置页内置动态预览舞台，点击即可随时重播。
- **真悬浮液态玻璃底栏**：基于 `LayerBackdrop` 与胶囊 SDF 法线位移折射、边缘微色散及重力双峰高光打造的毛玻璃 Dock，支持按住跨槽橡皮筋拖拽与触感反馈；低版本 Android 自动优雅降级。
- **MaterialKolor 种子配色引擎**：14 套预置种子色、HCT 自由取色器、9 种配色变体风格，完整支持浅色、深色、深邃灰、AMOLED 纯黑与 Android 12+ 系统壁纸动态取色。
- **热榜体系与吧内热门**：话题榜单列卡片与分级名次徽章（No.1 强调色、2/3 容器色对、4+ 中性），话题详情大图 Hero 头卡随滚动收成粘性顶栏；服务端下发热门分区的吧自动多一栏「热门」，吧规与置顶可折叠成一行把首屏让给帖子。
- **个人表情包云端同步**：收藏与 DIY 表情支持云端漫游同步，可在编辑器、帖子和楼中楼评论区原生渲染，支持长按放大预览。
- **应用内更新与设置搜索**：GitHub Releases 检查、日志预览、下载进度、取消、系统安装、检查频率与已下载安装包复用直装一站式完成；设置项支持中文 / 全拼 / 首字母极速检索并直达分组。
- **现代图片链路与消息直达**：全站以 Sketch 加载图片、ZoomImage 承载大图手势预览，保留缩略图占位与流畅过渡；点消息通知直接进入「消息」页，冷启动亦不回跳起始页。

## 界面预览

<div align="center">

| 极光星云启动屏 | 动态信息流 | 沉浸式帖子页 |
| :---: | :---: | :---: |
| <img src="docs/images/preview_splash.png?v=3.1.0" width="240" alt="极光星云启动屏" /> | <img src="docs/images/preview_explore.png?v=3.0.0" width="240" alt="动态信息流" /> | <img src="docs/images/preview_thread.png?v=3.0.0" width="240" alt="沉浸式帖子页" /> |
| **吧页信息流** | **图标矩阵与外观设置** | **现代化设置主页** |
| <img src="docs/images/preview_forum.png?v=3.0.0" width="240" alt="吧页信息流" /> | <img src="docs/images/preview_appearance.png?v=3.1.0" width="240" alt="图标矩阵与外观设置" /> | <img src="docs/images/preview_settings.png?v=3.0.0" width="240" alt="现代化设置主页" /> |

</div>

<p align="center">
  <img src="docs/images/bento_grid_showcase.png?v=3.0.0" alt="FluxTie 设计美学与现代工程架构看板" />
</p>

## 相对原版的升级

| 维度 | 原版 TiebaLite | FluxTie |
| --- | --- | --- |
| 图标与视觉 | 既有 View/XML 风格与传统图标 | Liquid Glass × M3 12 款双造型多色阶图标矩阵（含熏黑水晶暗色版） |
| 主题系统 | 固定主题列表，部分调整不够即时 | MaterialKolor 种子色引擎，14 个预置色、9 种风格与实时预览 |
| 深色体验 | 深色模式能力较基础 | 浅色、深色、深邃灰、AMOLED 纯黑及 Android 12+ 系统动态取色 |
| 底部导航 | 传统贴底导航栏 | 可开关的 SDF 透镜悬浮液态玻璃 Dock，支持拖拽切换与触感反馈 |
| 启动体验 | 静态图标与传统淡入 | 1000ms 叠卡流光 AVD + Compose 启动层 1:1 零跳闪衔接 |
| 图片体验 | 传统图片加载与查看 | Sketch 加载、缩略图占位、crossfade 与 ZoomImage 大图预览 |
| 表情能力 | 基础表情与收藏 | 收藏 / DIY 云端同步、编辑器渲染、长按预览与帖子评论展示 |
| 应用更新 | 以手动下载安装为主 | GitHub Releases 检查、下载、安装、定时检查与版本忽略 |
| 工具链 | AGP 8.13、Gradle 8.14、compileSdk 36 | AGP 9.4、Gradle 9.7、Kotlin 2.3、compileSdk / targetSdk 37 |
| 应用共存 | `com.huanchengfly.tieba.post` | `com.makise.fluxtie`，可与原版和官方客户端共存 |

> 签到、多账号、发帖回帖、收藏、屏蔽、浏览记录、内置日志查看器等上游经典能力均完整保留，并在新界面中持续统一交互与视觉。

## 下载与安装

1. 前往 [Releases](https://github.com/makise2060/FluxTie/releases) 下载最新 APK。
2. 系统要求：**Android 6.0（API 23）及以上**。
3. `v1.0.3` 起发布签名已统一，后续版本可直接覆盖升级；**`v1.0.2` 及更早版本升级前需先卸载**。
4. FluxTie 包名独立，可直接与官方贴吧及原版 TiebaLite 共存安装。

CI 会基于 `v*` tag 自动构建 Release APK 并上传；完整更新日志请以对应 Release 页面为准。

## 构建指南

环境要求：**JDK 21**（或 JDK 17+）、Android SDK 与可执行 Gradle Wrapper。

```bash
git clone https://github.com/makise2060/FluxTie.git
cd FluxTie
./gradlew assembleDebug
```

Debug APK 默认输出路径：

```text
app/build/outputs/apk/debug/FluxTie-v{version}.apk
```

本地 SDK 路径通过 `local.properties` 中的 `sdk.dir` 指定；Release 构建会自动启用 R8 代码优化与资源收缩。

## 技术栈

- **语言与工具链**：Kotlin 2.3、AGP 9.4、Gradle 9.7、compileSdk / targetSdk 37
- **UI 与主题**：Jetpack Compose（Material 2 组件基座 + MaterialKolor 动态配色）
- **架构与依赖注入**：手写 MVI、Hilt、KSP、统一 `MotionTokens` 动效体系
- **网络与协议**：Retrofit、OkHttp、Wire（Protobuf）
- **持久化与序列化**：Room（v42）、DataStore、kotlinx.serialization
- **图片链路**：Sketch、ZoomImage

## 开源边界与安全说明

- 本仓库不提供贴吧内容镜像，也不收集任何用户与帖子数据；登录与业务请求均由客户端直连相应服务。
- 应用更新、发布说明与安装包均来自 GitHub Releases。
- 请勿将本项目用于冒充官方客户端、抓取滥用、骚扰他人或其他违反服务条款与法律法规的用途。
- 源码基于 GPL-3.0 协议开源；使用、修改与分发时请遵守上游协议、第三方资源许可及本项目的学习交流声明。

## Linux.do 致谢

<p align="center">
  <img src="docs/images/linuxdo_thanks.png?v=3.0.0" alt="感谢 Linux.do 社区" />
</p>

FluxTie 的开发与迭代离不开 [Linux.do](https://linux.do/) 社区。感谢分享搞机经验、讨论设计方向、试用开发版并反馈问题的每一位朋友；你们的真诚、友善、团结与专业，让这个项目得以持续完善。

## 致谢

- [HuanCheng65/TiebaLite](https://github.com/HuanCheng65/TiebaLite)：原作。
- [zzc10086/TiebaLite](https://github.com/zzc10086/TiebaLite)：本项目所基于的 `4.0-dev` 分支。
- [Lingyan000/fluxdo](https://github.com/Lingyan000/fluxdo)：外观与界面设计参考。
- [aiotieba](https://github.com/Starry-OvO/aiotieba) 与 [tbclient.protobuf](https://github.com/n0099/tbclient.protobuf)：贴吧协议研究参考。

## Star History

<p align="center">
  <a href="https://star-history.com/#makise2060/FluxTie&Date">
    <picture>
      <source media="(prefers-color-scheme: dark)" srcset="https://api.star-history.com/svg?repos=makise2060/FluxTie&type=Date&theme=dark" />
      <source media="(prefers-color-scheme: light)" srcset="https://api.star-history.com/svg?repos=makise2060/FluxTie&type=Date" />
      <img alt="Star History Chart" src="https://api.star-history.com/svg?repos=makise2060/FluxTie&type=Date" />
    </picture>
  </a>
</p>

## License

[GPL-3.0](LICENSE) © 原作者及 FluxTie 贡献者。
