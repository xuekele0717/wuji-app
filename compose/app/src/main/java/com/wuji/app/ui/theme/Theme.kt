package com.wuji.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/**
 * 配色 = 第一版网页（index.html）CSS 变量的等价物。
 *
 * 关键：页面是饱和彩色的渐变（暖陶/白/淡蓝/深），卡片是「半透明白玻璃」压在上面，
 * 文字用深墨色 —— 而不是深卡白字。这样玻璃才透、才不发闷。
 */
data class Palette(
    val key: String,
    val label: String,
    // 页面渐变
    val bgA: Color,
    val bgB: Color,
    val bgC: Color,
    val radA: Color,
    val radB: Color,
    val radC: Color,
    val blob1: Color,
    val blob2: Color,
    val blob3: Color,
    val blobAlpha: Float,
    // 玻璃
    val glassTop: Color,
    val glassBottom: Color,
    val stroke: Color,
    val strokeHi: Color,
    // 文字
    val ink: Color,
    val inkSub: Color,
    val inkFaint: Color,
    // 主色
    val accent: Color,
    val accentInk: Color,
    val onAccent: Color,
    // 表面
    val field: Color,
    val card: Color,
    val cardAlt: Color,
    val panel: Color,
    val dockTop: Color,
    val dockBottom: Color,
    val onFill: Color,
    val btnDark: Color,
    val btnText: Color,
    val isDarkPage: Boolean,
) {
    // 兼容旧调用
    val onCard: Color get() = ink
    val onCardSub: Color get() = inkSub
    val border: Color get() = stroke
    val pageTop: Color get() = bgA
    val pageMid: Color get() = bgB
    val pageBottom: Color get() = bgC
    val glow: Color get() = radA
}

val WarmPalette = Palette(
    key = "warm", label = "暖陶",
    bgA = Color(0xFFF3E0D2), bgB = Color(0xFFC97B5A), bgC = Color(0xFF8C4A34),
    radA = Color(0xFFE9B79C), radB = Color(0xFFD98C6A), radC = Color(0xFF8C4A34),
    blob1 = Color(0xFFF0BFA6), blob2 = Color(0xFFE08A63), blob3 = Color(0xFF7E4030),
    blobAlpha = 0.55f,
    glassTop = Color(0x47FFFFFF), glassBottom = Color(0x1AFFFFFF),
    stroke = Color(0x8CFFFFFF), strokeHi = Color(0xD9FFFFFF),
    ink = Color(0xFF2B211C), inkSub = Color(0xFF6B5A50), inkFaint = Color(0xFFA8968B),
    accent = Color(0xFFE8A87C), accentInk = Color(0xFF9E4A26), onAccent = Color(0xFF3A2118),
    field = Color(0xB8FFFFFF),
    card = Color(0x2EFFFFFF), cardAlt = Color(0x1FFFFFFF),
    panel = Color(0xF2FFF8F2),
    dockTop = Color(0x75FFFFFF), dockBottom = Color(0x3DFFFFFF),
    onFill = Color(0x5CFFFFFF),
    btnDark = Color(0xC72B211C), btnText = Color(0xFFFFF3EA),
    isDarkPage = false,
)

val WhitePalette = Palette(
    key = "white", label = "白色",
    bgA = Color(0xFFFAFCFE), bgB = Color(0xFFEDF1F5), bgC = Color(0xFFDDE4EA),
    radA = Color(0xFFFFFFFF), radB = Color(0xFFE7EDF3), radC = Color(0xFFD5DEE6),
    blob1 = Color(0xFFCFD8E2), blob2 = Color(0xFFC2CEDB), blob3 = Color(0xFFB7C4D2),
    blobAlpha = 0.28f,
    glassTop = Color(0xDBFFFFFF), glassBottom = Color(0x8FFFFFFF),
    stroke = Color(0xF2FFFFFF), strokeHi = Color(0xFFFFFFFF),
    ink = Color(0xFF26303A), inkSub = Color(0xFF5B6B78), inkFaint = Color(0xFF8FA0AD),
    accent = Color(0xFF6E9BC4), accentInk = Color(0xFF3D6F97), onAccent = Color(0xFFFFFFFF),
    field = Color(0xFFE9EEF3),
    card = Color(0xD9FFFFFF), cardAlt = Color(0xB3FFFFFF),
    panel = Color(0xF7FFFFFF),
    dockTop = Color(0xF0FFFFFF), dockBottom = Color(0xC2FFFFFF),
    onFill = Color(0x8CFFFFFF),
    btnDark = Color(0xFF2B3742), btnText = Color(0xFFFFFFFF),
    isDarkPage = false,
)

