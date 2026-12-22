package com.okanm.folio.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.okanm.folio.domain.model.InkColor
import com.okanm.folio.ui.theme.Folio
import com.okanm.folio.ui.theme.resolve

/** Eskiz mürekkepleri — paletin altı rengi. */
val SketchInks = listOf(
    InkColor.Ink to "Mürekkep",
    InkColor.Accent to "Ultramarin",
    InkColor.Rose to "Gül",
    InkColor.Sage to "Deniz yeşili",
    InkColor.Ochre to "Safran",
    InkColor.Slate to "Lavanta",
)

/** Kalem kalınlıkları (görüntü alanı birimiyle). */
val SketchWidths = listOf(1.6f to "İnce", 2.8f to "Orta", 5f to "Kalın")

/**
 * Eskiz kalemi seçici: renk paleti + kalınlık düğmesi.
 * Seçili renk yaylanarak büyür ve halkayla çevrilir; kalınlık düğmesi dokundukça
 * ince → orta → kalın arasında döner ve seçili rengin çizgisini gösterir.
 */
@Composable
fun InkPalette(
    color: InkColor,
    onColor: (InkColor) -> Unit,
    width: Float,
    onWidth: (Float) -> Unit,
    modifier: Modifier = Modifier,
    swatch: Dp = 30.dp,
) {
    val c = Folio.colors
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier
                .weight(1f, fill = false)
                .clip(CircleShape)
                .background(c.sunken)
                .padding(horizontal = 4.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(1.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SketchInks.forEach { (ink, name) ->
                val col = ink.resolve(c)
                val on = color == ink
                val k by animateFloatAsState(
                    if (on) 1f else 0.62f,
                    spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow), label = "swatch",
                )
                val ring by animateDpAsState(if (on) 2.dp else 0.dp, label = "ring")
                Box(
                    Modifier
                        .size(swatch)
                        .semantics {
                            selected = on
                            contentDescription = "$name kalem"
                        }
                        .pressable({ onColor(ink) }, 0.85f),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier
                            .size(swatch - 8.dp)
                            .scale(k)
                            .drawBehind {
                                val r = size.minDimension / 2
                                if (ring > 0.dp) {
                                    drawCircle(col, r + 1.dp.toPx() + ring.toPx())
                                    drawCircle(c.sunken, r + 1.dp.toPx())
                                }
                                drawCircle(col, r)
                            },
                    )
                }
            }
        }
        val idx = SketchWidths.indexOfFirst { it.first == width }.coerceAtLeast(0)
        val (w, label) = SketchWidths[idx]
        Box(
            Modifier
                .padding(start = 8.dp)
                .size(swatch + 6.dp)
                .clip(CircleShape)
                .background(c.surface)
                .border(1.dp, c.line, CircleShape)
                .semantics { contentDescription = "Kalem kalınlığı: $label" }
                .pressable({ onWidth(SketchWidths[(idx + 1) % SketchWidths.size].first) }, 0.9f),
            contentAlignment = Alignment.Center,
        ) {
            val col = color.resolve(c)
            Canvas(Modifier.size(swatch - 10.dp)) {
                drawLine(
                    col, Offset(size.width * 0.15f, size.height * 0.7f), Offset(size.width * 0.85f, size.height * 0.3f),
                    strokeWidth = w * 1.6f * density / 2, cap = StrokeCap.Round,
                )
            }
        }
    }
}
