package com.okanm.folio.ui.docs

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.okanm.folio.docs.DocBlock
import com.okanm.folio.docs.DocKind
import com.okanm.folio.docs.DocSlide
import com.okanm.folio.docs.ImportedDoc
import com.okanm.folio.docs.docCount
import com.okanm.folio.docs.fmtSize
import com.okanm.folio.ui.components.pressable
import com.okanm.folio.ui.components.rememberNoteImage
import com.okanm.folio.ui.icons.Icon
import com.okanm.folio.ui.icons.Lucide
import com.okanm.folio.ui.theme.Folio
import com.okanm.folio.ui.theme.FolioColors
import com.okanm.folio.ui.theme.FolioFonts
import com.okanm.folio.ui.theme.InkPair
import com.okanm.folio.ui.theme.tint

/** Belge türü renkleri. */
fun DocKind.colors(c: FolioColors): InkPair = when (this) {
    DocKind.Pdf -> InkPair(c.rose, c.roseInk)
    DocKind.Slides -> InkPair(c.ochre, c.amberInk)
    DocKind.Doc -> InkPair(c.accent, c.accentInk)
    DocKind.Sheet -> InkPair(c.sage, c.sageInk)
    DocKind.Image -> InkPair(c.slate, c.slateInk)
    DocKind.File -> InkPair(c.muted, c.muted)
}

fun toneOf(tone: String?, c: FolioColors): Color = when {
    tone == null -> c.ochre
    "sage" in tone -> c.sage
    "slate" in tone -> c.slate
    "rose" in tone -> c.rose
    "accent" in tone -> c.accent
    else -> c.ochre
}

/** Kıvrık köşeli dosya rozeti; uzantı mono yazıyla. */
@Composable
fun FileBadge(kind: DocKind, ext: String, size: Dp = 44.dp) {
    val c = Folio.colors
    val k = kind.colors(c)
    val shape = RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp, bottomEnd = 10.dp, topEnd = 4.dp)
    Box(
        Modifier
            .size(size * 0.84f, size)
            .clip(shape)
            .background(k.color.tint(10))
            .border(1.dp, k.color.tint(28), shape)
            .drawBehind {
                val s = size.toPx() * 0.28f
                val p = Path().apply { moveTo(this@drawBehind.size.width - s, 0f); lineTo(this@drawBehind.size.width, s); lineTo(this@drawBehind.size.width - s, s); close() }
                drawPath(p, k.color.tint(30))
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            ext.take(4).uppercase(), Modifier.padding(top = size * 0.12f), fontFamily = FolioFonts.Mono, fontWeight = FontWeight.SemiBold,
            fontSize = maxOf(8.5f, size.value * 0.22f).sp, color = k.ink,
        )
    }
}

@Composable
fun SampleRow(doc: ImportedDoc, onClick: () -> Unit) {
    val c = Folio.colors
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.surface).border(1.dp, c.line, RoundedCornerShape(16.dp))
            .pressable(onClick, 0.99f).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FileBadge(doc.kind, doc.ext)
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(doc.name, fontSize = 14.sp, fontWeight = FontWeight.Medium, fontFamily = FolioFonts.Sans, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${doc.kind.label} · ${docCount(doc)} · ${fmtSize(doc.size)}", Modifier.padding(top = 2.dp), style = Folio.type.mono, color = c.muted, maxLines = 1)
        }
        Icon(Lucide.ChevronRight, size = 16.dp, tint = c.muted)
    }
}

/* ---------- Slayt kartı (16:9; genişliğe göre ölçeklenir) ---------- */