val BluePalette = Palette(
    key = "blue", label = "淡蓝",
    bgA = Color(0xFFF3FAFF), bgB = Color(0xFFD9EAF9), bgC = Color(0xFFBED9F0),
    radA = Color(0xFFEFF8FF), radB = Color(0xFFC9E0F7), radC = Color(0xFFA9CBEA),
    blob1 = Color(0xFFBFDCF5), blob2 = Color(0xFF9CC8EE), blob3 = Color(0xFF86B8E4),
    blobAlpha = 0.4f,
    glassTop = Color(0xA8FFFFFF), glassBottom = Color(0x5CE4F3FF),
    stroke = Color(0xE6FFFFFF), strokeHi = Color(0xFFFFFFFF),
    ink = Color(0xFF1B3A52), inkSub = Color(0xFF4C7188), inkFaint = Color(0xFF86A6BC),
    accent = Color(0xFF5FA8DC), accentInk = Color(0xFF2F6E9C), onAccent = Color(0xFFFFFFFF),
    field = Color(0xFFDCEBF9),
    card = Color(0x8CFFFFFF), cardAlt = Color(0x66FFFFFF),
    panel = Color(0xF7FBFDFF),
    dockTop = Color(0xC7FFFFFF), dockBottom = Color(0x8CE2F2FF),
    onFill = Color(0x99FFFFFF),
    btnDark = Color(0xFF1E3A52), btnText = Color(0xFFFFFFFF),
    isDarkPage = false,
)

val DarkPalette = Palette(
    key = "dark", label = "深色",
    bgA = Color(0xFF241B16), bgB = Color(0xFF17110E), bgC = Color(0xFF0D0A08),
    radA = Color(0xFF3E2C22), radB = Color(0xFF4C3326), radC = Color(0xFF1A1310),
    blob1 = Color(0xFF4A342A), blob2 = Color(0xFF3A2A22), blob3 = Color(0xFF241A15),
    blobAlpha = 0.32f,
    glassTop = Color(0x17FFFFFF), glassBottom = Color(0x08FFFFFF),
    stroke = Color(0x29FFFFFF), strokeHi = Color(0x57FFFFFF),
    ink = Color(0xFFF5ECE4), inkSub = Color(0xFFBCA99C), inkFaint = Color(0xFF7E6E63),
    accent = Color(0xFFE8A87C), accentInk = Color(0xFFF0B78F), onAccent = Color(0xFF2A1B12),
    field = Color(0x14FFFFFF),
    card = Color(0x14FFFFFF), cardAlt = Color(0x0DFFFFFF),
    panel = Color(0xF22E241E),
    dockTop = Color(0xD1524034), dockBottom = Color(0xBD3A2D25),
    onFill = Color(0x1FFFFFFF),
    btnDark = Color(0xFFE8A87C), btnText = Color(0xFF2A1B12),
    isDarkPage = true,
)

val AllPalettes = listOf(WarmPalette, WhitePalette, BluePalette, DarkPalette)

fun paletteOf(key: String?): Palette = AllPalettes.firstOrNull { it.key == key } ?: WarmPalette

val LocalPalette = staticCompositionLocalOf { WarmPalette }

/** 危险操作色（删除等）。 */
val Palette.errorColor: Color get() = if (isDarkPage) Color(0xFFFF8A7D) else Color(0xFFC0392B)

@Composable
fun WujiTheme(palette: Palette = WarmPalette, content: @Composable () -> Unit) {
    val scheme = if (palette.isDarkPage) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            background = palette.bgB,
            onBackground = palette.ink,
            surface = palette.panel,
            onSurface = palette.ink,
            surfaceVariant = palette.cardAlt,
            onSurfaceVariant = palette.inkSub,
            outline = palette.stroke,
            error = palette.errorColor,
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            background = palette.bgB,
            onBackground = palette.ink,
            surface = palette.panel,
            onSurface = palette.ink,
            surfaceVariant = palette.cardAlt,
            onSurfaceVariant = palette.inkSub,
            outline = palette.stroke,
            error = palette.errorColor,
        )
    }
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? android.app.Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !palette.isDarkPage
                isAppearanceLightNavigationBars = !palette.isDarkPage
            }
        }
    }
    CompositionLocalProvider(LocalPalette provides palette) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}

@Composable
fun systemUiDark(palette: Palette): Boolean = palette.isDarkPage
