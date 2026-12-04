---
name: aurora-verify
description: Aurora 的本机构建门禁与警告统计。修改 Kotlin/Java/Gradle 配置后、提交前使用；也用于确认当前全量编译警告数（--rerun）。
---

# Aurora 验证门禁

## 何时使用

- 改完代码、配置或依赖，准备提交/开 PR 前；
- 需要确认当前的全量编译警告数（本仓库以此衡量清理进度）。

## 步骤

1. 先看改动范围：

   ```bash
   git status --short
   git diff --stat
   ```

2. 编译 + 门禁（一次 Gradle 调用，复用配置缓存）：

   ```bash
   ./gradlew :app:compileDebugKotlin :app:compileDebugJavaWithJavac testDebugUnitTest lintDebug
   ```

3. 涉及构建脚本、资源、Manifest、依赖或打包时，追加：

   ```bash
   ./gradlew assembleDebug
   ```

4. 涉及 R8 / ProGuard keep 规则 / 包名 / schema 时，追加 Release 构建：

   ```bash
   ./gradlew assembleRelease
   ```

5. 需要准确警告数（不要在增量结果上比较）：

   ```bash
   ./gradlew :app:compileDebugKotlin --rerun
   grep -c '^w: ' <日志>
   ```

## 判读

- `lintDebug` 使用基线（`app/lint-baseline.xml`）：**只拦新增**，存量 36 warnings 属正常。
- `lintVitalReportRelease` 会打印「基线条目未找到」，这是 Release 关键检查不使用基线导致的正常提示。
- Compose 重组报告在 `app/build/compose_metrics/`。
- 无法目视验证 UI：改用 `flux-deploy` / `flux-ui-check`，不要声称已验证。

## 常见坑

- 全量构建约 3–5 分钟；`--rerun` 约 1.5–2 分钟。daemon 与配置缓存已开启，别把 `clean` 当日常手段。
- Maven Central 偶发 429：重跑即可（`gh run rerun <id> --failed`）。
- 本机路径含中文，`android.overridePathCheck=true` 不能删。