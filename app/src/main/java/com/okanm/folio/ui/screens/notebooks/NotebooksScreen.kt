package com.okanm.folio.ui.screens.notebooks

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.okanm.folio.ui.components.rise
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.okanm.folio.domain.model.BlockType
import com.okanm.folio.domain.model.Note
import com.okanm.folio.domain.model.Paper
import com.okanm.folio.ui.components.ConfirmDialog
import com.okanm.folio.ui.components.Eyebrow
import com.okanm.folio.ui.components.FolioIconButton
import com.okanm.folio.ui.components.NotebookCover
import com.okanm.folio.ui.components.SketchThumb
import com.okanm.folio.ui.components.ThemeToggle
import com.okanm.folio.ui.components.pressable
import com.okanm.folio.ui.icons.Icon
import com.okanm.folio.ui.icons.Lucide
import com.okanm.folio.ui.shell.LocalShell
import com.okanm.folio.ui.shell.QuickAddMode
import com.okanm.folio.ui.shell.QuickAddPreset
import com.okanm.folio.ui.theme.Folio
import com.okanm.folio.ui.theme.FolioFonts
import com.okanm.folio.ui.theme.paper
import com.okanm.folio.ui.theme.tint
import com.okanm.folio.ui.util.hhmm
import com.okanm.folio.ui.util.noteStamp
import java.time.ZoneId

