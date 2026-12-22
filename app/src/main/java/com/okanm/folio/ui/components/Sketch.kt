package com.okanm.folio.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import com.okanm.folio.domain.model.InkColor
import com.okanm.folio.domain.model.Sketch
import com.okanm.folio.domain.model.SketchPath
import com.okanm.folio.ui.theme.Folio
import com.okanm.folio.ui.theme.FolioColors
import com.okanm.folio.ui.theme.FolioFonts
import com.okanm.folio.ui.theme.resolve
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

/* ------------------------------------------------------------------
   El çizimi yardımcıları — prototipteki sketch.tsx'in karşılığı.
   Eskiz izleri, eskizin kendi görüntü alanında (ör. 345×152) SVG
   path metni olarak saklanır; ekrana ölçeklenerek çizilir.
   ------------------------------------------------------------------ */

private fun rnd(i: Int, seed: Int): Float {
    val x = sin(i * 127.1 + seed * 311.7) * 43758.5453
    return (x - floor(x)).toFloat()
}

private fun f(n: Float) = "%.1f".format(java.util.Locale.US, n)

/** Orta nokta karesel yumuşatma: serbest çizim mürekkep gibi görünür, çokgen gibi değil. */
fun smooth(pts: List<Offset>): String {
    if (pts.isEmpty()) return ""
    if (pts.size < 3) {
        val a = pts.first()
        val b = pts.last()
        return "M${f(a.x)} ${f(a.y)} L${f(b.x + 0.01f)} ${f(b.y)}"
    }
    val sb = StringBuilder("M${f(pts[0].x)} ${f(pts[0].y)}")
    for (i in 1 until pts.size - 1) {
        val p = pts[i]
        val n = pts[i + 1]
        sb.append(" Q${f(p.x)} ${f(p.y)} ${f((p.x + n.x) / 2)} ${f((p.y + n.y) / 2)}")
    }
    val last = pts.last()
    return sb.append(" L${f(last.x)} ${f(last.y)}").toString()
}

/** Başlangıcını hafifçe aşan el çizimi halka (bir kelimeyi kalemle daire içine almak gibi). */
fun wobblyEllipse(cx: Float, cy: Float, rx: Float, ry: Float, seed: Int = 1, jitter: Float = 0.05f): String {
    val n = 26
    val start = rnd(0, seed) * Math.PI.toFloat() * 2
    val sweep = Math.PI.toFloat() * 2 + 0.5f
    val pts = (0..n).map { i ->
        val a = start + sweep * i / n
        val k = 1 + (rnd(i, seed) - 0.5f) * jitter * 2 + (i / n.toFloat()) * 0.06f
        Offset(cx + cos(a) * rx * k, cy + sin(a) * ry * k)
    }
    return smooth(pts)
}

fun wobblyLine(x1: Float, y1: Float, x2: Float, y2: Float, seed: Int = 1, bend: Float = 0f): String {
    val n = 8
    val dx = x2 - x1
    val dy = y2 - y1
    val len = hypot(dx, dy).takeIf { it > 0 } ?: 1f
    val px = -dy / len
    val py = dx / len
    val pts = (0..n).map { i ->
        val t = i / n.toFloat()
        val off = bend * sin(Math.PI * t).toFloat() + if (i in 1 until n) (rnd(i, seed) - 0.5f) * 2 else 0f
        Offset(x1 + dx * t + px * off, y1 + dy * t + py * off)
    }
    return smooth(pts)
}

fun arrowHead(x1: Float, y1: Float, x2: Float, y2: Float, s: Float = 8f): String {
    val a = atan2(y2 - y1, x2 - x1)
    return "M${f(x2 + cos(a + 2.55f) * s)} ${f(y2 + sin(a + 2.55f) * s)} L${f(x2)} ${f(y2)} " +
        "L${f(x2 + cos(a - 2.55f) * s)} ${f(y2 + sin(a - 2.55f) * s)}"
}

fun curve(fn: (Float) -> Float, from: Float, to: Float, step: Float = 12f, seed: Int = 1): String {
    val pts = mutableListOf<Offset>()
    var x = from
    var i = 0
    while (x <= to) {
        pts += Offset(x, fn(x) + (rnd(i, seed) - 0.5f) * 1.6f)
        x += step
        i++
    }
    return smooth(pts)
}

private val pathCache = HashMap<String, Path>()

/** SVG path metnini Compose Path'e çevirir (önbellekli). */
fun svgPath(d: String): Path = pathCache.getOrPut(d) { PathParser().parsePathString(d).toPath() }

/* ---------- Hazır P–V diyagramı (345×152 görüntü alanı) ---------- */

private object Pv {
    fun y(x: Float) = 124f - 2288f / (x - 20f)
    val axes = listOf(
        wobblyLine(30f, 124f, 30f, 22f, 3), arrowHead(30f, 40f, 30f, 20f, 7f),
        wobblyLine(30f, 124f, 200f, 124f, 4), arrowHead(180f, 124f, 202f, 124f, 7f),
    )
    val iso = curve(::y, 46f, 190f, 12f, 2)
    val underline = wobblyLine(230f, 72f, 318f, 69f, 7, 2f)
}

