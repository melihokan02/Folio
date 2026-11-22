package com.okanm.folio.ui.screens.notebooks

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.okanm.folio.data.newId
import com.okanm.folio.domain.model.BlockType
import com.okanm.folio.domain.model.InkColor
import com.okanm.folio.domain.model.Note
import com.okanm.folio.domain.model.NoteBlock
import com.okanm.folio.domain.model.Paper
import com.okanm.folio.domain.model.Stroke as InkStroke
import com.okanm.folio.ui.components.ConfirmDialog
import com.okanm.folio.ui.components.Eyebrow
import com.okanm.folio.ui.components.FolioIconButton
import com.okanm.folio.ui.components.LocalAppActions
import com.okanm.folio.ui.components.MindMap
import com.okanm.folio.ui.components.pressable
import com.okanm.folio.ui.components.rememberNoteImage
import com.okanm.folio.ui.icons.Icon
import com.okanm.folio.ui.icons.Lucide
import com.okanm.folio.ui.icons.LucideIcon
import com.okanm.folio.ui.shell.LocalShell
import com.okanm.folio.ui.theme.ContentFont
import com.okanm.folio.ui.theme.Folio
import com.okanm.folio.ui.theme.FolioColors
import com.okanm.folio.ui.theme.FolioFonts
import com.okanm.folio.ui.theme.forField
import com.okanm.folio.ui.theme.paper
import com.okanm.folio.ui.theme.tint
import com.okanm.folio.ui.util.noteStamp
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import java.time.ZoneId

/* ------------------------------------------------------------------
   Not düzenleyici — prototipteki CanvasScreen karşılığı.
   Not bir kez yüklenir ve yerel taslakta düzenlenir; değişiklikler
   400 ms sonra (ve ekrandan çıkarken) kaydedilir. Böylece yazarken
   veritabanı gidiş-dönüşü imleci oynatmaz.
   ------------------------------------------------------------------ */

private val TextTypes = setOf(BlockType.H2, BlockType.P, BlockType.Bullet, BlockType.Callout, BlockType.Formula)

@Stable
private class NoteDraft(val base: Note) {
    var title by mutableStateOf(base.title)
    var paper by mutableStateOf(base.paper)
    val blocks = mutableStateListOf(*base.blocks.toTypedArray())
    val strokes = mutableStateListOf(*base.strokes.toTypedArray())

    fun snapshot(): Note = base.copy(title = title, paper = paper, blocks = blocks.toList(), strokes = strokes.toList())
}

@OptIn(FlowPreview::class)
@Composable
fun NoteEditor(noteId: String, vm: NotebooksViewModel, onClose: () -> Unit) {
    var draft by remember(noteId) { mutableStateOf<NoteDraft?>(null) }
    LaunchedEffect(noteId) {
        val n = vm.note(noteId).first()
        if (n == null) onClose() else draft = NoteDraft(n)
    }
    val d = draft ?: return
    val notebook = vm.state.collectAsStateWithLifecycle().value.notebook(d.base.notebookId)

    // Otomatik kayıt: son değişiklikten 400 ms sonra; çıkarken de son hali yaz.
    LaunchedEffect(d) {
        snapshotFlow { d.snapshot() }.drop(1).debounce(400).collect { vm.saveNote(it) }
    }
    val latest by rememberUpdatedState(d)
    DisposableEffect(d) { onDispose { vm.saveNote(latest.snapshot()) } }

    Editor(d, notebook?.title ?: "Defter", vm, onClose)
}

