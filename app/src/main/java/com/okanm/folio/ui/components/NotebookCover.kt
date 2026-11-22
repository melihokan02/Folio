package com.okanm.folio.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.okanm.folio.domain.model.CoverVariant
import com.okanm.folio.ui.icons.Icon
import com.okanm.folio.ui.icons.Lucide
import com.okanm.folio.ui.theme.FolioFonts
import com.okanm.folio.ui.theme.cssLinearGradient
import com.okanm.folio.ui.theme.tileBrush

private val Paper = Color(0xFFFBF8F1)

/** Kapak dokusu: CSS'teki tekrarlı gradyanların döşeme karşılıkları + 160° ana gradyan. */
private fun coverBrushes(v: CoverVariant, size: Size, d: Density): List<Brush> = when (v) {
    CoverVariant.Linen -> listOf(
        cssLinearGradient(160f, size, Color(0xFFB66A80), Color(0xFF7A3B50)),
        tileBrush(d, Size(3f, 3f)) {
            drawRect(Color.White.copy(alpha = 0.05f), size = Size(this.size.width, density))
            drawRect(Color.Black.copy(alpha = 0.08f), size = Size(density, this.size.height))
        },
    )
    CoverVariant.Kraft -> listOf(
        cssLinearGradient(160f, size, Color(0xFFCFA367), Color(0xFFA7773F)),
        tileBrush(d, Size(7f, 7f)) {
            drawCircle(Color(0x33502D0A), radius = 0.9f * density, center = Offset.Zero)
        },
        tileBrush(d, Size(9f, 9f), Offset(3f, 4f)) {
            drawCircle(Color(0x40FFF0D2), radius = 0.8f * density, center = Offset.Zero)
        },
    )
    CoverVariant.Sage -> listOf(
        cssLinearGradient(160f, size, Color(0xFF3E6F57), Color(0xFF20402F)),
        tileBrush(d, Size(12f, 12f)) {
            drawCircle(Color.White.copy(alpha = 0.16f), radius = 1.2f * density, center = Offset(6f * density, 6f * density))
        },
    )
    CoverVariant.Indigo -> listOf(
        cssLinearGradient(160f, size, Color(0xFF5F65E2), Color(0xFF2E3290)),
        // 135° şeritler: 6px dolu, 6px boş; döşeme köşegen boyunca tekrar eder.
        tileBrush(d, Size(16.97f, 16.97f)) {
            val w = this.size.width
            val stripe = Color.White.copy(alpha = 0.07f)
            for (k in -2..2) {
                val o = k * w
                val p = androidx.compose.ui.graphics.Path().apply {
                    moveTo(o, 0f); lineTo(o + w / 2, 0f); lineTo(o + w / 2 - w, w); lineTo(o - w, w); close()
                }
                drawPath(p, stripe)
            }
        },
    )
    CoverVariant.Charcoal -> listOf(
        cssLinearGradient(160f, size, Color(0xFF34312D), Color(0xFF161513)),
        tileBrush(d, Size(4f, 4f)) {
            drawCircle(Color.White.copy(alpha = 0.04f), radius = 0.8f * density, center = Offset.Zero)
        },
    )
}

/**
 * Defter kapağı — 3:4 oran, sırt gölgesi, etiket kartı.
 * [compact] küçük önizlemelerde etiketi ve rozetleri gizler.
 */
@Composable
fun NotebookCover(
    variant: CoverVariant,
    modifier: Modifier = Modifier,
    title: String? = null,
    subtitle: String? = null,
    compact: Boolean = false,
) {
    val shape = RoundedCornerShape(topStart = 5.dp, bottomStart = 5.dp, topEnd = 14.dp, bottomEnd = 14.dp)
    BoxWithConstraints(
        modifier
            .aspectRatio(3f / 4f)
            .dropShadow(shape, Shadow(6.dp, Color.Black.copy(alpha = 0.22f), offset = DpOffset(0.dp, 4.dp)))
            .clip(shape)
            .drawWithCache {
                val brushes = coverBrushes(variant, size, Density(density, fontScale))
                onDrawBehind { brushes.forEach { drawRect(it) } }
            }
            .border(1.dp, Color.Black.copy(alpha = 0.12f), shape),
    ) {
        val w = maxWidth
        // sırt
        Box(Modifier.fillMaxHeight().width(w * 0.10f).background(Color.Black.copy(alpha = 0.22f)))
        Box(Modifier.fillMaxHeight().offset(x = w * 0.10f).width(1.dp).background(Color.White.copy(alpha = 0.18f)))
        if (variant == CoverVariant.Kraft) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = -(w * 0.13f))
                    .fillMaxHeight()
                    .width(maxOf(w * 0.045f, 3.dp))
                    .background(Color(0xCC2A1E14)),
            )
        }
        if (variant == CoverVariant.Sage && !compact) {
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = w * 0.10f, bottom = maxHeight * 0.12f)
                    .size(w * 0.24f)
                    .rotate(12f)
                    .clip(CircleShape)
                    .background(Color(0xFFE3A32A))
                    .border(2.dp, Paper, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Lucide.Star, size = w * 0.13f, strokeWidth = 0f, tint = Paper, filled = true)
            }
        }
        if (!compact && title != null) {
            Column(
                Modifier
                    .padding(start = w * 0.17f, end = w * 0.08f, top = maxHeight * 0.15f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(4.dp))
                    .background(Paper)
                    .border(1.dp, Color.Black.copy(alpha = 0.06f), RoundedCornerShape(4.dp))
                    .padding(horizontal = w * 0.07f, vertical = w * 0.06f),
            ) {
                val cq = w.value / 100f
                Text(
                    title,
                    fontFamily = FolioFonts.Serif,
                    fontStyle = FontStyle.Italic,
                    fontWeight = FontWeight.Medium,
                    fontSize = (13 * cq).sp,
                    lineHeight = (13 * cq * 1.08f).sp,
                    color = Color(0xFF191816),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle != null) {
                    Text(
                        subtitle.uppercase(java.util.Locale.forLanguageTag("tr")),
                        Modifier.padding(top = 4.dp),
                        fontFamily = FolioFonts.Mono,
                        fontSize = (7 * cq).sp,
                        letterSpacing = 0.12.em,
                        color = Color(0xFF6E6A61),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        if (!compact) {
            Text(
                "NO. 03",
                Modifier.align(Alignment.BottomStart).padding(start = w * 0.20f, bottom = maxHeight * 0.06f),
                fontFamily = FolioFonts.Mono,
                fontSize = 8.sp,
                letterSpacing = 0.18.em,
                color = Color.White.copy(alpha = 0.55f),
            )
        }
    }
}
