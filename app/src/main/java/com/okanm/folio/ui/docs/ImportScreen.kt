package com.okanm.folio.ui.docs

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import com.okanm.folio.ui.components.rise
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.okanm.folio.docs.FormatList
import com.okanm.folio.docs.ImportedDoc
import com.okanm.folio.docs.baseName
import com.okanm.folio.docs.docCount
import com.okanm.folio.docs.docToNote
import com.okanm.folio.docs.fmtSize
import com.okanm.folio.docs.kindFromExt
import com.okanm.folio.domain.model.BlockType
import com.okanm.folio.domain.model.Paper
import com.okanm.folio.ui.components.Eyebrow
import com.okanm.folio.ui.components.FolioIconButton
import com.okanm.folio.ui.components.FolioSheet
import com.okanm.folio.ui.components.Hairline
import com.okanm.folio.ui.components.NotebookCover
import com.okanm.folio.ui.components.OutlineButton
import com.okanm.folio.ui.components.ThemeToggle
import com.okanm.folio.ui.components.pressable
import com.okanm.folio.ui.icons.Icon
import com.okanm.folio.ui.icons.Lucide
import com.okanm.folio.ui.icons.LucideIcon
import com.okanm.folio.ui.shell.LocalShell
import com.okanm.folio.ui.shell.ShellState
import com.okanm.folio.ui.theme.Folio
import com.okanm.folio.ui.theme.FolioFonts
import com.okanm.folio.ui.theme.forField
import com.okanm.folio.ui.theme.paper
import com.okanm.folio.ui.theme.tint
import com.okanm.folio.ui.util.hhmm
import java.time.ZoneId

/** Sistem dosya seçicisinde gösterilecek türler. */
val DocMimes = arrayOf(
    "application/pdf",
    "application/vnd.openxmlformats-officedocument.presentationml.presentation",
    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
    "application/vnd.ms-word.document.macroEnabled.12", "application/vnd.ms-powerpoint.presentation.macroEnabled.12",
    "application/vnd.openxmlformats-officedocument.presentationml.slideshow", "application/vnd.ms-excel.sheet.macroEnabled.12",
    "application/msword", "application/vnd.ms-powerpoint", "application/vnd.ms-excel",
    "text/csv", "text/comma-separated-values", "text/tab-separated-values", "application/x-iwork-keynote-sffkey", "application/octet-stream",
    "image/*",
)

