package com.okanm.folio.ui.screens.notebooks

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.okanm.folio.domain.model.DrawTool
import com.okanm.folio.domain.model.InkColor
import com.okanm.folio.domain.model.Stroke as InkStroke
import com.okanm.folio.ui.components.pressable
import com.okanm.folio.ui.icons.Icon
import com.okanm.folio.ui.icons.Lucide
import com.okanm.folio.ui.icons.LucideIcon
import com.okanm.folio.ui.theme.Folio
import com.okanm.folio.ui.theme.FolioColors
import com.okanm.folio.ui.theme.FolioFonts
import com.okanm.folio.ui.theme.floatShadow
import com.okanm.folio.ui.theme.resolve
import com.okanm.folio.ui.theme.tint

/** Düzenleyici aracı: yazı ya da bir çizim aracı. */
enum class EditorTool(val label: String, val icon: LucideIcon, val draw: DrawTool?) {
    Text("Yazı", Lucide.Type, null),
    Pen("Kalem", Lucide.Pen, DrawTool.Pen),
    Highlighter("Fosforlu", Lucide.Highlighter, DrawTool.Highlighter),
    Eraser("Silgi", Lucide.Eraser, DrawTool.Eraser),
}

private val Widths = mapOf(DrawTool.Pen to 2.5f, DrawTool.Highlighter to 18f, DrawTool.Eraser to 26f)

val InkNames = listOf(
    InkColor.Ink to "Mürekkep", InkColor.Accent to "Ultramarin", InkColor.Rose to "Gül",
    InkColor.Sage to "Deniz yeşili", InkColor.Slate to "Lavanta", InkColor.Ochre to "Safran",
)

/** Noktalardan (dp) orta nokta yumuşatmalı yol. */
private fun pathOf(pts: List<Float>, density: Float): Path = Path().apply {
    if (pts.size < 2) return@apply
    fun x(i: Int) = pts[i * 2] * density
    fun y(i: Int) = pts[i * 2 + 1] * density
    val n = pts.size / 2
    moveTo(x(0), y(0))
    if (n == 1) {
        lineTo(x(0) + 0.01f, y(0))
        return@apply
    }
    for (i in 1 until n - 1) quadraticTo(x(i), y(i), (x(i) + x(i + 1)) / 2, (y(i) + y(i + 1)) / 2)
    lineTo(x(n - 1), y(n - 1))
}

private fun DrawScope.paint(s: InkStroke, c: FolioColors) {
    val path = pathOf(s.points, density)
    val st = Stroke(s.width * density, cap = StrokeCap.Round, join = StrokeJoin.Round)
    when (s.tool) {
        DrawTool.Eraser -> drawPath(path, Color.Black, style = st, blendMode = BlendMode.Clear)
        DrawTool.Highlighter -> drawPath(path, s.color.resolve(c), alpha = 0.32f, style = st)
        DrawTool.Pen -> drawPath(path, s.color.resolve(c), style = st)
    }
}

/**
 * Notun üstündeki mürekkep katmanı. Yazı aracındayken dokunmaları geçirir;
 * çizim araçlarında tek parmak çizer (kaydırma için yazı aracına dönülür).
 * Noktalar dp cinsinden saklanır, böylece farklı ekran yoğunluklarında aynı yerde durur.
 */
@Composable
fun DrawingLayer(
    strokes: List<InkStroke>,
    tool: EditorTool,
    color: InkColor,
    onAdd: (InkStroke) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Folio.colors
    val live = remember { mutableStateListOf<Float>() }
    val drawTool = tool.draw
    Canvas(
        modifier
            // Silgi "destination-out" gibi çalışsın diye katman ayrı çizilir.
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .semantics { contentDescription = "Çizim katmanı" }
            .then(
                if (drawTool == null) {
                    Modifier
                } else {
                    Modifier.pointerInput(drawTool, color) {
                        awaitEachGesture {
                            val down = awaitFirstDown()
                            down.consume()
                            live.clear()
                            live += listOf(down.position.x / density, down.position.y / density)
                            while (true) {
                                val ev = awaitPointerEvent()
                                val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                if (!ch.pressed) break
                                if (ch.positionChange() != Offset.Zero) {
                                    live += listOf(ch.position.x / density, ch.position.y / density)
                                }
                                ch.consume()
                            }
                            if (live.isNotEmpty()) onAdd(InkStroke(drawTool, color, Widths.getValue(drawTool), live.toList()))
                            live.clear()
                        }
                    }
                },
            ),
    ) {
        strokes.forEach { paint(it, c) }
        if (live.isNotEmpty() && drawTool != null) paint(InkStroke(drawTool, color, Widths.getValue(drawTool), live.toList()), c)
    }
}

