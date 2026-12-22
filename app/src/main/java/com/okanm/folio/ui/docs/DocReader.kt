package com.okanm.folio.ui.docs

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.okanm.folio.docs.DocKind
import com.okanm.folio.docs.ImportedDoc
import com.okanm.folio.docs.fmtSize
import com.okanm.folio.ui.components.pressable
import com.okanm.folio.ui.components.rememberNoteImage
import com.okanm.folio.ui.icons.Icon
import com.okanm.folio.ui.icons.Lucide
import com.okanm.folio.ui.icons.LucideIcon
import com.okanm.folio.ui.theme.Folio
import com.okanm.folio.ui.theme.FolioFonts
import com.okanm.folio.ui.theme.floatShadow
import com.okanm.folio.ui.theme.tint

private val Zooms = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f, 3f)

/** Dikkat dağıtmayan, salt okunur belge okuyucu (tam ekran katman). */
@Composable
fun BoxScope.DocReader(visible: Boolean, doc: ImportedDoc?, onClose: () -> Unit, onImport: () -> Unit) {
    if (visible) BackHandler(onBack = onClose)
    AnimatedVisibility(visible && doc != null, Modifier.matchParentSize(), enter = fadeIn(tween(200)), exit = fadeOut(tween(150))) {
        val d = doc ?: return@AnimatedVisibility
        val c = Folio.colors
        Column(Modifier.fillMaxSize().background(c.bg).clickable(remember { MutableInteractionSource() }, null) {}) {
            Row(
                Modifier.fillMaxWidth().background(c.bg.copy(alpha = 0.92f))
                    .drawBehind { drawLine(c.line, Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx()) }
                    .windowInsetsPadding(WindowInsets.statusBars).padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(Modifier.height(36.dp).clip(CircleShape).pressable(onClose).padding(start = 4.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Lucide.ChevronLeft, size = 18.dp, strokeWidth = 1.75f, tint = c.ink)
                    Text("Geri", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFamily = FolioFonts.Sans, color = c.ink)
                }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(d.name, fontSize = 13.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold, fontFamily = FolioFonts.Sans, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${d.kind.label} · ${fmtSize(d.size)} · salt okunur", fontFamily = FolioFonts.Mono, fontSize = 10.5.sp, color = c.muted)
                }
                Row(
                    Modifier.height(36.dp).clip(CircleShape).background(c.accent.tint(10)).border(1.dp, c.accent.tint(35), CircleShape).pressable(onImport).padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Lucide.FilePlus2, size = 15.dp, strokeWidth = 1.75f, tint = c.accentInk)
                    Text(" Nota Aktar", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = FolioFonts.Sans, color = c.accentInk)
                }
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when {
                    d.slides != null -> SlidesView(d)
                    d.sheets != null -> SheetView(d)
                    d.image != null -> ImageView(d)
                    else -> PagedView(d)
                }
            }
        }
    }
}

/* ---------- Ortak kontroller ---------- */

@Composable
private fun BoxScope.ControlPill(content: @Composable () -> Unit) {
    val c = Folio.colors
    Row(
        Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.navigationBars).padding(bottom = 8.dp)
            .floatShadow(CircleShape, c).clip(CircleShape).background(c.surface.copy(alpha = 0.92f)).border(1.dp, c.line, CircleShape).padding(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) { content() }
}

@Composable
private fun RoundBtn(icon: LucideIcon, label: String, enabled: Boolean = true, onClick: () -> Unit) {
    val c = Folio.colors
    Box(Modifier.size(36.dp).clip(CircleShape).alpha(if (enabled) 1f else 0.3f).pressable(onClick, 0.92f, enabled = enabled), contentAlignment = Alignment.Center) {
        Icon(icon, size = 16.dp, strokeWidth = 1.75f, tint = c.ink, contentDescription = label)
    }
}

@Composable
private fun ZoomControls(zoom: Float, setZoom: (Float) -> Unit) {
    val c = Folio.colors
    val i = Zooms.indexOf(zoom)
    RoundBtn(Lucide.Minus, "Uzaklaştır", i > 0) { setZoom(Zooms[maxOf(0, i - 1)]) }
    Text(
        "${(zoom * 100).toInt()}%", Modifier.widthIn(min = 52.dp).clip(CircleShape).pressable({ setZoom(1f) }).padding(vertical = 8.dp),
        fontFamily = FolioFonts.Mono, fontSize = 12.sp, color = c.ink, textAlign = TextAlign.Center,
    )
    RoundBtn(Lucide.Plus, "Yakınlaştır", i < Zooms.lastIndex) { setZoom(Zooms[minOf(Zooms.lastIndex, i + 1)]) }
}

