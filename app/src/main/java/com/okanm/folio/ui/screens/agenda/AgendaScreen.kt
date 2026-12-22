package com.okanm.folio.ui.screens.agenda

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.animation.togetherWith
import com.okanm.folio.ui.components.rise
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.okanm.folio.domain.model.Kind
import com.okanm.folio.domain.model.Task
import com.okanm.folio.ui.components.Eyebrow
import com.okanm.folio.ui.components.Fab
import com.okanm.folio.ui.components.FolioIconButton
import com.okanm.folio.ui.components.ThemeToggle
import com.okanm.folio.ui.components.pressable
import com.okanm.folio.ui.icons.Icon
import com.okanm.folio.ui.icons.Lucide
import com.okanm.folio.ui.shell.LocalShell
import com.okanm.folio.ui.shell.QuickAddMode
import com.okanm.folio.ui.shell.QuickAddPreset
import com.okanm.folio.ui.theme.Folio
import com.okanm.folio.ui.theme.FolioFonts
import com.okanm.folio.ui.theme.colors
import com.okanm.folio.ui.theme.tint
import com.okanm.folio.ui.util.dayName
import com.okanm.folio.ui.util.dayShort
import com.okanm.folio.ui.util.hhmm
import com.okanm.folio.ui.util.monthWeek
import kotlinx.coroutines.delay
import java.time.LocalTime
import kotlin.math.floor
import kotlin.math.roundToInt

private val HourH = 64.dp
private val Offs = 12.dp
private val Gutter = 64.dp
private const val Hours = (AgendaEnd - AgendaStart) / 60

/** Dakikayı çizelge içindeki dikey konuma çevirir. */
private fun yOf(min: Int): Dp = Offs + HourH * ((min - AgendaStart) / 60f)

