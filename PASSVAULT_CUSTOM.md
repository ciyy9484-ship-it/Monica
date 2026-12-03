# Monica · PassVault 定制版

基于 [Monica-Pass/Monica](https://github.com/Monica-Pass/Monica) fork 的定制版本，包含两项改造。

## 改动一：新增「PassVault 蓝」配色（miuix 风格 UI）

按 [ciyy9484-ship-it/PassVault](https://github.com/ciyy9484-ship-it/PassVault) 的 UI 风格新增一整套配色：

- **主色**：`#3482FF`（PassVault 密码类型蓝）
- **辅色**：`#34C759`（面板绿）、`#AF52DE`（面板紫）
- **风格特征**（还原 miuix / iOS 系观感）：
  - 浅色模式用偏灰白底 `#F7F8FA`，深色模式用 `#111316`
  - 弱分割线（`outlineVariant` 浅色 `#E3E6EA` / 深色 `#23262B`），界面更"平"
  - 强调色取自 PassVault 的类型徽标色板（橙 `#FF9500`、靛蓝 `#5856D6`、红 `#FF2D55`）

### 使用方式
设置 → 外观 → 配色方案 → 「经典」分组 → **PassVault 蓝**（免费可用，不属于 Plus 限定）。
首次快速设置（QuickSetup）的推荐配色列表中同样可选。

### 涉及文件
| 文件 | 改动 |
|---|---|
| `ui/theme/PassVaultPalette.kt` | 新增：完整明暗两套 Material 3 配色 |
| `ui/theme/Theme.kt` | `basePalette()` 新增 `PASSVAULT_BLUE` 分发 |
| `data/AppSettings.kt` | `ColorScheme` 枚举新增 `PASSVAULT_BLUE` |
| `ui/screens/PaletteNames.kt` | 名称 → 资源映射 |
| `ui/screens/ColorSchemeSelectionScreen.kt` | 经典分组加入新配色 |
| `ui/screens/QuickSetupScreen.kt` | 推荐列表 + 标签 + 色板 |
| `res/values*/strings.xml` | `passvault_blue_scheme` 字符串（英/中） |

## 改动二：设置页「隐藏设置选项」开关

设置 → 外观 → **隐藏设置选项**（VisibilityOff 图标开关）。

开启后设置页仅保留：
- 安全：主密码与锁定
- 数据管理：同步与备份
- 外观：主题、配色方案、本开关
- 关于：版本

被隐藏项：截图保护、权限管理、自动填充/通行密钥、回收站、清空数据、界面缩放、语言、底部导航设置、扩展、页面自定义、检查更新、自动检查更新、预览功能、开发者设置。

行为细节：
- 搜索设置时临时恢复完整列表（`hideSettingsItems` 在有搜索词时自动失效），关掉搜索即恢复精简视图。
- 开发者设置隐藏后入口一并消失；如需再次开启，先关闭本开关。
- 区块内圆角按实际可见项数动态计算（`securityItemCount` 等已改为动态计数），不会出现错位圆角。
- 设置搜索索引（`Setting.HIDE_SETTINGS_ITEMS`）自动收录该开关，可被搜索到。
- WebDAV 页面调整备份（`PageAdjustmentSettingsSnapshot`）已包含 `hideSettingsItemsEnabled`，备份/恢复往返一致。

### 涉及文件
| 文件 | 改动 |
|---|---|
| `data/AppSettings.kt` | 新增 `hideSettingsItemsEnabled` 字段 |
| `utils/SettingsManager.kt` | DataStore key、读取、更新方法、备份快照字段与导入映射 |
| `viewmodel/SettingsViewModel.kt` | `updateHideSettingsItemsEnabled()` |
| `ui/screens/Setting.kt` | `Setting.HIDE_SETTINGS_ITEMS` 搜索索引定义 |
| `ui/screens/SettingsScreen.kt` | 显隐逻辑 + 开关 UI + 动态计数 |
| `res/values*/strings.xml` | `hide_settings_items`、`hide_settings_items_desc`（英/中） |

## 构建

```bash
# 编译验证（本仓库 Rust 组件需要 cargo-ndk；仅改 UI 可先跳过）
./gradlew :app:compileReleaseKotlin

# 完整 APK（需要 Rust 工具链）
./gradlew :app:assembleRelease
```

## 上游

上游所有功能（Bitwarden/KeePass 聚合、TOTP、WebDAV 备份等）保持不变，License 仍为 GPL-3.0。