@Composable
private fun Divider() = Box(Modifier.width(1.dp).height(20.dp).background(Folio.colors.line))

/* ---------- PDF & Word: sayfalı kâğıt ---------- */

@Composable
private fun PagedView(doc: ImportedDoc) {
    val c = Folio.colors
    val pages = doc.pages.orEmpty()
    var zoom by remember { mutableFloatStateOf(1f) }
    val list = rememberLazyListState()
    // Görünür alanın üst %40'ına giren son sayfa (prototipteki kaydırma eşiği).
    val page by remember {
        derivedStateOf {
            val info = list.layoutInfo
            val limit = info.viewportStartOffset + (info.viewportEndOffset - info.viewportStartOffset) * 0.4f
            (info.visibleItemsInfo.lastOrNull { it.offset <= limit }?.index ?: 0) + 1
        }
    }
    Box(Modifier.fillMaxSize().background(c.sunken.copy(alpha = 0.6f))) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val vw = maxWidth
            val baseW = minOf(vw - 32.dp, 560.dp)
            val w = baseW * zoom
            Box(Modifier.fillMaxSize().horizontalScroll(rememberScrollState())) {
                LazyColumn(
                    Modifier.width(maxOf(vw, w + 32.dp)).fillMaxSize(),
                    state = list,
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(24.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 24.dp, bottom = 112.dp),
                ) {
                    itemsIndexed(pages) { i, p ->
                        val shape = RoundedCornerShape(3.dp)
                        Box(Modifier.width(w).clip(shape).background(c.surface).border(1.dp, c.line, shape)) {
                            val img by rememberNoteImage(p.image, maxSide = 2400)
                            if (p.image != null) {
                                img?.let { Image(it, "Sayfa ${i + 1}", Modifier.fillMaxWidth(), contentScale = ContentScale.FillWidth) }
                                    ?: Box(Modifier.fillMaxWidth().aspectRatio(1f / 1.414f))
                            } else {
                                // Genişliğe göre ölçeklenen yazı (prototipteki 3.5cqw).
                                val em = w.value * 0.035f
                                // En az A4 oranı; içerik sığmazsa sayfa uzar (taşma ve üst üste binme olmaz).
                                Box(Modifier.fillMaxWidth().heightIn(min = w * 1.414f)) {
                                    Column(Modifier.fillMaxWidth().padding(start = w * 0.09f, end = w * 0.09f, top = w * 0.10f, bottom = w * 0.12f)) {
                                        p.blocks.forEach { DocBlockView(it, word = doc.kind == DocKind.Doc, em = em) }
                                    }
                                    Text("— ${i + 1} —", Modifier.align(Alignment.BottomCenter).padding(bottom = w * 0.05f), fontFamily = FolioFonts.Mono, fontSize = (w.value * 0.022f).sp, color = c.muted)
                                }
                            }
                        }
                    }
                }
            }
        }
        ControlPill {
            Text("Sayfa $page / ${pages.size}", Modifier.padding(horizontal = 12.dp), fontFamily = FolioFonts.Mono, fontSize = 12.sp, color = c.ink)
            Divider()
            ZoomControls(zoom) { zoom = it }
        }
    }
}

/* ---------- Sunum ---------- */

