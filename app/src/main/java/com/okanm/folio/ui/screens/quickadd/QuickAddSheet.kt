package com.okanm.folio.ui.screens.quickadd

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.okanm.folio.domain.model.InkColor
import com.okanm.folio.domain.model.Kind
import com.okanm.folio.domain.model.Paper
import com.okanm.folio.domain.model.Priority
import com.okanm.folio.domain.model.Sketch
import com.okanm.folio.domain.model.SketchPath
import com.okanm.folio.ui.components.FolioIconButton
import com.okanm.folio.ui.components.FolioSheet
import com.okanm.folio.ui.components.FolioSwitch
import com.okanm.folio.ui.components.FolioTextField
import com.okanm.folio.ui.components.Hairline
import com.okanm.folio.ui.components.NotebookCover
import com.okanm.folio.ui.components.PrimaryButton
import com.okanm.folio.ui.components.SketchPad
import com.okanm.folio.ui.components.Tab
import com.okanm.folio.ui.components.pressable
import com.okanm.folio.ui.icons.Icon
import com.okanm.folio.ui.icons.Lucide
import com.okanm.folio.ui.shell.QuickAddMode
import com.okanm.folio.ui.shell.QuickAddPreset
import com.okanm.folio.ui.shell.ShellState
import com.okanm.folio.ui.theme.Folio
import com.okanm.folio.ui.theme.FolioFonts
import com.okanm.folio.ui.theme.forField
import com.okanm.folio.ui.theme.colors
import com.okanm.folio.ui.theme.paper
import com.okanm.folio.ui.theme.resolve
import com.okanm.folio.ui.theme.softShadow
import com.okanm.folio.ui.theme.tint
import com.okanm.folio.ui.util.dayShort
import com.okanm.folio.ui.util.hhmm
import com.okanm.folio.ui.util.monthName

private val ModeIcons = mapOf(
    QuickAddMode.Task to Lucide.ListChecks,
    QuickAddMode.Sketch to Lucide.PenLine,
    QuickAddMode.Note to Lucide.FileText,
    QuickAddMode.Doc to Lucide.FileUp,
)

/** Hızlı Ekle alt sayfası — görev, eskiz, ders notu, belge. */
@Composable
fun BoxScope.QuickAddSheet(shell: ShellState, vm: QuickAddViewModel = hiltViewModel()) {
    val preset = shell.quickAdd
    // Kapanış animasyonu boyunca son içeriği göstermeye devam et.
    var last by remember { mutableStateOf<QuickAddPreset?>(null) }
    if (preset != null) last = preset
    val close = { shell.quickAdd = null }

    FolioSheet(preset != null, close, "Hızlı ekle") {
        val p = last ?: return@FolioSheet
        var mode by remember(p) { mutableStateOf(p.mode) }
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "Hızlı Ekle", Modifier.weight(1f), fontFamily = FolioFonts.Serif, fontWeight = FontWeight.Medium,
                fontSize = 20.sp, lineHeight = 28.sp, color = Folio.colors.ink,
            )
            FolioIconButton(Lucide.X, "Kapat", close, size = 36.dp)
        }
        ModeTabs(mode) { mode = it }
        Column(
            Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 16.dp)
                .padding(top = 12.dp, bottom = 20.dp),
        ) {
            when (mode) {
                QuickAddMode.Task -> TaskForm(p, vm) { msg ->
                    close()
                    shell.notify(msg)
                }
                QuickAddMode.Sketch -> SketchForm(vm) {
                    close()
                    shell.tab = Tab.Today
                    shell.notify("Eskiz Bugün panosuna sabitlendi")
                }
                QuickAddMode.Note -> NoteForm(vm) { id ->
                    close()
                    shell.openNote(id)
                    shell.notify("Ders notu oluşturuldu")
                }
                QuickAddMode.Doc -> DocForm(
                    onPicked = { uri ->
                        close()
                        shell.incomingDoc = uri
                        shell.tab = Tab.Import
                    },
                    onSample = { id ->
                        close()
                        shell.incomingSample = id
                        shell.tab = Tab.Import
                    },
                )
            }
        }
    }
}