@Composable
private fun Editor(d: NoteDraft, notebookTitle: String, vm: NotebooksViewModel, onClose: () -> Unit) {
    val c = Folio.colors
    val shell = LocalShell.current
    var tool by rememberSaveable { mutableStateOf(EditorTool.Text) }
    var color by rememberSaveable { mutableStateOf(InkColor.Accent) }
    var cleared by remember { mutableStateOf<List<InkStroke>?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    val focus = remember { HashMap<String, FocusRequester>() }
    var pendingFocus by remember { mutableStateOf<String?>(null) }
    var lastFocused by remember { mutableStateOf<String?>(null) }
    fun fr(id: String) = focus.getOrPut(id) { FocusRequester() }

    LaunchedEffect(pendingFocus) {
        val id = pendingFocus ?: return@LaunchedEffect
        delay(16) // yeni blok çizilsin
        runCatching { fr(id).requestFocus() }
        pendingFocus = null
    }

    fun indexOf(id: String) = d.blocks.indexOfFirst { it.id == id }
    fun insertAfter(afterId: String?, block: NoteBlock) {
        val i = afterId?.let(::indexOf) ?: (d.blocks.size - 1)
        d.blocks.add(i + 1, block)
        pendingFocus = block.id
    }
    fun removeBlock(id: String) {
        val i = indexOf(id)
        val prev = d.blocks.subList(0, i.coerceAtLeast(0)).lastOrNull { it.type in TextTypes }
        d.blocks.removeAt(i)
        prev?.let { pendingFocus = it.id }
    }
    fun addBlock(type: BlockType, tone: String? = null, label: String? = null) {
        val anchor = lastFocused?.takeIf { indexOf(it) >= 0 }
        insertAfter(anchor, NoteBlock(newId(), type, "", tone, label))
    }

    /** Metin değişimi: satır sonu yeni blok açar (not kutusu hariç). */
    fun onText(b: NoteBlock, value: String) {
        val i = indexOf(b.id)
        if (i < 0) return
        val nl = value.indexOf('\n')
        if (nl >= 0 && b.type != BlockType.Callout && b.type != BlockType.Formula) {
            val before = value.substring(0, nl)
            val after = value.substring(nl + 1).replace("\n", " ")
            if (b.type == BlockType.Bullet && before.isEmpty() && b.text.isEmpty()) {
                d.blocks[i] = b.copy(type = BlockType.P, text = after) // boş maddede Enter → paragrafa dön
            } else {
                d.blocks[i] = b.copy(text = before)
                insertAfter(b.id, NoteBlock(newId(), if (b.type == BlockType.Bullet) BlockType.Bullet else BlockType.P, after))
            }
        } else {
            d.blocks[i] = b.copy(text = value)
        }
    }

    fun undo() {
        if (d.strokes.isNotEmpty()) {
            d.strokes.removeAt(d.strokes.lastIndex)
        } else {
            cleared?.let {
                d.strokes.addAll(it)
                cleared = null
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            TopBar(
                d, notebookTitle,
                onBack = onClose,
                onUndo = ::undo,
                onClear = {
                    if (d.strokes.isNotEmpty()) {
                        cleared = d.strokes.toList()
                        d.strokes.clear()
                        shell.notify("Çizimler temizlendi · Geri Al ile geri getir")
                    }
                },
                onDelete = { confirmDelete = true },
            )

            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                val minH = maxHeight
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).windowInsetsPadding(WindowInsets.ime)) {
                    Box(Modifier.fillMaxWidth().heightIn(min = minH).paper(d.paper, c)) {
                        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(top = 24.dp, bottom = 220.dp)) {
                            Eyebrow("$notebookTitle · ${noteStamp(d.base.createdAt.atZone(ZoneId.systemDefault()).toLocalDateTime())}")
                            Field(
                                d.title, { d.title = it.replace("\n", " ") },
                                style = TextStyle(fontFamily = FolioFonts.Serif, fontWeight = FontWeight.Medium, fontSize = 30.sp, lineHeight = 36.sp, letterSpacing = (-0.015).em, color = c.ink),
                                placeholder = "Başlık",
                                modifier = Modifier.padding(top = 8.dp),
                            )
                            Column(Modifier.padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                var h2n = 0
                                d.blocks.toList().forEach { b ->
                                    val common = Modifier
                                        .focusRequester(fr(b.id))
                                        .onFocusChanged { if (it.isFocused) lastFocused = b.id }
                                        .onPreviewKeyEvent { e ->
                                            if (e.type == KeyEventType.KeyDown && e.key == Key.Backspace && b.text.isEmpty() && d.blocks.size > 1 && b.type in TextTypes) {
                                                removeBlock(b.id)
                                                true
                                            } else {
                                                false
                                            }
                                        }
                                    if (b.type == BlockType.H2) h2n++
                                    Block(b, h2n, common, onText = { onText(b, it) }, onPatch = { p -> indexOf(b.id).takeIf { it >= 0 }?.let { d.blocks[it] = p } })
                                }
                            }
                            if (tool == EditorTool.Text) {
                                FlowRow(Modifier.padding(top = 24.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    AddChip(Lucide.Heading2, "Başlık") { addBlock(BlockType.H2) }
                                    AddChip(Lucide.List, "Madde") { addBlock(BlockType.Bullet) }
                                    AddChip(Lucide.Pilcrow, "Paragraf") { addBlock(BlockType.P) }
                                    AddChip(Lucide.Lightbulb, "Not kutusu") { addBlock(BlockType.Callout, "ochre", "Not") }
                                    AddChip(Lucide.Sigma, "Formül") { addBlock(BlockType.Formula) }
                                    AddChip(Lucide.Table2, "Tablo") {
                                        val anchor = lastFocused?.takeIf { indexOf(it) >= 0 }
                                        insertAfter(anchor, NoteBlock(newId(), BlockType.Table, rows = listOf(listOf("", "", ""), listOf("", "", ""))))
                                    }
                                }
                            }
                        }
                        DrawingLayer(
                            d.strokes, tool, color,
                            onAdd = {
                                cleared = null
                                d.strokes.add(it)
                            },
                            modifier = Modifier.matchParentSize(),
                        )
                    }
                }
            }
        }

        NoteDock(
            tool, { tool = it }, color, { color = it },
            Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(bottom = 68.dp),
        )
    }

    if (confirmDelete) {
        ConfirmDialog(
            "Notu sil", "\"${d.title.ifBlank { "Adsız not" }}\" kalıcı olarak silinecek.", "Sil",
            onConfirm = {
                vm.deleteNote(d.base.id)
                onClose()
                shell.notify("Not silindi")
            },
            onDismiss = { confirmDelete = false },
        )
    }
}

