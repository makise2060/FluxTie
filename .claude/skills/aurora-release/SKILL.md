---
name: aurora-release
description: Aurora 发版流程：版本号、CHANGELOG、README、tag 与 Release CI。准备发布新版本或打 tag 时使用。
---

# Aurora 发版

## 顺序

1. **本地验证**：先跑 `flux-verify`，并额外执行 `./gradlew assembleRelease`（R8 + 资源收缩）。
2. **CHANGELOG.md**：
   - 标题严格为 `## [X.Y.Z] - YYYY-MM-DD · 主题`，主题 2–6 个汉字；
   - 条目按 `### 新增 / ### 改进 / ### 修复` 分组；
   - 修复项带社区编号（如 `#33`）并写清因果。
3. **README.md**：需要时同步特性表与「相对原版的升级」表格。
4. **application.properties**：
   - `versionCode` +1；
   - `versionName`、`isPreRelease`、`preReleaseName`、`preReleaseVer` 按需更新；
   - 版本号**只在这里维护**，不要写进 `build.gradle.kts`。
5. 提交：`chore: 版本号升级到 vX.Y.Z（versionCode N）`。
6. 推送 `v*` tag → `.github/workflows/build.yml` 自动构建并上传 APK 与 `mapping.txt`。

## 注意

- `applicationId` 保持 `com.dawn.aurora`；源码包名/`namespace` 是 `com.dawn.aurora`，两者不同。
- 未配置签名 secrets 时构建会回退 debug 签名；**不要**在本地创建 `keystore.properties`（已 gitignore）。
- 配置缓存尚未在 Release/R8 路径长期验证，发版时关注 `assembleRelease` 日志。
- 发版前确认 `main` 上的 CI 为绿；分支保护要求 `checks` 通过。