@Composable
private fun SlidesView(doc: ImportedDoc) {
    val c = Folio.colors
    val slides = doc.slides.orEmpty()
    var i by remember { mutableIntStateOf(0) }
    val thumbs = rememberLazyListState()
    LaunchedEffect(i) { thumbs.animateScrollToItem(maxOf(0, i - 1)) }
    fun go(d: Int) { i = (i + d).coerceIn(0, maxOf(0, slides.lastIndex)) }
    Column(Modifier.fillMaxSize()) {
        var drag by remember { mutableFloatStateOf(0f) }
        Column(
            Modifier.weight(1f).fillMaxWidth().background(c.sunken.copy(alpha = 0.6f))
                .pointerInput(slides.size) {
                    detectHorizontalDragGestures(onDragStart = { drag = 0f }, onDragEnd = { if (kotlin.math.abs(drag) > 50 * density) go(if (drag < 0) 1 else -1) }) { _, dx -> drag += dx }
                }
                .verticalScroll(rememberScrollState()).padding(16.dp).padding(top = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            slides.getOrNull(i)?.let { sl ->
                Box(Modifier.widthIn(max = 720.dp)) { SlideCard(sl, i + 1, total = slides.size) }
                if (sl.tables.isNotEmpty() || sl.images.isNotEmpty()) {
                    Column(Modifier.padding(top = 16.dp).widthIn(max = 720.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.surface).border(1.dp, c.line, RoundedCornerShape(16.dp)).padding(horizontal = 16.dp, vertical = 8.dp)) {
                        sl.tables.forEach { DocBlockView(com.okanm.folio.docs.DocBlock.Table(it), word = false, em = 14f) }
                        sl.images.forEach { DocBlockView(com.okanm.folio.docs.DocBlock.Image(it), word = false, em = 14f) }
                    }
                }
                if (sl.notes.isNotEmpty()) {
                    Column(Modifier.padding(top = 16.dp).widthIn(max = 720.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.surface).border(1.dp, c.line, RoundedCornerShape(16.dp)).padding(16.dp)) {
                        Text("KONUŞMACI NOTLARI", fontFamily = FolioFonts.Mono, fontSize = 10.sp, color = c.muted)
                        sl.notes.forEach { n ->
                            Row(Modifier.padding(top = 6.dp)) {
                                Box(Modifier.padding(top = 9.dp).size(4.dp).clip(CircleShape).background(c.ink.copy(alpha = 0.5f)))
                                Text(n, Modifier.padding(start = 10.dp), fontSize = 14.sp, lineHeight = 21.sp, fontFamily = FolioFonts.Sans, color = c.ink)
                            }
                        }
                    }
                }
            }
        }
        Column(Modifier.fillMaxWidth().background(c.bg).drawBehind { drawLine(c.line, Offset.Zero, Offset(size.width, 0f), 1.dp.toPx()) }.windowInsetsPadding(WindowInsets.navigationBars)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                RoundBtn(Lucide.ChevronLeft, "Önceki slayt", i > 0) { go(-1) }
                Text("Slayt ${i + 1} / ${slides.size}", Modifier.weight(1f), fontFamily = FolioFonts.Mono, fontSize = 12.sp, color = c.ink, textAlign = TextAlign.Center)
                RoundBtn(Lucide.ChevronRight, "Sonraki slayt", i < slides.lastIndex) { go(1) }
            }
            LazyRow(state = thumbs, horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 12.dp)) {
                itemsIndexed(slides) { k, sl ->
                    val on = k == i
                    Box(
                        Modifier.width(112.dp).alpha(if (on) 1f else 0.7f).clip(RoundedCornerShape(12.dp)).background(if (on) c.accent.tint(10) else Color.Transparent)
                            .border(1.dp, if (on) c.accent else Color.Transparent, RoundedCornerShape(12.dp)).pressable({ i = k }, 0.97f).padding(2.dp),
                    ) { SlideCard(sl, k + 1) }
                }
            }
        }
    }
}

/* ---------- Tablo ---------- */