@Composable
fun ImportScreen(vm: ImportViewModel = hiltViewModel()) {
    val c = Folio.colors
    val shell = LocalShell.current
    val busy by vm.busy.collectAsStateWithLifecycle()
    val lib by vm.library.collectAsStateWithLifecycle()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.openFile(uri) { shell.notify(it) }
    }
    // Hızlı Ekle → Belge ile gelen dosya ya da örnek.
    LaunchedEffect(shell.incomingDoc, shell.incomingSample) {
        shell.incomingDoc?.let { vm.openFile(it) { r -> shell.notify(r) } }
        shell.incomingSample?.let { vm.openSample(it) }
        shell.incomingDoc = null
        shell.incomingSample = null
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).windowInsetsPadding(WindowInsets.statusBars).padding(bottom = 140.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 8.dp, bottom = 20.dp).rise(0), verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Eyebrow("PDF · Sunum · Word · Tablo · Görsel")
                Text("Belge İçe Aktar", Modifier.padding(top = 4.dp), style = Folio.type.title.copy(fontSize = 32.sp), color = c.ink)
                Text("Bir belgeyi okuyucuda aç ya da düzenlenebilir bir nota dönüştür.", Modifier.padding(top = 4.dp), fontSize = 14.sp, lineHeight = 20.sp, fontFamily = FolioFonts.Sans, color = c.muted)
            }
            ThemeToggle()
        }

        /* ---------- Dosya seçme alanı ---------- */
        val shape = RoundedCornerShape(22.dp)
        Column(
            Modifier
                .rise(1, distance = 26)
                .padding(horizontal = 16.dp)
                .fillMaxWidth()
                .clip(shape)
                .background(c.surface)
                .paper(Paper.Dotted, c)
                .drawBehind {
                    drawRoundRect(
                        c.ink.copy(alpha = 0.2f), cornerRadius = CornerRadius(22.dp.toPx()),
                        style = Stroke(1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx()))),
                    )
                }
                .pressable({ if (busy == null) picker.launch(DocMimes) }, 0.99f)
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.size(56.dp).clip(RoundedCornerShape(18.dp)).background(c.accent.tint(10)).border(1.dp, c.accent.tint(25), RoundedCornerShape(18.dp)), contentAlignment = Alignment.Center) {
                if (busy != null) {
                    val rot = rememberInfiniteTransition(label = "spin").animateFloat(0f, 360f, infiniteRepeatable(tween(900)), label = "r")
                    Icon(Lucide.LoaderCircle, Modifier.graphicsLayer { rotationZ = rot.value }, size = 24.dp, strokeWidth = 1.75f, tint = c.accentInk)
                } else {
                    Icon(Lucide.FileUp, size = 24.dp, strokeWidth = 1.75f, tint = c.accentInk)
                }
            }
            Text(if (busy != null) "Çözümleniyor…" else "Dosya seç", Modifier.padding(top = 16.dp), fontFamily = FolioFonts.Serif, fontWeight = FontWeight.Medium, fontSize = 20.sp, color = c.ink)
            Text(
                busy ?: "Metin, formül, grafik ve tablolar korunarak aktarılır.", Modifier.padding(top = 4.dp).widthIn(max = 260.dp),
                fontSize = 13.sp, fontFamily = FolioFonts.Sans, color = c.muted, maxLines = 2, overflow = TextOverflow.Ellipsis,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            FlowRow(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                FormatList.forEach {
                    Text(it, Modifier.clip(RoundedCornerShape(6.dp)).background(c.bg).border(1.dp, c.line, RoundedCornerShape(6.dp)).padding(horizontal = 6.dp, vertical = 2.dp), fontFamily = FolioFonts.Mono, fontSize = 10.5.sp, color = c.muted)
                }
            }
            Row(Modifier.padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Lucide.Lock, size = 11.dp, tint = c.muted)
                Text(" Dosyalar cihazında işlenir, hiçbir yere yüklenmez.", fontSize = 11.5.sp, fontFamily = FolioFonts.Sans, color = c.muted)
            }
        }

        /* ---------- Örnekler ---------- */
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 32.dp, bottom = 12.dp), verticalAlignment = Alignment.Bottom) {
            Text("Örnek Dosyalarla Dene", Modifier.weight(1f), fontFamily = FolioFonts.Serif, fontWeight = FontWeight.Medium, fontSize = 19.sp, color = c.ink)
            Text("tek dokunuş", style = Folio.type.mono, color = c.muted)
        }
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            vm.samples.forEachIndexed { i, d -> Box(Modifier.rise(2 + i)) { SampleRow(d) { vm.open(d) } } }
        }

        /* ---------- Son aktarılanlar ---------- */
        if (lib.recent.isNotEmpty()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 32.dp, bottom = 12.dp), verticalAlignment = Alignment.Bottom) {
                Text("Son Aktarılanlar", Modifier.weight(1f), fontFamily = FolioFonts.Serif, fontWeight = FontWeight.Medium, fontSize = 19.sp, color = c.ink)
                Text("${lib.recent.size}", style = Folio.type.mono, color = c.muted)
            }
            Column(Modifier.padding(horizontal = 16.dp).fillMaxWidth().rise(5).clip(RoundedCornerShape(16.dp)).background(c.surface).border(1.dp, c.line, RoundedCornerShape(16.dp))) {
                lib.recent.forEachIndexed { i, r ->
                    if (i > 0) Hairline()
                    val nb = lib.notebooks.firstOrNull { it.id == r.notebookId }
                    val exists = lib.notes.any { it.id == r.noteId }
                    val t = r.at.atZone(ZoneId.systemDefault())
                    Row(
                        Modifier.fillMaxWidth().pressable({ if (exists) shell.openNote(r.noteId) }, 0.99f, enabled = exists).padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FileBadge(kindFromExt(r.ext), r.ext, 36.dp)
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Text(r.name, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, fontFamily = FolioFonts.Sans, color = if (exists) c.ink else c.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "→ ${nb?.title ?: "Silinmiş defter"} · ${r.blocks} blok · ${hhmm(t.hour * 60 + t.minute)}",
                                fontFamily = FolioFonts.Mono, fontSize = 10.5.sp, color = c.muted, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Icon(Lucide.ArrowUpRight, size = 15.dp, tint = c.muted)
                    }
                }
            }
        }
    }
}

