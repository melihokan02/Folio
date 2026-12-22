package com.okanm.folio.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.okanm.folio.ui.theme.Folio
import com.okanm.folio.ui.theme.FolioFonts
import com.okanm.folio.ui.theme.floatShadow

private val PagePath = PathParser().parsePathString("M20 13h19l8 8v27a3 3 0 0 1-3 3H20a3 3 0 0 1-3-3V16a3 3 0 0 1 3-3z").toPath()
private val FoldPath = PathParser().parsePathString("M39 13v5.5a2.5 2.5 0 0 0 2.5 2.5H47z").toPath()
private val FStem = PathParser().parsePathString("M26 45c1.6-7 2.8-15.5 6.4-20.2 2.2-2.9 5.6-3 6.4-1.2").toPath()
private val FBar = PathParser().parsePathString("M25 33.5l11.5-1.2").toPath()

/**
 * Folio işareti: kıvrık köşeli noktalı sayfa ve elle çizilmiş "f". 64×64 tasarım alanı.
 * Animasyon için (değerler yalnızca çizimde okunur, kare başına yeniden oluşturma olmaz):
 * [ink] 0→1 "f"yi mürekkeple yazar ve gül noktasını düşürür, [sheet] arka sayfayı yelpazeler,
 * [dots] noktalı kâğıdı sırayla belirtir, [shine] (−1..2) yüzeyden geçen ışık.
 */
@Composable
fun LogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    ink: () -> Float = Full,
    sheet: () -> Float = Full,
    dots: () -> Float = Full,
    shine: () -> Float = NoShine,
) {
    val pen = remember { LogoPen() }
    Canvas(modifier.size(size).semantics { contentDescription = "Folio" }) {
        val k = this.size.minDimension / 64f
        val inkV = ink()
        val sheetV = sheet()
        val dotsV = dots()
        val shineV = shine()
        scale(k, k, Offset.Zero) {
            drawRoundRect(TileBrush, size = Size(64f, 64f), cornerRadius = CornerRadius(18f))
            if (sheetV > 0f) {
                rotate(-9f * sheetV, Offset(32f, 32f)) {
                    drawRoundRect(Color.White.copy(alpha = 0.28f * sheetV), Offset(17f, 12f), Size(30f, 40f), CornerRadius(5f))
                }
            }
            drawPath(PagePath, Paper)
            drawPath(FoldPath, Fold)
            for (y in 0 until 4) for (x in 0 until 3) {
                val i = y * 3 + x
                val d = if (dotsV >= 1f) 1f else dotsV.phase(i / 14f, (i + 3) / 14f)
                if (d > 0f) drawCircle(Dot.copy(alpha = d), 0.9f * d, Offset(22f + x * 7, 24f + y * 7))
            }
            val stem = FolioEase.InOut.transform(inkV.phase(0f, 0.6f))
            val bar = FolioEase.InOut.transform(inkV.phase(0.56f, 0.8f))
            if (stem > 0f) drawPath(pen.stem(stem), Ink, style = PenStroke)
            if (bar > 0f) drawPath(pen.bar(bar), Ink, style = PenStroke)
            val dot = inkV.phase(0.78f, 1f)
            if (dot > 0f) {
                // Gül noktası yukarıdan düşüp hafifçe sekerek oturur.
                val r = 3.6f * FolioEase.Back.transform(dot)
                drawCircle(Rose, r, Offset(42.5f, 43.5f - 6f * (1f - dot) * (1f - dot)))
            }
            if (shineV > -1f && shineV < 2f) {
                val x = shineV * 64f
                drawRoundRect(
                    Brush.linearGradient(ShineStops, Offset(x - 18f, 0f), Offset(x + 18f, 64f)),
                    size = Size(64f, 64f),
                    cornerRadius = CornerRadius(18f),
                )
            }
        }
    }
}

private val Full: () -> Float = { 1f }
private val NoShine: () -> Float = { -1f }
private val TileBrush = Brush.linearGradient(listOf(Color(0xFF6A70EC), Color(0xFF353AB0)), Offset.Zero, Offset(64f, 64f))
private val Paper = Color(0xFFFFFEFC)
private val Fold = Color(0xFFE4E0D8)
private val Dot = Color(0xFFD7D2C9)
private val Ink = Color(0xFF1D1C24)
private val Rose = Color(0xFFE0567C)
private val PenStroke = Stroke(3.2f, cap = StrokeCap.Round)
private val ShineStops = listOf(Color.White.copy(alpha = 0f), Color.White.copy(alpha = 0.32f), Color.White.copy(alpha = 0f))

/** Kalemin yazdığı kadarını veren yollar; ölçüm nesneleri bir kez kurulur ve yeniden kullanılır. */
private class LogoPen {
    private val stemM = PathMeasure().apply { setPath(FStem, false) }
    private val barM = PathMeasure().apply { setPath(FBar, false) }
    private val stemOut = Path()
    private val barOut = Path()

    fun stem(t: Float): Path = if (t >= 1f) FStem else stemOut.also { it.rewind(); stemM.getSegment(0f, stemM.length * t, it, true) }
    fun bar(t: Float): Path = if (t >= 1f) FBar else barOut.also { it.rewind(); barM.getSegment(0f, barM.length * t, it, true) }
}

@Composable
fun Logo(modifier: Modifier = Modifier, size: Dp = 72.dp) {
    val c = Folio.colors
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        LogoMark(Modifier.floatShadow(RoundedCornerShape(22.dp), c), size)
        Wordmark(Modifier.padding(top = 16.dp))
        HandNote("dijital kırtasiye, modüler planlayıcı")
    }
}

/** "Folio" yazısı; [reveal] 0→1 soldan sağa yazılır gibi açılır. */
@Composable
fun Wordmark(modifier: Modifier = Modifier, reveal: () -> Float = Full, fontSize: Float = 40f) {
    Text(
        "Folio",
        modifier.revealX(reveal),
        fontFamily = FolioFonts.Serif,
        fontStyle = FontStyle.Italic,
        fontWeight = FontWeight.Medium,
        fontSize = fontSize.sp,
        lineHeight = fontSize.sp,
        letterSpacing = (-0.02).em,
        color = Folio.colors.ink,
    )
}

/**
 * Soldan sağa açılan kırpma — el yazısının yazılması gibi. İlerleme yalnızca çizimde okunur.
 * İtalik harflerin taşan kuyrukları kesilmesin diye kırpma alanına pay bırakılır.
 */
fun Modifier.revealX(progress: () -> Float): Modifier = drawWithContent {
    val p = progress()
    when {
        p >= 1f -> drawContent()
        p <= 0f -> Unit
        else -> clipRect(left = -size.height, top = -size.height, right = size.width * p + 2f, bottom = size.height * 2) {
            this@drawWithContent.drawContent()
        }
    }
}