@Composable
fun AgendaScreen(vm: AgendaViewModel = hiltViewModel()) {
    val c = Folio.colors
    val shell = LocalShell.current
    val s by vm.state.collectAsStateWithLifecycle()
    val selectedId by vm.selectedTaskId.collectAsStateWithLifecycle()
    val density = LocalDensity.current
    val scroll = rememberScrollState()
    var collapsed by rememberSaveable { mutableStateOf(false) }

    // Sürükle-bırak durumu (pencere koordinatlarında).
    var dragTask by remember { mutableStateOf<Task?>(null) }
    var dragPos by remember { mutableStateOf(Offset.Zero) }
    var gridCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var viewportCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var rootCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

    val pending = dragTask ?: s.loose.firstOrNull { it.id == selectedId }

    /** Çizelgedeki y (px, ızgaraya göre) → çeyrek saate yuvarlanmış dakika. */
    fun minuteAt(yPx: Float, mins: Int = pending?.mins ?: 60): Int {
        val h = with(density) { (yPx - Offs.toPx()) / HourH.toPx() }
        val m = AgendaStart + (floor(h * 4) / 4 * 60).toInt()
        return m.coerceIn(AgendaStart, AgendaEnd - mins)
    }

    /** Sürüklenen kart çizelgenin görünen alanındaysa bırakılacak dakika. */
    val hoverMin: Int? = dragTask?.let { t ->
        val vp = viewportCoords?.takeIf { it.isAttached }?.boundsInWindow()
        val g = gridCoords?.takeIf { it.isAttached }
        if (vp != null && g != null && vp.contains(dragPos)) minuteAt(g.windowToLocal(dragPos).y, t.mins) else null
    }

    // Gün değişince ilgili saate kaydır: bugün → şu an − 1 sa 15 dk; diğer günler → ilk blok.
    LaunchedEffect(s.day) {
        val now = LocalTime.now().let { it.hour * 60 + it.minute }
        val first = if (s.day == s.today) now - 75 else (s.items.minOfOrNull { it.start } ?: (9 * 60)).coerceAtMost(9 * 60) - 30
        val px = with(density) { (HourH * ((first - AgendaStart).coerceAtLeast(0) / 60f)).toPx() }
        scroll.animateScrollTo(px.roundToInt())
    }

    Box(Modifier.fillMaxSize().onGloballyPositioned { rootCoords = it }) {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars)) {
            Header(s.day, s.today, onToday = { vm.selectDay(s.today) }, onWeek = vm::shiftWeek)
            WeekStrip(s, vm::selectDay)
            Legend()

            /* ---------- Saat çizelgesi ---------- */
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .onGloballyPositioned { viewportCoords = it },
            ) {
                Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
                    BoxWithConstraints(
                        Modifier
                            .fillMaxWidth()
                            .height(HourH * Hours + Offs * 2)
                            .onGloballyPositioned { gridCoords = it }
                            .pointerInput(s.day, selectedId, s.loose) {
                                detectTapGestures { p ->
                                    val sel = s.loose.firstOrNull { it.id == selectedId }
                                    if (sel != null) {
                                        vm.schedule(sel, minuteAt(p.y, sel.mins))
                                        shell.notify("${hhmm(minuteAt(p.y, sel.mins))} · ${sel.title} planlandı")
                                    } else {
                                        shell.openQuickAdd(QuickAddPreset(QuickAddMode.Task, s.day, minuteAt(p.y, 30)))
                                    }
                                }
                            },
                    ) {
                        HourLines()
                        val area = maxWidth - 80.dp
                        layoutLanes(s.items).forEachIndexed { i, (it, lane, cols) ->
                            // Gün değişince bloklar sırayla yerine oturur.
                            androidx.compose.runtime.key(s.day, it.id) {
                            Block(
                                it,
                                Modifier
                                    .offset(x = Gutter + area * (lane / cols.toFloat()), y = yOf(it.start) + 1.5.dp)
                                    .rise(i, distance = 14)
                                    .width(area / cols - 4.dp)
                                    .height(HourH * ((it.end - it.start) / 60f) - 3.dp),
                            ) { vm.detailId.value = it.id }
                            }
                        }
                        if (s.day == s.today) NowLine()
                        val target = dragTask
                        if (hoverMin != null && target != null) DropTarget(target, hoverMin, maxWidth)
                    }
                }
                if (s.items.isEmpty()) {
                    Text(
                        "boş bir gün · eklemek için bir saate dokun",
                        Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 12.dp)
                            .clip(CircleShape)
                            .background(c.surface)
                            .border(1.dp, c.line, CircleShape)
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        style = Folio.type.hand.copy(fontSize = 18.sp), color = c.muted,
                    )
                }
            }

            Drawer(
                loose = s.loose,
                collapsed = collapsed,
                onToggle = { collapsed = !collapsed },
                selectedId = selectedId,
                draggingId = dragTask?.id,
                onSelect = { id -> vm.selectedTaskId.value = if (selectedId == id) null else id },
                onClearSelection = { vm.selectedTaskId.value = null },
                onAdd = { shell.openQuickAdd(QuickAddPreset(QuickAddMode.Task, s.day)) },
                onDelete = { t ->
                    vm.deleteTask(t)
                    shell.notify("“${t.title}” silindi", "Geri al") { vm.restoreTask(t) }
                },
                onDragStart = { t, pos ->
                    dragTask = t
                    dragPos = pos
                    vm.selectedTaskId.value = null
                },
                onDrag = { dragPos += it },
                onDragEnd = {
                    val t = dragTask
                    val m = hoverMin
                    if (t != null && m != null) {
                        vm.schedule(t, m)
                        shell.notify("${hhmm(m)} · ${t.title} planlandı")
                    }
                    dragTask = null
                },
            )
        }

        // Parmağı izleyen kart.
        val t = dragTask
        val root = rootCoords
        if (t != null && root != null && root.isAttached) {
            val local = root.windowToLocal(dragPos)
            Box(
                Modifier
                    .offset { IntOffset((local.x - 68.dp.toPx()).roundToInt(), (local.y - 44.dp.toPx()).roundToInt()) }
                    .rotate(-3f)
                    .alpha(0.92f),
            ) { LooseCard(t, selected = true, dragging = false) }
        }
    }
}

