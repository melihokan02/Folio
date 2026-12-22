package com.okanm.folio.ui.screens.today

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.okanm.folio.domain.model.AgendaEvent
import com.okanm.folio.domain.model.InkColor
import com.okanm.folio.domain.model.Sketch
import com.okanm.folio.domain.model.SketchPath
import com.okanm.folio.ui.components.Eyebrow
import com.okanm.folio.ui.components.FolioCard
import com.okanm.folio.ui.components.FolioIconButton
import com.okanm.folio.ui.components.Hairline
import com.okanm.folio.ui.components.InkPalette
import com.okanm.folio.ui.components.SketchWidths
import com.okanm.folio.ui.components.Ring
import com.okanm.folio.ui.components.SketchPad
import com.okanm.folio.ui.components.TaskItem
import com.okanm.folio.ui.components.pressable
import com.okanm.folio.ui.icons.Icon
import com.okanm.folio.ui.icons.Lucide
import com.okanm.folio.ui.icons.LucideIcon
import com.okanm.folio.ui.theme.Folio
import com.okanm.folio.ui.theme.FolioFonts
import com.okanm.folio.ui.theme.paper
import com.okanm.folio.ui.theme.resolve
import com.okanm.folio.ui.theme.tint
import com.okanm.folio.ui.util.dayName
import com.okanm.folio.ui.util.hhmm
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/* ---------- İlerleme halkası ---------- */

@Composable
fun ProgressWidget(done: Int, total: Int, focusMins: Int, goal: Int, modifier: Modifier = Modifier) {
    val c = Folio.colors
    val ratio = if (total > 0) done / total.toFloat() else 0f
    FolioCard(modifier) {
        Column(Modifier.padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Eyebrow("İlerleme", Modifier.weight(1f))
                Text("bugün", style = Folio.type.mono, color = c.muted)
            }
            Box(Modifier.padding(vertical = 16.dp).align(Alignment.CenterHorizontally), contentAlignment = Alignment.Center) {
                Ring(ratio, 104.dp, 5.dp)
                Ring(if (goal > 0) focusMins / goal.toFloat() else 0f, 82.dp, 5.dp, color = c.sage) {
                    Text(
                        "${com.okanm.folio.ui.components.animatedInt((ratio * 100).toInt())}%",
                        fontFamily = FolioFonts.Mono, fontWeight = FontWeight.Medium,
                        fontSize = 19.sp, letterSpacing = (-0.04).em, color = c.ink,
                    )
                }
            }
            Legend(c.accent, "Görev", "$done/$total")
            Spacer(Modifier.height(4.dp))
            Legend(c.sage, "Odak", "$focusMins/$goal dk")
        }
    }
}

@Composable
private fun Legend(color: androidx.compose.ui.graphics.Color, label: String, value: String) {
    val c = Folio.colors
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(label, Modifier.padding(start = 6.dp).weight(1f), fontSize = 12.sp, fontFamily = FolioFonts.Sans, color = c.muted)
        Text(value, fontSize = 12.sp, fontFamily = FolioFonts.Mono, fontWeight = FontWeight.Medium, color = c.ink)
    }
}

/* ---------- Sınav geri sayımı ---------- */

private fun examBadge(title: String): String {
    val t = title.lowercase(java.util.Locale.forLanguageTag("tr"))
    return when {
        "vize" in t -> "Vize"
        "final" in t -> "Final"
        "quiz" in t -> "Quiz"
        else -> "Teslim"
    }
}

/** "Organik Kimya Vizesi" → "Organik Kimya" */
private fun examSubject(title: String): String =
    title.replace(Regex("\\s+(Vizesi|Finali|Sınavı|Quizi|Teslimi)$", RegexOption.IGNORE_CASE), "").ifBlank { title }

