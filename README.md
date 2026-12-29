<p align="center">
  <img src="docs/images/logo.png" width="104" alt="FluxTie 应用图标" />
</p>

<h1 align="center">FluxTie</h1>

<p align="center"><strong>为兴趣而生，也为阅读留白。</strong></p>
<p align="center">非官方百度贴吧 Android 客户端 · 深入读帖 · 精准屏蔽 · 自主备份</p>

<p align="center">
  <a href="https://github.com/makise2060/FluxTie/releases/latest"><img src="https://img.shields.io/github/v/release/makise2060/FluxTie?color=365f92&label=稳定版" alt="最新稳定版" /></a>
  <a href="https://github.com/makise2060/FluxTie/releases"><img src="https://img.shields.io/github/v/release/makise2060/FluxTie?include_prereleases&color=557698&label=含%20Beta" alt="最新版本（含 Beta）" /></a>
  <a href="https://developer.android.com/about/versions/marshmallow"><img src="https://img.shields.io/badge/Android-6.0%2B-365f92?logo=android&logoColor=white" alt="Android 6.0 及以上" /></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-GPL--3.0-557698" alt="GPL-3.0" /></a>
</p>

<p align="center">
  <a href="#功能一览">功能</a> ·
  <a href="#界面预览">实机截图</a> ·
  <a href="#备份与账号边界">备份说明</a> ·
  <a href="#下载与安装">下载</a> ·
  <a href="#构建与自检">构建</a> ·
  <a href="#反馈与致谢">反馈</a>
</p>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/images/showcase_hero_dark.png" />
    <source media="(prefers-color-scheme: light)" srcset="docs/images/showcase_hero.png" />
    <img src="docs/images/showcase_hero.png" alt="FluxTie 当前界面：个人内容入口与帖子阅读工具" />
  </picture>
</p>

**FluxTie** 以 Jetpack Compose 与 MaterialKolor 配色重构贴吧浏览体验：用楼层时间轴、帖内查找和连载阅读深入长帖，用本地规则减少不想看的内容，再把值得留下的帖子生成海报、归入收藏或保存到本机。液态玻璃底栏、明暗主题和统一控件服务于这些日常操作，而不只是装饰。