/* ---------- Başlık ---------- */

@Composable
private fun Header(day: java.time.LocalDate, today: java.time.LocalDate, onToday: () -> Unit, onWeek: (Long) -> Unit) {
    val c = Folio.colors
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 8.dp, bottom = 16.dp).rise(0), verticalAlignment = Alignment.Bottom) {
        Column(Modifier.weight(1f)) {
            Eyebrow(monthWeek(day))
            Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.animation.AnimatedContent(
                    day,
                    transitionSpec = {
                        val dir = if (targetState > initialState) 1 else -1
                        (androidx.compose.animation.fadeIn(tween(220)) + androidx.compose.animation.slideInVertically(tween(320)) { dir * it / 2 }) togetherWith
                            (androidx.compose.animation.fadeOut(tween(140)) + androidx.compose.animation.slideOutVertically(tween(220)) { -dir * it / 2 })
                    },
                    label = "dayName",
                ) { d -> Text(dayName(d), style = Folio.type.title, color = c.ink) }
                if (day == today) {
                    Text(
                        "Bugün",
                        Modifier
                            .padding(start = 8.dp)
                            .clip(CircleShape)
                            .background(c.accent.tint(10))
                            .border(1.dp, c.accent.tint(25), CircleShape)
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                        fontSize = 11.sp, fontWeight = FontWeight.SemiBold, fontFamily = FolioFonts.Sans, color = c.accentInk,
                    )
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            FolioIconButton(Lucide.ChevronLeft, "Önceki hafta", { onWeek(-1) }, size = 36.dp, ghost = true)
            FolioIconButton(Lucide.ChevronRight, "Sonraki hafta", { onWeek(1) }, size = 36.dp, ghost = true)
            if (day != today) {
                Text(
                    "Bugün",
                    Modifier
                        .height(40.dp)
                        .clip(CircleShape)
                        .background(c.surface)
                        .border(1.dp, c.line, CircleShape)
                        .pressable(onToday)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = FolioFonts.Sans, color = c.ink,
                )
            }
            ThemeToggle()
        }
    }
}

@Composable
private fun WeekStrip(s: AgendaState, onSelect: (java.time.LocalDate) -> Unit) {
    val c = Folio.colors
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        s.week.forEachIndexed { wi, d ->
            val on = d == s.day
            val bg by animateColorAsState(if (on) c.ink else c.ink.copy(alpha = 0f), tween(200), label = "day")
            val kinds = s.byDay[d].orEmpty().map { it.kind }.distinct().take(3)
            Column(
                Modifier
                    .weight(1f)
                    .rise(wi, distance = 12)
                    .clip(RoundedCornerShape(16.dp))
                    .background(bg)
                    .semantics { selected = on }
                    .pressable({ onSelect(d) }, 0.95f)
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    dayShort(d).uppercase(java.util.Locale.forLanguageTag("tr")), fontFamily = FolioFonts.Mono, fontSize = 10.sp,
                    color = if (on) c.bg.copy(alpha = 0.65f) else c.muted,
                )
                Text(
                    "${d.dayOfMonth}", fontFamily = FolioFonts.Serif, fontWeight = FontWeight.Medium, fontSize = 19.sp,
                    lineHeight = 24.sp, color = if (on) c.bg else if (d == s.today) c.accentInk else c.ink,
                )
                Row(Modifier.height(6.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    kinds.forEach { k -> Box(Modifier.size(6.dp).clip(CircleShape).background(if (on) c.bg else k.colors().color)) }
                }
            }
        }
    }
}