@Composable
fun CountdownWidget(event: AgendaEvent?, prep: Float, modifier: Modifier = Modifier) {
    val c = Folio.colors
    FolioCard(modifier) {
        Column(Modifier.padding(16.dp).fillMaxHeight()) {
            if (event == null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Eyebrow("Geri sayım", Modifier.weight(1f))
                    Icon(Lucide.GraduationCap, size = 16.dp, tint = c.muted)
                }
                Spacer(Modifier.weight(1f))
                Text("yaklaşan sınav yok", style = Folio.type.hand, color = c.muted)
                Text(
                    "Ajandaya \"Teslim\" türünde bir etkinlik ekle.",
                    Modifier.padding(top = 4.dp), fontSize = 12.sp, lineHeight = 16.sp,
                    fontFamily = FolioFonts.Sans, color = c.muted,
                )
                return@Column
            }
            val target = event.date.atStartOfDay(ZoneId.systemDefault()).plusMinutes(event.startMin.toLong()).toInstant()
            val now by produceState(Instant.now()) {
                while (true) {
                    value = Instant.now()
                    delay(1000)
                }
            }
            val secs = Duration.between(now, target).seconds.coerceAtLeast(0)
            // Nokta geri sayımla birlikte saniyede bir atar: sürekli animasyon yerine kısa geçişler,
            // saydamlık da yalnızca çizimde okunur (boştayken ekran kare kare yeniden çizilmez).
            val pulse = androidx.compose.animation.core.animateFloatAsState(
                if (secs % 2 == 0L) 1f else 0.35f, tween(420), label = "p",
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier
                        .clip(CircleShape)
                        .background(c.ochre.tint(10))
                        .border(1.dp, c.ochre.tint(25), CircleShape)
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(6.dp).graphicsLayer { alpha = pulse.value }.clip(CircleShape).background(c.ochre))
                    Text(
                        examBadge(event.title).uppercase(java.util.Locale.forLanguageTag("tr")),
                        Modifier.padding(start = 6.dp),
                        fontFamily = FolioFonts.Mono, fontSize = 10.sp, fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.05.em, color = c.amberInk,
                    )
                }
                Spacer(Modifier.weight(1f))
                Icon(Lucide.GraduationCap, size = 16.dp, tint = c.muted)
            }
            Text(
                examSubject(event.title), Modifier.padding(top = 12.dp),
                fontFamily = FolioFonts.Serif, fontWeight = FontWeight.Medium, fontSize = 18.sp, lineHeight = 20.sp,
                color = c.ink, maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
            Text(
                listOfNotNull(dayName(event.date), event.meta, hhmm(event.startMin)).joinToString(" · "),
                Modifier.padding(top = 2.dp), fontSize = 12.sp, lineHeight = 16.sp, fontFamily = FolioFonts.Sans,
                color = c.muted, maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.weight(1f).height(12.dp))
            Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(secs / 86400 to "gün", secs % 86400 / 3600 to "saat", secs % 3600 / 60 to "dk").forEach { (v, l) ->
                    Column(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(c.bg)
                            .border(1.dp, c.line, RoundedCornerShape(10.dp))
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text("%02d".format(v), fontFamily = FolioFonts.Mono, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 24.sp, color = c.ink)
                        Text(l, fontSize = 10.sp, lineHeight = 12.sp, fontFamily = FolioFonts.Sans, color = c.muted)
                    }
                }
            }
            Row(Modifier.padding(top = 12.dp)) {
                Text("Hazırlık", Modifier.weight(1f), fontSize = 11.sp, fontFamily = FolioFonts.Sans, color = c.muted)
                Text("${(prep * 100).toInt()}%", fontSize = 11.sp, fontFamily = FolioFonts.Mono, fontWeight = FontWeight.Medium, color = c.ink)
            }
            Box(Modifier.padding(top = 4.dp).fillMaxWidth().height(6.dp).clip(CircleShape).background(c.sunken)) {
                Box(Modifier.fillMaxWidth(prep.coerceIn(0f, 1f)).fillMaxHeight().clip(CircleShape).background(c.ochre))
            }
        }
    }
}

/* ---------- Hızlı eskiz ---------- */