/* ------------------------------------------------------------------
   Katmanlar — alt gezinmenin üstünde görünsün diye kabuk çizer.
   ------------------------------------------------------------------ */

@Composable
fun BoxScope.ImportOverlays(shell: ShellState, vm: ImportViewModel = hiltViewModel()) {
    val doc by vm.doc.collectAsStateWithLifecycle()
    val step by vm.step.collectAsStateWithLifecycle()
    var lastDoc by remember { mutableStateOf<ImportedDoc?>(null) }
    if (doc != null) lastDoc = doc
    val d = lastDoc

    FolioSheet(step == ImportStep.Choose && doc != null, vm::close, "Belge seçenekleri") {
        if (d != null) ChooserContent(d, onClose = vm::close, onRead = { vm.step.value = ImportStep.Read }, onImport = { vm.step.value = ImportStep.Import })
    }
    DocReader(
        visible = step == ImportStep.Read && doc != null, doc = d,
        onClose = vm::close, onImport = { vm.step.value = ImportStep.Import },
    )
    FolioSheet(step == ImportStep.Import && doc != null, vm::close, "Nota ekle", full = true) {
        if (d != null) {
            ImportContent(d, vm, onClose = vm::close) { noteId, blocks ->
                shell.openNote(noteId)
                shell.notify("Belge nota aktarıldı · $blocks blok")
            }
        }
    }
}

@Composable
private fun ChooserContent(doc: ImportedDoc, onClose: () -> Unit, onRead: () -> Unit, onImport: () -> Unit) {
    val c = Folio.colors
    val stats = remember(doc) { docToNote(doc).stats }
    val facts = listOfNotNull(
        stats.text.takeIf { it > 0 }?.let { "$it metin" }, stats.formula.takeIf { it > 0 }?.let { "$it formül" },
        stats.visual.takeIf { it > 0 }?.let { "$it görsel" }, stats.table.takeIf { it > 0 }?.let { "$it tablo" },
        stats.slide.takeIf { it > 0 }?.let { "$it slayt" },
    )
    Column(Modifier.verticalScroll(rememberScrollState()).windowInsetsPadding(WindowInsets.navigationBars).padding(horizontal = 20.dp).padding(top = 12.dp, bottom = 16.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            FileBadge(doc.kind, doc.ext, 52.dp)
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(doc.name, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, fontFamily = FolioFonts.Sans, color = c.ink)
                Text(
                    "${doc.kind.label} · ${docCount(doc)} · ${fmtSize(doc.size)}" + (doc.modified?.let { " · $it" } ?: ""),
                    Modifier.padding(top = 4.dp), style = Folio.type.mono, color = c.muted,
                )
            }
            FolioIconButton(Lucide.X, "Kapat", onClose, size = 36.dp)
        }
        doc.remark?.let {
            Text(it, Modifier.padding(top = 12.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(c.ochre.tint(10)).border(1.dp, c.ochre.tint(25), RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 8.dp), fontSize = 12.5.sp, fontFamily = FolioFonts.Sans, color = c.amberInk)
        }
        Text("Bu belgeyle ne yapmak istersin?", Modifier.padding(top = 24.dp, bottom = 8.dp), fontSize = 13.sp, fontWeight = FontWeight.Medium, fontFamily = FolioFonts.Sans, color = c.muted)
        ChoiceCard(Lucide.Eye, "Sadece Görüntüle", "Defterlerine dokunmadan, dikkat dağıtmayan okuyucuda aç.", primary = false, onClick = onRead)
        Spacer(Modifier.height(8.dp))
        ChoiceCard(
            Lucide.FilePlus2, "Nota Ekle (Uyumlu Aktar)",
            "Metin, formül, grafik ve tabloları düzenlenebilir bir nota dönüştür; üzerine kalemle çiz.",
            primary = true, facts = facts.joinToString(" · ").ifEmpty { null }, onClick = onImport,
        )
    }
}