/* ---------- Üst çubuk ---------- */

@Composable
private fun TopBar(d: NoteDraft, notebookTitle: String, onBack: () -> Unit, onUndo: () -> Unit, onClear: () -> Unit, onDelete: () -> Unit) {
    val c = Folio.colors
    var fontOpen by remember { mutableStateOf(false) }
    var paperOpen by remember { mutableStateOf(false) }
    var moreOpen by remember { mutableStateOf(false) }
    Column(
        Modifier
            .fillMaxWidth()
            .background(c.bg.copy(alpha = 0.92f))
            .drawBehind { drawRect(c.line.copy(alpha = 0.6f), Offset(0f, size.height - 1.dp.toPx()), Size(size.width, 1.dp.toPx())) }
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(start = 8.dp, end = 8.dp, bottom = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            FolioIconButton(Lucide.ChevronLeft, "Defterlere dön", onBack, size = 36.dp, ghost = true)
            Text(
                "$notebookTitle / Not", Modifier.weight(1f).padding(start = 2.dp), style = Folio.type.mono,
                color = c.muted, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Box {
                Box(
                    Modifier
                        .height(36.dp)
                        .widthIn(min = 36.dp)
                        .clip(CircleShape)
                        .background(if (fontOpen) c.accent.tint(10) else c.surface)
                        .border(1.dp, if (fontOpen) c.accent else c.line, CircleShape)
                        .pressable({ fontOpen = true })
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center,
                ) { Text("Aa", style = Folio.type.noteBody.copy(fontSize = 17.sp, lineHeight = 17.sp), color = if (fontOpen) c.accentInk else c.ink) }
                FontMenu(fontOpen) { fontOpen = false }
            }
            Spacer(Modifier.width(4.dp))
            Box {
                Row(
                    Modifier
                        .height(36.dp)
                        .clip(CircleShape)
                        .background(c.surface)
                        .border(1.dp, c.line, CircleShape)
                        .pressable({ paperOpen = true })
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PaperSwatch(d.paper, 16)
                    Text(" ${d.paper.label} ", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = FolioFonts.Sans, color = c.ink)
                    Icon(Lucide.ChevronDown, size = 13.dp, tint = c.ink)
                }
                PaperMenu(paperOpen, d.paper, { d.paper = it }) { paperOpen = false }
            }
            FolioIconButton(Lucide.Undo2, "Çizimi geri al", onUndo, size = 36.dp, ghost = true)
            Box {
                FolioIconButton(Lucide.Ellipsis, "Diğer", { moreOpen = true }, size = 36.dp, ghost = true)
                Menu(moreOpen, { moreOpen = false }, width = 220) {
                    MenuRow(Lucide.Trash2, "Çizimleri temizle") { moreOpen = false; onClear() }
                    MenuRow(Lucide.Trash2, "Notu sil", danger = true) { moreOpen = false; onDelete() }
                }
            }
        }
    }
}

@Composable
private fun Menu(open: Boolean, onDismiss: () -> Unit, width: Int, content: @Composable () -> Unit) {
    val c = Folio.colors
    DropdownMenu(
        open, onDismiss,
        Modifier.width(width.dp).padding(horizontal = 6.dp),
        offset = DpOffset(0.dp, 6.dp),
        shape = RoundedCornerShape(22.dp),
        containerColor = c.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, c.line),
    ) { content() }
}