private fun DrawScope.drawPv(c: FolioColors, tm: TextMeasurer) {
    val ink = Stroke(1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    Pv.axes.forEach { drawPath(svgPath(it), c.ink.copy(alpha = 0.85f), style = ink) }
    drawPath(svgPath(Pv.iso), c.accent, style = Stroke(2.2f, cap = StrokeCap.Round))
    drawCircle(c.accent, 3.5f, Offset(62f, Pv.y(62f)))
    drawCircle(c.accent, 3.5f, Offset(154f, Pv.y(154f)))

    // SVG metni taban çizgisine (y) göre konumlar; drawText üst kenara göre — yaklaşık %80 kaydır.
    // Yazı boyutu görüntü alanı biriminde verilir; sp'ye çevirirken yoğunluk ve yazı ölçeği nötrlenir.
    fun text(s: String, x: Float, y: Float, size: Float, color: androidx.compose.ui.graphics.Color, bold: Boolean = false) {
        val style = TextStyle(
            fontFamily = FolioFonts.Hand, fontSize = (size / density / fontScale).sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium, color = color,
        )
        drawText(tm, s, Offset(x, y - size * 0.8f), style)
    }
    text("P", 12f, 30f, 18f, c.ink)
    text("V", 194f, 144f, 18f, c.ink)
    text("1", 68f, Pv.y(62f) - 2f, 16f, c.ink)
    text("2", 156f, Pv.y(154f) - 8f, 16f, c.ink)
    rotate(-14f, Offset(96f, 80f)) { text("izotermal", 96f, 80f, 17f, c.accentInk) }
    text("ΔS ≥ 0", 232f, 62f, 32f, c.accent, bold = true)
    drawPath(svgPath(Pv.underline), c.accent, style = Stroke(2f, cap = StrokeCap.Round))
    text("unutma!", 246f, 100f, 20f, c.muted)
}

/** Görüntü alanını (w×h) kutuya ortalayıp sığdırır (SVG `xMidYMid meet`). */
private inline fun DrawScope.inViewBox(w: Float, h: Float, block: DrawScope.() -> Unit) {
    val k = min(size.width / w, size.height / h)
    val ox = (size.width - w * k) / 2
    val oy = (size.height - h * k) / 2
    withTransform({
        translate(ox, oy)
        scale(k, k, Offset.Zero)
    }) { block() }
}

private fun DrawScope.drawSketchPaths(paths: List<SketchPath>, c: FolioColors) {
    paths.forEach {
        drawPath(svgPath(it.d), it.color.resolve(c), style = Stroke(it.w, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

/**
 * Serbest çizim yüzeyi. Parmak/kalem izi görüntü alanı koordinatlarına çevrilip
 * yumuşatılır; parmak kalkınca [onAdd] ile kaydedilir.
 */
@Composable
fun SketchPad(
    sketch: Sketch,
    color: InkColor,
    onAdd: (SketchPath) -> Unit,
    modifier: Modifier = Modifier,
    label: String = "Hızlı eskiz alanı",
    width: Float = 2.5f,
) {
    val c = Folio.colors
    val tm = rememberTextMeasurer()
    // Hareket dinleyicisi yalnızca boyut değişince yeniden kurulur; seçilen renk/kalınlık
    // ve geri çağrı her çizimde güncel halinden okunmalı (yoksa ilk renk takılı kalır).
    val curColor by rememberUpdatedState(color)
    val curWidth by rememberUpdatedState(width)
    val curAdd by rememberUpdatedState(onAdd)
    val live = remember { mutableStateListOf<Offset>() }
    var liveD by remember { mutableStateOf("") }

    Canvas(
        modifier
            .fillMaxSize()
            .semantics { contentDescription = label }
            .pointerInput(sketch.width, sketch.height) {
                fun toView(p: Offset): Offset {
                    val k = min(size.width / sketch.width, size.height / sketch.height)
                    val ox = (size.width - sketch.width * k) / 2
                    val oy = (size.height - sketch.height * k) / 2
                    return Offset((p.x - ox) / k, (p.y - oy) / k)
                }
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    live.clear()
                    live += toView(down.position)
                    liveD = smooth(live)
                    while (true) {
                        val ev = awaitPointerEvent()
                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                        if (!ch.pressed) break
                        if (ch.positionChange() != Offset.Zero) {
                            live += toView(ch.position)
                            liveD = smooth(live)
                        }
                        ch.consume()
                    }
                    if (live.isNotEmpty()) curAdd(SketchPath(smooth(live), curColor, curWidth))
                    live.clear()
                    liveD = ""
                }
            },
    ) {
        inViewBox(sketch.width, sketch.height) {
            if (sketch.builtin) drawPv(c, tm)
            drawSketchPaths(sketch.paths, c)
            if (liveD.isNotEmpty()) {
                drawPath(svgPath(liveD), curColor.resolve(c), style = Stroke(curWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }
}

/** Salt okunur eskiz önizlemesi. */
@Composable
fun SketchThumb(sketch: Sketch, modifier: Modifier = Modifier) {
    val c = Folio.colors
    val tm = rememberTextMeasurer()
    Canvas(modifier.fillMaxSize()) {
        inViewBox(sketch.width, sketch.height) {
            if (sketch.builtin) drawPv(c, tm)
            drawSketchPaths(sketch.paths, c)
        }
    }
}