/* ---------- Yüzen araç çubuğu ---------- */

@Composable
fun NoteDock(tool: EditorTool, onTool: (EditorTool) -> Unit, color: InkColor, onColor: (InkColor) -> Unit, modifier: Modifier = Modifier) {
    val c = Folio.colors
    val inkName = InkNames.first { it.first == color }.second
    val status = when (tool) {
        EditorTool.Text -> "Yazı modu · çizmek için kalemi seç"
        EditorTool.Eraser -> "Silgi · çizimleri siler"
        else -> "${tool.label} · $inkName"
    }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            Modifier
                .clip(CircleShape)
                .background(c.surface.copy(alpha = 0.85f))
                .border(1.dp, c.line, CircleShape)
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (tool == EditorTool.Pen || tool == EditorTool.Highlighter) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(color.resolve(c)))
                Box(Modifier.width(8.dp))
            }
            Text(status, fontFamily = FolioFonts.Mono, fontSize = 10.5.sp, color = c.muted)
        }
        val shape = RoundedCornerShape(22.dp)
        Row(
            Modifier
                .floatShadow(shape, c)
                .clip(shape)
                .background(c.surface.copy(alpha = 0.92f))
                .border(1.dp, c.line, shape)
                .padding(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            EditorTool.entries.forEach { t ->
                val on = t == tool
                val bg by animateColorAsState(if (on) c.accent.tint(12) else c.accent.tint(0), tween(200), label = "tool")
                Box(
                    Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(bg)
                        .then(if (on) Modifier.border(1.dp, c.accent.tint(35), RoundedCornerShape(14.dp)) else Modifier)
                        .semantics {
                            selected = on
                            contentDescription = t.label
                        }
                        .pressable({ onTool(t) }, 0.92f),
                    contentAlignment = Alignment.Center,
                ) { Icon(t.icon, size = 18.dp, strokeWidth = 1.6f, tint = if (on) c.accentInk else c.muted) }
                if (t != EditorTool.Eraser) Box(Modifier.width(4.dp))
            }
            Box(Modifier.padding(horizontal = 6.dp).width(1.dp).height(24.dp).background(c.line))
            InkNames.forEach { (ink, name) ->
                val col = ink.resolve(c)
                val on = ink == color
                Box(
                    Modifier
                        .size(24.dp)
                        .semantics {
                            selected = on
                            contentDescription = name
                        }
                        .pressable({
                            onColor(ink)
                            if (tool == EditorTool.Text || tool == EditorTool.Eraser) onTool(EditorTool.Pen)
                        }, 0.9f),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier.size(18.dp).drawBehind {
                            if (on) {
                                drawCircle(col, size.minDimension / 2 + 3.5.dp.toPx())
                                drawCircle(c.surface, size.minDimension / 2 + 2.dp.toPx())
                            }
                            drawCircle(col)
                            // Islak mürekkep parıltısı.
                            drawCircle(
                                Brush.radialGradient(
                                    listOf(Color.White.copy(alpha = 0.38f), Color.Transparent),
                                    center = Offset(size.width * 0.34f, size.height * 0.3f),
                                    radius = size.width * 0.46f,
                                ),
                            )
                        },
                    )
                }
                if (ink != InkColor.Ochre) Box(Modifier.width(2.dp))
            }
        }
    }
}