@Composable
fun SlideCard(slide: DocSlide, index: Int, modifier: Modifier = Modifier, total: Int? = null) {
    val c = Folio.colors
    BoxWithConstraints(
        modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(10.dp)).background(c.surface).border(1.dp, c.line, RoundedCornerShape(10.dp)),
    ) {
        val cq = maxWidth.value / 100f // 1cqw
        fun s(v: Float): TextUnit = (v * cq).sp
        fun d(v: Float): Dp = (v * cq).dp
        val img by rememberNoteImage(slide.image)
        val hasVisual = slide.figure != null || slide.image != null
        if (slide.titleLayout && !hasVisual) {
            Column(Modifier.fillMaxSize().padding(horizontal = d(8f)), verticalArrangement = Arrangement.Center) {
                Box(Modifier.size(d(9f), d(0.6f)).clip(CircleShape).background(c.accent))
                Text(slide.title, Modifier.padding(top = d(3f)), fontFamily = FolioFonts.Serif, fontWeight = FontWeight.Medium, fontSize = s(7f), lineHeight = s(7.4f), letterSpacing = (-0.01).em, color = c.ink)
                slide.bullets.getOrNull(0)?.let { Text(it, Modifier.padding(top = d(2f)), fontSize = s(3f), fontFamily = FolioFonts.Sans, color = c.muted) }
                slide.bullets.getOrNull(1)?.let { Text(it, Modifier.padding(top = d(1f)), fontSize = s(2.2f), fontFamily = FolioFonts.Mono, color = c.muted) }
            }
        } else {
            Column(Modifier.fillMaxSize().padding(start = d(5f), end = d(5f), top = d(4.5f), bottom = d(4f))) {
                Text("%02d".format(index), fontFamily = FolioFonts.Mono, fontSize = s(2f), letterSpacing = 0.14.em, color = c.accentInk)
                Text(slide.title, Modifier.padding(top = d(0.6f)), fontFamily = FolioFonts.Serif, fontWeight = FontWeight.Medium, fontSize = s(4.6f), lineHeight = s(5f), color = c.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Row(Modifier.padding(top = d(3f)).weight(1f), horizontalArrangement = Arrangement.spacedBy(d(4f))) {
                    if (slide.bullets.isNotEmpty()) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(d(1.4f))) {
                            slide.bullets.forEach { b ->
                                Row {
                                    Box(Modifier.padding(top = d(1.1f)).size(d(0.9f)).clip(RoundedCornerShape(d(0.2f))).background(c.accent))
                                    Text(b, Modifier.padding(start = d(1.6f)), fontSize = s(2.5f), lineHeight = s(3.5f), fontFamily = FolioFonts.Sans, color = c.ink)
                                }
                            }
                        }
                    }
                    if (hasVisual) {
                        Box(Modifier.weight(1.15f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                            when {
                                slide.figure != null -> DocFigure(slide.figure)
                                img != null -> Image(img!!, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                            }
                        }
                    }
                }
            }
        }
        if (total != null) {
            Text("$index / $total", Modifier.align(Alignment.BottomEnd).padding(end = d(3f), bottom = d(2.5f)), fontFamily = FolioFonts.Mono, fontSize = s(1.8f), color = c.muted)
        }
    }
}

/* ---------- Salt okunur bloklar (sayfalı okuyucu) ---------- */

@Composable
fun DocTableView(rows: List<List<String>>, caption: String?, em: Float, summaryFrom: Int? = null) {
    val c = Folio.colors
    // Sütunlar satırlar arasında hizalı kalsın: her sütunun genişliği en uzun hücresine göre.
    val cols = rows.maxOfOrNull { it.size } ?: 0
    val colW = (0 until cols).map { ci -> ((rows.maxOfOrNull { it.getOrElse(ci) { "" }.length } ?: 0) * 0.55f * em + 1.6f * em + 4f).dp }
    Column(Modifier.padding(vertical = (1.2f * em).dp)) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape((0.5f * em).dp)).border(1.dp, c.line, RoundedCornerShape((0.5f * em).dp)).horizontalScroll(rememberScrollState())) {
            rows.forEachIndexed { i, r ->
                val summary = summaryFrom != null && i >= summaryFrom
                Row(
                    Modifier
                        .background(if (i == 0) c.sunken else if (i % 2 == 0) c.sunken.copy(alpha = 0.35f) else Color.Transparent)
                        .drawBehind { if (i > 0) drawLine(if (summary) c.ink.copy(alpha = 0.2f) else c.line, Offset.Zero, Offset(size.width, 0f), 1.dp.toPx()) },
                ) {
                    r.forEachIndexed { ci, cell ->
                        Text(
                            cell, Modifier.width(colW.getOrElse(ci) { (6 * em).dp }).padding(horizontal = (0.8f * em).dp, vertical = (0.5f * em).dp), fontSize = (0.86f * em).sp,
                            fontWeight = if (i == 0 || summary) FontWeight.SemiBold else FontWeight.Normal, fontFamily = FolioFonts.Sans, color = c.ink, maxLines = 1,
                        )
                    }
                }
            }
        }
        if (caption != null) Text(caption, Modifier.padding(top = (0.5f * em).dp), fontSize = (0.78f * em).sp, fontStyle = FontStyle.Italic, fontFamily = FolioFonts.Serif, color = c.muted)
    }
}

