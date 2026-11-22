package com.okanm.folio.ui.icons

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.okanm.folio.ui.theme.Folio

/**
 * Lucide ikonu: 24×24 görüntü alanında çizgi tabanlı path listesi.
 * Prototip ikonları farklı çizgi kalınlıklarıyla (1.75 – 2.75) kullandığı için
 * ImageVector yerine doğrudan Canvas'a çizilir; kalınlık çağrı anında seçilir.
 */
@Immutable
class LucideIcon(vararg pathData: String) {
    val paths: List<Path> by lazy {
        pathData.map { PathParser().parsePathString(it).toPath() }
    }
}

@Composable
fun Icon(
    icon: LucideIcon,
    modifier: Modifier = Modifier,
    size: Dp = 18.dp,
    strokeWidth: Float = 1.85f,
    tint: Color = Folio.colors.ink,
    filled: Boolean = false,
    contentDescription: String? = null,
) {
    val sem = if (contentDescription != null) {
        Modifier.semantics { this.contentDescription = contentDescription }
    } else {
        Modifier
    }
    Canvas(modifier.then(sem).size(size)) {
        val k = this.size.minDimension / 24f
        // Lucide ölçeklenince çizgi kalınlığı da ölçeklenir (SVG davranışı).
        val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        scale(k, k, pivot = androidx.compose.ui.geometry.Offset.Zero) {
            icon.paths.forEach { p ->
                if (filled) drawPath(p, tint, style = Fill)
                drawPath(p, tint, style = stroke)
            }
        }
    }
}