@Composable
private fun ChoiceCard(icon: LucideIcon, title: String, desc: String, primary: Boolean, facts: String? = null, onClick: () -> Unit) {
    val c = Folio.colors
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(if (primary) c.accent.tint(5) else c.bg)
            .border(1.dp, if (primary) c.accent.tint(40) else c.line, shape).pressable(onClick, 0.99f).padding(16.dp),
    ) {
        Box(
            Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(if (primary) c.accent else c.slate.tint(10)).then(if (primary) Modifier else Modifier.border(1.dp, c.slate.tint(25), RoundedCornerShape(12.dp))),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, size = 19.dp, strokeWidth = 1.75f, tint = if (primary) c.onAccent else c.slateInk) }
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(title, fontFamily = FolioFonts.Serif, fontWeight = FontWeight.Medium, fontSize = 18.sp, lineHeight = 24.sp, color = c.ink)
            Text(desc, Modifier.padding(top = 2.dp), fontSize = 13.sp, lineHeight = 18.sp, fontFamily = FolioFonts.Sans, color = c.muted)
            facts?.let { Text(it, Modifier.padding(top = 8.dp), fontFamily = FolioFonts.Mono, fontSize = 10.5.sp, color = c.accentInk) }
        }
    }
}

private val TypeLabel = mapOf(
    BlockType.H2 to "Başlık", BlockType.P to "Metin", BlockType.Bullet to "Madde", BlockType.Callout to "Not kutusu",
    BlockType.Formula to "Formül", BlockType.Figure to "Grafik", BlockType.Image to "Görsel", BlockType.Table to "Tablo", BlockType.Slide to "Slayt",
)

