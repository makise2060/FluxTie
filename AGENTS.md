# AGENTS.md

本文件记录**只有通读代码才能得出的事实**：构建口径、分层约定、改动检查清单与已知陷阱。通用编程常识与「写好注释」之类的劝告不在此重复。

- 项目：FluxTie —— fork 自 [HuanCheng65/TiebaLite](https://github.com/HuanCheng65/TiebaLite)、以 zzc10086/TiebaLite 4.0-dev 为基础深度重构的非官方第三方贴吧客户端。
- 许可：GPL-3.0。直连贴吧官方接口，**没有也不应引入自建内容后端**；更新检查只走 GitHub Releases，不后台静默下载（见 `README.md` 的开源边界）。
- 语言：与用户交流、代码注释、CHANGELOG、文档一律用**简体中文**；标识符、API 名、Gradle 任务名保持原文。

## 一、两个包名，别搞混

| 用途 | 值 | 出处 |
| --- | --- | --- |
| `applicationId` | `com.makise.fluxtie` | `app/build.gradle.kts` |
| Kotlin/Java 包名与 `namespace` | `com.huanchengfly.tieba.post` | `app/build.gradle.kts`、源码目录 |

源码根：`app/src/main/java/com/huanchengfly/tieba/post/`。R 类、`BuildConfig`、Room 实体、ProGuard keep 规则全都挂在 `com.huanchengfly.tieba.post` 上，而安装标识与深链归属 `com.makise.fluxtie`。写 import、匹配异常堆栈、查混淆产物时以包名为准；改 `applicationId` 会影响升级与共存关系，勿动。

## 二、常用命令

Windows 下 PowerShell 用 `.\gradlew.bat <task>`，Git Bash 用 `./gradlew <task>`。

```powershell
.\gradlew.bat assembleDebug        # 日常构建，产物 app/build/outputs/apk/debug/FluxTie-v{version}.apk
.\gradlew.bat assembleRelease      # R8 混淆 + 资源收缩，产物含 mapping.txt
.\gradlew.bat testDebugUnitTest    # JVM 单元测试（CI 的门禁之一）
.\gradlew.bat lintDebug            # Android Lint（CI 的门禁之二）
```

Gradle 配置决定了「跑构建」这件事的成本（`gradle.properties`）：`org.gradle.daemon=false`、`org.gradle.parallel=false`、`kotlin.compiler.execution.strategy=in-process`、`-Xmx3072m`。**每次调用都是冷启动，全量构建很慢**：优先改完再编、一次编到底，别把 `assembleDebug` 当试错工具；只想验证类型时也应接受「几分钟」的量级。

Compose 重组报告输出到 `app/build/compose_metrics/`（`app/build.gradle.kts` 的 `composeCompiler { metricsDestination/reportsDestination }`），排查重组异常时看这里，不要靠猜。

## 三、依赖版本口径

- 唯一版本源是 `gradle/libs.versions.toml`（catalog），通过 `implementation(libs.xxx)` / `alias(libs.plugins.xxx)` 引用。
- 无版本号的 `implementation("androidx.compose.material3:material3")` 由 `platform(libs.compose.bom)` 约束，属正常写法。
- `refreshVersions` 插件**支持默认版本目录**（不是只看 `versions.properties`）：`./gradlew refreshVersions` 会直接往 `libs.versions.toml` 写入 `##⬆ = "x"` 形式的可用更新注释，同时检查插件版本（AGP / KSP 等），并按 `settings.gradle.kts` 的 `rejectVersionIf` 过滤不稳定版本。这些注释是**临时产物，不要提交**（下次运行会重写）。
- 刷新结果**必须人工核对**：它依赖各仓库的元数据，可能给出误报（实测曾把 `retrofit2` 报成 `28.3` 这种不存在的版本）。升级按组进行（Gradle+AGP / Kotlin+KSP+Compose 编译器 / Compose BOM / 其余库），不要一次全升。
- `versions.properties` 只剩注释头，**不要往里加版本**；也不要让 refreshVersions 的迁移任务改写目录结构（`refreshVersionsMigrate` 仅用于一次性迁移）。
- 仓库固定为 google/mavenCentral/阿里云镜像/jitpack/华为/荣耀（`settings.gradle.kts` 的 `FAIL_ON_PROJECT_REPOS`），模块级 `repositories {}` 会被拒绝。
- 工具链：AGP 9.5.3、Gradle 9.9.3（wrapper）、Kotlin 2.4.21、compileSdk 37.2（`compileSdkMinor = 2`）、targetSdk 37、minSdk 24、`jvmTarget = JVM_17`。CI 的 `build.yml` 与 `pr-checks.yml` 都固定 **Temurin 17**（两条线必须一致，否则 PR 绿了不代表 release 能编）。
- 构建 JVM 上限为 `-Xmx4096m -XX:MaxMetaspaceSize=1536m`：`kotlin.compiler.execution.strategy=in-process` 下 Kotlin 2.4 的编译器与 KSP 生成类共享此堆，768m 元空间会直接 `OutOfMemoryError: Metaspace`。
- **Kotlin 暂不能升到 2.5**：`com.google.dagger:dagger-compiler:2.61`（Hilt）依赖的 `kotlin-metadata-jvm:2.3.21` 最高只支持元数据 2.4.0，读取 Kotlin 2.5 产物会在 `hiltJavaCompile*` 直接失败；待 Hilt 支持后再推进。
- `compileSdkMinor` / `minSdk` 的当前门槛来自 Compose 1.13：多个 compose 构件要求编译于 API 37.1+（故用 `compileSdk = 37` + `compileSdkMinor = 2`），`androidx.compose.material:material-navigation` 自 1.13.0 起要求 `minSdk 24`（1.12.1 仍为 23）。再升级 Compose 前先看这两条是否又抬高。
- JVM 有三层，改之前先分清：
  - `gradle/wrapper/gradle-wrapper.properties`：Gradle 发行版来源 + **SHA-256**（当前官方源 `gradle-9.9.3-bin.zip`）。换镜像必须同步更新或删除 `distributionSha256Sum`，否则下载阶段直接失败。
  - `gradle/gradle-daemon-jvm.properties`：**daemon 自身**用哪个 JDK（`toolchainVersion=17`、`toolchainVendor=ADOPTIUM` 即 Temurin 17），内含各平台精确下载 URL。**不要手改**，改版本/厂商要重跑 `./gradlew updateDaemonJvm --jvm-version=17 --jvm-vendor=temurin`。
  - `settings.gradle.kts` 的 `foojay-resolver-convention`：仅在代码里声明 `java.toolchain` / `jvmToolchain`（当前没有声明）时才会去下载缺失工具链，目前属备用能力。

## 四、分层与目录

```
arch/            手写 MVI 基座（BaseViewModel / UiState / UiIntent / UiEvent / PartialChange / BaseComposeActivity / GlobalEvent / ComposeHolder）
api/             协议层：TiebaApi（Hilt 入口）、ITiebaApi（统一接口）、interfaces/impls/MixedTiebaApiImpl（选择后端）
  retrofit/      Retrofit 工厂、各后端 interface、拦截器链、CallAdapter、异常体系
  models/        JSON/数据模型；models/protos/ 为 Wire 生成产物；models/database/ 为 Room 实体
repository/      object 单例，封装分页缓存、去重、字段补全等业务前置处理
database/        AppDatabase + 各 Dao + DatabaseModule（迁移全在这里）
ui/page/         页面：每个功能一个子目录，XxxPage.kt + XxxViewModel.kt 成对出现
ui/widgets/      通用 Compose 组件（widgets/compose/*.kt 按职责分文件；dock/ video/ picker/ states/ 各自成组）
ui/common/       theme/compose（主题）、anim（动效）、windowsizeclass（折叠屏/平板尺寸类）
components/      非 Compose 的复用件：glide/ sketch 引擎、spans/ transformations/ dialogs/ prefs/（遗留 Java）
utils/           全局管理器（object）：AccountUtil、ThemeUtil、AppPreferencesUtils、EmoticonManager、BlockManager、OKSigner、CacheUtil…
im/              私信子系统（ImManager / ImConnection / ImCrypto / ImFrame / ImApi），有独立单测
update/          应用内更新（UpdateChecker / ApkDownloader / UpdateManager / UpdateNotification）
activities/ fragments/ adapters/  仅剩的 View 层遗留（res/layout 只剩 15 个文件）——**新 UI 一律写 Compose**，不要新增 layout/Fragment
```

`App.kt` 是 `@HiltAndroidApp` 且实现 `SketchFactory`；`MainActivityV2.kt` 是唯一主 Activity，承载 NavHost 与全局事件分发。

## 五、状态管理：手写 MVI，不是 MVVM

一个页面的完整契约由四部分组成，命名固定（参考 `ui/page/forum/detail/ForumDetailViewModel.kt`）：

- `XxxUiIntent : UiIntent` —— `sealed interface`，用户/生命周期动作。
- `XxxPartialChange : PartialChange<XxxUiState>` —— 外层按 intent 分组（如 `sealed class Load`），内层 `Start` / `Success(...)` / `Failure(cause)`，每个分支实现 `reduce(oldState)`。
- `XxxUiState` —— `@Immutable data class`，含 `isLoading` / `error` / 数据字段。
- `XxxViewModel @Inject constructor() : BaseViewModel<Intent, PartialChange, State, UiEvent>`，实现 `createInitialState()` 与 `createPartialChangeProducer()`（后者通常是 `private object`，把 intent 流 `filterIsInstance` 后映射为 partial change 流）。

约定：

- 页面通过 `pageViewModel<XxxUiIntent, XxxViewModel>(initialIntent = listOf(...))` 获取 VM（`arch/Extensions.kt`）——**首屏加载用 initialIntent，不要在 `LaunchedEffect` 里手动 `send(Load)`**，`initialized` 标记就是为防重复加载。
- 网络链路是 Flow：`.onStart { emit(Start) }.map{}.catch { emit(Failure(it)) }`，异常在 PartialChange 里降级成状态，**不要 try/catch 后 setState**。
- 状态里放非稳定对象时用 `wrapImmutable()`（`arch/ImmutableHolder`），Room 数据/一次性事件走 `UiEvent` + `viewModel.onEvent<Event> { }`。
- 跨页面广播用 `GlobalEvent`（`arch/GlobalEvent.kt`：`AccountSwitched` / `ScrollToTop` / `Refresh(key)` / `ReplySuccess` 等），别为了传一个状态新建 CompositionLocal。

## 六、导航：Compose Destinations

- 页面函数标 `@Destination`（`androidx.navigation.compose` 已被移除，不要加回来）；对话框/底部弹层用 `@Destination(style = ...)`（见 `ui/page/dialogs/CopyDialogPage.kt`、`ui/page/reply/ReplyPage.kt`）。
- 深链写 `deepLinks = [DeepLink(uriPattern = "tblite://forum/{forumName}")]`；scheme `tblite` 已在 `AndroidManifest.xml` 注册（含 `com.baidu.tieba://unidispatch` 等上游接管）。**新增入口页时同步补 DeepLink**，否则通知与外部跳转打不开它。
- 跳转用 `XxxPageDestination(...)`（KSP 生成，包 `com.huanchengfly.tieba.post.ui.page.destinations`）。刚加完 `@Destination` 时 IDE/编译会报「找不到 Destination」，必须先跑一次带 KSP 的构建。
- 拿不到 `navigator` 参数的深层组件用 `LocalNavigator`（`ui/page/NavigatorProvider.kt`）。

## 七、主题与 UI

- 基座是 **Material 2**（`androidx.compose.material.MaterialTheme` + `Colors`），配色由 **MaterialKolor** 从种子色推导；`material3` 仅在个别组件按需引入。
- 自定义颜色一律通过 `ExtendedColors`（`ui/common/theme/compose/Theme.kt`：`accent` / `topBar` / `bottomBar` / `floorCard` / `chip` / `divider` / `placeholder` 等）取值，**不要硬编码 `Color(0xFF...)`**，否则深色/AMOLED 下必然错位。
- 主题常量集中在 `utils/ThemeUtil.kt`（`THEME_DEFAULT`、`THEME_AMOLED_DARK`、`TRANSLUCENT_THEME_LIGHT` 等）；纯黑、深邃灰、浅色/深色/自动的分支都在 `ui/common/theme/compose/` 的 `Theme.kt` / `TonalPalette.kt` / `DynamicTonalPalette.kt`。
- 复用优先：`ui/widgets/compose/` 已按职责切好文件（`Toolbar` / `Scaffold` / `EmptyState` / `Errors` / `PullToRefresh` / `FloatingDock` / `FeedCard` / `TopicCard` / `Lists` / `LazyLists` / `Switch` / `Dialogs` / `states/Skeletons`）。设置页专用行组件在 `ui/page/settings/components/SettingRows.kt`（`SettingRow` / `SwitchSettingRow` / `ListSettingRow` / `TextInputSettingRow` / `TimePickerSettingRow` / `TipCard`）。
- 悬浮底栏（毛玻璃 Dock）相关实现集中在 `ui/widgets/compose/dock/`，页面切换与 tab 状态在 `ui/page/main/MainPage.kt` + `NavigationComponents.kt`；设计依据见 `docs/底栏交互优化方案.md`。
- 折叠屏/平板分支走 `ui/common/windowsizeclass`；宽屏导航类型（Rail/Drawer）由 `MainNavigationType` 决定，写新页面时假定「内容宽度可变」。
- 预览：新增可复用 Composable 时配一个 `@Preview`（当前仅 7 个文件有，属鼓励但非强制）。

## 八、设置项与 DataStore

单一 DataStore：`app_preferences`（`DataStore.kt`，含 `SharedPreferencesMigration("settings")` 历史迁移）。

- 全局读写：`utils/AppPreferencesUtils.kt` 用 `DataStoreDelegates.boolean/string/long/int/float(defaultValue = ..., key = "...")` 定义属性，业务代码通过 `context.appPreferences.xxx` 访问。**能在这个类里定义的偏好就定义在这里**，不要再散落 `getString/getBoolean` 手写调用。
- Compose 侧绑定：`rememberPreferenceAsMutableState(key, default)`（读写）、`rememberPreferenceAsState`（只读）、`dataStore.collectPreferenceAsState`（持续订阅）。
- 关键陷阱（issue #20）：`rememberPreferenceAsMutableState` 只**一次性读盘 + 变更写盘**，刻意不持续收集 `data` 回流，否则开关快速连点会出现滑块与颜色脱节回跳。改这里前先读 `DataStore.kt` 里的注释。
- 历史键类型不一致时必须按默认值兜底（`it[key] ?: default`），不要假设类型正确（曾有启动即崩的反馈）。
- **新增任何可见设置项，必须同时登记搜索索引**：`ui/page/settings/search/SettingsSearchIndex.kt` 的 `entries`（`titleRes` 引用既有 string 资源、`keywords` 补俗名、`anchor` 对齐目标页 `settingsItemKeys` 里的分组 key），并在对应页面的 `itemKeys` 常量与 `anchor` 参数中保证该 key 存在。只加开关不加索引，等于让设置搜索漏项。

## 九、网络与协议层

统一入口：`TiebaApi.getInstance()`（Hilt `@Provides` 返回 `MixedTiebaApiImpl`）。

- `ITiebaApi` 是所有业务接口的门面，方法命名 `xxxFlow(...)`，返回 `Flow<响应模型>`。
- `MixedTiebaApiImpl` 的职责是**为每个接口挑选后端**：从 `RetrofitTiebaApi` 的多套实例里取（`OfficialTiebaApi` / `MiniTiebaApi` / `NewTiebaApi` / `WebTiebaApi` / `OfficialProtobufTiebaApi` / `OfficialMemeApi` / `SofireApi` / `LiteApiInterface`），并组装请求体（`buildProtobufRequestBody` / `buildCommonRequest` / `buildAppPosInfo`，见 `api/ProtobufRequest.kt`）。同一能力在不同客户端版本下形态不同，加接口时先确认官方哪个后端给得出干净数据，再在这里落点。
- 公共参数、签名、登录态由拦截器链完成：`CommonParamInterceptor`、`CommonHeaderInterceptor`、`SortAndSignInterceptor`、`StParamInterceptor`、`CookieInterceptor`、`ForceLoginInterceptor`、`FailureResponseInterceptor` / `ProtoFailureResponseInterceptor`、`ConnectivityInterceptor`（`api/retrofit/interceptors/`）。**业务层不要手拼 `_client_version` / `tbs` / `stoken` 等参数**，需要例外时优先加 interceptor。
- 异常体系：`TiebaException` / `TiebaApiException` / `TiebaLocalException` / `TiebaNotLoggedInException` / `NoConnectivityException`（`api/retrofit/exception/`），UI 侧靠 `PartialChange.Failure` 携带，展示文案在 UI 层决定。
- Protobuf（Wire 7.2.2）：`.proto` 放 `app/src/main/protos/<接口名>/`，**一个 message 一个 .proto 文件**（`XxxRequest` / `XxxRequestData` / `XxxResponse` / `XxxResponseData` + 复用的子消息文件），`option java_package = "com.huanchengfly.tieba.post.api.models.protos.<接口名>";`，共享消息从根目录 import（如 `import "Error.proto";`）。Wire 生成的 Kotlin 里字段名会带下划线规避冲突（`data` → `data_`），字段是不可变 `val`（`compose_stability_configuration.txt` 的稳定性声明依赖这一点）。
- `com.squareup.retrofit2:converter-wire` 仍声明 wire-runtime **2.2.0**（Gradle 会提升到 7.2.2）。6→7 的升级已验证编译、单测、lint、打包均通过，且生成代码形态未变；但转换器是跨大版本运行的，**运行期反序列化只能靠真机验证**（打开信息流/帖子页确认数据正常）。
- JSON 反序列化两条链并存（见 `api/retrofit/RetrofitTiebaApi.kt` 的注册顺序）：`NullOnEmptyConverterFactory` → **kotlinx.serialization**（`json.asConverterFactory()`，自定义部分在 `api/retrofit/converter/kotlinx/serialization/`）→ **Gson**（`api/retrofit/converter/gson/GsonConverterFactory.java`）。protobuf 接口用 `WireConverterFactory`。**新模型写 `@Serializable` + `@SerialName`**（kotlinx 排在前面会被优先命中）；Gson 只为老模型兜底，别新增依赖 Gson 反射的模型。字段名与服务器不一致时必须显式 `@SerialName`，适配器在 `api/adapters/`。
- 图片：新代码用 **Sketch**（`App` 实现 `SketchFactory`，大图预览 ZoomImage）。Glide 与其 `components/glide`、`SketchImageEngine` 是过渡期遗留，不要再新增 Glide 调用点。

## 十、持久化：Room

`database/AppDatabase.kt`（`version = 42`，`exportSchema = true`，库名 `tblite.db`），KSP 输出目录由 `ksp { arg("room.schemaLocation", "$projectDir/schemas") }` 指定，`app/schemas/` 是**必须提交**的。

改动实体的固定闭环（漏一步就会让用户升级时崩溃）：

1. 改 `models/database/` 下的 `@Entity`；
2. `AppDatabase` 的 `version` +1，必要时在 `@Database(entities = [...])` 注册新实体；
3. 在 `database/DatabaseModule.kt` 写 `Migration(old, new) { db -> ... }`，**并把它加进 `ALL_MIGRATIONS`**（`provideAppDatabase` 只 `addMigrations(*ALL_MIGRATIONS)`，没进数组的迁移不生效）；迁移里表/索引用 `CREATE TABLE IF NOT EXISTS` / `CREATE UNIQUE INDEX IF NOT EXISTS`，需要重建时按既有写法：改名 → 建新表 → `INSERT ... SELECT`（配 `IFNULL` 兜底）→ `DROP`；
4. 构建以生成新的 `app/schemas/.../<version>.json`；
5. 跑 `app/src/androidTest/.../database/AppDatabaseMigrationTest.kt`（instrumented，需要模拟器/真机）验证迁移路径。

## 十一、测试与改动校验

- 单元测试（JVM，`app/src/test/`）目前只覆盖纯逻辑：`im/ImCryptoTest.kt`、`im/ImFrameTest.kt`、`ui/page/forum/threadlist/ForumThreadListTypeTest.kt`。新增纯函数（解析、排序、去重、协议编解码、时间/文本处理）时优先补这里，`./gradlew testDebugUnitTest` 是 CI 门禁。
- `androidTest/` 只有 Room 迁移测试与模板用例，需要设备。
- Lint 用基线（`app/lint-baseline.xml`，`android { lint { baseline = ... } }`）：**存量问题被冻结，CI 只拦新增**，所以不要用 `@SuppressLint` 掩盖新问题，也不要顺手清理基线项。
- 本仓库改动无法在没有设备的环境里目视验证 Compose 效果。UI/动效类改动的诚实交付是「编译通过 + lint/单测通过 + 说明哪些视觉项待真机确认」；需要截图证据时用 `android-cli` skill 驱动 adb 安装与截图，而不是声称自己已经看过。

## 十二、版本与发布流程

版本号只在 `application.properties`：

```properties
versionCode=22
versionName=1.4.0
isPreRelease=true
preReleaseName=beta
preReleaseVer=2
```

`app/build.gradle.kts` 据此拼 `versionName`（预发布追加 `-beta.N`，CI 构建再追加 `+<sha 前 7 位>`），并决定 APK 文件名 `FluxTie-v{version}.apk`。**不要在 build.gradle 里硬编码版本，也不要手改 Manifest。**

发布顺序：

1. 更新 `CHANGELOG.md`，标题格式严格为 `## [X.Y.Z] - YYYY-MM-DD · 主题`（主题 2–6 个汉字）；条目按 `### 新增 / ### 改进 / ### 修复` 分组，修复项**带上社区反馈编号**并写清因果（例如「…避免某缓存永久覆盖默认表（#33）」），只写「修复若干问题」不符合既有风格。
2. 需要发版时同步 `README.md` 的特性表与「相对原版的升级」表格。
3. 改 `application.properties`，提交信息形如 `chore: 版本号升级到 v1.4.0-beta.2（versionCode 22）`。
4. 打 `v*` tag 推送 → `.github/workflows/build.yml` 自动 `assembleRelease` 并把 APK 与 `mapping.txt` 附到 Release。签名依赖仓库 secrets/vars（`KEYSTORE`、`RELEASE_KEY_ALIAS` 等），未配置时构建自动回退 debug 签名——**别在本地创建 `keystore.properties`**（已 gitignore）。

## 十三、Git 与文案约定

- 提交信息：Conventional Commits 前缀 + **中文正文**，如 `fix: 权限弹窗取消后正确记忆，信息流用户名去粗缩小（#44）`、`feat:`、`chore:`。一次提交聚合同主题的若干修改是可接受的既有习惯（历史里有 `处理社区反馈 #41/#42/#43 并…` 这类提交）。
- 用户可见文案全部进 `res/values/strings.xml`（默认即中文，无 `values-zh-rCN` 分离）；带参用 `%1$s` 形式。新增设置项时若被搜索索引引用，需复用同一批 string 资源而不是写死字符串。
- 注释写「为什么」和「踩过的坑」，引用 issue 编号（`#NN`）；`docs/` 下是中文方案设计稿（`个性化设置页重构方案.md`、`底栏交互优化方案.md`），做相关重构前先读。

## 十四、已知陷阱清单

- **`compose_stability_configuration.txt` 把 `com.huanchengfly.tieba.post.api.models.protos.**` 整体声明为稳定**。Wire 生成类字段是 `val`，若你在这些模型上叠可变包装或传入 `mutableListOf` 内容，Compose 会跳过重组且没有任何报错——需要不稳定数据时在 UI 层建不可变快照，别改这个文件来「解决问题」。
- `android.nonTransitiveRClass=false` + `android.r8.optimizedResourceShrinking=false`（`gradle.properties`）：R 类跨模块可见、资源收缩走经典路径。为「优化」而改这两项会连带影响收缩结果。
- `gradle.properties` 里的 `android.overridePathCheck=true` 是因为开发路径含中文而显式关闭的检查，别删。
- 混淆：`app/proguard-rules.pro` 已整体 keep `models.**` 与 `api.models.**`，新数据模型放这两个包下即可；`Retrofit`/`Flow`/`ApiResult` 有专门的 `allowobfuscation,allowshrinking` 规则。走 Gson 反射的取值路径（`Extensions.kt` 的 `String.fromJson<T>()`、`utils/CacheUtil.java` 按 `tClass` 读缓存）依赖这批 keep，绕开这两个包命名的模型在 release 下会解析失败——优先用 kotlinx.serialization。
- `minSdk = 24`（因 Compose material-navigation 1.13 抬高）：`android.icu.text.Transliterator`（设置搜索的拼音检索）在最低版本已可用，`SettingsSearchIndex.kt` 里的 `Build.VERSION.SDK_INT >= N` 判断因此恒真，属可清理的冗余；但新增其他 API 时仍要按 minSdk 24 判断可用性。
- 低版本系统上毛玻璃/Dock 的运行时着色器不可用，需要降级路径（README 已承诺「不支持的设备自动降级」），改 `dock/` 时保持降级分支存在。
- `app/src/main/res/values-sw600dp`、`values-night*`、`mipmap-anydpi-v26/v31` 与四款桌面图标 alias（`utils/AppIconUtil.kt` + `AndroidManifest.xml`）互相牵连：改图标或图标切换逻辑时，`settings_app_icon` 偏好、alias 启用状态、设置页预览三处要一起验证；曾有「预览不随 alias 生效」的回归。
- 表情名 ↔ id 映射带版本号缓存（`utils/EmoticonManager.kt`），改默认表情表时必须同时提升映射版本，否则旧缓存会继续覆盖默认表（#33 的成因）。
- 深链跳转外部客户端时要显式限定包名（`com.baidu.tieba` / `com.baidu.tieba_mini`），否则 `Intent` 会解析回自身（#30）。
- 本仓库 `.gitignore` 忽略 `CLAUDE.md` 与 `local-docs/`，但**跟踪 `AGENTS.md`**：跨工具的项目规则写在这里；临时笔记放 `local-docs/` 或 `CLAUDE.md`，不会被提交。