@Composable
fun SketchWidget(
    sketch: Sketch?,
    count: Int,
    onAdd: (Sketch, SketchPath) -> Unit,
    onUndo: (Sketch) -> Unit,
    onClear: (Sketch) -> Unit,
    onCreate: () -> Unit,
    onOpenAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Folio.colors
    var color by rememberSaveable { mutableStateOf(InkColor.Accent) }
    var width by rememberSaveable { mutableStateOf(SketchWidths[1].first) }
    FolioCard(modifier) {
        if (sketch == null) {
            Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Lucide.PenLine, size = 26.dp, strokeWidth = 1.6f, tint = c.muted)
                Text("henüz eskiz yok", Modifier.padding(top = 6.dp), style = Folio.type.hand, color = c.muted)
                Text(
                    "Bir eskiz oluştur",
                    Modifier
                        .padding(top = 12.dp)
                        .clip(CircleShape)
                        .background(c.accent)
                        .pressable(onCreate)
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = FolioFonts.Sans, color = c.onAccent,
                )
            }
            return@FolioCard
        }
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(c.ochre.tint(12))
                    .border(1.dp, c.ochre.tint(22), RoundedCornerShape(11.dp)),
                contentAlignment = Alignment.Center,
            ) { Icon(Lucide.Pin, size = 15.dp, strokeWidth = 2f, tint = c.amberInk) }
            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                Text(
                    sketch.title, fontFamily = FolioFonts.Serif, fontWeight = FontWeight.Medium, fontSize = 16.sp,
                    lineHeight = 18.sp, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                val strokes = sketch.paths.size
                Text(
                    "sabitlendi · ${hhmm(sketch.createdAt.atZone(ZoneId.systemDefault()).let { it.hour * 60 + it.minute })}" +
                        if (strokes > 0) " · $strokes çizgi" else "",
                    Modifier.padding(top = 2.dp), fontFamily = FolioFonts.Mono, fontSize = 10.sp, lineHeight = 12.sp, color = c.muted,
                )
            }
            FolioIconButton(Lucide.Undo2, "Geri al", { onUndo(sketch) }, size = 34.dp, ghost = true, tint = c.muted)
            FolioIconButton(Lucide.Trash2, "Temizle", { onClear(sketch) }, size = 34.dp, ghost = true, tint = c.muted)
        }
        val shape = RoundedCornerShape(16.dp)
        Box(
            Modifier
                .padding(horizontal = 10.dp)
                .fillMaxWidth()
                .aspectRatio(sketch.width / sketch.height)
                .clip(shape)
                .background(c.canvas)
                .paper(com.okanm.folio.domain.model.Paper.Dotted, c)
                .border(1.dp, c.line, shape),
        ) {
            SketchPad(sketch, color, { onAdd(sketch, it) }, width = width)
            androidx.compose.animation.AnimatedVisibility(
                sketch.paths.isEmpty() && !sketch.builtin,
                Modifier.align(Alignment.Center),
                enter = androidx.compose.animation.fadeIn(),
                exit = androidx.compose.animation.fadeOut(),
            ) {
                Text("parmağınla çiz", style = Folio.type.hand.copy(fontSize = 22.sp), color = c.muted.copy(alpha = 0.7f))
            }
        }
        InkPalette(
            color, { color = it }, width, { width = it },
            Modifier.fillMaxWidth().padding(horizontal = 10.dp).padding(top = 10.dp),
            swatch = 30.dp,
        )
        Row(
            Modifier.fillMaxWidth().pressable(onOpenAll, 0.99f).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Tüm eskizler · $count", Modifier.weight(1f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = FolioFonts.Sans, color = c.muted)
            Icon(Lucide.ArrowUpRight, size = 14.dp, tint = c.muted)
        }
    }
}

/* ---------- Bugünün öncelikleri ---------- */