@Composable
private fun Legend() {
    val c = Folio.colors
    Row(Modifier.padding(horizontal = 16.dp).padding(top = 16.dp, bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Kind.entries.forEach { k ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).clip(RoundedCornerShape(3.dp)).background(k.colors().color))
                Text(k.label, Modifier.padding(start = 6.dp), fontSize = 12.sp, fontWeight = FontWeight.Medium, fontFamily = FolioFonts.Sans, color = c.muted)
            }
        }
    }
}

/* ---------- Çizelge parçaları ---------- */

@Composable
private fun HourLines() {
    val c = Folio.colors
    val mono = Folio.type.mono
    Box(
        Modifier.fillMaxSize().drawBehind {
            val left = 60.dp.toPx()
            val dash = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()))
            for (i in 0..Hours) {
                val y = yOf(AgendaStart + i * 60).toPx()
                drawLine(c.line, Offset(left, y), Offset(size.width, y), 1.dp.toPx())
                if (i < Hours) {
                    val y2 = y + HourH.toPx() / 2
                    drawLine(c.line.copy(alpha = 0.7f), Offset(left, y2), Offset(size.width, y2), 1.dp.toPx(), pathEffect = dash)
                }
            }
        },
    ) {
        for (i in 0..Hours) {
            Text(
                hhmm(AgendaStart + i * 60),
                Modifier.offset(x = 16.dp, y = yOf(AgendaStart + i * 60) - 8.dp),
                style = mono, color = c.muted,
            )
        }
    }
}