@Composable
private fun MenuRow(icon: LucideIcon?, label: String, danger: Boolean = false, onClick: () -> Unit) {
    val c = Folio.colors
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).pressable(onClick, 0.98f).padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) Icon(icon, size = 16.dp, tint = if (danger) c.roseInk else c.muted)
        Text("  $label", fontSize = 14.sp, fontWeight = FontWeight.Medium, fontFamily = FolioFonts.Sans, color = if (danger) c.roseInk else c.ink)
    }
}

/** Not yazı tipi — her seçenek kendi yazı tipiyle gösterilir. */
@Composable
private fun FontMenu(open: Boolean, onDismiss: () -> Unit) {
    val c = Folio.colors
    val actions = LocalAppActions.current
    val current = Folio.contentFont
    Menu(open, onDismiss, width = 264) {
        Eyebrow("Not yazı tipi", Modifier.padding(horizontal = 12.dp, vertical = 6.dp).padding(bottom = 2.dp), color = c.muted)
        ContentFont.entries.forEach { f ->
            val on = f == current
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (on) c.accent.tint(10) else c.accent.tint(0))
                    .border(1.dp, if (on) c.accent else c.accent.tint(0), RoundedCornerShape(16.dp))
                    .pressable({ actions.setContentFont(f); onDismiss() }, 0.98f)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Ağ", Modifier.width(40.dp), fontFamily = f.family, fontSize = (24 * f.scale).sp,
                    fontWeight = if (f == ContentFont.Hand) FontWeight.Medium else FontWeight.Normal, color = if (on) c.accentInk else c.ink,
                )
                Column(Modifier.weight(1f)) {
                    Text(f.label, fontFamily = f.family, fontSize = (15 * f.scale).sp, fontWeight = FontWeight.Medium, color = c.ink)
                    Text(f.desc, fontSize = 11.sp, fontFamily = FolioFonts.Sans, color = c.muted)
                }
                if (on) Icon(Lucide.Check, size = 16.dp, strokeWidth = 3f, tint = c.accentInk)
            }
        }
    }
}

@Composable
private fun PaperMenu(open: Boolean, current: Paper, onPick: (Paper) -> Unit, onDismiss: () -> Unit) {
    val c = Folio.colors
    Menu(open, onDismiss, width = 208) {
        Paper.entries.forEach { p ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).pressable({ onPick(p); onDismiss() }, 0.98f).padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PaperSwatch(p, 32)
                Text("  ${p.label}", Modifier.weight(1f), fontSize = 14.sp, fontWeight = FontWeight.Medium, fontFamily = FolioFonts.Sans, color = c.ink)
                if (p == current) Icon(Lucide.Check, size = 16.dp, strokeWidth = 3f, tint = c.accentInk)
            }
        }
    }
}

