package com.okanm.folio.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Folio renk tokenları — prototipteki `index.css` değişkenlerinin birebir karşılığı.
 * Açık · "Warm Linen & Terracotta"   Koyu · "Obsidian Studio & Warm Clay"
 */
@Immutable
data class FolioColors(
    val isDark: Boolean,
    val bg: Color,
    val surface: Color,
    val sunken: Color,
    val line: Color,
    val ink: Color,
    val muted: Color,
    val accent: Color,
    val accentInk: Color,
    val onAccent: Color,
    val sage: Color,
    val sageInk: Color,
    val ochre: Color,
    val amberInk: Color,
    val slate: Color,
    val slateInk: Color,
    val coralInk: Color,
    val canvas: Color,
    val dot: Color,
    val sh1: Color,
    val sh2: Color,
    val sh3: Color,
) {
    val accentSoft: Color get() = accent.copy(alpha = if (isDark) 0.14f else 0.10f)
}

val LightColors = FolioColors(
    isDark = false,
    bg = Color(0xFFF4F1EA),
    surface = Color(0xFFFCFBF8),
    sunken = Color(0xFFEBE6DC),
    line = Color(0xFFE2DDD2),
    ink = Color(0xFF191816),
    muted = Color(0xFF6E6A61),
    accent = Color(0xFFC45531),
    accentInk = Color(0xFFA8441F),
    onAccent = Color(0xFFFFFAF5),
    sage = Color(0xFF2E5A44),
    sageInk = Color(0xFF2E5A44),
    ochre = Color(0xFFB58228),
    amberInk = Color(0xFF85601A),
    slate = Color(0xFF3D5E70),
    slateInk = Color(0xFF3D5E70),
    coralInk = Color(0xFFA8441F),
    canvas = Color(0xFFF4F1EA),
    dot = Color(0xFFD3CCBE),
    sh1 = Color(0x0A281E0F),
    sh2 = Color(0x0F281E0F),
    sh3 = Color(0x29281E0F),
)

val DarkColors = FolioColors(
    isDark = true,
    bg = Color(0xFF111110),
    surface = Color(0xFF1A1917),
    sunken = Color(0xFF24221F),
    line = Color(0xFF2C2A26),
    ink = Color(0xFFF2EFE9),
    muted = Color(0xFF8F8A80),
    accent = Color(0xFFE07653),
    accentInk = Color(0xFFE98A6A),
    onAccent = Color(0xFF1A1917),
    sage = Color(0xFF6BA386),
    sageInk = Color(0xFF7FB497),
    ochre = Color(0xFFD4A349),
    amberInk = Color(0xFFD9AD5C),
    slate = Color(0xFF6D94AB),
    slateInk = Color(0xFF82A6BB),
    coralInk = Color(0xFFE98A6A),
    canvas = Color(0xFF111110),
    dot = Color(0xFF35322D),
    sh1 = Color(0x40000000),
    sh2 = Color(0x4D000000),
    sh3 = Color(0x8C000000),
)

/** `color-mix(in srgb, c pct%, transparent)` karşılığı. */
fun Color.tint(pct: Int): Color = copy(alpha = alpha * pct / 100f)