@Composable
private fun androidx.compose.foundation.layout.ColumnScope.ImportContent(doc: ImportedDoc, vm: ImportViewModel, onClose: () -> Unit, onDone: (String, Int) -> Unit) {
    val c = Folio.colors
    val lib by vm.library.collectAsStateWithLifecycle()
    var opts by remember(doc) { mutableStateOf(com.okanm.folio.docs.ImportOptions()) }
    val preview = remember(doc, opts) { docToNote(doc, opts) }
    val hasPageImages = doc.pages?.any { it.image != null } == true
    val hasImages = doc.pages?.any { p -> p.blocks.any { it is com.okanm.folio.docs.DocBlock.Image } } == true ||
        doc.slides?.any { it.image != null || it.images.isNotEmpty() } == true
    val hasNotes = doc.slides?.any { s -> s.notes.any { it.isNotBlank() } } == true
    var target by remember(doc) { mutableStateOf<String?>(lib.activeNotebookId ?: lib.notebooks.firstOrNull()?.id) }
    var isNew by remember(doc) { mutableStateOf(lib.notebooks.isEmpty()) }
    var newName by remember(doc) { mutableStateOf(baseName(doc.name).take(16)) }
    val stats = preview.stats
    val font = Folio.contentFont

    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.Top) {
        Column(Modifier.weight(1f)) {
            Text("Nota Ekle", fontFamily = FolioFonts.Serif, fontWeight = FontWeight.Medium, fontSize = 24.sp, lineHeight = 32.sp, color = c.ink)
            Text(doc.name, style = Folio.type.mono, color = c.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        FolioIconButton(Lucide.X, "Kapat", onClose, size = 36.dp)
    }
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp)) {
        Label("Hedef defter")
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            lib.notebooks.forEach { n ->
                val on = !isNew && target == n.id
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(if (on) c.accent.tint(10) else c.bg)
                        .border(1.dp, if (on) c.accent else c.line, RoundedCornerShape(14.dp))
                        .pressable({ target = n.id; isNew = false }, 0.99f).padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    NotebookCover(n.cover, Modifier.width(28.dp), compact = true)
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text(n.title.ifBlank { "Adsız" }, fontFamily = FolioFonts.Serif, fontStyle = FontStyle.Italic, fontWeight = FontWeight.Medium, fontSize = 16.sp, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${lib.notes.count { it.notebookId == n.id }} not", fontFamily = FolioFonts.Mono, fontSize = 10.5.sp, color = c.muted)
                    }
                    if (on) Icon(Lucide.Check, size = 16.dp, strokeWidth = 2.5f, tint = c.accentInk)
                }
            }
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(if (isNew) c.accent.tint(10) else c.bg)
                    .drawBehind {
                        drawRoundRect(
                            if (isNew) c.accent else c.ink.copy(alpha = 0.2f), cornerRadius = CornerRadius(14.dp.toPx()),
                            style = Stroke(1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))),
                        )
                    }
                    .pressable({ isNew = true }, 0.99f).padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(28.dp, 37.dp).clip(RoundedCornerShape(4.dp)).border(1.dp, c.ink.copy(alpha = 0.25f), RoundedCornerShape(4.dp)), contentAlignment = Alignment.Center) {
                    Icon(Lucide.Plus, size = 14.dp, tint = c.muted)
                }
                Text("Yeni Defter Oluştur", Modifier.weight(1f).padding(horizontal = 12.dp), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFamily = FolioFonts.Sans, color = c.ink)
                if (isNew) Icon(Lucide.Check, size = 16.dp, strokeWidth = 2.5f, tint = c.accentInk)
            }
            if (isNew) {
                BasicTextField(
                    newName, { newName = it.take(16) },
                    Modifier.fillMaxWidth().height(44.dp).clip(RoundedCornerShape(12.dp)).background(c.bg).border(1.dp, c.line, RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 10.dp),
                    textStyle = TextStyle(fontFamily = FolioFonts.Serif, fontStyle = FontStyle.Italic, fontSize = 17.sp, color = c.ink).forField(),
                    singleLine = true, cursorBrush = SolidColor(c.accent),
                )
            }
        }

        if (hasPageImages || hasImages || hasNotes) {
            Label("Aktarılacaklar", top = 24)
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.bg).border(1.dp, c.line, RoundedCornerShape(16.dp)),
            ) {
                if (hasPageImages) {
                    Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                        Text("Sayfa görüntüleri", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFamily = FolioFonts.Sans, color = c.ink)
                        Text(
                            when (opts.pageImages) {
                                com.okanm.folio.docs.PageImages.Auto -> "Yalnızca taranmış ya da çoğunlukla görsel olan sayfalar"
                                com.okanm.folio.docs.PageImages.All -> "Her sayfanın özgün görünümü metnin yanına eklenir"
                                com.okanm.folio.docs.PageImages.None -> "Yalnızca metin, tablo ve şekiller aktarılır"
                            },
                            Modifier.padding(top = 2.dp), fontSize = 12.5.sp, fontFamily = FolioFonts.Sans, color = c.muted,
                        )
                        Row(Modifier.padding(top = 10.dp).fillMaxWidth().clip(CircleShape).background(c.sunken.copy(alpha = 0.6f)).padding(3.dp)) {
                            com.okanm.folio.docs.PageImages.entries.forEach { m ->
                                val on = opts.pageImages == m
                                Text(
                                    m.label,
                                    Modifier.weight(1f).clip(CircleShape).background(if (on) c.surface else androidx.compose.ui.graphics.Color.Transparent)
                                        .pressable({ opts = opts.copy(pageImages = m) }, 0.97f).padding(vertical = 7.dp),
                                    fontSize = 13.sp, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium, fontFamily = FolioFonts.Sans,
                                    color = if (on) c.ink else c.muted, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                )
                            }
                        }
                    }
                }
                if (hasImages) {
                    if (hasPageImages) Hairline()
                    OptionSwitch("Görseller ve şekiller", "Belgedeki resimler, grafikler, diyagramlar", opts.images) { opts = opts.copy(images = it) }
                }
                if (hasNotes) {
                    if (hasPageImages || hasImages) Hairline()
                    OptionSwitch("Konuşmacı notları", "Her slaytın altına madde olarak", opts.notes) { opts = opts.copy(notes = it) }
                }
            }
        }

        Label("Korunacaklar", top = 24)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            KeepBadge(Lucide.Sigma, "Metin & Formüller Korunur", stats.text + stats.formula > 0)
            KeepBadge(Lucide.Image, "Grafik & Görseller Korunur", stats.visual + stats.slide > 0)
            KeepBadge(Lucide.Table2, "Tablolar Uyumlu Aktarılır", stats.table > 0)
        }

        Label("Önizleme", top = 24)
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.bg).paper(Paper.Dotted, c).border(1.dp, c.line, RoundedCornerShape(16.dp))) {
            Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 12.dp)) {
                Text(preview.title, fontFamily = FolioFonts.Serif, fontWeight = FontWeight.Medium, fontSize = 19.sp, lineHeight = 24.sp, color = c.ink)
                Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    preview.blocks.take(6).forEach { b ->
                        val structured = b.type in setOf(BlockType.Formula, BlockType.Figure, BlockType.Image, BlockType.Table, BlockType.Slide)
                        Row(verticalAlignment = Alignment.Top) {
                            Text(
                                (TypeLabel[b.type] ?: "").uppercase(java.util.Locale.forLanguageTag("tr")),
                                Modifier.padding(top = 2.dp).width(72.dp).clip(RoundedCornerShape(6.dp)).background(if (structured) c.accent.tint(10) else c.bg)
                                    .border(1.dp, if (structured) c.accent.tint(30) else c.line, RoundedCornerShape(6.dp)).padding(horizontal = 4.dp, vertical = 1.dp),
                                fontFamily = FolioFonts.Mono, fontSize = 9.5.sp, color = if (structured) c.accentInk else c.muted, maxLines = 1,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            )
                            Text(
                                b.text.ifEmpty { b.caption.orEmpty() }.ifEmpty { "—" }, Modifier.weight(1f).padding(start = 10.dp),
                                style = Folio.type.noteBody.copy(fontSize = Folio.type.noteBody.fontSize * (14f / 16f), lineHeight = 20.sp),
                                color = c.ink.copy(alpha = 0.85f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (preview.blocks.size > 6) Text("+ ${preview.blocks.size - 6} blok daha", fontFamily = FolioFonts.Mono, fontSize = 10.5.sp, color = c.muted)
                }
            }
            Hairline()
            Row(Modifier.fillMaxWidth().background(c.surface.copy(alpha = 0.8f)).padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Metinler aktif yazı tipinle: ", fontSize = 12.sp, fontFamily = FolioFonts.Sans, color = c.muted)
                Text(font.label, Modifier.weight(1f), fontFamily = font.family, fontSize = (13 * font.scale).sp, color = c.ink, maxLines = 1)
                Text("${preview.blocks.size} blok", fontFamily = FolioFonts.Mono, fontSize = 10.5.sp, color = c.muted)
            }
        }
    }
    Hairline()
    Row(
        Modifier.fillMaxWidth().background(c.surface).windowInsetsPadding(WindowInsets.navigationBars).padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlineButton("Vazgeç", onClose)
        Row(
            Modifier.weight(1f).height(48.dp).clip(CircleShape).background(c.accent).pressable({
                vm.importTo(if (isNew) null else target, newName, opts, onDone)
            }, 0.98f),
            horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Lucide.FilePlus2, size = 17.dp, strokeWidth = 1.75f, tint = c.onAccent)
            Text("  Nota Ekle", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, fontFamily = FolioFonts.Sans, color = c.onAccent)
        }
    }
}