@Composable
fun TasksWidget(
    tasks: List<com.okanm.folio.domain.model.Task>,
    today: LocalDate,
    onToggle: (String) -> Unit,
    onAgenda: () -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Folio.colors
    FolioCard(modifier) {
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Bugünün Öncelikleri", fontFamily = FolioFonts.Serif, fontWeight = FontWeight.Medium, fontSize = 18.sp, lineHeight = 24.sp, color = c.ink)
            Text(
                "${tasks.count { it.done }}/${tasks.size}",
                Modifier.padding(start = 8.dp).clip(CircleShape).background(c.sunken).padding(horizontal = 8.dp, vertical = 2.dp),
                fontFamily = FolioFonts.Mono, fontSize = 11.sp, color = c.muted,
            )
            Spacer(Modifier.weight(1f))
            Row(
                Modifier.clip(CircleShape).pressable(onAgenda).padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Ajanda", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = FolioFonts.Sans, color = c.accentInk)
                Spacer(Modifier.width(4.dp))
                Icon(Lucide.ArrowRight, size = 14.dp, tint = c.accentInk)
            }
        }
        Column(Modifier.padding(horizontal = 16.dp)) {
            tasks.forEachIndexed { i, t ->
                if (i > 0) Hairline()
                val overdue = t.date != null && t.date < today
                TaskItem(
                    t.title, t.done, { onToggle(t.id) },
                    time = if (overdue) "gecikti" else t.startMin?.let(::hhmm),
                    priority = t.priority, kind = t.kind,
                )
            }
            if (tasks.isEmpty()) {
                Text(
                    "bugün için görev yok",
                    Modifier.fillMaxWidth().padding(vertical = 24.dp),
                    style = Folio.type.hand.copy(fontSize = 20.sp), color = c.muted,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }
        Hairline()
        Row(
            Modifier.fillMaxWidth().pressable(onAdd, 0.99f).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(22.dp).dashedBorder(c.muted.copy(alpha = 0.5f)),
                contentAlignment = Alignment.Center,
            ) { Icon(Lucide.Plus, size = 13.dp, strokeWidth = 2.5f, tint = c.muted) }
            Text("Görev ekle", Modifier.padding(start = 12.dp), fontSize = 14.sp, fontWeight = FontWeight.Medium, fontFamily = FolioFonts.Sans, color = c.muted)
        }
    }
}

private fun Modifier.dashedBorder(color: androidx.compose.ui.graphics.Color) = drawBehind {
    val w = 1.5.dp.toPx()
    drawRoundRect(
        color,
        topLeft = androidx.compose.ui.geometry.Offset(w / 2, w / 2),
        size = androidx.compose.ui.geometry.Size(size.width - w, size.height - w),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(7.dp.toPx()),
        style = androidx.compose.ui.graphics.drawscope.Stroke(
            w, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 2.5.dp.toPx())),
        ),
    )
}

/* ---------- Alışkanlıklar ---------- */

private val WeekLetters = listOf("P", "S", "Ç", "P", "C", "C", "P")

/**
 * Haftalık alışkanlık takibi. Her alışkanlığın kendi serisi vardır:
 * bugün işaretlendiyse alev dolu ve alışkanlığın renginde yanar, işaretlenmediyse
 * seri "devam ettirilebilir" (çizgi alev), seri yoksa sönük görünür.
 * Ada dokunmak düzenler; + yeni alışkanlık ekler.
 */
