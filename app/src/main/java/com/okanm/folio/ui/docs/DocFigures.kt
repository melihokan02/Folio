package com.okanm.folio.ui.docs

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import com.okanm.folio.docs.FigureKey
import com.okanm.folio.ui.components.svgPath
import com.okanm.folio.ui.theme.Folio
import com.okanm.folio.ui.theme.FolioColors
import com.okanm.folio.ui.theme.FolioFonts
import kotlin.math.ln
import kotlin.math.min

/* ------------------------------------------------------------------
   Belge şekilleri — prototipteki DocBlocks.tsx SVG'lerinin Canvas karşılığı.
   Görüntü alanı birimleriyle çizilir; temaya uyar ve her ölçekte keskindir.
   ------------------------------------------------------------------ */

private enum class Anchor { Start, Middle, End }

private class Fig(val d: DrawScope, val tm: TextMeasurer, val c: FolioColors) {
    fun stroke(path: String, color: Color = c.ink.copy(alpha = 0.85f), w: Float = 1.2f, dash: Boolean = false) =
        d.drawPath(svgPath(path), color, style = Stroke(w, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = if (dash) PathEffect.dashPathEffect(floatArrayOf(3f, 3f)) else null))

    fun fill(path: String, color: Color) = d.drawPath(svgPath(path), color)

    fun text(s: String, x: Float, y: Float, size: Float, color: Color = c.ink, anchor: Anchor = Anchor.Start, family: FontFamily = FolioFonts.Sans, italic: Boolean = false, bold: Boolean = false) {
        val style = TextStyle(
            fontFamily = family, fontSize = (size / d.density / d.fontScale).sp, color = color,
            fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal, fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal,
        )
        val m = tm.measure(s, style)
        val dx = when (anchor) { Anchor.Start -> 0f; Anchor.Middle -> m.size.width / 2f; Anchor.End -> m.size.width.toFloat() }
        // SVG y taban çizgisidir; drawText üst kenarı alır.
        d.drawText(m, topLeft = Offset(x - dx, y - m.firstBaseline))
    }

    fun box(x: Float, y: Float, w: Float, h: Float, label: String, hot: Boolean = false, sub: String? = null) {
        d.drawRoundRect(if (hot) c.accent.copy(alpha = 0.14f) else c.surface, Offset(x, y), Size(w, h), CornerRadius(6f))
        d.drawRoundRect(if (hot) c.accent.copy(alpha = 0.9f) else c.ink.copy(alpha = 0.55f), Offset(x, y), Size(w, h), CornerRadius(6f), style = Stroke(1.2f))
        text(label, x + w / 2, y + h / 2 + if (sub != null) -1f else 4f, 11f, c.ink, Anchor.Middle, bold = true)
        if (sub != null) text(sub, x + w / 2, y + h / 2 + 11f, 8.5f, c.muted, Anchor.Middle, FolioFonts.Mono)
    }

    fun arrow(path: String, head: String, accent: Boolean = false) {
        val col = if (accent) c.accent else c.ink.copy(alpha = 0.6f)
        stroke(path, col, 1.3f)
        stroke(head, col, 1.3f)
    }

    fun axes(ox: Float, oy: Float, w: Float, h: Float, xl: String, yl: String) {
        stroke("M$ox ${oy}H${ox + w}")
        stroke("M${ox + w - 6} ${oy - 4}L${ox + w} ${oy}L${ox + w - 6} ${oy + 4}")
        stroke("M$ox ${oy}V${oy - h}")
        stroke("M${ox - 4} ${oy - h + 6}L$ox ${oy - h}L${ox + 4} ${oy - h + 6}")
        text(xl, ox + w - 2, oy + 16, 12f, c.ink, Anchor.End, FolioFonts.Serif, italic = true)
        text(yl, ox - 10, oy - h + 10, 12f, c.ink, Anchor.End, FolioFonts.Serif, italic = true)
    }
}

private fun pathOf(pts: List<Pair<Float, Float>>) =
    pts.mapIndexed { i, (x, y) -> "${if (i == 0) "M" else "L"}${"%.1f".format(java.util.Locale.US, x)} ${"%.1f".format(java.util.Locale.US, y)}" }.joinToString("")

