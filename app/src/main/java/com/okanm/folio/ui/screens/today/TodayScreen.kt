package com.okanm.folio.ui.screens.today

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.okanm.folio.ui.components.rise
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.okanm.folio.data.settings.WidgetId
import com.okanm.folio.domain.model.Profile
import com.okanm.folio.ui.components.Avatar
import com.okanm.folio.ui.components.Eyebrow
import com.okanm.folio.ui.components.FolioCard
import com.okanm.folio.ui.components.FolioIconButton
import com.okanm.folio.ui.components.HandNote
import com.okanm.folio.ui.components.Tab
import com.okanm.folio.ui.components.ThemeToggle
import com.okanm.folio.ui.components.pressable
import com.okanm.folio.ui.icons.Icon
import com.okanm.folio.ui.icons.Lucide
import com.okanm.folio.ui.shell.LocalShell
import com.okanm.folio.ui.theme.Folio
import com.okanm.folio.ui.theme.FolioFonts
import com.okanm.folio.ui.util.dayHeadline
import com.okanm.folio.ui.util.firstName
import com.okanm.folio.ui.util.greeting
import com.okanm.folio.ui.util.yearWeek

/** Bugün ekranı: başlık + özelleştirilebilir bento pano. */
@Composable
fun TodayScreen(profile: Profile, vm: TodayViewModel = hiltViewModel()) {
    val c = Folio.colors
    val shell = LocalShell.current
    val s by vm.state.collectAsStateWithLifecycle()
    val openStudio = { shell.openStudio(com.okanm.folio.ui.shell.StudioTab.Board) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(bottom = 180.dp),
    ) {
        /* ---------- Başlık ---------- */
        Column(Modifier.padding(horizontal = 16.dp).padding(top = 8.dp, bottom = 24.dp)) {
            Row(
                Modifier.fillMaxWidth().rise(0),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    Modifier
                        .weight(1f, fill = false)
                        .clip(CircleShape)
                        .pressable({ shell.profileOpen = true }, 0.98f)
                        .padding(end = 12.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Avatar(profile.name, Color(profile.color), size = 40.dp)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            dayHeadline(s.today), fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold,
                            fontFamily = FolioFonts.Sans, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                        Text(yearWeek(s.today), style = Folio.type.mono, color = c.muted, maxLines = 1)
                    }
                }
                Row(Modifier.padding(start = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeToggle()
                    FolioIconButton(Lucide.Palette, "Pano ve görünümü özelleştir", openStudio)
                }
            }
            Text(
                "${greeting()}, ${firstName(profile.name).ifEmpty { "dostum" }}",
                Modifier.padding(top = 24.dp).rise(1, distance = 26),
                style = Folio.type.display,
                color = c.ink,
            )
            HandNote(
                when {
                    s.left > 0 -> "bugün ${s.left} görev seni bekliyor"
                    s.tasks.isNotEmpty() -> "hepsi tamam, harikasın!"
                    else -> "bugün için plan yok"
                },
                Modifier.padding(top = 4.dp),
            )
        }

        /* ---------- Pano ---------- */
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, bottom = 12.dp).rise(2),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Eyebrow("Panom · ${s.widgets.size} bileşen", Modifier.weight(1f))
            Row(
                Modifier.clip(CircleShape).pressable(openStudio).padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Lucide.SlidersHorizontal, size = 14.dp, tint = c.accentInk)
                Text(" Düzenle", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = FolioFonts.Sans, color = c.accentInk)
            }
        }

        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            bentoRows(s.widgets).forEachIndexed { i, row ->
                if (row.size == 1) {
                    Widget(row[0], s, profile, vm, Modifier.fillMaxWidth().rise(3 + i, distance = 28))
                } else {
                    // Yan yana iki yarım bileşen aynı yükseklikte durur.
                    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max).rise(3 + i, distance = 28), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        row.forEach { Widget(it, s, profile, vm, Modifier.weight(1f).fillMaxHeight()) }
                    }
                }
            }
            if (s.widgets.isEmpty()) {
                FolioCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("panon bomboş", style = Folio.type.hand.copy(fontSize = 26.sp), color = c.muted)
                        Text("Bileşenleri Düzenle menüsünden aç.", Modifier.padding(top = 4.dp), fontSize = 13.sp, fontFamily = FolioFonts.Sans, color = c.muted)
                        Text(
                            "Bileşen ekle",
                            Modifier
                                .padding(top = 16.dp)
                                .clip(CircleShape)
                                .background(c.accent)
                                .pressable(openStudio)
                                .padding(horizontal = 20.dp, vertical = 10.dp),
                            fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = FolioFonts.Sans, color = c.onAccent,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Bento yerleşimi: ardışık yarım bileşenler ikişer eşleşir, eşi olmayan tam genişliğe yayılır.
 * (Prototipteki `full` hesaplamasının karşılığı.)
 */
private fun bentoRows(widgets: List<WidgetId>): List<List<WidgetId>> {
    val rows = mutableListOf<List<WidgetId>>()
    var run = mutableListOf<WidgetId>()
    fun flush() {
        run.chunked(2).forEach { rows += it }
        run = mutableListOf()
    }
    widgets.forEach { w ->
        if (w.half) {
            run += w
        } else {
            flush()
            rows += listOf(w)
        }
    }
    flush()
    return rows
}

@Composable
private fun Widget(id: WidgetId, s: TodayState, profile: Profile, vm: TodayViewModel, modifier: Modifier) {
    val shell = LocalShell.current
    when (id) {
        WidgetId.Progress -> ProgressWidget(s.done, s.tasks.size, s.focusMins, profile.goal, modifier)
        WidgetId.Countdown -> CountdownWidget(s.deadline, s.prep, modifier)
        WidgetId.Sketch -> SketchWidget(
            s.sketch, s.sketchCount,
            onAdd = vm::addStroke, onUndo = vm::undoStroke, onClear = vm::clearSketch,
            onCreate = vm::newSketch, onOpenAll = { shell.tab = Tab.Notebooks },
            modifier = modifier,
        )
        WidgetId.Tasks -> TasksWidget(
            s.tasks, s.today, vm::toggleTask,
            onAgenda = { shell.tab = Tab.Agenda },
            onAdd = { shell.openQuickAdd(com.okanm.folio.ui.shell.QuickAddPreset(com.okanm.folio.ui.shell.QuickAddMode.Task)) },
            modifier = modifier,
        )
        WidgetId.Habits -> HabitsWidget(
            s.habits, s.week, s.today, s.checks, s.streaks, s.best,
            onToggle = vm::toggleHabit, onSave = vm::saveHabit, onDelete = vm::deleteHabit,
            modifier = modifier,
        )
        WidgetId.Weather -> WeatherWidget(modifier)
    }
}