@Composable
private fun Block(it: AgendaItem, modifier: Modifier, onClick: () -> Unit) {
    val c = Folio.colors
    val k = it.kind.colors()
    val done = it.task?.done == true
    val short = it.end - it.start <= 30
    val tall = (it.end - it.start) > 60
    val shape = RoundedCornerShape(topStart = 3.dp, bottomStart = 3.dp, topEnd = 10.dp, bottomEnd = 10.dp)
    Box(
        modifier
            .alpha(if (done) 0.6f else 1f)
            .clip(shape)
            .background(k.color.tint(12))
            .drawBehind { drawRect(k.color, size = Size(3.dp.toPx(), size.height)) }
            .pressable(onClick, 0.99f)
            .semantics { contentDescription = "${it.title}, ${hhmm(it.start)}–${hhmm(it.end)}" }
            .padding(start = 12.dp, end = 8.dp, top = if (short) 0.dp else 8.dp),
        contentAlignment = if (short) Alignment.CenterStart else Alignment.TopStart,
    ) {
        val title = @Composable { mod: Modifier ->
            Row(mod, verticalAlignment = Alignment.CenterVertically) {
                if (it.task != null) {
                    Box(
                        Modifier
                            .size(14.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (done) k.color else k.color.copy(alpha = 0f))
                            .border(1.dp, k.color, RoundedCornerShape(4.dp)),
                        contentAlignment = Alignment.Center,
                    ) { if (done) Icon(Lucide.Check, size = 10.dp, strokeWidth = 3f, tint = c.bg) }
                    Spacer(Modifier.width(4.dp))
                }
                Text(
                    it.title, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold, fontFamily = FolioFonts.Sans,
                    color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    textDecoration = if (done) TextDecoration.LineThrough else null,
                )
            }
        }
        val time = @Composable {
            Text("${hhmm(it.start)}–${hhmm(it.end)}", fontFamily = FolioFonts.Mono, fontSize = 11.sp, lineHeight = 16.sp, color = k.ink, maxLines = 1)
        }
        if (short) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                title(Modifier.weight(1f, fill = false))
                Spacer(Modifier.width(8.dp))
                time()
            }
        } else {
            Column {
                title(Modifier)
                time()
                if (tall && it.meta != null) {
                    Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Lucide.MapPin, size = 11.dp, tint = c.muted)
                        Text(it.meta, Modifier.padding(start = 4.dp), fontSize = 11.sp, fontFamily = FolioFonts.Sans, color = c.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
private fun NowLine() {
    val c = Folio.colors
    val now by produceState(LocalTime.now()) {
        while (true) {
            value = LocalTime.now()
            delay(30_000)
        }
    }
    val m = now.hour * 60 + now.minute
    if (m !in AgendaStart..AgendaEnd) return
    Row(
        Modifier.fillMaxWidth().padding(start = 8.dp).offset(y = yOf(m) - 8.dp).height(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            hhmm(m),
            Modifier.clip(RoundedCornerShape(6.dp)).background(c.rose).padding(horizontal = 4.dp, vertical = 1.dp),
            fontFamily = FolioFonts.Mono, fontSize = 10.sp, lineHeight = 12.sp, fontWeight = FontWeight.SemiBold, color = c.onAccent,
        )
        Box(Modifier.size(8.dp).clip(CircleShape).background(c.rose))
        Box(Modifier.weight(1f).height(1.dp).background(c.rose))
    }
}

@Composable
private fun DropTarget(task: Task, min: Int, width: Dp) {
    val k = task.kind.colors()
    val shape = RoundedCornerShape(12.dp)
    Box(
        Modifier
            .offset(x = Gutter, y = yOf(min))
            .width(width - Gutter - 16.dp)
            .height(HourH * (task.mins / 60f) - 2.dp)
            .clip(shape)
            .background(k.color.tint(10))
            .drawBehind {
                drawRoundRect(
                    k.color, cornerRadius = androidx.compose.ui.geometry.CornerRadius(12.dp.toPx()),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(
                        2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx())),
                    ),
                )
            }
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Text("Buraya bırak · ${hhmm(min)}", fontFamily = FolioFonts.Mono, fontSize = 11.sp, fontWeight = FontWeight.Medium, color = k.ink)
    }
}

/* ---------- Planlanmamış görevler çekmecesi ---------- */

@Composable
private fun Drawer(
    loose: List<Task>,
    collapsed: Boolean,
    onToggle: () -> Unit,
    selectedId: String?,
    draggingId: String?,
    onSelect: (String) -> Unit,
    onClearSelection: () -> Unit,
    onAdd: () -> Unit,
    onDelete: (Task) -> Unit,
    onDragStart: (Task, Offset) -> Unit,
    onDrag: (Offset) -> Unit,
    onDragEnd: () -> Unit,
) {
    val c = Folio.colors
    val shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    Box {
        Column(
            Modifier
                .fillMaxWidth()
                .dropShadow(shape, Shadow(32.dp, c.sh2, offset = DpOffset(0.dp, (-12).dp), spread = (-12).dp))
                .clip(shape)
                .background(c.surface)
                .drawBehind { drawRect(c.line, size = Size(size.width, 1.dp.toPx())) }
                .padding(top = 8.dp)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(bottom = 64.dp),
        ) {
            Box(Modifier.align(Alignment.CenterHorizontally).size(40.dp, 4.dp).clip(CircleShape).background(c.line))
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.clip(CircleShape).pressable(onToggle, 0.98f), verticalAlignment = Alignment.CenterVertically) {
                    Text("Planlanmamış", fontFamily = FolioFonts.Serif, fontWeight = FontWeight.Medium, fontSize = 17.sp, lineHeight = 20.sp, color = c.ink)
                    Text(
                        "${loose.size}",
                        Modifier.padding(start = 8.dp).clip(CircleShape).background(c.sunken).padding(horizontal = 8.dp, vertical = 2.dp),
                        fontFamily = FolioFonts.Mono, fontSize = 11.sp, color = c.muted,
                    )
                    val rot by animateFloatAsState(if (collapsed) 180f else 0f, tween(200), label = "chev")
                    Icon(Lucide.ChevronDown, Modifier.padding(start = 6.dp).rotate(rot), size = 16.dp, tint = c.muted)
                }
                Spacer(Modifier.weight(1f))
                if (selectedId != null) {
                    Row(Modifier.clip(CircleShape).pressable(onClearSelection), verticalAlignment = Alignment.CenterVertically) {
                        Text("çizelgede bir saate dokun ", fontFamily = FolioFonts.Mono, fontSize = 11.sp, fontWeight = FontWeight.Medium, color = c.accentInk)
                        Icon(Lucide.X, size = 12.dp, tint = c.accentInk)
                    }
                } else {
                    Icon(Lucide.Hand, size = 12.dp, tint = c.muted)
                    Text(" basılı tut, sürükle ya da seç", fontFamily = FolioFonts.Mono, fontSize = 11.sp, color = c.muted)
                }
            }
            AnimatedVisibility(!collapsed, enter = expandVertically(), exit = shrinkVertically()) {
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (loose.isEmpty()) {
                        Box(
                            Modifier
                                .width(328.dp)
                                .height(92.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .border(1.dp, c.line, RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center,
                        ) { Text("her şey planlandı!", style = Folio.type.hand.copy(fontSize = 20.sp), color = c.muted) }
                    }
                    // Hareket dinleyicisi kart başına bir kez kurulur; geri çağrıların güncel halini okusun.
                    val start by rememberUpdatedState(onDragStart)
                    val move by rememberUpdatedState(onDrag)
                    val end by rememberUpdatedState(onDragEnd)
                    loose.forEach { t ->
                        key(t.id) {
                        var coords by remember { mutableStateOf<LayoutCoordinates?>(null) }
                        Box(
                            Modifier
                                .onGloballyPositioned { coords = it }
                                .pointerInput(t.id) {
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = { p -> coords?.let { start(t, it.localToWindow(p)) } },
                                        onDrag = { ch, amount ->
                                            ch.consume()
                                            move(amount)
                                        },
                                        onDragEnd = { end() },
                                        onDragCancel = { end() },
                                    )
                                }
                                .pressable({ onSelect(t.id) }, 0.97f),
                        ) { LooseCard(t, selected = selectedId == t.id, dragging = draggingId == t.id, onDelete = { onDelete(t) }) }
                        }
                    }
                }
            }
        }
        // Ajanda kendi + düğmesini çekmecenin üstüne yerleştirir.
        Fab(onAdd, Modifier.align(Alignment.TopEnd).offset(x = (-16).dp, y = (-72).dp))
    }
}