@Composable
private fun OptionSwitch(title: String, desc: String, on: Boolean, onChange: (Boolean) -> Unit) {
    val c = Folio.colors
    Row(Modifier.fillMaxWidth().pressable({ onChange(!on) }, 0.99f).padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFamily = FolioFonts.Sans, color = c.ink)
            Text(desc, Modifier.padding(top = 2.dp), fontSize = 12.5.sp, fontFamily = FolioFonts.Sans, color = c.muted)
        }
        com.okanm.folio.ui.components.FolioSwitch(on, onChange, title)
    }
}

@Composable
private fun Label(text: String, top: Int = 8) {
    Text(text, Modifier.padding(top = top.dp, bottom = 8.dp), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = FolioFonts.Sans, color = Folio.colors.muted)
}

@Composable
private fun KeepBadge(icon: LucideIcon, label: String, on: Boolean) {
    val c = Folio.colors
    Row(
        Modifier.clip(CircleShape).background(if (on) c.sage.tint(10) else c.sage.tint(0)).border(1.dp, if (on) c.sage.tint(30) else c.line, CircleShape).padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(if (on) Lucide.Check else icon, size = 12.dp, strokeWidth = if (on) 2.5f else 1.75f, tint = if (on) c.sageInk else c.muted.copy(alpha = 0.7f))
        Text(" $label", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = FolioFonts.Sans, color = if (on) c.sageInk else c.muted.copy(alpha = 0.7f))
    }
}
