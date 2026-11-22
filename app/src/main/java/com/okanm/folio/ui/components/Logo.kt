package com.okanm.folio.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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

/** Folio işareti: kıvrık köşeli noktalı sayfa ve elle çizilmiş "f". 64×64 tasarım alanı. */
@Composable
fun LogoMark(modifier: Modifier = Modifier, size: Dp = 64.dp) {
    Canvas(modifier.size(size).semantics { contentDescription = "Folio" }) {
        val k = this.size.minDimension / 64f
        scale(k, k, Offset.Zero) {
            drawRoundRect(
                Brush.linearGradient(listOf(Color(0xFF6A70EC), Color(0xFF353AB0)), Offset.Zero, Offset(64f, 64f)),
                size = Size(64f, 64f),
                cornerRadius = CornerRadius(18f),
            )
            rotate(-9f, Offset(32f, 32f)) {
                drawRoundRect(Color.White.copy(alpha = 0.28f), Offset(17f, 12f), Size(30f, 40f), CornerRadius(5f))
            }
            drawPath(PagePath, Color(0xFFFFFEFC))
            drawPath(FoldPath, Color(0xFFE4E0D8))
            for (y in 0 until 4) for (x in 0 until 3) {
                drawCircle(Color(0xFFD7D2C9), 0.9f, Offset(22f + x * 7, 24f + y * 7))
            }
            val ink = Stroke(3.2f, cap = StrokeCap.Round)
            drawPath(FStem, Color(0xFF1D1C24), style = ink)
            drawPath(FBar, Color(0xFF1D1C24), style = ink)
            drawCircle(Color(0xFFE0567C), 3.6f, Offset(42.5f, 43.5f))
        }
    }
}

@Composable
fun Logo(modifier: Modifier = Modifier, size: Dp = 72.dp) {
    val c = Folio.colors
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        LogoMark(Modifier.floatShadow(RoundedCornerShape(22.dp), c), size)
        Text(
            "Folio",
            Modifier.padding(top = 16.dp),
            fontFamily = FolioFonts.Serif,
            fontStyle = FontStyle.Italic,
            fontWeight = FontWeight.Medium,
            fontSize = 40.sp,
            lineHeight = 40.sp,
            letterSpacing = (-0.02).em,
            color = c.ink,
        )
        HandNote("dijital kırtasiye, modüler planlayıcı")
    }
}
