package com.okanm.folio.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Folio renk tokenları.
 * Açık · "Krem Kâğıt & Mürekkep Mavisi"   Koyu · "Gece Atölyesi"
 *
 * Prototipin terrakota paletinden daha çağdaş bir dağılıma geçildi:
 * nötr, hafif sıcak kâğıt zemin + tek güçlü vurgu (ultramarin mürekkep) +
 * dört net kategori rengi (deniz yeşili, safran, lavanta, gül).
 * Alan adları (sage, ochre, slate) prototiple eşleşsin diye korunuyor.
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
    val rose: Color,
    val roseInk: Color,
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
    bg = Color(0xFFF6F4F0),
    surface = Color(0xFFFFFEFC),
    sunken = Color(0xFFEEEBE5),
    line = Color(0xFFE4E0D8),
    ink = Color(0xFF1D1C24),
    muted = Color(0xFF6E6B76),
    accent = Color(0xFF4C52D9),
    accentInk = Color(0xFF3B40BE),
    onAccent = Color(0xFFFFFFFF),
    sage = Color(0xFF1E8C72),
    sageInk = Color(0xFF16725C),
    ochre = Color(0xFFE3A32A),
    amberInk = Color(0xFF8F6209),
    slate = Color(0xFF8B67D6),
    slateInk = Color(0xFF6A47B8),
    rose = Color(0xFFE0567C),
    roseInk = Color(0xFFBE3A60),
    canvas = Color(0xFFF6F4F0),
    dot = Color(0xFFD7D2C9),
    sh1 = Color(0x0A1E1C32),
    sh2 = Color(0x0F1E1C32),
    sh3 = Color(0x2E1E1C32),
)

val DarkColors = FolioColors(
    isDark = true,
    bg = Color(0xFF111116),
    surface = Color(0xFF19191F),
    sunken = Color(0xFF22222A),
    line = Color(0xFF2B2B35),
    ink = Color(0xFFEEEDF3),
    muted = Color(0xFF8F8D9B),
    accent = Color(0xFF8D92FA),
    accentInk = Color(0xFFA5A9FC),
    onAccent = Color(0xFF121218),
    sage = Color(0xFF4CC3A2),
    sageInk = Color(0xFF6BD3B5),
    ochre = Color(0xFFF2BC4E),
    amberInk = Color(0xFFF5CA6E),
    slate = Color(0xFFB597F2),
    slateInk = Color(0xFFC6AEF6),
    rose = Color(0xFFF37C9C),
    roseInk = Color(0xFFF797AF),
    canvas = Color(0xFF111116),
    dot = Color(0xFF35353F),
    sh1 = Color(0x40000000),
    sh2 = Color(0x4D000000),
    sh3 = Color(0x8C000000),
)

/** `color-mix(in srgb, c pct%, transparent)` karşılığı. */
fun Color.tint(pct: Int): Color = copy(alpha = alpha * pct / 100f)