@Composable
private fun PaperSwatch(p: Paper, sizeDp: Int) {
    val c = Folio.colors
    Box(
        Modifier
            .size(sizeDp.dp)
            .clip(RoundedCornerShape((sizeDp / 4).dp))
            .background(c.bg)
            .drawBehind {
                // Kâğıt deseninin küçük ölçekli simgesi.
                val step = 6.dp.toPx()
                when (p) {
                    Paper.Dotted -> {
                        var y = step / 2
                        while (y < size.height) {
                            var x = step / 2
                            while (x < size.width) { drawCircle(c.muted, 0.8.dp.toPx(), Offset(x, y)); x += step }
                            y += step
                        }
                    }
                    Paper.Grid -> {
                        var v = 0f
                        while (v < size.width) { drawLine(c.dot, Offset(v, 0f), Offset(v, size.height), 1f); v += step }
                        v = 0f
                        while (v < size.height) { drawLine(c.dot, Offset(0f, v), Offset(size.width, v), 1f); v += step }
                    }
                    Paper.Lined, Paper.Cornell -> {
                        var y = step - 1
                        while (y < size.height) { drawLine(c.dot, Offset(0f, y), Offset(size.width, y), 1.dp.toPx()); y += step }
                        if (p == Paper.Cornell) drawLine(c.rose, Offset(size.width * 0.25f, 0f), Offset(size.width * 0.25f, size.height), 1.dp.toPx())
                    }
                    Paper.Blank -> Unit
                }
            }
            .border(1.dp, c.line, RoundedCornerShape((sizeDp / 4).dp)),
    )
}

/* ---------- Bloklar ---------- */

@Composable
private fun Field(
    value: String,
    onChange: (String) -> Unit,
    style: TextStyle,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    val c = Folio.colors
    BasicTextField(
        value, onChange, modifier.fillMaxWidth(),
        textStyle = style.forField(),
        cursorBrush = SolidColor(c.accent),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        decorationBox = { inner ->
            Box {
                if (value.isEmpty()) Text(placeholder, style = style.copy(color = c.muted.copy(alpha = 0.6f)))
                inner()
            }
        },
    )
}

/** Not kutusu tonu ("ochre", "sage", "rose", "accent", "slate"; eski "var(--x)" biçimi de kabul edilir). */
private fun toneColor(tone: String?, c: FolioColors): Color = when {
    tone == null -> c.ochre
    "sage" in tone -> c.sage
    "rose" in tone -> c.rose
    "slate" in tone -> c.slate
    "accent" in tone -> c.accent
    else -> c.ochre
}

private fun toneIcon(tone: String?): LucideIcon = when {
    tone == null -> Lucide.Lightbulb
    "sage" in tone -> Lucide.MessageCircleQuestionMark
    "rose" in tone -> Lucide.TriangleAlert
    else -> Lucide.Lightbulb
}

