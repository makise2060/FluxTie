---
name: aurora-add-setting
description: 在 Aurora 新增或修改设置项：DataStore 偏好、设置页行、搜索索引与字符串。涉及设置功能、开关、选项时使用。
---

# 新增设置项

## 步骤

1. **定义偏好**（`app/src/main/kotlin/com/dawn/aurora/utils/AppPreferencesUtils.kt`）：

   ```kotlin
   var xxx by DataStoreDelegates.boolean(defaultValue = false, key = "xxx")
   ```

   能在这里定义的偏好就定义在这里，不要散落 `getBoolean/getString`。

2. **设置页行**：使用 `ui/page/settings/components/SettingRows.kt` 的
   `SettingRow` / `SwitchSettingRow` / `ListSettingRow` / `TextInputSettingRow` / `TimePickerSettingRow` / `TipCard`。
   在页面的 `itemKeys` 常量中加入该分组 key，并让 `anchor` 参数可定位。

3. **搜索索引**（`ui/page/settings/search/SettingsSearchIndex.kt`）：
   新增 `SettingsSearchEntry`：
   - `titleRes` 复用既有 string；
   - `keywords` 补俗名（如「深色/夜间/纯黑」）；
   - `anchor` 与目标页 `itemKeys` 的 key 一致。
   **只加开关不加索引 = 设置搜索漏项。**

4. **文案**：新增用户可见字符串写入 `res/values/strings.xml`（默认中文），带参用 `%1$s`。

5. **验证**：`flux-verify`；再用 `flux-ui-check` 在模拟器上检查开关生效与搜索结果定位。

## 陷阱

- `rememberPreferenceAsMutableState` 只一次性读盘 + 变更写盘，**不要**改成持续收集回灌（issue #20 的回跳问题）。
- 历史键类型不一致时按默认值兜底：`it[key] ?: default`。
- 新 UI 一律 Compose，不要新增 `layout/` 或 Fragment。