@Composable
fun HabitsWidget(
    habits: List<com.okanm.folio.domain.model.Habit>,
    week: List<LocalDate>,
    today: LocalDate,
    checks: Map<String, Set<LocalDate>>,
    streaks: Map<String, Int>,
    best: Map<String, Int>,
    onToggle: (String, LocalDate) -> Unit,
    onSave: (String?, String, InkColor) -> Unit,
    onDelete: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Folio.colors
    // null → kapalı; "" → yeni alışkanlık; aksi halde düzenlenen alışkanlığın kimliği.
    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    val doneToday = habits.count { checks[it.id]?.contains(today) == true }
    FolioCard(modifier) {
        Column(Modifier.padding(start = 16.dp, end = 10.dp, top = 12.dp, bottom = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Eyebrow("Alışkanlık", Modifier.weight(1f))
                if (habits.isNotEmpty()) {
                    Text("$doneToday/${habits.size}", fontFamily = FolioFonts.Mono, fontSize = 11.sp, color = c.muted)
                }
                FolioIconButton(Lucide.Plus, "Alışkanlık ekle", { editing = "" }, size = 28.dp, ghost = true, tint = c.muted)
            }
            if (habits.isEmpty()) {
                Text("alışkanlık yok", Modifier.padding(top = 8.dp), style = Folio.type.hand, color = c.muted)
                Text(
                    "Su içmek, kitap okumak… + ile ekle.",
                    Modifier.padding(top = 2.dp), fontSize = 12.sp, lineHeight = 16.sp, fontFamily = FolioFonts.Sans, color = c.muted,
                )
            }
            habits.forEach { h ->
                val col = h.color.resolve(c)
                val days = checks[h.id].orEmpty()
                Row(
                    Modifier.padding(top = 10.dp, end = 6.dp).fillMaxWidth().clip(RoundedCornerShape(6.dp))
                        .pressable({ editing = h.id }, 0.98f),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        h.name, Modifier.weight(1f), fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold,
                        fontFamily = FolioFonts.Sans, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    StreakBadge(streaks[h.id] ?: 0, today in days, col)
                }
                Row(Modifier.padding(top = 5.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    week.forEachIndexed { i, d ->
                        HabitDay(
                            on = d in days, color = col, isToday = d == today, future = d.isAfter(today),
                            label = "${h.name} · ${WeekLetters[i]}",
                        ) { onToggle(h.id, d) }
                    }
                }
            }
        }
    }
    editing?.let { id ->
        val h = habits.firstOrNull { it.id == id }
        HabitDialog(
            initial = h,
            best = h?.let { best[it.id] } ?: 0,
            onSave = { name, color -> onSave(h?.id, name, color) },
            onDelete = h?.let { { onDelete(it.id) } },
            onDismiss = { editing = null },
        )
    }
}

@Composable
private fun StreakBadge(streak: Int, doneToday: Boolean, color: androidx.compose.ui.graphics.Color) {
    val c = Folio.colors
    val alive = streak > 0
    val tint by animateColorAsState(
        when {
            doneToday -> color
            alive -> color.copy(alpha = 0.75f)
            else -> c.muted.copy(alpha = 0.45f)
        },
        tween(300), label = "flame",
    )
    // Seri 3 günü geçince alev göründüğünde (ve seri arttığında) birkaç kez titreyip durur.
    val flicker = androidx.compose.runtime.remember { androidx.compose.animation.core.Animatable(1f) }
    val reduce = com.okanm.folio.ui.components.rememberReduceMotion()
    androidx.compose.runtime.LaunchedEffect(doneToday && streak >= 3, streak) {
        if (doneToday && streak >= 3 && !reduce) {
            repeat(3) {
                flicker.animateTo(1.14f, tween(260))
                flicker.animateTo(1f, tween(260))
            }
        } else flicker.snapTo(1f)
    }
    val pop = androidx.compose.animation.core.animateFloatAsState(
        if (doneToday) 1f else 0.86f,
        androidx.compose.animation.core.spring(0.35f, 500f), label = "pop",
    )
    Row(
        Modifier.semantics(mergeDescendants = true) {
            contentDescription = if (alive) "$streak günlük seri" else "Seri yok"
        },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            Lucide.Flame, Modifier.graphicsLayer { val k = pop.value * flicker.value; scaleX = k; scaleY = k }, size = 13.dp,
            strokeWidth = if (doneToday) 1.4f else 1.9f, tint = tint, filled = doneToday,
        )
        androidx.compose.animation.AnimatedContent(
            streak,
            transitionSpec = {
                val up = targetState > initialState
                (androidx.compose.animation.slideInVertically { if (up) it else -it } + androidx.compose.animation.fadeIn()) togetherWith
                    (androidx.compose.animation.slideOutVertically { if (up) -it else it } + androidx.compose.animation.fadeOut())
            },
            label = "streak",
        ) { n ->
            Text(
                "$n", Modifier.padding(start = 2.dp), fontFamily = FolioFonts.Mono, fontSize = 11.sp,
                fontWeight = if (doneToday) FontWeight.SemiBold else FontWeight.Normal, color = tint,
            )
        }
    }
}

