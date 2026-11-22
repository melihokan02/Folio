package com.okanm.folio.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.okanm.folio.R

/* ---------- Font aileleri (değişken TTF'ler, res/font) ---------- */

private fun variable(
    res: Int,
    weights: List<Int>,
    style: FontStyle = FontStyle.Normal,
    opsz: Float? = null,
) = weights.map { w ->
    Font(
        resId = res,
        weight = FontWeight(w),
        style = style,
        variationSettings = if (opsz != null) {
            FontVariation.Settings(FontVariation.weight(w), FontVariation.Setting("opsz", opsz))
        } else {
            FontVariation.Settings(FontVariation.weight(w))
        },
    )
}

object FolioFonts {
    val Sans = FontFamily(variable(R.font.plus_jakarta_sans, listOf(400, 500, 600, 700, 800)))
    val Serif = FontFamily(
        variable(R.font.newsreader, listOf(400, 500, 600), opsz = 24f) +
            variable(R.font.newsreader_italic, listOf(400, 500, 600), FontStyle.Italic, opsz = 24f),
    )
    val Hand = FontFamily(variable(R.font.caveat, listOf(500, 700)))
    val Mono = FontFamily(variable(R.font.jetbrains_mono, listOf(400, 500, 600)))
    val Soft = FontFamily(variable(R.font.nunito, listOf(400, 600, 700)))
}

/**
 * Metin alanları için: yazı tipinin üst boşluğunu korur. Aksi halde BasicTextField ilk satırda
 * büyük harf aksanlarını (Ö, İ, Ü) keser — Türkçe başlıklarda noktalar kaybolur.
 */
@Suppress("DEPRECATION")
fun TextStyle.forField(): TextStyle = copy(
    platformStyle = PlatformTextStyle(includeFontPadding = true),
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
)

/* ---------- Not içeriği yazı tipi (kullanıcı seçer) ---------- */

enum class ContentFont(
    val label: String,
    val desc: String,
    val family: FontFamily,
    val scale: Float,
    val leading: Float,
    val weight: FontWeight,
) {
    Sans("Modern Sans", "Düzenli, günlük notlar", FolioFonts.Sans, 1f, 1.62f, FontWeight.Normal),
    Serif("Editoryal", "Kitap gibi akademik notlar", FolioFonts.Serif, 1.08f, 1.55f, FontWeight.Normal),
    Hand("El Yazısı", "Doğal planlayıcı hissi", FolioFonts.Hand, 1.15f, 1.38f, FontWeight.Medium),
    Mono("Teknik / Kod", "Formüller ve listeler", FolioFonts.Mono, 1f, 1.6f, FontWeight.Normal),
    Soft("Yumuşak", "Sıcak günlük yazıları", FolioFonts.Soft, 1f, 1.6f, FontWeight.Normal),
}

/* ---------- Metin stilleri ---------- */

@Immutable
data class FolioTypography(
    /** Ekran başlıkları — Newsreader 34/40. */
    val display: TextStyle,
    /** Bölüm başlıkları — Newsreader 30/40. */
    val title: TextStyle,
    /** Kart başlıkları — Plus Jakarta 17 semibold. */
    val heading: TextStyle,
    val body: TextStyle,
    val bodyStrong: TextStyle,
    val small: TextStyle,
    val label: TextStyle,
    /** Mono üst etiket — 11sp, büyük harf, 0.14em aralık. */
    val eyebrow: TextStyle,
    val mono: TextStyle,
    /** El yazısı vurgu — Caveat 22. */
    val hand: TextStyle,
    val noteBody: TextStyle,
    val noteH2: TextStyle,
)

fun folioTypography(content: ContentFont) = FolioTypography(
    display = TextStyle(
        fontFamily = FolioFonts.Serif, fontWeight = FontWeight.Medium,
        fontSize = 34.sp, lineHeight = 40.sp, letterSpacing = (-0.015).em,
    ),
    title = TextStyle(
        fontFamily = FolioFonts.Serif, fontWeight = FontWeight.Medium,
        fontSize = 30.sp, lineHeight = 40.sp, letterSpacing = (-0.015).em,
    ),
    heading = TextStyle(
        fontFamily = FolioFonts.Sans, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 22.sp,
    ),
    body = TextStyle(fontFamily = FolioFonts.Sans, fontSize = 15.sp, lineHeight = 22.sp),
    bodyStrong = TextStyle(
        fontFamily = FolioFonts.Sans, fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 22.sp,
    ),
    small = TextStyle(fontFamily = FolioFonts.Sans, fontSize = 13.sp, lineHeight = 18.sp),
    label = TextStyle(
        fontFamily = FolioFonts.Sans, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 18.sp,
    ),
    eyebrow = TextStyle(
        fontFamily = FolioFonts.Mono, fontSize = 11.sp, lineHeight = 16.sp, letterSpacing = 0.14.em,
    ),
    mono = TextStyle(fontFamily = FolioFonts.Mono, fontSize = 11.sp, lineHeight = 16.sp),
    hand = TextStyle(
        fontFamily = FolioFonts.Hand, fontWeight = FontWeight.Medium, fontSize = 22.sp, lineHeight = 24.sp,
    ),
    noteBody = TextStyle(
        fontFamily = content.family, fontWeight = content.weight,
        fontSize = (16 * content.scale).sp, lineHeight = (16 * content.scale * content.leading).sp,
    ),
    noteH2 = TextStyle(
        fontFamily = content.family, fontWeight = FontWeight.SemiBold,
        fontSize = (19 * content.scale).sp, lineHeight = (19 * content.scale * 1.35f).sp,
    ),
)