/** Belge bloğu; [em] taban yazı boyutu (sp) — sayfa genişliğiyle ölçeklenir. */
@Composable
fun DocBlockView(block: DocBlock, word: Boolean, em: Float) {
    val c = Folio.colors
    val bodyFamily = if (word) FolioFonts.Sans else FolioFonts.Serif
    val bodySize = if (word) em else em * 1.06f
    when (block) {
        is DocBlock.H1 -> Column(Modifier.padding(bottom = (0.6f * em).dp)) {
            Text(block.text, fontFamily = FolioFonts.Serif, fontWeight = FontWeight.Medium, fontSize = (1.85f * em).sp, lineHeight = (2.07f * em).sp, color = c.ink)
            if (word) Box(Modifier.padding(top = (0.5f * em).dp).fillMaxWidth().height(1.dp).background(c.line))
        }
        is DocBlock.H2 -> Text(
            block.text, Modifier.padding(top = (1.3f * em).dp, bottom = (0.4f * em).dp), fontFamily = FolioFonts.Serif, fontWeight = FontWeight.Medium,
            fontSize = (1.28f * em).sp, lineHeight = (1.6f * em).sp, color = if (word) c.accentInk else c.ink,
        )
        is DocBlock.P -> Text(block.text, Modifier.padding(vertical = (0.55f * em).dp), fontFamily = bodyFamily, fontSize = bodySize.sp, lineHeight = (bodySize * 1.6f).sp, color = c.ink.copy(alpha = 0.9f))
        is DocBlock.Bullet -> Row(Modifier.padding(vertical = (0.35f * em).dp)) {
            Box(Modifier.padding(top = (0.62f * em).dp).size((0.36f * em).dp).clip(CircleShape).background(c.ink.copy(alpha = 0.6f)))
            Text(block.text, Modifier.padding(start = (0.6f * em).dp), fontFamily = bodyFamily, fontSize = bodySize.sp, lineHeight = (bodySize * 1.55f).sp, color = c.ink)
        }
        is DocBlock.Formula -> Column(
            Modifier.padding(vertical = em.dp).fillMaxWidth().clip(RoundedCornerShape((0.6f * em).dp)).background(c.sunken.copy(alpha = 0.4f))
                .border(1.dp, c.line, RoundedCornerShape((0.6f * em).dp)).padding(horizontal = em.dp, vertical = (0.8f * em).dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            block.label?.let { Text(it.uppercase(java.util.Locale.forLanguageTag("tr")), fontFamily = FolioFonts.Mono, fontSize = (0.62f * em).sp, letterSpacing = 0.16.em, color = c.muted) }
            Text(block.text, Modifier.padding(top = (0.2f * em).dp), fontFamily = FolioFonts.Serif, fontStyle = FontStyle.Italic, fontSize = (1.3f * em).sp, lineHeight = (1.7f * em).sp, color = c.ink, textAlign = TextAlign.Center)
        }
        is DocBlock.Callout -> {
            val tone = toneOf(block.tone, c)
            Column(
                Modifier.padding(vertical = em.dp).fillMaxWidth().clip(RoundedCornerShape((0.6f * em).dp)).background(tone.tint(8))
                    .border(1.dp, tone.tint(26), RoundedCornerShape((0.6f * em).dp)).padding(horizontal = em.dp, vertical = (0.8f * em).dp),
            ) {
                Text(block.label.uppercase(java.util.Locale.forLanguageTag("tr")), fontFamily = FolioFonts.Mono, fontSize = (0.62f * em).sp, letterSpacing = 0.16.em, color = tone)
                Text(block.text, Modifier.padding(top = (0.2f * em).dp), fontFamily = bodyFamily, fontSize = bodySize.sp, lineHeight = (bodySize * 1.55f).sp, color = c.ink)
            }
        }
        is DocBlock.Figure -> Column(Modifier.padding(vertical = (1.1f * em).dp)) {
            DocFigure(block.figure)
            block.caption?.let { Text(it, Modifier.fillMaxWidth().padding(top = (0.4f * em).dp), fontSize = (0.78f * em).sp, fontStyle = FontStyle.Italic, fontFamily = FolioFonts.Serif, color = c.muted, textAlign = TextAlign.Center) }
        }
        is DocBlock.Image -> Column(Modifier.padding(vertical = em.dp)) {
            val img by rememberNoteImage(block.src)
            img?.let { Image(it, block.caption, Modifier.fillMaxWidth().clip(RoundedCornerShape((0.4f * em).dp)).border(1.dp, c.line, RoundedCornerShape((0.4f * em).dp)), contentScale = ContentScale.FillWidth) }
            block.caption?.let { Text(it, Modifier.padding(top = (0.4f * em).dp), fontSize = (0.78f * em).sp, fontStyle = FontStyle.Italic, fontFamily = FolioFonts.Serif, color = c.muted) }
        }
        is DocBlock.Table -> DocTableView(block.rows, block.caption, em)
    }
}
