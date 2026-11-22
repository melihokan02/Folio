package com.okanm.folio.ui.components

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import com.okanm.folio.ui.theme.Folio
import com.okanm.folio.ui.theme.FolioColors
import com.okanm.folio.ui.theme.FolioFonts
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/* ---------- Entropi zihin haritası (örnek notun el çizimi şekli, 345×232) ---------- */

private object Mind {
    val hl = wobblyLine(226f, 194f, 334f, 192f, 9)
    val center = wobblyEllipse(172f, 116f, 56f, 28f, 3)
    val topLeft = wobblyEllipse(54f, 32f, 44f, 19f, 5)
    val links = listOf(
        wobblyLine(128f, 100f, 84f, 50f, 2, 6f), arrowHead(98f, 64f, 84f, 50f, 7f),
        wobblyLine(216f, 100f, 262f, 54f, 4, -6f), arrowHead(250f, 64f, 262f, 54f, 7f),
        wobblyLine(130f, 136f, 86f, 182f, 6, -5f), arrowHead(96f, 170f, 86f, 182f, 7f),
        wobblyLine(214f, 136f, 254f, 176f, 8, 5f), arrowHead(244f, 168f, 254f, 178f, 7f),
    )
    val underline = wobblyLine(242f, 50f, 330f, 48f, 11, 1f)
}

@Composable
fun MindMap(modifier: Modifier = Modifier) {
    val c = Folio.colors
    val tm = rememberTextMeasurer()
    Canvas(modifier.fillMaxWidth().aspectRatio(345f / 232f).semantics { contentDescription = "Entropi zihin haritası" }) {
        val k = size.width / 345f
        scale(k, k, Offset.Zero) { drawMind(c, tm) }
    }
}

private fun DrawScope.drawMind(c: FolioColors, tm: TextMeasurer) {
    val ink = Stroke(1.8f, cap = StrokeCap.Round)
    drawPath(svgPath(Mind.hl), c.ochre.copy(alpha = 0.45f), style = Stroke(18f, cap = StrokeCap.Round))
    drawPath(svgPath(Mind.center), c.accent, style = Stroke(2.2f, cap = StrokeCap.Round))
    drawPath(svgPath(Mind.topLeft), c.ink, style = ink)
    Mind.links.forEach { drawPath(svgPath(it), c.ink, style = ink) }
    drawPath(svgPath(Mind.underline), c.ink.copy(alpha = 0.6f), style = Stroke(1.4f, cap = StrokeCap.Round))

    // Ortalanmış el yazısı etiketler (SVG text-anchor: middle; y taban çizgisi).
    fun label(s: String, x: Float, y: Float, size: Float, color: Color, bold: Boolean = false) {
        val style = TextStyle(
            fontFamily = FolioFonts.Hand, fontSize = (size / density / fontScale).sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium, color = color,
        )
        val m = tm.measure(s, style)
        drawText(m, topLeft = Offset(x - m.size.width / 2f, y - size * 0.8f))
    }
    label("Entropi", 172f, 124f, 27f, c.accentInk, bold = true)
    label("Isı (Q)", 54f, 38f, 21f, c.ink)
    label("Sıcaklık (T)", 286f, 42f, 21f, c.ink)
    label("Tersinirlik", 64f, 204f, 21f, c.ink)
    label("Evren ΔS ≥ 0", 280f, 200f, 21f, c.ink, bold = true)
    rotate(-8f, Offset(40f, 128f)) { label("dS = δQ/T", 40f, 128f, 16f, c.accent) }
    rotate(6f, Offset(300f, 128f)) { label("hep artar!", 300f, 128f, 16f, c.muted) }
}

/* ---------- Görsel yükleme (dosya yolu ya da content:// adresi) ---------- */

/** Not görsellerini arka planda çözer; büyük görselleri ekrana yetecek boyuta küçültür. */
@Composable
fun rememberNoteImage(src: String?, maxSide: Int = 1600): State<ImageBitmap?> {
    val context = LocalContext.current
    return produceState<ImageBitmap?>(null, src) {
        value = if (src.isNullOrBlank()) null else withContext(Dispatchers.IO) {
            runCatching {
                fun open() = if (src.startsWith("content:") || src.startsWith("file:")) {
                    context.contentResolver.openInputStream(Uri.parse(src))
                } else {
                    File(src).inputStream()
                }
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                open()?.use { BitmapFactory.decodeStream(it, null, bounds) }
                var sample = 1
                while (bounds.outWidth / sample > maxSide || bounds.outHeight / sample > maxSide) sample *= 2
                open()?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample }) }
                    ?.asImageBitmap()
            }.getOrNull()
        }
    }
}