@Composable
private fun ModeTabs(mode: QuickAddMode, onChange: (QuickAddMode) -> Unit) {
    val c = Folio.colors
    Row(
        Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(CircleShape)
            .background(c.sunken)
            .padding(4.dp),
    ) {
        QuickAddMode.entries.forEach { m ->
            val on = m == mode
            val bg by animateColorAsState(if (on) c.surface else c.surface.copy(alpha = 0f), tween(180), label = "mode")
            Row(
                Modifier
                    .weight(1f)
                    .height(36.dp)
                    .then(if (on) Modifier.softShadow(CircleShape, c) else Modifier)
                    .clip(CircleShape)
                    .background(bg)
                    .semantics { selected = on }
                    .pressable({ onChange(m) }, 0.97f, role = Role.Tab),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(ModeIcons.getValue(m), size = 14.dp, tint = if (on) c.ink else c.muted)
                Text(
                    m.label, Modifier.padding(start = 4.dp), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold,
                    fontFamily = FolioFonts.Sans, color = if (on) c.ink else c.muted, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/* ---------- Ortak parçalar ---------- */

@Composable
private fun Field(label: String, content: @Composable () -> Unit) {
    Column(Modifier.padding(top = 20.dp)) {
        Text(label, Modifier.padding(bottom = 8.dp), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = FolioFonts.Sans, color = Folio.colors.muted)
        content()
    }
}

@Composable
private fun Chip(text: String, on: Boolean, onClick: () -> Unit, dot: Color? = null, mono: String? = null) {
    val c = Folio.colors
    val bg by animateColorAsState(if (on) c.accent.tint(10) else c.accent.tint(0), tween(150), label = "chip")
    Row(
        Modifier
            .height(36.dp)
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, if (on) c.accent else c.line, CircleShape)
            .semantics { selected = on }
            .pressable(onClick, 0.96f)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (dot != null) Box(Modifier.size(8.dp).clip(CircleShape).background(dot))
        val ink = if (on) c.accentInk else c.muted
        if (mono != null) Text(mono, fontFamily = FolioFonts.Mono, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = ink)
        Text(text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = FolioFonts.Sans, color = ink)
    }
}

/* ---------- Görev ---------- */

private const val DayStart = 8 * 60
private const val DayEnd = 23 * 60

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TaskForm(preset: QuickAddPreset, vm: QuickAddViewModel, onDone: (String) -> Unit) {
    val c = Folio.colors
    val today = remember { vm.today }
    var title by rememberSaveable { mutableStateOf("") }
    var kind by rememberSaveable { mutableStateOf(Kind.Study) }
    var priority by rememberSaveable { mutableStateOf<Priority?>(null) }
    var mins by rememberSaveable { mutableIntStateOf(30) }
    var scheduled by rememberSaveable { mutableStateOf(preset.startMin != null) }
    var start by rememberSaveable { mutableIntStateOf(preset.startMin ?: (15 * 60)) }
    var day by rememberSaveable { mutableStateOf(preset.date ?: today) }
    var onToday by rememberSaveable { mutableStateOf(true) }
    var picker by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }

    // Başlangıç 08:00 ile (23:00 − süre) arasında tutulur; ajanda bu aralığı gösterir.
    val clamped = start.coerceIn(DayStart, DayEnd - mins)

    val submit = {
        if (title.isNotBlank()) {
            vm.addTask(title, kind, priority, mins, if (scheduled) day else null, clamped, onToday)
            onDone(if (scheduled) "Görev eklendi · ${hhmm(clamped)}" else "Görev eklendi")
        }
    }

    FolioTextField(
        title, { title = it.take(80) }, Modifier.focusRequester(focus), placeholder = "Ne yapılacak?",
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { submit() }),
    )
    Field("Kategori") {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Kind.entries.forEach { k -> Chip(k.label, kind == k, { kind = k }, dot = k.colors().color) }
        }
    }
    Field("Öncelik") {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip("Yok", priority == null, { priority = null })
            listOf(Priority.Low, Priority.Medium, Priority.High).forEach { p -> Chip(p.label, priority == p, { priority = p }) }
        }
    }
    Field("Tahmini süre") {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(15, 30, 45, 60, 90, 120).forEach { m -> Chip("dk", mins == m, { mins = m }, mono = "$m") }
        }
    }

    val shape = RoundedCornerShape(16.dp)
    Column(Modifier.padding(top = 24.dp).fillMaxWidth().border(1.dp, c.line, shape)) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Ajandaya yerleştir", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFamily = FolioFonts.Sans, color = c.ink)
                Text(
                    if (scheduled) "${dayShort(day)} ${day.dayOfMonth} ${monthName(day).take(3)} · ${hhmm(clamped)}"
                    else "Planlanmamışlar listesine eklenir",
                    fontSize = 12.sp, fontFamily = FolioFonts.Sans, color = c.muted,
                )
            }
            FolioSwitch(scheduled, { scheduled = it }, "Ajandaya yerleştir")
        }
        AnimatedVisibility(scheduled, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
            Column {
                Hairline()
                Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    // Bugünden başlayan 7 gün.
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        (0L..6L).map { today.plusDays(it) }.forEach { d ->
                            val on = d == day
                            Column(
                                Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (on) c.ink else c.ink.copy(alpha = 0f))
                                    .semantics { selected = on }
                                    .pressable({ day = d }, 0.95f)
                                    .padding(vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    dayShort(d).uppercase(java.util.Locale.forLanguageTag("tr")), fontFamily = FolioFonts.Mono, fontSize = 9.sp,
                                    color = if (on) c.bg.copy(alpha = 0.65f) else c.muted,
                                )
                                Text("${d.dayOfMonth}", fontSize = 14.sp, fontWeight = FontWeight.Bold, fontFamily = FolioFonts.Sans, color = if (on) c.bg else c.ink)
                            }
                        }
                    }
                    Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Başlangıç saati", Modifier.weight(1f), fontSize = 13.sp, fontWeight = FontWeight.Medium, fontFamily = FolioFonts.Sans, color = c.muted)
                        FolioIconButton(Lucide.Minus, "15 dakika erken", { start = (clamped - 15).coerceAtLeast(DayStart) }, size = 36.dp)
                        Text(
                            hhmm(clamped),
                            Modifier
                                .padding(horizontal = 8.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(c.bg)
                                .border(1.dp, c.line, RoundedCornerShape(12.dp))
                                .pressable({ picker = true })
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            fontFamily = FolioFonts.Mono, fontSize = 16.sp, color = c.ink,
                        )
                        FolioIconButton(Lucide.Plus, "15 dakika geç", { start = (clamped + 15).coerceAtMost(DayEnd - mins) }, size = 36.dp)
                    }
                }
            }
        }
        if (!scheduled) {
            Hairline()
            Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Bugünün listesinde göster", Modifier.weight(1f), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFamily = FolioFonts.Sans, color = c.ink)
                FolioSwitch(onToday, { onToday = it }, "Bugünün listesinde göster")
            }
        }
    }

    PrimaryButton("Görevi ekle", submit, Modifier.padding(top = 24.dp), enabled = title.isNotBlank())

    if (picker) {
        val state = rememberTimePickerState(clamped / 60, clamped % 60, is24Hour = true)
        AlertDialog(
            onDismissRequest = { picker = false },
            containerColor = c.surface,
            title = { Text("Başlangıç saati", fontFamily = FolioFonts.Serif, fontSize = 20.sp, color = c.ink) },
            text = {
                TimePicker(
                    state,
                    colors = TimePickerDefaults.colors(
                        clockDialColor = c.sunken,
                        selectorColor = c.accent,
                        timeSelectorSelectedContainerColor = c.accent.tint(15),
                        timeSelectorSelectedContentColor = c.accentInk,
                    ),
                )
            },
            confirmButton = {
                TextButton({
                    // Çeyrek saate yuvarla.
                    start = ((state.hour * 60 + state.minute + 7) / 15) * 15
                    picker = false
                }) { Text("Tamam", color = c.accentInk, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = { TextButton({ picker = false }) { Text("Vazgeç", color = c.muted) } },
        )
    }
}

/* ---------- Eskiz ---------- */

private val SketchColors = listOf(
    InkColor.Ink to "Mürekkep", InkColor.Accent to "Mavi", InkColor.Rose to "Gül",
    InkColor.Ochre to "Safran", InkColor.Sage to "Deniz yeşili",
)

@Composable
private fun SketchForm(vm: QuickAddViewModel, onDone: () -> Unit) {
    val c = Folio.colors
    var title by rememberSaveable { mutableStateOf("Hızlı eskiz") }
    val paths = remember { mutableStateListOf<SketchPath>() }
    var color by rememberSaveable { mutableStateOf(InkColor.Accent) }
    val draft = Sketch("draft", title, java.time.Instant.EPOCH, 345f, 220f, paths.toList())

    FolioTextField(title, { title = it.take(40) }, placeholder = "Eskiz adı")
    Box(
        Modifier
            .padding(top = 16.dp)
            .fillMaxWidth()
            .aspectRatio(345f / 220f)
            .clip(RoundedCornerShape(18.dp))
            .background(c.sunken.copy(alpha = 0.6f))
            .paper(Paper.Dotted, c)
            .border(1.dp, c.line, RoundedCornerShape(18.dp)),
    ) {
        SketchPad(draft, color, { paths += it }, label = "Eskiz alanı")
        if (paths.isEmpty()) {
            Text("buraya çiz", Modifier.align(Alignment.Center), style = Folio.type.hand.copy(fontSize = 24.sp), color = c.muted)
        }
    }
    Row(Modifier.padding(top = 12.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        SketchColors.forEach { (ink, name) ->
            val col = ink.resolve(c)
            val on = color == ink
            Box(
                Modifier.size(32.dp).semantics {
                    selected = on
                    contentDescription = name
                }.pressable({ color = ink }, 0.9f),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier.size(20.dp).drawBehind {
                        if (on) {
                            drawCircle(col, size.minDimension / 2 + 4.dp.toPx())
                            drawCircle(c.surface, size.minDimension / 2 + 2.dp.toPx())
                        }
                        drawCircle(col)
                    },
                )
            }
        }
        Spacer(Modifier.weight(1f))
        FolioIconButton(Lucide.Undo2, "Geri al", { if (paths.isNotEmpty()) paths.removeAt(paths.lastIndex) }, size = 36.dp)
        Spacer(Modifier.width(4.dp))
        FolioIconButton(Lucide.Trash2, "Temizle", { paths.clear() }, size = 36.dp)
    }
    PrimaryButton(
        "Kaydet ve panoya sabitle",
        { vm.saveSketch(title, 345f, 220f, paths.toList()); onDone() },
        Modifier.padding(top = 24.dp),
        enabled = paths.isNotEmpty(),
    )
}

/* ---------- Ders notu ---------- */

@Composable
private fun NoteForm(vm: QuickAddViewModel, onDone: (String) -> Unit) {
    val c = Folio.colors
    val choice by vm.notebookChoice.collectAsStateWithLifecycle()
    var title by rememberSaveable { mutableStateOf("") }
    var nbId by rememberSaveable { mutableStateOf<String?>(null) }
    var paper by rememberSaveable { mutableStateOf<Paper?>(null) }
    var first by rememberSaveable { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }

    val nb = choice.notebooks.firstOrNull { it.id == (nbId ?: choice.activeId) } ?: choice.notebooks.firstOrNull()
    val selPaper = paper ?: nb?.paper ?: Paper.Dotted

    FolioTextField(
        title, { title = it.take(80) }, Modifier.focusRequester(focus),
        placeholder = "Ders konusu (ör. Hafta 6 · Gibbs Enerjisi)",
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
    )
    Field("Defter") {
        if (choice.notebooks.isEmpty()) {
            Text("Henüz defter yok — not \"Genel\" adlı yeni bir deftere eklenecek.", fontSize = 13.sp, fontFamily = FolioFonts.Sans, color = c.muted)
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            choice.notebooks.forEach { n ->
                val on = n.id == nb?.id
                Row(
                    Modifier
                        .height(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (on) c.accent.tint(10) else c.accent.tint(0))
                        .border(1.dp, if (on) c.accent else c.line, RoundedCornerShape(14.dp))
                        .semantics { selected = on }
                        .pressable({ nbId = n.id; paper = n.paper }, 0.97f)
                        .padding(start = 6.dp, end = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    NotebookCover(n.cover, Modifier.width(24.dp), compact = true)
                    Text(
                        n.title.ifBlank { "Adsız" }, Modifier.padding(start = 8.dp), fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold, fontFamily = FolioFonts.Sans, color = if (on) c.accentInk else c.muted,
                    )
                }
            }
        }
    }
    Field("Kâğıt") {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Paper.entries.forEach { p -> Chip(p.label, selPaper == p, { paper = p }) }
        }
    }
    Field("İlk satır (isteğe bağlı)") {
        val shape = RoundedCornerShape(14.dp)
        BasicTextField(
            first, { first = it.take(500) },
            Modifier
                .fillMaxWidth()
                .heightIn(min = 96.dp)
                .clip(shape)
                .background(c.bg)
                .border(1.dp, c.line, shape)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            textStyle = Folio.type.noteBody.copy(color = c.ink).forField(),
            cursorBrush = SolidColor(c.accent),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            decorationBox = { inner ->
                if (first.isEmpty()) {
                    Text("Hocanın ilk cümlesi, bir tanım, bir soru…", style = Folio.type.noteBody.copy(color = c.muted.copy(alpha = 0.7f)))
                }
                inner()
            },
        )
    }
    PrimaryButton(
        "Notu oluştur ve aç",
        { vm.createNote(nb?.id, title, selPaper, first) { onDone(it) } },
        Modifier.padding(top = 24.dp),
    )
}

/* ---------- Belge ---------- */


@Composable
private fun DocForm(onPicked: (Uri) -> Unit, onSample: (String) -> Unit) {
    val c = Folio.colors
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onPicked(uri)
    }
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(c.bg)
            .drawBehind {
                drawRoundRect(
                    c.ink.copy(alpha = 0.2f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(18.dp.toPx()),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(
                        1.dp.toPx(), pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx())),
                    ),
                )
            }
            .pressable({ launcher.launch(com.okanm.folio.ui.docs.DocMimes) }, 0.98f)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(c.accent.tint(10)).border(1.dp, c.accent.tint(25), RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center,
        ) { Icon(Lucide.FileUp, size = 20.dp, strokeWidth = 1.75f, tint = c.accentInk) }
        Column(Modifier.padding(start = 12.dp)) {
            Text("Belge seç", fontFamily = FolioFonts.Serif, fontWeight = FontWeight.Medium, fontSize = 17.sp, lineHeight = 24.sp, color = c.ink)
            Text(
                ".pdf .pptx .key .docx .xlsx .csv .png .jpg", fontFamily = FolioFonts.Mono, fontSize = 10.5.sp,
                color = c.muted, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
    }
    Text("Örnek Dosyalarla Dene", Modifier.padding(top = 20.dp, bottom = 8.dp), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = FolioFonts.Sans, color = c.muted)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        com.okanm.folio.docs.SampleDocs.forEach { d -> com.okanm.folio.ui.docs.SampleRow(d) { onSample(d.id) } }
    }
}
