# AGENTS.md

只记录**通读代码才能得出的事实**：构建口径、分层约定、改动检查清单与陷阱；通用编程建议不在此重复。

- 项目：Aurora，fork 自 [HuanCheng65/TiebaLite](https://github.com/HuanCheng65/TiebaLite)、基于 zzc10086/TiebaLite 4.0-dev 深度重构的非官方贴吧客户端。
- 许可：GPL-3.0。直连贴吧官方接口，**不引入自建内容后端**；更新只走 GitHub Releases，不后台静默下载（见 `README.md`）。
- 语言：交流、注释、CHANGELOG、文档一律**简体中文**；标识符、API 名、Gradle 任务名保持原文。

## 一、包名与仓库

| 项 | 值 |
| --- | --- |
| `applicationId` / `namespace` / 源码包 | `com.dawn.aurora` |
| GitHub 仓库 | `Dawn-515/Aurora`（更新检查、关于页与 README 均指向此地址） |

源码根：Kotlin `app/src/main/kotlin/com/dawn/aurora/`，Java `app/src/main/java/com/dawn/aurora/`。R 类、`BuildConfig`、Room 实体、ProGuard keep 规则都挂在 `com.dawn.aurora`。`applicationId` 与旧版（`com.makise.fluxtie`）不同，**属于新应用、不覆盖升级**；再改会再次改变安装身份。

## 二、常用命令

PowerShell 用 `.\gradlew.bat <task>`，Git Bash 用 `./gradlew <task>`。

```powershell
.\gradlew.bat assembleDebug        # 产物 app/build/outputs/apk/debug/Aurora-v{version}.apk
.\gradlew.bat assembleRelease      # R8 + 资源收缩，产物含 mapping.txt
.\gradlew.bat testDebugUnitTest    # CI 门禁之一
.\gradlew.bat lintDebug            # CI 门禁之二
```

`gradle.properties` 已开启 daemon 与配置缓存，但 `parallel=false`、Kotlin 编译为 `in-process`（堆 4096m / 元空间 1536m）。增量构建很快；`--rerun` 全量编译约 1.5–2 分钟，`testDebugUnitTest + lintDebug` 约 3–5 分钟。别把 `clean` 当日常手段。

Compose 重组报告在 `app/build/compose_metrics/`（见 `app/build.gradle.kts` 的 `composeCompiler` 配置）。

## 三、依赖版本口径

- 唯一版本源是 `gradle/libs.versions.toml`，通过 `implementation(libs.xxx)` / `alias(libs.plugins.xxx)` 引用；无版本号的 `material3` 由 `platform(libs.compose.bom)` 约束。
- `refreshVersions` **支持默认版本目录**：`./gradlew refreshVersions` 会往 `libs.versions.toml` 写入 `##⬆ = "x"` 更新注释（按 `rejectVersionIf` 过滤不稳定版）。注释是临时产物，**不要提交**；结果必须人工核对（曾误报 `retrofit2 28.3`）。升级按组进行，不要一次全升。
- `versions.properties` 只剩注释头，**不要往里加版本**；`refreshVersionsMigrate` 仅用于一次性迁移。
- 仓库固定为 google/mavenCentral/阿里云/jitpack/华为/荣耀（`FAIL_ON_PROJECT_REPOS`），模块级 `repositories {}` 会被拒绝。
- 工具链：AGP 9.5.3、Gradle 9.9.3、Kotlin 2.4.21、compileSdk 37.2（`compileSdkMinor = 2`）、targetSdk 37、minSdk 24、`jvmTarget = JVM_17`。CI 两条工作流都固定 **Temurin 17**，必须保持一致。
- 构建 JVM：`-Xmx4096m -XX:MaxMetaspaceSize=1536m`。`in-process` 下 Kotlin 2.4 与 KSP 生成类共享此堆，768m 元空间会 `OutOfMemoryError: Metaspace`。
- **Kotlin 暂不能升到 2.5**：Hilt 2.61 依赖的 `kotlin-metadata-jvm:2.3.21` 最高支持元数据 2.4.0，读取 2.5 产物会在 `hiltJavaCompile*` 失败。
- `compileSdkMinor` / `minSdk` 门槛来自 Compose 1.13：多个 compose 构件要求 API 37.1+，`material-navigation` 自 1.13.0 起要求 minSdk 24（1.12.1 仍为 23）。升级 Compose 前先复查。
- JVM 分三层：
  - `gradle/wrapper/gradle-wrapper.properties`：发行版 + **SHA-256**（官方源 `gradle-9.9.3-bin.zip`）。换镜像必须同步改校验值，否则下载失败。
  - `gradle/gradle-daemon-jvm.properties`：daemon 用的 JDK（Temurin 17），含各平台精确 URL。**不要手改**，改版本/厂商重跑 `updateDaemonJvm --jvm-version=17 --jvm-vendor=temurin`。
  - `settings.gradle.kts` 的 `foojay-resolver-convention`：仅在声明 `java.toolchain` / `jvmToolchain` 时才下载工具链，当前是备用能力。

## 四、分层与目录

```
arch/            手写 MVI 基座（BaseViewModel / UiState / UiIntent / UiEvent / PartialChange / BaseComposeActivity / GlobalEvent / ComposeHolder）
api/             协议层：TiebaApi（Hilt 入口）、ITiebaApi、interfaces/impls/MixedTiebaApiImpl（选择后端）
  retrofit/      Retrofit 工厂、各后端 interface、拦截器链、CallAdapter、异常体系
  models/        JSON 模型；models/protos/ 为 Wire 生成产物；models/database/ 为 Room 实体
repository/      object 单例：分页缓存、去重、字段补全
database/        AppDatabase + Dao + DatabaseModule（迁移都在这里）
ui/page/         页面：XxxPage.kt + XxxViewModel.kt 成对出现
ui/widgets/      通用 Compose 组件（widgets/compose/*.kt；dock/ video/ picker/ states/ 分组）
ui/common/       theme/compose、anim、windowsizeclass
components/      非 Compose 复用件：glide/ sketch、spans/ transformations/ dialogs/ prefs/（遗留 Java）
utils/           全局管理器（object）：AccountUtil、ThemeUtil、AppPreferencesUtils、EmoticonManager、BlockManager、OKSigner、CacheUtil…
im/              私信子系统（ImManager / ImConnection / ImCrypto / ImFrame / ImApi），有独立单测
update/          应用内更新（UpdateChecker / ApkDownloader / UpdateManager / UpdateNotification）
activities/ fragments/ adapters/  仅剩的 View 遗留（layout 只剩 15 个文件）——**新 UI 一律 Compose**，不要新增 layout/Fragment
```

`App.kt` 是 `@HiltAndroidApp` 且实现 `SketchFactory`；`MainActivityV2.kt` 是唯一主 Activity，承载 NavHost 与全局事件。

## 五、状态管理：手写 MVI

页面契约四件套（参考 `ui/page/forum/detail/ForumDetailViewModel.kt`）：

- `XxxUiIntent : UiIntent`：`sealed interface`。
- `XxxPartialChange : PartialChange<XxxUiState>`：外层按 intent 分组，内层 `Start` / `Success` / `Failure`，各自实现 `reduce(oldState)`。
- `XxxUiState`：`@Immutable data class`，含 `isLoading` / `error` / 数据。
- `XxxViewModel : BaseViewModel<Intent, PartialChange, State, UiEvent>`：实现 `createInitialState()` 与 `createPartialChangeProducer()`（通常是 `private object`，对 intent 流 `filterIsInstance` 后映射）。

约定：

- 用 `pageViewModel<XxxUiIntent, XxxViewModel>(initialIntent = ...)` 获取 VM；**首屏加载用 initialIntent**，不要在 `LaunchedEffect` 里手动 `send(Load)`。
- 网络链路是 Flow：`.onStart { emit(Start) }.map{}.catch { emit(Failure(it)) }`；异常降级为状态，不要 try/catch 后 setState。
- 非稳定对象用 `wrapImmutable()`；Room 数据/一次性事件走 `UiEvent` + `onEvent<Event> { }`。
- 跨页广播用 `GlobalEvent`（`AccountSwitched` / `ScrollToTop` / `Refresh(key)` / `ReplySuccess` 等）。

## 六、导航：Compose Destinations

- 页面标 `@Destination`（`androidx.navigation.compose` 已移除，不要加回）；对话框/弹层用 `@Destination(style = ...)`。
- 深链：`deepLinks = [DeepLink(uriPattern = "tblite://forum/{forumName}")]`；scheme `tblite` 已在 Manifest 注册。**新增入口页同步补 DeepLink**。
- 跳转用 KSP 生成的 `XxxPageDestination`（包 `ui.page.destinations`）；刚加 `@Destination` 时先跑一次带 KSP 的构建。
- 深层组件拿不到 `navigator` 时用 `LocalNavigator`。

## 七、主题与 UI

- 基座是 **Material 2**（`androidx.compose.material.MaterialTheme` + `Colors`），UI 组件全部来自 M2（`app/src` 无 material3 直接 import）。`material3` 依赖**仅因 MaterialKolor**：`dynamicColorScheme(...)` 返回 M3 `ColorScheme`，再推导 `ExtendedColors` 与 M2 `Colors`。Android Studio 的「Using a material import while also using the material3 library」属预期提示。
- 颜色一律通过 `ExtendedColors`（`accent` / `topBar` / `bottomBar` / `floorCard` / `chip` / `divider` / `placeholder` 等）取值，**不要硬编码 `Color(0xFF...)`**。
- 主题常量在 `utils/ThemeUtil.kt`；深浅色/AMOLED 分支在 `ui/common/theme/compose/`（`Theme.kt` / `TonalPalette.kt` / `DynamicTonalPalette.kt`）。
- 复用优先：`ui/widgets/compose/` 已按职责分文件（`Toolbar` / `Scaffold` / `EmptyState` / `Errors` / `PullToRefresh` / `FloatingDock` / `FeedCard` / `TopicCard` / `Lists` / `LazyLists` / `Switch` / `Dialogs` / `states/Skeletons`）；设置行组件在 `ui/page/settings/components/SettingRows.kt`。
- 悬浮 Dock 在 `ui/widgets/compose/dock/`，页面切换与 tab 状态在 `ui/page/main/MainPage.kt` + `NavigationComponents.kt`；设计依据见 `docs/底栏交互优化方案.md`。
- 折叠屏/平板走 `ui/common/windowsizeclass`；宽屏导航类型由 `MainNavigationType` 决定，新页面假定「内容宽度可变」。
- 新增可复用 Composable 时配 `@Preview`（鼓励，非强制）。

## 八、设置项与 DataStore

单一 DataStore：`app_preferences`（`DataStore.kt`，含 `SharedPreferencesMigration("settings")`）。

- 全局读写：`utils/AppPreferencesUtils.kt` 用 `DataStoreDelegates.boolean/string/long/int/float(defaultValue = ..., key = "...")` 定义属性，业务通过 `context.appPreferences.xxx` 访问。**新偏好定义在这里**，不要散落 `getString/getBoolean`。
- Compose 绑定：`rememberPreferenceAsMutableState`（读写）、`rememberPreferenceAsState`（只读）、`collectPreferenceAsState`（订阅）。
- 陷阱（#20）：`rememberPreferenceAsMutableState` 只一次性读盘 + 变更写盘，刻意不持续收集 `data` 回流，否则快速连点会回跳。
- 历史键类型不一致时按默认值兜底（`it[key] ?: default`）。
- **新增可见设置项必须登记搜索索引**：`ui/page/settings/search/SettingsSearchIndex.kt` 的 `entries`（`titleRes` 复用既有 string、`keywords` 补俗名、`anchor` 对齐页面 `settingsItemKeys`）。

## 九、网络与协议层

入口：`TiebaApi.getInstance()`（Hilt `@Provides` 返回 `MixedTiebaApiImpl`）。

- `ITiebaApi` 是门面，方法名 `xxxFlow(...)`，返回 `Flow<响应模型>`。
- `MixedTiebaApiImpl` 为每个接口挑选后端（`OfficialTiebaApi` / `MiniTiebaApi` / `NewTiebaApi` / `WebTiebaApi` / `OfficialProtobufTiebaApi` / `OfficialMemeApi` / `SofireApi` / `LiteApiInterface`），并组装请求体（`buildProtobufRequestBody` / `buildCommonRequest` / `buildAppPosInfo`）。加接口前先确认官方哪个后端数据干净。
- 公共参数、签名、登录态由拦截器链完成：`CommonParamInterceptor`、`CommonHeaderInterceptor`、`SortAndSignInterceptor`、`StParamInterceptor`、`CookieInterceptor`、`ForceLoginInterceptor`、`FailureResponseInterceptor` / `ProtoFailureResponseInterceptor`、`ConnectivityInterceptor`。**业务层不要手拼 `_client_version` / `tbs` / `stoken`**。
- 异常：`TiebaException` / `TiebaApiException` / `TiebaLocalException` / `TiebaNotLoggedInException` / `NoConnectivityException`；UI 侧由 `PartialChange.Failure` 携带。
- Protobuf（Wire 7.2.2）：`.proto` 放 `app/src/main/protos/<接口名>/`，**一个 message 一个文件**，`option java_package = "...api.models.protos.<接口名>";`，共享消息从根 import（如 `Error.proto`）。生成字段为不可变 `val`，命名带下划线（`data_`）——`compose_stability_configuration.txt` 的稳定性声明依赖这一点。
- `retrofit2:converter-wire` 仍声明 wire-runtime 2.2.0（Gradle 提升到 7.2.2）。编译/单测/lint/打包已验证，但**运行期反序列化需真机确认**。
- JSON 两条链并存：`NullOnEmptyConverterFactory` → **kotlinx.serialization** → **Gson**；protobuf 用 `WireConverterFactory`。**新模型写 `@Serializable` + `@SerialName`**；Gson 只为老模型兜底。
- 图片：新代码用 **Sketch**（`App` 实现 `SketchFactory`，大图预览 ZoomImage）；Glide 与 `SketchImageEngine` 是遗留，不再新增调用点。

## 十、持久化：Room

`database/AppDatabase.kt`（`version = 42`、`exportSchema = true`、库名 `tblite.db`）；`app/schemas/` **必须提交**。

改实体闭环（漏一步会导致升级崩溃）：

1. 改 `models/database/` 的 `@Entity`；
2. `AppDatabase.version` +1，必要时注册新实体；
3. 在 `database/DatabaseModule.kt` 写 `Migration(old, new)`，**并加入 `ALL_MIGRATIONS`**；建表/索引用 `IF NOT EXISTS`，重建按「改名 → 建新表 → `INSERT ... SELECT`（`IFNULL` 兜底）→ `DROP`」；
4. 构建生成新 `app/schemas/.../<version>.json`；
5. 跑 `androidTest` 的 `AppDatabaseMigrationTest`（需设备）。

## 十一、测试与改动校验

- JVM 单测在 `app/src/test/`，目前覆盖纯逻辑（`im/ImCryptoTest`、`im/ImFrameTest`、`ForumThreadListTypeTest`）。新增纯函数优先补这里；`testDebugUnitTest` 是 CI 门禁。
- `androidTest/` 只有 Room 迁移测试，需要设备。
- Lint 用基线（`app/lint-baseline.xml`）：存量冻结，**CI 只拦新增**。不要用 `@SuppressLint` 掩盖新问题，也不要顺手清理基线。
- UI/动效无法在本机目视验证：诚实交付是「编译 + 单测 + lint 通过 + 列出待真机确认项」；需要截图时用 `android-cli` skill 驱动 adb，而不是声称已看过。

## 十二、版本与发布

版本号只在 `application.properties`（`versionCode` / `versionName` / `isPreRelease` / `preReleaseName` / `preReleaseVer`）。`app/build.gradle.kts` 据此拼 `versionName` 与 APK 文件名 `Aurora-v{version}.apk`。**不要在 build.gradle 硬编码版本，也不要手改 Manifest。**

发布顺序：

1. 更新 `CHANGELOG.md`：标题 `## [X.Y.Z] - YYYY-MM-DD · 主题`（主题 2–6 汉字）；按 `### 新增 / 改进 / 修复` 分组；修复项带社区编号（如 `#33`）并写清因果。
2. 需要时同步 `README.md` 的特性表与对比表。
3. 改 `application.properties`，提交 `chore: 版本号升级到 vX.Y.Z（versionCode N）`。
4. 推 `v*` tag → `build.yml` 自动 `assembleRelease` 并上传 APK 与 `mapping.txt`。tag 构建**必须**有签名：CI 从 secrets/vars 注入 `keystore.properties`，缺失时工作流直接失败（不再回退 debug），并在构建后用 `apksigner` 校验不是 debug 证书。本地如需构建正式签名 Release，可在仓库根创建 `keystore.properties`（已 gitignore，**严禁提交**）；`keystore.file` 支持绝对路径或相对仓库根的路径。

## 十三、Git 与文案

- 提交信息：Conventional Commits 前缀 + 中文正文，如 `fix: 权限弹窗取消后正确记忆（#44）`。
- 用户可见文案全部进 `res/values/strings.xml`（默认中文）；带参用 `%1$s`。
- 注释写「为什么」与踩坑，引用 issue 编号；`docs/` 下是中文设计方案，相关重构前先读。
- **状态必须以工具结果为准**：声称「后台监听已启动」「命令已执行」前，必须先完成对应工具调用并拿到任务 ID 或输出，不得按计划或预期描述状态。清理分支前先用 `gh pr view <n> --json state` 确认结果为 `MERGED`；合并失败时不得继续删除分支或同步远端。

## 十四、已知陷阱

- `compose_stability_configuration.txt` 把 `api.models.protos.**` 整体声明为稳定。Wire 字段是 `val`，若叠可变包装或 `mutableListOf`，Compose 会跳过重组且无报错——在 UI 层建不可变快照，别改此文件。
- `android.nonTransitiveRClass=false` + `android.r8.optimizedResourceShrinking=false`：R 跨模块可见、经典资源收缩；为「优化」而改会连带影响收缩。
- `android.overridePathCheck=true` 因开发路径含中文，别删。
- ProGuard 已 keep `models.**` 与 `api.models.**`；新模型放这两个包下。Gson 反射路径（`String.fromJson<T>()`、`CacheUtil` 的 `tClass`）依赖这批 keep；优先用 kotlinx.serialization。
- `minSdk = 24`：`Transliterator` 已可用，`SettingsSearchIndex` 里的 `SDK_INT >= N` 恒真属可清理冗余；新增其他 API 仍按 24 判断。
- 毛玻璃/Dock 依赖运行时着色器，低版本必须保留降级路径。
- `values-sw600dp`、`values-night*`、`mipmap-anydpi-v26/v31` 与四款图标 alias 互相牵连；改图标要同时验证 `settings_app_icon`、alias 状态、设置页预览（曾有预览不随 alias 生效）。
- 表情名 ↔ id 映射带版本号缓存（`EmoticonManager`），改默认表必须提升映射版本（#33 成因）。
- 深链跳外部客户端要显式限定包名（`com.baidu.tieba` / `com.baidu.tieba_mini`），否则解析回自身（#30）。
- `.gitignore` 忽略 `CLAUDE.md` 与 `local-docs/`，但**跟踪 `AGENTS.md`**；临时笔记放前两者。