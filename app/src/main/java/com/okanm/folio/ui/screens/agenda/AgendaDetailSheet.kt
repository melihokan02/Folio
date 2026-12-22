package com.okanm.folio.ui.screens.agenda

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.okanm.folio.ui.components.FolioIconButton
import com.okanm.folio.ui.components.FolioSheet
import com.okanm.folio.ui.components.OutlineButton
import com.okanm.folio.ui.components.PriorityBadge
import com.okanm.folio.ui.components.Tab
import com.okanm.folio.ui.components.pressable
import com.okanm.folio.ui.icons.Icon
import com.okanm.folio.ui.icons.Lucide
import com.okanm.folio.ui.shell.ShellState
import com.okanm.folio.ui.theme.Folio
import com.okanm.folio.ui.theme.FolioFonts
import com.okanm.folio.ui.theme.colors
import com.okanm.folio.ui.theme.tint
import com.okanm.folio.ui.util.dayName
import com.okanm.folio.ui.util.hhmm

/**
 * Ajanda bloğu detayı. Alt gezinmenin üstünde görünsün diye kabuk tarafından çizilir;
 * ViewModel etkinlik kapsamlı olduğundan Ajanda ekranıyla aynı örneği paylaşır.
 */
@Composable
fun BoxScope.AgendaDetailSheet(shell: ShellState, vm: AgendaViewModel = hiltViewModel()) {
    val c = Folio.colors
    val detail by vm.detail.collectAsStateWithLifecycle()
    val day = vm.state.collectAsStateWithLifecycle().value.day
    var last by remember { mutableStateOf(detail) }
    if (detail != null) last = detail
    val close = { vm.detailId.value = null }

    FolioSheet(detail != null, close, last?.title ?: "Ayrıntı") {
        val d = last ?: return@FolioSheet
        val k = d.kind.colors()
        Column(
            Modifier
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 20.dp)
                .padding(top = 12.dp, bottom = 24.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier
                        .clip(CircleShape)
                        .background(k.color.tint(10))
                        .border(1.dp, k.color.tint(24), CircleShape)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    androidx.compose.foundation.layout.Box(Modifier.size(8.dp).clip(CircleShape).background(k.color))
                    Text(
                        d.kind.label + if (d.task != null) " · Görev" else "",
                        Modifier.padding(start = 6.dp), fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                        fontFamily = FolioFonts.Sans, color = k.ink,
                    )
                }
                Spacer(Modifier.weight(1f))
                FolioIconButton(Lucide.X, "Kapat", close, size = 36.dp)
            }
            val done = d.task?.done == true
            Text(
                d.title, Modifier.padding(top = 12.dp), fontFamily = FolioFonts.Serif, fontWeight = FontWeight.Medium,
                fontSize = 24.sp, lineHeight = 32.sp, color = if (done) c.muted else c.ink,
                textDecoration = if (done) TextDecoration.LineThrough else null,
            )
            Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Lucide.Clock, size = 15.dp, tint = c.muted)
                Text("  ${dayName(day)} · ", fontSize = 14.sp, fontFamily = FolioFonts.Sans, color = c.muted)
                Text("${hhmm(d.start)}–${hhmm(d.end)}", fontFamily = FolioFonts.Mono, fontSize = 14.sp, color = c.ink)
                Text("  (${d.end - d.start} dk)", fontFamily = FolioFonts.Mono, fontSize = 12.sp, color = c.muted)
            }
            if (d.meta != null) {
                Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Lucide.MapPin, size = 15.dp, tint = c.muted)
                    Text("  ${d.meta}", fontSize = 14.sp, fontFamily = FolioFonts.Sans, color = c.muted)
                }
            }
            d.task?.priority?.let { PriorityBadge(it, Modifier.padding(top = 8.dp)) }
            d.event?.note?.let {
                Text(
                    it,
                    Modifier.padding(top = 8.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(c.sunken).padding(horizontal = 12.dp, vertical = 10.dp),
                    fontSize = 14.sp, lineHeight = 22.sp, fontFamily = FolioFonts.Sans, color = c.ink,
                )
            }

            Row(
                Modifier.padding(top = 20.dp).fillMaxWidth().border(1.dp, c.line, RoundedCornerShape(16.dp)).padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Zamanı kaydır", Modifier.weight(1f), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = FolioFonts.Sans, color = c.ink)
                ShiftButton(Lucide.Minus) { vm.shift(d, -15) }
                Spacer(Modifier.width(4.dp))
                ShiftButton(Lucide.Plus) { vm.shift(d, 15) }
            }

            val task = d.task
            if (task != null) {
                Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlineButton(if (task.done) "Geri al" else "Tamamlandı", { vm.toggleTask(task.id) }, Modifier.weight(1f), icon = Lucide.Check)
                    Row(
                        Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(CircleShape)
                            .background(c.accent)
                            .pressable({
                                vm.startFocus(task.id)
                                shell.tab = Tab.Focus
                            }),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Lucide.Play, size = 15.dp, strokeWidth = 0f, tint = c.onAccent, filled = true)
                        Text("  Odakta başlat", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFamily = FolioFonts.Sans, color = c.onAccent)
                    }
                }
                Row(
                    Modifier
                        .padding(top = 8.dp)
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(CircleShape)
                        .pressable({
                            vm.unschedule(task)
                            shell.notify("Görev planlanmamışlara taşındı")
                        }),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Lucide.Undo2, size = 15.dp, tint = c.muted)
                    Text("  Plandan çıkar", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = FolioFonts.Sans, color = c.muted)
                }
                OutlineButton(
                    "Görevi sil",
                    {
                        vm.deleteTask(task)
                        shell.notify("“${task.title}” silindi", "Geri al") { vm.restoreTask(task) }
                    },
                    Modifier.padding(top = 4.dp).fillMaxWidth(),
                    icon = Lucide.Trash2, danger = true,
                )
            } else if (d.event != null) {
                OutlineButton(
                    "Etkinliği sil",
                    {
                        val ev = d.event
                        vm.deleteEvent(d.id)
                        shell.notify("Etkinlik silindi", "Geri al") { vm.restoreEvent(ev) }
                    },
                    Modifier.padding(top = 12.dp).fillMaxWidth(),
                    icon = Lucide.Trash2, danger = true,
                )
            }
        }
    }
}

@Composable
private fun ShiftButton(icon: com.okanm.folio.ui.icons.LucideIcon, onClick: () -> Unit) {
    val c = Folio.colors
    Row(
        Modifier.height(36.dp).clip(CircleShape).background(c.sunken).pressable(onClick).padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, size = 13.dp, tint = c.ink)
        Text(" 15 dk", fontFamily = FolioFonts.Mono, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = c.ink)
    }
}