项目基于 [HuanCheng65/TiebaLite](https://github.com/HuanCheng65/TiebaLite)，经 [zzc10086/TiebaLite](https://github.com/zzc10086/TiebaLite) 的 `4.0-dev` 分支持续深度重构。没有自建贴吧内容后端；应用 ID 为 `com.makise.fluxtie`，可与官方客户端及原版共存。

> [!IMPORTANT]
> 本文与截图对应当前 `main`，覆盖 1.6.0 系列以来的功能及后续界面改进。已发布测试版为 [v1.7.0-beta.1](https://github.com/makise2060/FluxTie/releases/tag/v1.7.0-beta.1)；`main` 中更新的个人页面、字号界面和免登录 WebDAV 本地备份等改进，不代表旧 APK 已包含。安装包以对应 Release 的说明为准。

> [!WARNING]
> FluxTie 不是百度或贴吧的官方客户端。第三方发帖、回帖可能失败、要求验证码或导致账号受限；需要写入操作时建议使用官方客户端。首次启动及覆盖更新后会展示风险说明，可选择以后更新不再提示。项目仅供学习交流，相关商标与社区内容归其权利人所有。

## 功能一览

### 深入读帖，而不只是翻页

- **楼层时间轴**：拖动选择楼层、逐楼调整，直达首楼或实际末楼；不再用「跳页」代替楼层定位。筛选或热度阅读时，明确区分已加载范围。
- **帖内查找**：搜索已加载的主楼、回帖与楼中楼文字，点结果回到对应位置。
- **连载与续读**：楼主连载阅读、按楼层排列的目录、悬浮楼层导航、上次阅读位置续看；支持只看楼主、倒序和沉浸阅读。
- **分组阅读工具**：跳楼层、查找与图片分享放在首排，阅读方式、分享与保存各归其位。
- **Markdown 与统计**：可导出全部已加载内容，或仅导出已加载的楼主内容，图片保留原链；查看已加载范围内的参与人数、24 小时回复分布与热门楼层。

### 把帖子变成可分享、可保存的图片

- **帖子海报**：包含 FluxTie 图标与名称、吧头像与吧名、帖子标题、主楼文字节选及最多三张配图、原帖链接和二维码。
- **独立保存与分享**：预览中分别选择「保存到本地」或「系统分享」，无需借分享面板绕道保存；可切换浅色、深色海报。
- **保存到相册**：较新系统写入 `Pictures/FluxTie`，较旧系统通过系统文件选择器保存。失败有明确反馈，不自动向联系人发送。
- **大图与动图**：Sketch 加载、ZoomImage 缩放浏览，支持返回来源楼层和本楼配图批量保存；按解码结果校正动图标签，静图和单帧 GIF 不冒充动画。
- **视频保存**：可直接下载的视频支持相册保存、进度、取消及重试；不支持保存 HLS/DASH 流媒体。

### 屏蔽和不感兴趣，做不同的事

- **屏蔽指定贴吧**：帖子菜单直接保存本地规则；吧名包含、完整吧名和正则都可配置，不只依赖服务端推荐结果。
- **不感兴趣**：独立裂心图标与主题色块，点开后再选择「重复」「旧闻」等原因，不把一级菜单挤成原因清单。
- **黑白名单**：搜索、编辑、规则校验、命中原因、临时展开；白名单优先。支持 JSON 导出及合并恢复，重复规则跳过。
- **严格本地屏蔽**：关闭时折叠命中内容，允许临时展开；开启后从列表隐藏，并拦截本客户端内通往已屏蔽贴吧及其帖子的链接。
- **内容筛选**：统一多选面板过滤投票、带货、推广、抽奖、打分等帖子类型；可单独设置回帖等级折叠。

### 收藏、历史与离线，各有入口

- **个人内容中心**：「我的」将账号身份、收藏、浏览记录和离线帖子分层呈现；设置与关于固定放在最后。
- **收藏本地分类**：新建、重命名、置顶、排序、归类，按标题或吧名搜索已加载收藏；分类可独立导入、导出，不取消贴吧官方收藏。
- **浏览记录**：搜索标题、作者或吧名，按「帖子记录 / 逛过的吧」及时间分组；清空需确认，空记录和搜索无结果不再显示白屏。
- **离线帖子**：手动保存当前已加载正文与可下载图片，断网后从「我的」继续阅读。按保存时的账号分区存储，支持本地搜索；未保存的图片保留占位。
- **图片缓存**：统一统计与删除范围，覆盖 Sketch、遗留图片目录及临时分享文件；等待清理完成后刷新占用，不删除相册图片、离线帖子或本地表情。

### 每天首次打开，后台开始签到

- **开启前先确认**：可选择每日自动签到，或仅签到这一次；未登录也可预先开启，登录后生效。
- **每日首开触发**：后台为当前账号关注的贴吧签到，不用设置时间或额外允许定时唤醒；按账号与完整日期避免同日重复触发。
- **首页实时状态**：显示「已签 / 未签 / 异常」，执行时有跑马灯边框与「自动签到中」提示；减弱动效时保留静态状态。
- **异常与切号**：持久化进度、手动补签重试、切换账号时停止旧账号任务；跳过名单不计入统计。
- **既有签到能力保留**：批量及逐吧签到、慢速模式、失败中止与跳过名单；后台运行仍受系统调度和网络条件影响。

### 发帖、消息与多账号

- **发帖编辑器**：目标吧、标题、正文、配图与操作栏分区；标题长度校验，清晰的发布、上传与发送状态，避免重复操作。
- **草稿与配图**：标题按账号和贴吧保存，关闭保留草稿，清空需确认；图片预览、按位置移除、原图发送与富文本编辑保留。
- **私信富内容**：图片、表情、语音和域名链接卡；会话分组、未联系会话折叠、屏蔽会话筛选、长按拉黑及本地关键词规则。
- **点赞通知聚合**：按互动目标和日期合并展示，展开查看各条记录；通知点击直达对应消息入口。
- **账号工具**：多账号切换、本人 Cookie 手动导入、按贴吧 UID 查找用户；首页和账号内容请求按当前账号隔离。

### 视觉统一，设置也更好找

- **明暗与种子配色**：14 个预置种子色、HCT 自定义取色、9 种配色风格、浅色 / 深色 / 深邃灰 / AMOLED 纯黑，支持系统壁纸取色。
- **液态玻璃底栏**：独立搜索、按住拖拽切换、触感与选中反馈；可切回贴底导航，低版本或不支持运行时着色器时降级纯色表面。
- **统一 Material 控件**：主色、表面、图标、菜单、前台反馈和空态统一；M2/M3 共用主题色板，深色模式不混入默认配色。
- **字体大小**：分级滑杆、增减、阅读预览和恢复默认；明确保存后应用，直接返回不误改设置。
- **设置分组与搜索**：浏览与显示、使用工具、应用管理；中文、拼音和首字母搜索直达归属页。关于保留开发者名片与关注入口，软件更新独立管理。
- **适应设备**：推荐及关注流在足够宽的窗口支持列表与阅读分栏；桌面热榜小组件打开最近加载的榜单。原生系统启动屏不等待账号资料或网络首屏，支持减弱动效。

## 界面预览

以下截图来自当前应用在 **已启动的 MuMu** 上实际运行，使用未登录状态及公开帖子；不是设计稿，也不是 AI 生成的界面。截图基线为 [应用代码 `4a3ea7f7`](https://github.com/makise2060/FluxTie/commit/4a3ea7f7)。主画廊随 GitHub 的明暗主题切换截图，点开图片可查看完整细节。

<table>
  <tr>
    <th>帖子阅读</th><th>分组阅读工具</th><th>图片海报</th>
  </tr>
  <tr>
    <td><picture><source media="(prefers-color-scheme: dark)" srcset="docs/images/screenshots/thread-dark.png" /><img src="docs/images/screenshots/thread-light.png" width="240" alt="公开帖子阅读界面" /></picture></td>
    <td><picture><source media="(prefers-color-scheme: dark)" srcset="docs/images/screenshots/tools-dark.png" /><img src="docs/images/screenshots/tools-light.png" width="240" alt="跳楼层、帖内查找与分享保存工具" /></picture></td>
    <td><picture><source media="(prefers-color-scheme: dark)" srcset="docs/images/screenshots/poster-dark.png" /><img src="docs/images/screenshots/poster-light.png" width="240" alt="海报吧头像、二维码与独立保存分享操作" /></picture></td>
  </tr>
  <tr>
    <th>我的内容</th><th>浏览记录</th><th>离线帖子</th>
  </tr>
  <tr>
    <td><picture><source media="(prefers-color-scheme: dark)" srcset="docs/images/screenshots/my-dark.png" /><img src="docs/images/screenshots/my-light.png" width="240" alt="个人内容快捷入口和末尾设置关于" /></picture></td>
    <td><picture><source media="(prefers-color-scheme: dark)" srcset="docs/images/screenshots/history-dark.png" /><img src="docs/images/screenshots/history-light.png" width="240" alt="按时间分组的帖子浏览记录" /></picture></td>
    <td><picture><source media="(prefers-color-scheme: dark)" srcset="docs/images/screenshots/offline-dark.png" /><img src="docs/images/screenshots/offline-light.png" width="240" alt="保存的公开帖子与离线阅读入口" /></picture></td>
  </tr>
  <tr>
    <th>外观与动效</th><th>设置中心</th><th>字号阅读预览</th>
  </tr>
  <tr>
    <td><picture><source media="(prefers-color-scheme: dark)" srcset="docs/images/screenshots/appearance-dark.png" /><img src="docs/images/screenshots/appearance-light.png" width="240" alt="主题模式、深色样式和外观设置" /></picture></td>
    <td><picture><source media="(prefers-color-scheme: dark)" srcset="docs/images/screenshots/settings-dark.png" /><img src="docs/images/screenshots/settings-light.png" width="240" alt="按使用场景组织的设置中心" /></picture></td>
    <td><picture><source media="(prefers-color-scheme: dark)" srcset="docs/images/screenshots/font-dark.png" /><img src="docs/images/screenshots/font-light.png" width="240" alt="Material 字号调节与阅读预览" /></picture></td>
  </tr>
  <tr>
    <th>内容屏蔽</th><th>WebDAV 本地备份</th><th>每日自动签到设置</th>
  </tr>
  <tr>
    <td><picture><source media="(prefers-color-scheme: dark)" srcset="docs/images/screenshots/block-dark.png" /><img src="docs/images/screenshots/block-light.png" width="240" alt="内容筛选与严格本地屏蔽说明" /></picture></td>
    <td><picture><source media="(prefers-color-scheme: dark)" srcset="docs/images/screenshots/webdav-backup-dark.png" /><img src="docs/images/screenshots/webdav-backup-light.png" width="240" alt="无需登录贴吧的设置与屏蔽规则备份" /></picture></td>
    <td><picture><source media="(prefers-color-scheme: dark)" srcset="docs/images/screenshots/sign-dark.png" /><img src="docs/images/screenshots/sign-light.png" width="240" alt="每日首开自动签到与跳过名单设置" /></picture></td>
  </tr>
</table>

<details>
<summary>动态热榜与贴吧信息流</summary>

| 动态热榜与悬浮底栏 | 贴吧信息流 |
| :---: | :---: |
| <picture><source media="(prefers-color-scheme: dark)" srcset="docs/images/screenshots/explore-dark.png" /><img src="docs/images/screenshots/explore-light.png" width="260" alt="动态热榜和液态玻璃底栏" /></picture> | <picture><source media="(prefers-color-scheme: dark)" srcset="docs/images/screenshots/forum-dark.png" /><img src="docs/images/screenshots/forum-light.png" width="260" alt="Android 吧的当前信息流界面" /></picture> |

</details>

<details>
<summary>楼层时间轴、主题配色与发帖编辑器</summary>

| 楼层时间轴 | 种子色与配色风格 | 发帖编辑器 |
| :---: | :---: | :---: |
| <img src="docs/images/screenshots/floor-light.png" width="240" alt="无需输入页码的楼层时间轴" /> | <img src="docs/images/screenshots/palette-light.png" width="240" alt="当前主题配色与色彩预览" /> | <img src="docs/images/screenshots/composer-light.png" width="240" alt="在 MuMu 实际运行的发帖编辑器测试草稿" /> |

编辑器截图来自当前 APK 的设备回归，使用本地测试草稿演示输入层级，**未向贴吧发布内容**。其他截图中的帖子标题、作者与图片来自公开社区，仅用于界面展示。

</details>

## 备份与账号边界

**本机配置不等于贴吧账号内容。** WebDAV 页面分开提供两类操作：

| 功能 | 是否需要登录贴吧 | 内容与行为 |
| --- | :---: | --- |
| WebDAV「本地配置」 | 不需要 | 独立保存服务器连接，手动备份或恢复白名单设置、屏蔽规则和置顶贴吧；不随贴吧账号切换 |
| WebDAV「账号数据」 | 需要 | 按账号合并收藏分类，可另行开启本地表情图片同步；保留旧账号设置备份的恢复入口 |
| 本地 JSON 备份 | 基础配置不需要 | 可选加入文字草稿、浏览记录和当前账号收藏分类；恢复前预览，现有非空草稿不覆盖 |
| 屏蔽规则 JSON | 不需要 | 导出黑白名单，导入时校验并合并，重复项跳过 |
| 离线帖子 | 不强制登录 | 只保存已加载的正文与可下载图片，按保存时的账号分区或未登录分区查看 |

- WebDAV 仅支持你配置的 **HTTPS 目录**；测试连接执行只读检查，不保证目录具有写入权限。
- 本地配置连接与账号同步连接独立，不自动复制密码。服务器设置文件使用 `fluxtie-local-settings-v1.json`；账号内容保留各自既有文件名。
- **同步不是删除镜像**：收藏分类及本地表情按合并策略处理，删除不会跨设备传播；另一设备保留的内容可能再次出现。
- 设置备份为未加密 JSON，只上传白名单配置与规则，**不包含 Cookie、贴吧登录凭据、WebDAV 密码、私信、草稿或浏览历史**。请使用可信目录，分享本地备份前检查所选内容。
- 自动同步只处理已开启的账号内容，不自动上传或应用设置备份。

## 下载与安装

- [稳定版](https://github.com/makise2060/FluxTie/releases/latest)：适合优先稳定使用。
- [Beta 预览版与全部发布](https://github.com/makise2060/FluxTie/releases)：查看新功能及对应版本说明。当前测试版为 [v1.7.0-beta.1](https://github.com/makise2060/FluxTie/releases/tag/v1.7.0-beta.1)。
- 系统要求 **Android 6.0 / API 23 及以上**。同签名版本可覆盖安装；从早期签名不兼容版本迁移前，请先备份，勿盲目卸载。
- 应用内「设置 → 软件更新」支持稳定 / Beta 渠道、更新说明、进度通知及忽略当前版本；后台下载可选，安装仍需系统确认。
- `main` 是持续开发分支。README 截图的界面更新会随后续安装包发布，不通过修改 README 自动更新已安装应用。

## 构建与自检

使用 **JDK 21、Android SDK 37** 和仓库中的 Gradle Wrapper。SDK 路径由本机 `local.properties` 的 `sdk.dir` 指定。

```bash
git clone https://github.com/makise2060/FluxTie.git
cd FluxTie
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

调试 APK：

```text
app/build/outputs/apk/debug/FluxTie-v{version}.apk
```

Windows 使用 `gradlew.bat`；Gradle 缓存和代码尽量保持在同一磁盘。构建 Release 使用 `assembleRelease`，正式发布需配置自己的签名；不要提交密钥、口令或 `local.properties`。

| 层面 | 当前实现 |
| --- | --- |
| UI 与配色 | Jetpack Compose、M2/M3 共用 MaterialKolor 色板、液态玻璃 Dock |
| 架构 | 手写 MVI、Hilt、KSP、统一 MotionTokens |
| 网络协议 | Retrofit、OkHttp、Wire / Protobuf；无自建贴吧内容后端 |
| 本地数据 | Room v42、DataStore、kotlinx.serialization |
| 图片 | Sketch、ZoomImage |
| 工具链 | Kotlin 2.3.21、AGP 9.4、Gradle 9.7、compileSdk / targetSdk 37 |

## 隐私与使用说明

浏览、搜索、媒体、登录和写入会向对应的贴吧服务发送必要请求；更新检查连接 GitHub，WebDAV 只连接你明确配置的服务器。设置、规则、草稿、历史与离线内容保存在本机。没有自建用户数据收集后端，**不意味着应用完全不联网或不保存数据**。

首次使用展示联网、存储与权限说明。诊断默认关闭、不会自动上传；需要排查时可查看应用日志、导出结构化诊断或复制反馈模板。请勿在 Issues、截图或备份附件中公开 Cookie、密码、私信与其他个人资料。

## 反馈与致谢

- 问题与建议：[GitHub Issues](https://github.com/makise2060/FluxTie/issues)。请附版本、设备、系统、复现步骤及脱敏日志；未解决反馈与新功能建议分开讨论。
- 项目源码：[makise2060/FluxTie](https://github.com/makise2060/FluxTie)。欢迎 Star、审阅和贡献。
- 感谢 [Linux.do](https://linux.do/) 社区的试用、设计讨论与持续反馈。

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/images/screenshots/about-dark.png" />
    <img src="docs/images/screenshots/about-light.png" width="260" alt="保留开发者名片和关注入口的当前关于页" />
  </picture>
</p>

感谢 [HuanCheng65/TiebaLite](https://github.com/HuanCheng65/TiebaLite) 原作、[zzc10086/TiebaLite](https://github.com/zzc10086/TiebaLite) 分支、[FluxDo](https://github.com/Lingyan000/fluxdo) 的设计启发，以及 [aiotieba](https://github.com/Starry-OvO/aiotieba) / [tbclient.protobuf](https://github.com/n0099/tbclient.protobuf) 的协议研究。

<details>
<summary>Star History</summary>
<p align="center">
  <a href="https://star-history.com/#makise2060/FluxTie&Date">
    <picture>
      <source media="(prefers-color-scheme: dark)" srcset="https://api.star-history.com/svg?repos=makise2060/FluxTie&type=Date&theme=dark" />
      <img src="https://api.star-history.com/svg?repos=makise2060/FluxTie&type=Date" alt="FluxTie Star History" />
    </picture>
  </a>
</p>
</details>

## License

[GPL-3.0](LICENSE)。修改与分发请遵守上游协议及第三方资源许可。