@Composable
private fun LooseCard(t: Task, selected: Boolean, dragging: Boolean, onDelete: (() -> Unit)? = null) {
    val c = Folio.colors
    val k = t.kind.colors()
    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier
            .width(136.dp)
            .alpha(if (dragging) 0.4f else 1f)
            .offset(y = if (selected) (-2).dp else 0.dp)
            .clip(shape)
            .background(if (selected) c.accent.tint(10) else c.bg)
            .border(1.dp, if (selected) c.accent else c.line, shape)
            .padding(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(24.dp, 4.dp).clip(CircleShape).background(k.color))
            Spacer(Modifier.weight(1f))
            if (selected) Icon(Lucide.Check, size = 14.dp, strokeWidth = 3f, tint = c.accentInk)
            else Icon(Lucide.GripVertical, size = 14.dp, tint = c.muted)
            if (onDelete != null) {
                Box(
                    Modifier
                        .padding(start = 4.dp)
                        .size(24.dp)
                        .clip(CircleShape)
                        .semantics { contentDescription = "${t.title} görevini sil" }
                        .pressable(onDelete, 0.85f),
                    contentAlignment = Alignment.Center,
                ) { Icon(Lucide.Trash2, size = 13.dp, tint = c.muted) }
            }
        }
        Text(
            t.title, Modifier.padding(top = 8.dp).height(36.dp), fontSize = 13.sp, lineHeight = 18.sp,
            fontWeight = FontWeight.SemiBold, fontFamily = FolioFonts.Sans, color = c.ink, maxLines = 2, overflow = TextOverflow.Ellipsis,
        )
        Text("${t.mins} dk · ${t.kind.label}", Modifier.padding(top = 4.dp), fontFamily = FolioFonts.Mono, fontSize = 11.sp, color = c.muted)
    }
}
