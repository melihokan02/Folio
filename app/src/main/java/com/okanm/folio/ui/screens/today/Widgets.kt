package com.okanm.folio.ui.screens.today

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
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
                        "${(ratio * 100).toInt()}%",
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
            val pulse by rememberInfiniteTransition(label = "pulse")
                .animateFloat(1f, 0.35f, infiniteRepeatable(tween(1000), RepeatMode.Reverse), label = "p")

            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier
                        .clip(CircleShape)
                        .background(c.ochre.tint(10))
                        .border(1.dp, c.ochre.tint(25), CircleShape)
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(6.dp).alpha(pulse).clip(CircleShape).background(c.ochre))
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

private val PadColors = listOf(InkColor.Accent to "Mavi", InkColor.Rose to "Gül", InkColor.Ink to "Mürekkep")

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
    FolioCard(modifier) {
        if (sketch == null) {
            Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("henüz eskiz yok", style = Folio.type.hand, color = c.muted)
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
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 16.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(c.ochre.tint(10))
                    .border(1.dp, c.ochre.tint(20), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center,
            ) { Icon(Lucide.Pin, size = 15.dp, strokeWidth = 2f, tint = c.amberInk) }
            Column(Modifier.weight(1f).padding(start = 8.dp)) {
                Text(
                    sketch.title, fontFamily = FolioFonts.Serif, fontWeight = FontWeight.Medium, fontSize = 15.sp,
                    lineHeight = 16.sp, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "sabitlendi · ${hhmm(sketch.createdAt.atZone(ZoneId.systemDefault()).let { it.hour * 60 + it.minute })}",
                    Modifier.padding(top = 2.dp), fontFamily = FolioFonts.Mono, fontSize = 10.sp, lineHeight = 12.sp, color = c.muted,
                )
            }
            PadColors.forEach { (ink, name) ->
                val col = ink.resolve(c)
                val on = color == ink
                Box(
                    Modifier
                        .size(28.dp)
                        .semantics {
                            selected = on
                            contentDescription = "$name kalem"
                        }
                        .pressable({ color = ink }, 0.9f),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier.size(14.dp).drawBehind {
                            if (on) {
                                drawCircle(col, size.minDimension / 2 + 3.5.dp.toPx())
                                drawCircle(c.surface, size.minDimension / 2 + 2.dp.toPx())
                            }
                            drawCircle(col)
                        },
                    )
                }
            }
            FolioIconButton(Lucide.Undo2, "Geri al", { onUndo(sketch) }, size = 32.dp, ghost = true)
            FolioIconButton(Lucide.Trash2, "Temizle", { onClear(sketch) }, size = 32.dp, ghost = true)
        }
        Box(
            Modifier
                .padding(horizontal = 8.dp)
                .fillMaxWidth()
                .aspectRatio(sketch.width / sketch.height)
                .clip(RoundedCornerShape(14.dp))
                .background(c.sunken.copy(alpha = 0.7f))
                .paper(com.okanm.folio.domain.model.Paper.Dotted, c),
        ) {
            SketchPad(sketch, color, { onAdd(sketch, it) })
            Text(
                "parmağınla çiz",
                Modifier.align(Alignment.BottomEnd).padding(end = 12.dp, bottom = 8.dp),
                fontFamily = FolioFonts.Mono, fontSize = 10.sp, color = c.muted,
            )
        }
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

@Composable
fun HabitsWidget(
    habits: List<com.okanm.folio.domain.model.Habit>,
    week: List<LocalDate>,
    today: LocalDate,
    checks: Map<String, Set<LocalDate>>,
    onToggle: (String, LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Folio.colors
    val streak = checks.values.sumOf { it.size }
    FolioCard(modifier) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Eyebrow("Alışkanlık", Modifier.weight(1f))
                Icon(Lucide.Flame, size = 12.dp, tint = c.amberInk)
                Text(" $streak", fontFamily = FolioFonts.Mono, fontSize = 11.sp, color = c.amberInk)
            }
            if (habits.isEmpty()) {
                Text("alışkanlık yok", Modifier.padding(top = 12.dp), style = Folio.type.hand, color = c.muted)
            }
            habits.forEach { h ->
                val col = h.color.resolve(c)
                Text(h.name, Modifier.padding(top = 10.dp), fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold, fontFamily = FolioFonts.Sans, color = c.ink)
                Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    week.forEachIndexed { i, d ->
                        val on = checks[h.id]?.contains(d) == true
                        val bg by animateColorAsState(if (on) col else c.sunken, tween(150), label = "habit")
                        Box(
                            Modifier
                                .size(16.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(bg)
                                .then(if (d == today) Modifier.border(1.dp, c.line, RoundedCornerShape(5.dp)) else Modifier)
                                .semantics {
                                    selected = on
                                    contentDescription = "${h.name} · ${WeekLetters[i]}"
                                }
                                .pressable({ onToggle(h.id, d) }, 0.85f),
                        )
                    }
                }
            }
        }
    }
}

/* ---------- Hava durumu (şimdilik örnek veri) ---------- */

@Composable
fun WeatherWidget(modifier: Modifier = Modifier) {
    val c = Folio.colors
    val hours = listOf(
        Triple("12", Lucide.Sun, 19), Triple("15", Lucide.CloudSun, 18),
        Triple("18", Lucide.Cloud, 15), Triple("21", Lucide.CloudRain, 12),
    )
    FolioCard(modifier) {
        Column(Modifier.padding(16.dp).fillMaxHeight()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Eyebrow("Hava", Modifier.weight(1f))
                Text("Kampüs", style = Folio.type.mono, color = c.muted)
            }
            Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Lucide.CloudSun, size = 36.dp, strokeWidth = 1.6f, tint = c.ochre)
                Text(
                    "18°", Modifier.padding(start = 8.dp), fontFamily = FolioFonts.Serif, fontSize = 36.sp,
                    lineHeight = 36.sp, letterSpacing = (-0.02).em, color = c.ink,
                )
            }
            Text("Parçalı bulutlu · akşam yağmur", fontSize = 12.sp, fontFamily = FolioFonts.Sans, color = c.muted)
            Spacer(Modifier.weight(1f).height(12.dp))
            Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                hours.forEach { (t, icon, v) -> HourCell(t, icon, v, Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun HourCell(t: String, icon: LucideIcon, v: Int, modifier: Modifier) {
    val c = Folio.colors
    Column(
        modifier.clip(RoundedCornerShape(8.dp)).background(c.sunken).padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(t, fontFamily = FolioFonts.Mono, fontSize = 9.sp, color = c.muted)
        Icon(icon, size = 14.dp, tint = c.muted)
        Text("$v°", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, fontFamily = FolioFonts.Sans, color = c.ink)
    }
}
