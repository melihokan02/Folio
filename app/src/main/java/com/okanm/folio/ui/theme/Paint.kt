package com.okanm.folio.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.okanm.folio.domain.model.InkColor
import com.okanm.folio.domain.model.Kind
import com.okanm.folio.domain.model.Paper
import com.okanm.folio.domain.model.Priority
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin

/* ---------- Kategori / öncelik renkleri ---------- */

data class InkPair(val color: Color, val ink: Color)

@Composable
@ReadOnlyComposable
fun Kind.colors(): InkPair {
    val c = Folio.colors
    return when (this) {
        Kind.Lecture -> InkPair(c.slate, c.slateInk)
        Kind.Study -> InkPair(c.sage, c.sageInk)
        Kind.Personal -> InkPair(c.rose, c.roseInk)
        Kind.Deadline -> InkPair(c.ochre, c.amberInk)
    }
}

@Composable
@ReadOnlyComposable
fun Priority.colors(): InkPair {
    val c = Folio.colors
    return when (this) {
        Priority.High -> InkPair(c.rose, c.roseInk)
        Priority.Medium -> InkPair(c.ochre, c.amberInk)
        Priority.Low -> InkPair(c.sage, c.sageInk)
    }
}

/** Mürekkep renkleri temaya göre çözülür (koyu kâğıtta "ink" kemik rengine döner). */
fun InkColor.resolve(c: FolioColors): Color = when (this) {
    InkColor.Ink -> c.ink
    InkColor.Accent -> c.accent
    InkColor.Sage -> c.sage
    InkColor.Slate -> c.slate
    InkColor.Ochre -> c.ochre
    InkColor.Rose -> c.rose
}

/* ---------- Gölgeler: çizgiler yapıyı taşır, yükselti yalnızca yüzen katmanlarda ---------- */

/** `shadow-soft`: 0 1px 0 sh1 */
fun Modifier.softShadow(shape: Shape, colors: FolioColors) =
    dropShadow(shape, Shadow(radius = 0.dp, color = colors.sh1, offset = DpOffset(0.dp, 1.dp)))

/** `shadow-float`: 0 1px 2px sh1, 0 12px 32px -16px sh3 (negatif yayılım yerine daha az opak geniş gölge) */
fun Modifier.floatShadow(shape: Shape, colors: FolioColors) = this
    .dropShadow(shape, Shadow(radius = 2.dp, color = colors.sh1, offset = DpOffset(0.dp, 1.dp)))
    .dropShadow(
        shape,
        Shadow(radius = 24.dp, color = colors.sh3.copy(alpha = colors.sh3.alpha * 0.7f), offset = DpOffset(0.dp, 10.dp)),
    )

/* ---------- CSS linear-gradient(açı) ---------- */

/** CSS `linear-gradient(<deg>, ...)` ile aynı geometriyi üretir (0° = yukarı, saat yönünde). */
fun cssLinearGradient(deg: Float, size: Size, from: Color, to: Color): Brush {
    val r = Math.toRadians(deg.toDouble())
    val dx = sin(r).toFloat()
    val dy = -cos(r).toFloat()
    val len = abs(size.width * dx) + abs(size.height * dy)
    val c = Offset(size.width / 2, size.height / 2)
    val half = Offset(dx * len / 2, dy * len / 2)
    return Brush.linearGradient(listOf(from, to), start = c - half, end = c + half)
}

/* ---------- Tekrarlanan desen döşemeleri ---------- */

/** Küçük bir döşemeyi bir kez çizip ImageShader ile tekrarlar — binlerce nokta yerine tek çizim. */
fun tileBrush(
    density: Density,
    tileDp: Size,
    offsetDp: Offset = Offset.Zero,
    draw: DrawScope.() -> Unit,
): ShaderBrush {
    val w = ceil(tileDp.width * density.density).toInt().coerceAtLeast(1)
    val h = ceil(tileDp.height * density.density).toInt().coerceAtLeast(1)
    val bmp = ImageBitmap(w, h)
    val canvas = androidx.compose.ui.graphics.Canvas(bmp)
    CanvasDrawScope().draw(density, LayoutDirection.Ltr, canvas, Size(w.toFloat(), h.toFloat())) {
        translate(offsetDp.x * density.density, offsetDp.y * density.density) {
            draw()
            // Kenardan taşan parçaları döşemenin karşı tarafına sar.
            translate(-w.toFloat(), 0f) { draw() }
            translate(0f, -h.toFloat()) { draw() }
            translate(-w.toFloat(), -h.toFloat()) { draw() }
        }
    }
    return ShaderBrush(ImageShader(bmp, TileMode.Repeated, TileMode.Repeated))
}

private fun DrawScope.dp(v: Float) = v * density

/** Kâğıt şablonu arka planı (noktalı / kareli / çizgili / Cornell). Döşeme boyut değişene kadar önbellekte. */
fun Modifier.paper(paper: Paper, colors: FolioColors): Modifier {
    if (paper == Paper.Blank) return this
    val dot = colors.dot
    val margin = colors.rose.copy(alpha = 0.45f)
    return drawWithCache {
        val d = Density(density, fontScale)
        val brush = when (paper) {
            Paper.Dotted -> tileBrush(d, Size(24f, 24f)) {
                drawCircle(dot, radius = dp(1.2f), center = Offset.Zero)
            }
            Paper.Grid -> tileBrush(d, Size(24f, 24f)) {
                drawRect(dot, Offset.Zero, Size(this.size.width, dp(1f)))
                drawRect(dot, Offset.Zero, Size(dp(1f), this.size.height))
            }
            else -> tileBrush(d, Size(8f, 32f)) {
                drawRect(dot, Offset(0f, dp(31f)), Size(this.size.width, dp(1f)))
            }
        }
        onDrawBehind {
            drawRect(brush)
            if (paper == Paper.Cornell) {
                drawRect(margin, topLeft = Offset(dp(14f), 0f), size = Size(dp(1.5f), size.height))
            }
        }
    }
}