@Composable
private fun HabitDay(
    on: Boolean,
    color: androidx.compose.ui.graphics.Color,
    isToday: Boolean,
    future: Boolean,
    label: String,
    onClick: () -> Unit,
) {
    val c = Folio.colors
    val bg by animateColorAsState(if (on) color else c.sunken, tween(160), label = "habit")
    val k by androidx.compose.animation.core.animateFloatAsState(
        if (on) 1f else 0.9f, androidx.compose.animation.core.spring(0.4f, 600f), label = "day",
    )
    Box(
        Modifier
            .size(16.dp)
            .scale(k)
            .alpha(if (future) 0.4f else 1f)
            .clip(RoundedCornerShape(5.dp))
            .background(bg)
            .then(if (isToday && !on) Modifier.border(1.5.dp, color.copy(alpha = 0.6f), RoundedCornerShape(5.dp)) else Modifier)
            .semantics {
                selected = on
                contentDescription = label
            }
            .pressable(onClick, 0.85f, enabled = !future),
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.animation.AnimatedVisibility(
            on,
            enter = androidx.compose.animation.scaleIn() + androidx.compose.animation.fadeIn(),
            exit = androidx.compose.animation.fadeOut(),
        ) { Icon(Lucide.Check, size = 10.dp, strokeWidth = 3.2f, tint = c.onAccent) }
    }
}

/** Alışkanlık ekleme/düzenleme penceresi. */
@Composable
private fun HabitDialog(
    initial: com.okanm.folio.domain.model.Habit?,
    best: Int,
    onSave: (String, InkColor) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    val c = Folio.colors
    var name by rememberSaveable { mutableStateOf(initial?.name ?: "") }
    var color by rememberSaveable { mutableStateOf(initial?.color ?: InkColor.Accent) }
    var armed by remember { mutableStateOf(false) }
    val ok = name.isNotBlank()
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.surface,
        title = {
            Text(
                if (initial == null) "Yeni alışkanlık" else "Alışkanlığı düzenle",
                fontFamily = FolioFonts.Serif, fontSize = 20.sp, color = c.ink,
            )
        },
        text = {
            Column {
                com.okanm.folio.ui.components.FolioTextField(name, { name = it.take(24) }, placeholder = "Su · 2L, Kitap, Koşu…")
                Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    com.okanm.folio.ui.components.SketchInks.forEach { (ink, label) ->
                        val col = ink.resolve(c)
                        val on = ink == color
                        Box(
                            Modifier
                                .size(30.dp)
                                .semantics {
                                    selected = on
                                    contentDescription = label
                                }
                                .pressable({ color = ink }, 0.85f)
                                .drawBehind {
                                    val r = size.minDimension / 2 - 3.dp.toPx()
                                    if (on) {
                                        drawCircle(col, r + 3.dp.toPx())
                                        drawCircle(c.surface, r + 1.5.dp.toPx())
                                    }
                                    drawCircle(col, r)
                                },
                        )
                    }
                }
                if (initial != null) {
                    Text(
                        "En uzun seri: $best gün",
                        Modifier.padding(top = 14.dp), fontFamily = FolioFonts.Mono, fontSize = 12.sp, color = c.muted,
                    )
                }
            }
        },
        confirmButton = {
            androidx.compose.material3.TextButton(
                {
                    onSave(name, color)
                    onDismiss()
                },
                enabled = ok,
            ) { Text("Kaydet", color = if (ok) c.accentInk else c.muted, fontWeight = FontWeight.SemiBold) }
        },
        dismissButton = {
            Row {
                if (onDelete != null) {
                    androidx.compose.material3.TextButton({
                        if (armed) {
                            onDelete()
                            onDismiss()
                        } else {
                            armed = true
                        }
                    }) { Text(if (armed) "Emin misin?" else "Sil", color = c.roseInk, fontWeight = FontWeight.SemiBold) }
                }
                androidx.compose.material3.TextButton(onDismiss) { Text("Vazgeç", color = c.muted) }
            }
        },
    )
}