private val numeric = Regex("^[−\\-+%]?\\s?[\\d.,]+\\s?%?$")
private fun colName(i: Int): String {
    var s = ""
    var n = i + 1
    while (n > 0) { s = ('A' + (n - 1) % 26) + s; n = (n - 1) / 26 }
    return s
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun SheetView(doc: ImportedDoc) {
    val c = Folio.colors
    val sheets = doc.sheets.orEmpty()
    var si by remember { mutableIntStateOf(0) }
    val sheet = sheets.getOrNull(si)
    val rows = sheet?.rows.orEmpty()
    val width = maxOf(1, rows.maxOfOrNull { it.size } ?: 1)
    // Sütun genişliği içeriğe göre (karakter × 8dp, 64–240dp).
    val colW = (0 until width).map { ci -> (rows.maxOfOrNull { (it.getOrNull(ci) ?: "").length } ?: 0).times(8).plus(24).coerceIn(64, 240).dp }
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).fillMaxWidth().background(c.surface).horizontalScroll(rememberScrollState())) {
            LazyColumn(Modifier.fillMaxSize()) {
                // Sütun harfleri ve başlık satırı yukarıda sabit kalır.
                stickyHeader {
                    Column(Modifier.background(c.surface)) {
                        Row {
                            Cell("", 40.dp, header = true, gutter = true)
                            colW.forEachIndexed { ci, w -> Cell(colName(ci), w, header = true, gutter = true) }
                        }
                        rows.firstOrNull()?.let { r ->
                            Row {
                                Cell("1", 40.dp, gutter = true)
                                colW.forEachIndexed { ci, w -> Cell(r.getOrElse(ci) { "" }, w, bold = true) }
                            }
                        }
                    }
                }
                itemsIndexed(rows.drop(1)) { idx, r ->
                    val ri = idx + 1
                    val summary = sheet?.summaryFrom?.let { ri >= it } == true
                    Row(Modifier.background(if (summary) c.accent.tint(5) else if (ri % 2 == 0) c.bg else c.surface)) {
                        Cell("${ri + 1}", 40.dp, gutter = true)
                        colW.forEachIndexed { ci, w ->
                            val v = r.getOrElse(ci) { "" }
                            Cell(v, w, bold = summary, number = numeric.matches(v.trim()), topRule = summary && ri == sheet?.summaryFrom)
                        }
                    }
                }
            }
        }
        LazyRow(
            Modifier.fillMaxWidth().background(c.bg).drawBehind { drawLine(c.line, Offset.Zero, Offset(size.width, 0f), 1.dp.toPx()) }.windowInsetsPadding(WindowInsets.navigationBars),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        ) {
            itemsIndexed(sheets) { k, sh ->
                val on = k == si
                Text(
                    sh.name, Modifier.height(32.dp).clip(RoundedCornerShape(10.dp)).background(if (on) c.surface else Color.Transparent)
                        .border(1.dp, if (on) c.line else Color.Transparent, RoundedCornerShape(10.dp)).pressable({ si = k }, 0.97f).padding(horizontal = 12.dp, vertical = 7.dp),
                    fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, fontFamily = FolioFonts.Sans, color = if (on) c.ink else c.muted,
                )
            }
        }
    }
}

@Composable
private fun Cell(text: String, w: androidx.compose.ui.unit.Dp, header: Boolean = false, gutter: Boolean = false, bold: Boolean = false, number: Boolean = false, topRule: Boolean = false) {
    val c = Folio.colors
    Box(
        Modifier.width(w).height(if (header) 28.dp else 36.dp).background(if (gutter) c.sunken else Color.Transparent)
            .drawBehind {
                drawLine(c.line, Offset(size.width, 0f), Offset(size.width, size.height), 1.dp.toPx())
                drawLine(c.line, Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx())
                if (topRule) drawLine(c.ink.copy(alpha = 0.25f), Offset.Zero, Offset(size.width, 0f), 2.dp.toPx())
            }
            .padding(horizontal = 12.dp),
        contentAlignment = if (gutter) Alignment.Center else if (number) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Text(
            text, maxLines = 1, overflow = TextOverflow.Ellipsis,
            fontFamily = if (gutter || number) FolioFonts.Mono else FolioFonts.Sans,
            fontSize = if (gutter) 10.5.sp else if (number) 12.5.sp else 13.sp,
            fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal,
            color = if (gutter) c.muted else c.ink,
        )
    }
}

/* ---------- Görsel ---------- */

@Composable
private fun ImageView(doc: ImportedDoc) {
    val c = Folio.colors
    val info = doc.image ?: return
    var zoom by remember { mutableFloatStateOf(1f) }
    val img by rememberNoteImage(info.src, maxSide = 3000)
    Box(Modifier.fillMaxSize().background(c.sunken.copy(alpha = 0.6f))) {
        BoxWithConstraints(
            Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures(onDoubleTap = { zoom = if (zoom == 1f) 2f else 1f }) },
        ) {
            val w = (maxWidth - 32.dp) * zoom
            Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).horizontalScroll(rememberScrollState()).padding(16.dp).padding(bottom = 96.dp), contentAlignment = Alignment.Center) {
                img?.let { Image(it, doc.name, Modifier.width(w).clip(RoundedCornerShape(6.dp)).border(1.dp, c.line, RoundedCornerShape(6.dp)), contentScale = ContentScale.FillWidth) }
            }
        }
        ControlPill {
            Text("${info.w}×${info.h}", Modifier.padding(horizontal = 12.dp), fontFamily = FolioFonts.Mono, fontSize = 11.sp, color = c.muted)
            Divider()
            ZoomControls(zoom) { zoom = it }
            RoundBtn(Lucide.Maximize2, "Sığdır") { zoom = 1f }
        }
    }
}