@Composable
private fun FigureCanvas(w: Float, h: Float, label: String, modifier: Modifier, draw: Fig.() -> Unit) {
    val c = Folio.colors
    val tm = rememberTextMeasurer()
    Canvas(modifier.fillMaxWidth().aspectRatio(w / h).semantics { contentDescription = label }) {
        val k = min(size.width / w, size.height / h)
        scale(k, k, Offset.Zero) { Fig(this, tm, c).draw() }
    }
}

/** Anahtarına göre belge şeklini çizer; bilinmeyen anahtarda hiçbir şey çizmez. */
@Composable
fun DocFigure(key: String, modifier: Modifier = Modifier) {
    when (key) {
        FigureKey.Riemann -> FigureCanvas(320f, 210f, "Riemann toplamı grafiği", modifier) { integral(true) }
        FigureKey.Integral -> FigureCanvas(320f, 210f, "Eğri altındaki alan grafiği", modifier) { integral(false) }
        FigureKey.Stack -> FigureCanvas(320f, 210f, "Yığın diyagramı", modifier) { stack() }
        FigureKey.Queue -> FigureCanvas(320f, 160f, "Kuyruk diyagramı", modifier) { queue() }
        FigureKey.Complexity -> FigureCanvas(320f, 210f, "Karmaşıklık eğrileri", modifier) { complexity() }
        FigureKey.Arch -> FigureCanvas(320f, 200f, "Sistem mimarisi diyagramı", modifier) { arch() }
    }
}

fun isKnownFigure(key: String?) = key != null && key in FigureKey.labels

private fun Fig.integral(riemann: Boolean) {
    fun xs(x: Float) = 40f + x * 72f
    fun ys(y: Float) = 186f - y * 14f
    listOf(1f, 2f, 3f).forEach { x -> d.drawLine(c.line, Offset(xs(x), ys(0f)), Offset(xs(x), ys(11f)), 1f) }
    listOf(3f, 6f, 9f).forEach { y -> d.drawLine(c.line, Offset(xs(0f), ys(y)), Offset(xs(3.6f), ys(y)), 1f) }
    if (riemann) {
        listOf(0f, 0.5f, 1f, 1.5f, 2f, 2.5f).forEach { x ->
            val h = (x + 0.5f) * (x + 0.5f)
            d.drawRect(c.accent.copy(alpha = 0.12f), Offset(xs(x), ys(h)), Size(36f, h * 14f))
            d.drawRect(c.accent.copy(alpha = 0.7f), Offset(xs(x), ys(h)), Size(36f, h * 14f), style = Stroke(1f))
        }
    } else {
        val area = mutableListOf(xs(1f) to ys(0f))
        var x = 1f
        while (x <= 3.0001f) { area += xs(x) to ys(x * x); x += 0.05f }
        area += xs(3f) to ys(0f)
        fill(pathOf(area) + "Z", c.accent.copy(alpha = 0.16f))
        stroke("M${xs(1f)} ${ys(0f)}V${ys(1f)}", c.accent, 1.2f, dash = true)
        stroke("M${xs(3f)} ${ys(0f)}V${ys(9f)}", c.accent, 1.2f, dash = true)
    }
    axes(40f, 186f, 270f, 170f, "x", "y")
    val curve = mutableListOf<Pair<Float, Float>>()
    var x = 0f
    while (x <= 3.35f) { curve += xs(x) to ys(x * x); x += 0.05f }
    stroke(pathOf(curve), c.ink, 2f)
    listOf(1, 2, 3).forEach { text("$it", xs(it.toFloat()), 200f, 9f, c.muted, Anchor.Middle, FolioFonts.Mono) }
    listOf(3, 6, 9).forEach { text("$it", 33f, ys(it.toFloat()) + 3, 9f, c.muted, Anchor.End, FolioFonts.Mono) }
    text("y = x²", xs(3.05f), ys(10.6f), 13f, c.ink, family = FolioFonts.Serif, italic = true)
    if (riemann) {
        text("n = 6 · Δx = 0,5", xs(0.15f), ys(8.6f), 11f, c.accentInk, family = FolioFonts.Mono)
    } else {
        text("A = 26/3", xs(2.25f), ys(1.6f), 13f, c.accentInk, Anchor.Middle, FolioFonts.Serif, italic = true)
        text("a", xs(1f), ys(-0.95f) - 3, 10f, c.accentInk, Anchor.Middle, FolioFonts.Serif, italic = true)
        text("b", xs(3f), ys(-0.95f) - 3, 10f, c.accentInk, Anchor.Middle, FolioFonts.Serif, italic = true)
    }
}