@Composable
private fun Block(b: NoteBlock, h2n: Int, field: Modifier, onText: (String) -> Unit, onPatch: (NoteBlock) -> Unit) {
    val c = Folio.colors
    val body = Folio.type.noteBody.copy(color = c.ink)
    when (b.type) {
        BlockType.H2 -> Row(Modifier.padding(top = 20.dp), verticalAlignment = Alignment.Top) {
            Text("%02d".format(h2n), Modifier.padding(top = 6.dp, end = 8.dp), fontFamily = FolioFonts.Mono, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = c.accentInk)
            Field(b.text, onText, Folio.type.noteH2.copy(color = c.ink), "Başlık", field)
        }
        BlockType.Bullet -> Row {
            val dotTop = (body.lineHeight.value / 2 - 3).dp
            Box(Modifier.padding(top = dotTop, end = 12.dp).size(6.dp).clip(CircleShape).background(c.accent))
            Field(b.text, onText, body, "Madde", field)
        }
        BlockType.Callout -> {
            val tone = toneColor(b.tone, c)
            Row(
                Modifier
                    .padding(vertical = 12.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(tone.tint(8))
                    .border(1.dp, tone.tint(24), RoundedCornerShape(16.dp))
                    .padding(16.dp),
            ) {
                Box(
                    Modifier.size(32.dp).clip(RoundedCornerShape(10.dp)).background(tone.tint(12)).border(1.dp, tone.tint(26), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center,
                ) { Icon(toneIcon(b.tone), size = 16.dp, strokeWidth = 1.75f, tint = tone) }
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text(
                        (b.label ?: "Not").uppercase(java.util.Locale.forLanguageTag("tr")), fontFamily = FolioFonts.Mono, fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium, letterSpacing = 0.12.em, lineHeight = 20.sp, color = tone,
                    )
                    Field(b.text, onText, body.copy(color = c.ink.copy(alpha = 0.85f)), "Önemli bir not…", field)
                }
            }
        }
        BlockType.Formula -> Column(
            Modifier
                .padding(vertical = 8.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(c.surface.copy(alpha = 0.7f))
                .border(1.dp, c.line, RoundedCornerShape(14.dp))
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Eyebrow("Formül" + (b.label?.let { " · $it" } ?: ""))
            Field(
                b.text, onText,
                TextStyle(fontFamily = FolioFonts.Serif, fontStyle = FontStyle.Italic, fontSize = 20.sp, lineHeight = 28.sp, color = c.ink, textAlign = TextAlign.Center),
                "Formül", field.padding(top = 4.dp),
            )
        }
        BlockType.Figure -> Box(Modifier.padding(vertical = 16.dp)) {
            if (b.figure == null || b.figure == "mindmap" || b.figure == "pv") {
                Column {
                    MindMap()
                    Text("Şekil 1 · kalemle çizildi", Modifier.padding(top = 8.dp), style = Folio.type.mono.copy(fontSize = 10.sp), color = c.muted)
                }
            } else if (com.okanm.folio.ui.docs.isKnownFigure(b.figure)) {
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(c.surface.copy(alpha = 0.7f)).border(1.dp, c.line, RoundedCornerShape(14.dp)).padding(12.dp)) {
                    com.okanm.folio.ui.docs.DocFigure(b.figure!!)
                    b.caption?.let {
                        Text(it, Modifier.fillMaxWidth().padding(top = 8.dp), fontFamily = FolioFonts.Serif, fontStyle = FontStyle.Italic, fontSize = 13.sp, color = c.muted, textAlign = TextAlign.Center)
                    }
                }
            } else {
                Text(
                    "Şekil · ${b.caption ?: b.figure}",
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(c.surface.copy(alpha = 0.7f)).border(1.dp, c.line, RoundedCornerShape(14.dp)).padding(16.dp),
                    fontFamily = FolioFonts.Serif, fontStyle = FontStyle.Italic, color = c.muted, textAlign = TextAlign.Center,
                )
            }
        }
        BlockType.Image -> Column(Modifier.padding(vertical = 16.dp)) {
            val img by rememberNoteImage(b.src)
            img?.let {
                Image(
                    it, b.caption,
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(c.surface).border(1.dp, c.line, RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.FillWidth,
                )
            } ?: Box(Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(12.dp)).background(c.sunken), contentAlignment = Alignment.Center) {
                Icon(Lucide.Image, size = 24.dp, tint = c.muted)
            }
            Field(
                b.caption.orEmpty(), { onPatch(b.copy(caption = it.replace("\n", " "))) },
                TextStyle(fontFamily = FolioFonts.Serif, fontStyle = FontStyle.Italic, fontSize = 16.sp, color = c.muted, textAlign = TextAlign.Center),
                "Açıklama ekle…", Modifier.padding(top = 8.dp),
            )
        }
        BlockType.Table -> EditableTable(b.rows ?: listOf(listOf("")), b.caption) { onPatch(b.copy(rows = it)) }
        BlockType.Slide -> Column(Modifier.padding(top = 24.dp)) {
            Eyebrow("Slayt ${b.index ?: 1}", Modifier.padding(bottom = 6.dp))
            com.okanm.folio.ui.docs.SlideCard(
                com.okanm.folio.docs.DocSlide(
                    b.text, b.items.orEmpty(), emptyList(), figure = b.figure, image = b.src, titleLayout = b.label == "title",
                ),
                b.index ?: 1,
            )
            Eyebrow("Ders notları", Modifier.padding(top = 12.dp))
        }
        BlockType.P -> Field(b.text, onText, body, "Yazmaya başla…", field)
    }
}

@Composable
private fun EditableTable(rows: List<List<String>>, caption: String?, onChange: (List<List<String>>) -> Unit) {
    val c = Folio.colors
    val cols = rows.maxOfOrNull { it.size } ?: 1
    val widths = (0 until cols).map { ci -> (rows.maxOf { (it.getOrNull(ci) ?: "").length + 2 }.coerceIn(6, 26) * 9).dp }
    Column(Modifier.padding(vertical = 16.dp)) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(c.surface.copy(alpha = 0.85f))
                .border(1.dp, c.line, RoundedCornerShape(12.dp))
                .horizontalScroll(rememberScrollState()),
        ) {
            rows.forEachIndexed { ri, row ->
                Row(
                    Modifier
                        .background(if (ri == 0) c.sunken else if (ri % 2 == 0) c.bg.copy(alpha = 0.6f) else Color.Transparent)
                        .drawBehind { if (ri > 0) drawLine(c.line, Offset.Zero, Offset(size.width, 0f), 1.dp.toPx()) },
                ) {
                    (0 until cols).forEach { ci ->
                        BasicTextField(
                            row.getOrNull(ci) ?: "",
                            { v ->
                                onChange(rows.mapIndexed { r, rr -> if (r != ri) rr else (0 until cols).map { k -> if (k == ci) v.replace("\n", " ") else rr.getOrNull(k) ?: "" } })
                            },
                            Modifier
                                .width(widths[ci])
                                .drawBehind { if (ci > 0) drawLine(c.line, Offset.Zero, Offset(0f, size.height), 1.dp.toPx()) }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            textStyle = TextStyle(fontFamily = FolioFonts.Sans, fontSize = 16.sp, lineHeight = 20.sp, fontWeight = if (ri == 0) FontWeight.SemiBold else FontWeight.Normal, color = c.ink).forField(),
                            cursorBrush = SolidColor(c.accent),
                            singleLine = true,
                        )
                    }
                }
            }
        }
        Row(Modifier.padding(top = 8.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(caption.orEmpty(), Modifier.weight(1f), fontFamily = FolioFonts.Serif, fontStyle = FontStyle.Italic, fontSize = 13.sp, color = c.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                "+ Satır",
                Modifier.height(32.dp).clip(CircleShape).background(c.surface.copy(alpha = 0.8f)).border(1.dp, c.line, CircleShape)
                    .pressable({ onChange(rows + listOf(List(cols) { "" })) }).padding(horizontal = 12.dp, vertical = 7.dp),
                fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = FolioFonts.Sans, color = c.muted,
            )
            Spacer(Modifier.width(6.dp))
            Text(
                "+ Sütun",
                Modifier.height(32.dp).clip(CircleShape).background(c.surface.copy(alpha = 0.8f)).border(1.dp, c.line, CircleShape)
                    .pressable({ onChange(rows.map { it + "" }) }).padding(horizontal = 12.dp, vertical = 7.dp),
                fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = FolioFonts.Sans, color = c.muted,
            )
        }
    }
}

@Composable
private fun AddChip(icon: LucideIcon, label: String, onClick: () -> Unit) {
    val c = Folio.colors
    Row(
        Modifier
            .height(36.dp)
            .clip(CircleShape)
            .background(c.surface.copy(alpha = 0.8f))
            .border(1.dp, c.line, CircleShape)
            .pressable(onClick, 0.96f)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, size = 14.dp, tint = c.muted)
        Text(" $label", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = FolioFonts.Sans, color = c.muted)
    }
}
