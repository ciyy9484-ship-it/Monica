package takagi.ru.monica.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// ============================================
// 🔵 PassVault 蓝 (PassVault Blue) - miuix 风格
// 取色自 ciyy9484-ship-it/PassVault：iOS 系配色、
// 主色 #3482FF、平面卡片、弱分割线、大圆角。
// ============================================

// Light theme
val PassVaultPrimary = Color(0xFF3482FF) // PassVault 主蓝
val PassVaultOnPrimary = Color(0xFFFFFFFF)
val PassVaultPrimaryContainer = Color(0xFFE4EEFF)
val PassVaultOnPrimaryContainer = Color(0xFF0A3D91)

val PassVaultSecondary = Color(0xFF34C759) // PassVault 面板绿
val PassVaultOnSecondary = Color(0xFFFFFFFF)
val PassVaultSecondaryContainer = Color(0xFFDFF7E6)
val PassVaultOnSecondaryContainer = Color(0xFF0A5B26)

val PassVaultTertiary = Color(0xFFAF52DE) // PassVault 面板紫
val PassVaultOnTertiary = Color(0xFFFFFFFF)
val PassVaultTertiaryContainer = Color(0xFFF3E4FB)
val PassVaultOnTertiaryContainer = Color(0xFF5B1B7A)

val PassVaultSurface = Color(0xFFF7F8FA) // miuix 偏灰白背景
val PassVaultOnSurface = Color(0xFF1A1C1E)
val PassVaultSurfaceVariant = Color(0xFFEDEFF2)
val PassVaultOnSurfaceVariant = Color(0xFF5A5F66)

val PassVaultBackground = Color(0xFFF7F8FA)
val PassVaultOnBackground = Color(0xFF1A1C1E)

val PassVaultOutline = Color(0xFFB6BCC4)
val PassVaultOutlineVariant = Color(0xFFE3E6EA) // miuix 弱分割线

// Extra accents from PassVault Ui.kt TypeMeta
val PassVaultOrange = Color(0xFFFF9500) // 域名橙
val PassVaultIndigo = Color(0xFF5856D6) // 证书/通行密钥靛蓝
val PassVaultRed = Color(0xFFFF2D55) // 自定义红

// Dark theme
val PassVaultPrimaryDark = Color(0xFF6FA8FF)
val PassVaultOnPrimaryDark = Color(0xFF00295E)
val PassVaultPrimaryContainerDark = Color(0xFF1E56B0)
val PassVaultOnPrimaryContainerDark = Color(0xFFD6E4FF)

val PassVaultSecondaryDark = Color(0xFF67D98A)
val PassVaultOnSecondaryDark = Color(0xFF003913)
val PassVaultSecondaryContainerDark = Color(0xFF0E5B2C)
val PassVaultOnSecondaryContainerDark = Color(0xFFC9F2D6)

val PassVaultTertiaryDark = Color(0xFFC583EC)
val PassVaultOnTertiaryDark = Color(0xFF3B1154)
val PassVaultTertiaryContainerDark = Color(0xFF6B2490)
val PassVaultOnTertiaryContainerDark = Color(0xFFEFDDFA)

val PassVaultSurfaceDark = Color(0xFF111316) // miuix 深色底
val PassVaultOnSurfaceDark = Color(0xFFE2E3E6)
val PassVaultSurfaceVariantDark = Color(0xFF23262B)
val PassVaultOnSurfaceVariantDark = Color(0xFFC0C5CC)

val PassVaultBackgroundDark = Color(0xFF111316)
val PassVaultOnBackgroundDark = Color(0xFFE2E3E6)

val PassVaultOutlineDark = Color(0xFF8A9099)
val PassVaultOutlineVariantDark = Color(0xFF23262B)

/** miuix 风格 PassVault 蓝（浅色）。 */
val PassVaultLightColorScheme = lightColorScheme(
    primary = PassVaultPrimary,
    onPrimary = PassVaultOnPrimary,
    primaryContainer = PassVaultPrimaryContainer,
    onPrimaryContainer = PassVaultOnPrimaryContainer,

    secondary = PassVaultSecondary,
    onSecondary = PassVaultOnSecondary,
    secondaryContainer = PassVaultSecondaryContainer,
    onSecondaryContainer = PassVaultOnSecondaryContainer,

    tertiary = PassVaultTertiary,
    onTertiary = PassVaultOnTertiary,
    tertiaryContainer = PassVaultTertiaryContainer,
    onTertiaryContainer = PassVaultOnTertiaryContainer,

    error = ErrorLight,
    onError = OnErrorLight,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight,

    surface = PassVaultSurface,
    onSurface = PassVaultOnSurface,
    surfaceVariant = PassVaultSurfaceVariant,
    onSurfaceVariant = PassVaultOnSurfaceVariant,

    background = PassVaultBackground,
    onBackground = PassVaultOnBackground,

    outline = PassVaultOutline,
    outlineVariant = PassVaultOutlineVariant
)

/** miuix 风格 PassVault 蓝（深色）。 */
val PassVaultDarkColorScheme = darkColorScheme(
    primary = PassVaultPrimaryDark,
    onPrimary = PassVaultOnPrimaryDark,
    primaryContainer = PassVaultPrimaryContainerDark,
    onPrimaryContainer = PassVaultOnPrimaryContainerDark,

    secondary = PassVaultSecondaryDark,
    onSecondary = PassVaultOnSecondaryDark,
    secondaryContainer = PassVaultSecondaryContainerDark,
    onSecondaryContainer = PassVaultOnSecondaryContainerDark,

    tertiary = PassVaultTertiaryDark,
    onTertiary = PassVaultOnTertiaryDark,
    tertiaryContainer = PassVaultTertiaryContainerDark,
    onTertiaryContainer = PassVaultOnTertiaryContainerDark,

    error = ErrorDark,
    onError = OnErrorDark,
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorContainerDark,

    surface = PassVaultSurfaceDark,
    onSurface = PassVaultOnSurfaceDark,
    surfaceVariant = PassVaultSurfaceVariantDark,
    onSurfaceVariant = PassVaultOnSurfaceVariantDark,

    background = PassVaultBackgroundDark,
    onBackground = PassVaultOnBackgroundDark,

    outline = PassVaultOutlineDark,
    outlineVariant = PassVaultOutlineVariantDark
)