private fun Fig.stack() {
    stroke("M104 44V188H216V44", c.ink.copy(alpha = 0.7f), 1.6f)
    val vals = listOf("12", "7", "31", "5")
    vals.forEachIndexed { i, v -> box(112f, 150f - i * 36f, 96f, 30f, v, hot = i == vals.lastIndex) }
    arrow("M40 30C70 20 120 18 150 36", "M141 30L150 36L141 40", accent = true)
    text("push(5)", 34f, 46f, 11f, c.accentInk, family = FolioFonts.Mono)
    arrow("M172 36C200 18 250 20 282 30", "M274 24L282 30L273 35")
    text("pop()", 254f, 46f, 11f, c.ink, family = FolioFonts.Mono)
    arrow("M240 57H220", "M226 52L220 57L226 62", accent = true)
    text("TOP", 246f, 61f, 10f, c.accentInk, family = FolioFonts.Mono)
}

private fun Fig.queue() {
    listOf("3", "8", "1", "6", "4").forEachIndexed { i, v -> box(52f + i * 44f, 58f, 40f, 40f, v, hot = i == 0) }
    arrow("M50 78H14", "M20 73L14 78L20 83", accent = true)
    text("dequeue()", 14f, 118f, 10f, c.accentInk, family = FolioFonts.Mono)
    arrow("M308 78H274", "M280 73L274 78L280 83")
    text("enqueue(x)", 306f, 118f, 10f, c.ink, Anchor.End, FolioFonts.Mono)
    text("ön", 72f, 46f, 11f, c.ink, Anchor.Middle, FolioFonts.Serif, italic = true)
    text("arka", 248f, 46f, 11f, c.ink, Anchor.Middle, FolioFonts.Serif, italic = true)
}

private fun Fig.complexity() {
    val ox = 36f; val oy = 186f; val w = 250f; val h = 160f
    listOf(0.25f, 0.5f, 0.75f).forEach { g -> d.drawLine(c.line, Offset(ox, oy - g * h), Offset(ox + w, oy - g * h), 1f) }
    axes(ox, oy, w + 20, h + 14, "n", "işlem")
    fun log2(v: Float) = (ln(v.toDouble()) / ln(2.0)).toFloat()
    val series = listOf<Triple<String, Color, (Float) -> Float>>(
        Triple("O(1)", c.sage) { _ -> 0.08f },
        Triple("O(log n)", c.slate) { n -> log2(1 + 15 * n) / 4 * 0.42f },
        Triple("O(n)", c.ink) { n -> n * 0.62f },
        Triple("O(n log n)", c.ochre) { n -> n * log2(1 + 15 * n) / 4 * 0.8f },
        Triple("O(n²)", c.accent) { n -> n * n * 1.15f },
    )
    series.forEach { (label, color, f) ->
        val pts = mutableListOf<Pair<Float, Float>>()
        var end = ox to oy
        var n = 0f
        while (n <= 1.0001f) {
            val v = f(n)
            if (v > 1) break
            end = ox + n * w to oy - v * h
            pts += end
            n += 0.02f
        }
        stroke(pathOf(pts), color, 1.8f)
        val ex = min(end.first + 4, 300f)
        text(label, ex, end.second + if (label == "O(1)") -4f else 3f, 9.5f, color, if (end.first > 262) Anchor.End else Anchor.Start, FolioFonts.Mono)
    }
}

private fun Fig.arch() {
    box(10f, 82f, 80f, 36f, "Mobil Uygulama", sub = "iOS · Android")
    box(120f, 82f, 80f, 36f, "API Geçidi", hot = true, sub = "REST · JWT")
    box(230f, 24f, 80f, 36f, "Etkinlik", sub = "servis")
    box(230f, 88f, 80f, 36f, "Kimlik", sub = "servis")
    box(230f, 152f, 80f, 36f, "PostgreSQL", sub = "veritabanı")
    box(120f, 152f, 80f, 36f, "Bildirim", sub = "FCM · APNs")
    arrow("M90 100H118", "M112 95L118 100L112 105", accent = true)
    arrow("M200 94C214 90 214 46 228 43", "M221 40L228 43L222 48")
    arrow("M200 104H228", "M222 99L228 104L222 109")
    arrow("M270 124V150", "M265 144L270 150L275 144")
    arrow("M160 118V150", "M155 144L160 150L165 144")
}