/** Defterler sekmesi: not açıksa düzenleyici, değilse defter listesi. */
@Composable
fun NotebooksScreen(vm: NotebooksViewModel = hiltViewModel()) {
    val shell = LocalShell.current
    val open = shell.openNoteId
    if (open != null) {
        NoteEditor(open, vm, onClose = { shell.openNote(null) })
    } else {
        NotebookList(vm)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NotebookList(vm: NotebooksViewModel) {
    val c = Folio.colors
    val shell = LocalShell.current
    val s by vm.state.collectAsStateWithLifecycle()
    var scopeAll by rememberSaveable { mutableStateOf(false) }
    var deleteNb by remember { mutableStateOf<String?>(null) }
    var deleteSketch by remember { mutableStateOf<String?>(null) }
    val nb = s.active
    val list = s.notes.filter { scopeAll || it.notebookId == nb?.id }.sortedByDescending { it.updatedAt }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(bottom = 180.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 8.dp, bottom = 20.dp), verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Eyebrow("${s.notebooks.size} defter · ${s.notes.size} not")
                Text("Defterler", Modifier.padding(top = 4.dp), style = Folio.type.title.copy(fontSize = 32.sp), color = c.ink)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeToggle()
                FolioIconButton(Lucide.Palette, "Kapağı ve kâğıdı özelleştir", { shell.openStudio(com.okanm.folio.ui.shell.StudioTab.Cover) })
            }
        }

        /* ---------- Kapaklar ---------- */
        Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(top = 4.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            s.notebooks.forEachIndexed { idx, n ->
                val on = !scopeAll && n.id == nb?.id
                val ring by animateColorAsState(if (on) c.accent else c.accent.copy(alpha = 0f), tween(200), label = "ring")
                Column(
                    Modifier
                        .width(108.dp)
                        .rise(idx, distance = 24)
                        .semantics { selected = on }
                        .combinedClickable(
                            role = Role.Button,
                            onLongClick = { deleteNb = n.id },
                            onLongClickLabel = "Defteri sil",
                        ) {
                            vm.select(n.id)
                            scopeAll = false
                        },
                ) {
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (on) c.accent.tint(5) else c.accent.tint(0))
                            .border(1.dp, ring, RoundedCornerShape(20.dp))
                            .padding(4.dp),
                    ) { NotebookCover(n.cover, Modifier.fillMaxWidth(), n.title.ifBlank { "Adsız" }, n.subtitle) }
                    Text(
                        n.title.ifBlank { "Adsız" }, Modifier.padding(top = 8.dp, start = 4.dp), fontFamily = FolioFonts.Serif,
                        fontStyle = FontStyle.Italic, fontWeight = FontWeight.Medium, fontSize = 15.sp, color = c.ink,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    Text("${s.count(n.id)} not", Modifier.padding(start = 4.dp), fontFamily = FolioFonts.Mono, fontSize = 10.sp, color = c.muted)
                }
            }
            DashedTile(
                Modifier.width(108.dp).padding(4.dp).aspectRatio(3f / 4f),
                "Yeni defter",
            ) {
                // Yeni defter etkin olur; kapak ve başlığı Stüdyo'da hemen düzenlenebilir.
                vm.addNotebook { shell.openStudio(com.okanm.folio.ui.shell.StudioTab.Cover) }
                scopeAll = false
            }
        }

        /* ---------- Notlar ---------- */
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 24.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (scopeAll) "Tüm notlar" else nb?.title?.ifBlank { "Adsız" } ?: "Notlar",
                Modifier.weight(1f), fontFamily = FolioFonts.Serif, fontWeight = FontWeight.Medium, fontSize = 17.sp,
                color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Row(Modifier.clip(CircleShape).background(c.sunken).padding(4.dp)) {
                listOf(false to "Bu defter", true to "Tümü").forEach { (all, label) ->
                    val on = scopeAll == all
                    Text(
                        label,
                        Modifier
                            .height(28.dp)
                            .clip(CircleShape)
                            .background(if (on) c.surface else c.surface.copy(alpha = 0f))
                            .pressable({ scopeAll = all }, 0.97f)
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                        fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = FolioFonts.Sans,
                        color = if (on) c.ink else c.muted,
                    )
                }
            }
        }
        Column(Modifier.padding(horizontal = 16.dp).padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            list.forEachIndexed { i, n ->
                // Kapsam ya da defter değişince notlar yeniden sırayla gelir.
                androidx.compose.runtime.key(n.id, scopeAll, nb?.id) {
                    Box(Modifier.rise(i)) { NoteRow(n, if (scopeAll) s.notebook(n.notebookId)?.title else null) { shell.openNote(n.id) } }
                }
            }
            if (list.isEmpty()) {
                Column(
                    Modifier.fillMaxWidth().dashed(18).padding(horizontal = 24.dp, vertical = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(Lucide.FileText, size = 22.dp, tint = c.muted)
                    Text("bu defter henüz boş", Modifier.padding(top = 8.dp), style = Folio.type.hand, color = c.muted)
                    Text(
                        "İlk notu yaz",
                        Modifier
                            .padding(top = 12.dp)
                            .clip(CircleShape)
                            .background(c.accent)
                            .pressable({ shell.openQuickAdd(QuickAddPreset(QuickAddMode.Note)) })
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = FolioFonts.Sans, color = c.onAccent,
                    )
                }
            }
        }

        /* ---------- Eskizler ---------- */
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 32.dp), verticalAlignment = Alignment.Bottom) {
            Text("Eskizler", Modifier.weight(1f), fontFamily = FolioFonts.Serif, fontWeight = FontWeight.Medium, fontSize = 17.sp, color = c.ink)
            Text("dokun · panoya sabitle", style = Folio.type.mono, color = c.muted)
        }
        val tiles = s.sketches.map<com.okanm.folio.domain.model.Sketch, com.okanm.folio.domain.model.Sketch?> { it } + null
        Column(Modifier.padding(horizontal = 16.dp).padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            tiles.chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { sk ->
                        if (sk == null) {
                            DashedTile(Modifier.weight(1f).heightIn(min = 132.dp), "Yeni eskiz") {
                                shell.openQuickAdd(QuickAddPreset(QuickAddMode.Sketch))
                            }
                        } else {
                            val pinned = sk.id == s.pinnedSketchId
                            Column(
                                Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(c.surface)
                                    .border(1.dp, if (pinned) c.ochre.tint(60) else c.line, RoundedCornerShape(16.dp))
                                    .combinedClickable(onLongClick = { deleteSketch = sk.id }, onLongClickLabel = "Eskizi sil") {
                                        vm.pinSketch(sk.id)
                                        shell.notify("Bugün panosuna sabitlendi")
                                    },
                            ) {
                                Box(Modifier.fillMaxWidth().aspectRatio(345f / 200f).background(c.sunken.copy(alpha = 0.6f)).paper(Paper.Dotted, c)) {
                                    SketchThumb(sk)
                                    if (pinned) {
                                        Row(
                                            Modifier
                                                .padding(8.dp)
                                                .clip(CircleShape)
                                                .background(c.surface.copy(alpha = 0.9f))
                                                .border(1.dp, c.ochre.tint(30), CircleShape)
                                                .padding(horizontal = 8.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(Lucide.Pin, size = 10.dp, tint = c.amberInk)
                                            Text(" Sabit", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, fontFamily = FolioFonts.Sans, color = c.amberInk)
                                        }
                                    }
                                }
                                Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                    Text(sk.title, fontFamily = FolioFonts.Serif, fontWeight = FontWeight.Medium, fontSize = 15.sp, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    val t = sk.createdAt.atZone(ZoneId.systemDefault())
                                    Text("${hhmm(t.hour * 60 + t.minute)} · ${sk.paths.size} çizgi", style = Folio.type.mono.copy(fontSize = 10.sp), color = c.muted)
                                }
                            }
                        }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }

    deleteNb?.let { id ->
        val n = s.notebook(id)
        ConfirmDialog(
            "Defteri sil",
            "\"${n?.title ?: "Defter"}\" ve içindeki ${s.count(id)} not kalıcı olarak silinecek.",
            "Sil",
            onConfirm = {
                vm.deleteNotebook(id)
                shell.notify("Defter silindi")
            },
            onDismiss = { deleteNb = null },
        )
    }
    deleteSketch?.let { id ->
        ConfirmDialog(
            "Eskizi sil", "Bu eskiz kalıcı olarak silinecek.", "Sil",
            onConfirm = {
                vm.deleteSketch(id)
                shell.notify("Eskiz silindi")
            },
            onDismiss = { deleteSketch = null },
        )
    }
}

@Composable
private fun NoteRow(n: Note, notebookTitle: String?, onClick: () -> Unit) {
    val c = Folio.colors
    // Özet: düz metin; yoksa tablo/slayt/görsel bloklarından kısa bir tanım.
    val excerpt = n.blocks.mapNotNull { b ->
        when (b.type) {
            BlockType.Figure, BlockType.H2 -> null
            BlockType.Table -> "Tablo · ${b.rows?.size ?: 0} satır"
            BlockType.Slide -> b.text.takeIf { it.isNotBlank() }?.let { "Slayt: $it" }
            BlockType.Image -> b.caption?.takeIf { it.isNotBlank() } ?: "Görsel"
            else -> b.text.takeIf { it.isNotBlank() }
        }
    }.joinToString(" · ").trim().take(140)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(c.surface)
            .border(1.dp, c.line, RoundedCornerShape(18.dp))
            .pressable(onClick, 0.99f)
            .padding(12.dp),
    ) {
        Box(
            Modifier
                .size(56.dp, 72.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(c.bg)
                .paper(n.paper, c)
                .border(1.dp, c.line, RoundedCornerShape(10.dp)),
        )
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(
                noteStamp(n.createdAt.atZone(ZoneId.systemDefault()).toLocalDateTime()) + (notebookTitle?.let { " · $it" } ?: ""),
                style = Folio.type.mono.copy(fontSize = 10.sp), color = c.muted, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Text(
                n.title.ifBlank { "Adsız not" }, Modifier.padding(top = 2.dp), fontFamily = FolioFonts.Serif, fontWeight = FontWeight.Medium,
                fontSize = 17.sp, lineHeight = 24.sp, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Text(
                excerpt.ifEmpty { "Boş not" }, Modifier.padding(top = 2.dp),
                style = Folio.type.noteBody.copy(fontSize = Folio.type.noteBody.fontSize * (13.5f / 16f), lineHeight = Folio.type.noteBody.fontSize * (13.5f / 16f) * 1.4f),
                color = c.muted, maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
            if (n.strokes.isNotEmpty()) {
                Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Lucide.PenLine, size = 11.dp, tint = c.accentInk)
                    Text(" ${n.strokes.size} çizim", style = Folio.type.mono.copy(fontSize = 10.sp), color = c.accentInk)
                }
            }
        }
    }
}

/** Kesikli çerçeveli "yeni" kutusu. */
@Composable
private fun DashedTile(modifier: Modifier, label: String, onClick: () -> Unit) {
    val c = Folio.colors
    Column(
        modifier.dashed(16, width = 2f).pressable(onClick, 0.97f),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(Lucide.Plus, size = 20.dp, tint = c.muted)
        Text(label, Modifier.padding(top = 4.dp), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = FolioFonts.Sans, color = c.muted)
    }
}

@Composable
private fun Modifier.dashed(radius: Int, width: Float = 1f): Modifier {
    val line = Folio.colors.line
    return drawBehind {
        drawRoundRect(
            line, cornerRadius = CornerRadius(radius.dp.toPx()),
            style = Stroke(width.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx()))),
        )
    }
}
