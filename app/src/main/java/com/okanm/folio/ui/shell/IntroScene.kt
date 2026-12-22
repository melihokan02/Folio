package com.okanm.folio.ui.shell

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.okanm.folio.domain.model.Paper
import com.okanm.folio.ui.components.FolioEase
import com.okanm.folio.ui.components.LogoMark
import com.okanm.folio.ui.components.Wordmark
import com.okanm.folio.ui.components.phase
import com.okanm.folio.ui.components.revealX
import com.okanm.folio.ui.theme.Folio
import com.okanm.folio.ui.theme.paper
import kotlinx.coroutines.launch

/** Açılış sahnesi süreç başına bir kez oynar (döndürme, tema değişimi onu yeniden başlatmaz). */
internal object IntroGate {
    var played = false
}

private const val Total = 1850f
private const val RevealAt = 0.76f // içerik bu andan itibaren altta çizilmeye başlar

/**
 * Soğuk açılışta sistem açılış ekranının devamı: aynı yerde duran boş sayfaya "f" mürekkeple
 * yazılır, gül noktası düşer, işaret yukarı süzülürken "Folio" ve el yazısı alt satır yazılır;
 * sonra sahne şeffaflaşarak uygulamayı açar. Dokunmak beklemeden geçer.
 *
 * @param onReveal içerik çizilmeye başlasın (sahnenin solma anı)
 * @param onDone sahne tamamen bitti
 */
@Composable
fun IntroScene(onReveal: () -> Unit, onDone: () -> Unit) {
    val c = Folio.colors
    val t = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var revealed by remember { mutableStateOf(false) }
    val reveal = {
        if (!revealed) {
            revealed = true
            onReveal()
        }
    }

    LaunchedEffect(Unit) {
        IntroGate.played = true
        t.animateTo(RevealAt, tween((Total * RevealAt).toInt(), easing = LinearEasing))
        reveal()
        t.animateTo(1f, tween((Total * (1f - RevealAt)).toInt(), easing = LinearEasing))
        onDone()
    }

    val v = t.value
    val ink = v.phase(0.04f, 0.42f)
    val lift = FolioEase.InOut.transform(v.phase(0.36f, 0.62f))
    val word = v.phase(0.46f, 0.66f)
    val tag = v.phase(0.56f, 0.76f)
    val shine = -1f + 3f * v.phase(0.40f, 0.70f)
    val out = FolioEase.InOut.transform(v.phase(RevealAt, 1f))

    // Sistem açılış simgesi: 240dp pencerede 108 birimin 56'sı → ~124dp karo, ekranın tam ortasında.
    val markSize = 124.dp
    val liftPx = with(LocalDensity.current) { 64.dp.toPx() }

    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = 1f - out }
            .background(c.bg)
            .clickable(remember { MutableInteractionSource() }, null) {
                // Dokununca beklemeden solmaya geç.
                scope.launch {
                    if (t.value < RevealAt) {
                        t.stop()
                        reveal()
                        t.snapTo(RevealAt)
                        t.animateTo(1f, tween(320, easing = LinearEasing))
                        onDone()
                    }
                }
            }
            .semantics { contentDescription = "Folio açılıyor" },
    ) {
        // Noktalı kâğıt yavaşça belirir.
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = 0.9f * v.phase(0.3f, 0.7f) }.paper(Paper.Dotted, c))

        val sc = 1f - 0.226f * lift + 0.06f * out
        LogoMark(
            Modifier
                .align(Alignment.Center)
                .graphicsLayer {
                    translationY = -liftPx * lift
                    scaleX = sc
                    scaleY = sc
                }
                .dropShadow(RoundedCornerShape(34.dp), Shadow(28.dp, c.sh3.copy(alpha = c.sh3.alpha * lift), offset = DpOffset(0.dp, 12.dp))),
            size = markSize,
            ink = ink,
            shine = shine,
        )

        Column(
            Modifier.align(Alignment.Center).offset(y = 50.dp).graphicsLayer { translationY = (1f - lift) * 24f },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Wordmark(reveal = word)
            Text(
                "dijital kırtasiye, modüler planlayıcı",
                Modifier.padding(top = 4.dp).graphicsLayer { rotationZ = -1f }.revealX(tag),
                style = Folio.type.hand,
                color = c.accentInk,
            )
        }
    }
}
