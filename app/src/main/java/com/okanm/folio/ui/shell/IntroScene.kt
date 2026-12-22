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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.okanm.folio.domain.model.Paper
import com.okanm.folio.ui.components.FolioEase
import com.okanm.folio.ui.components.LogoMark
import com.okanm.folio.ui.components.Wordmark
import com.okanm.folio.ui.components.awaitOpen
import com.okanm.folio.ui.components.phase
import com.okanm.folio.ui.components.revealX
import com.okanm.folio.ui.theme.Folio
import com.okanm.folio.ui.theme.paper
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

private const val Total = 1850f
private const val RevealAt = 0.76f // girişler bu andan itibaren perde arkasında başlar

/**
 * Sistem açılış simgesinin cihazda ölçülen karo boyutu (Android 12+ simge alanı): sahne aynı
 * boyutta başlar ki pencere kalktığında karo zıplamasın. Süzülünce 96 dp'ye iner.
 */
private val MarkSize = 148.dp
private const val MarkEnd = 96f / 148f

/**
 * Açılışta sistem açılış ekranının devamı: aynı yerde duran boş sayfaya "f" mürekkeple
 * yazılır, gül noktası düşer, işaret yukarı süzülürken "Folio" ve el yazısı alt satır yazılır;
 * sonra sahne şeffaflaşarak altta hazır bekleyen uygulamayı açar. Dokunmak beklemeden geçer.
 *
 * Performans: zaman tek bir [Animatable]'da tutulur ve yalnızca çizim/katman aşamasında okunur;
 * sahne kare başına yeniden oluşturulmaz. Gölge bir kez çizilir, yalnızca saydamlığı değişir.
 *
 * @param start sistem açılış penceresi kalktı mı (kalkmadan oynarsa sahne onun arkasında kalır)
 * @param onReveal giriş animasyonları başlasın (sahnenin solma anı)
 * @param onDone sahne tamamen bitti
 */
@Composable
fun IntroScene(start: State<Boolean>, onReveal: () -> Unit, onDone: () -> Unit) {
    val c = Folio.colors
    val t = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val revealed = remember { booleanArrayOf(false) }
    val reveal = {
        if (!revealed[0]) {
            revealed[0] = true
            onReveal()
        }
    }

    LaunchedEffect(Unit) {
        // Açılış penceresi bildirmezse (ör. bazı sistemlerde) en geç 900 ms sonra başla.
        withTimeoutOrNull(900) { start.awaitOpen() }
        t.animateTo(RevealAt, tween((Total * RevealAt).toInt(), easing = LinearEasing))
        reveal()
        t.animateTo(1f, tween((Total * (1f - RevealAt)).toInt(), easing = LinearEasing))
        onDone()
    }

    // Aşamalar — hepsi lambda; yalnızca çizimde çağrılır.
    val ink = { t.value.phase(0.04f, 0.42f) }
    val lift = { FolioEase.InOut.transform(t.value.phase(0.36f, 0.62f)) }
    val word = { t.value.phase(0.46f, 0.66f) }
    val tag = { t.value.phase(0.56f, 0.76f) }
    val shine = { -1f + 3f * t.value.phase(0.40f, 0.70f) }
    val out = { FolioEase.InOut.transform(t.value.phase(RevealAt, 1f)) }

    /** İşaret ve gölgesi aynı hareketi paylaşır: yukarı süzülme + küçülme, çıkışta hafif büyüme. */
    val markMotion: GraphicsLayerScope.() -> Unit = {
        val l = lift()
        val sc = 1f - (1f - MarkEnd) * l + 0.06f * out()
        translationY = -64.dp.toPx() * l
        scaleX = sc
        scaleY = sc
    }

    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = 1f - out() }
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
        // Noktalı kâğıt yavaşça belirir (desen bir kez kaydedilir, yalnızca saydamlık değişir).
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = 0.9f * t.value.phase(0.3f, 0.7f) }.paper(Paper.Dotted, c))

        // Gölge: ayrı katmanda bir kez bulanıklaştırılır, süzülmeyle birlikte belirir.
        Box(
            Modifier
                .align(Alignment.Center)
                .graphicsLayer {
                    markMotion()
                    alpha = lift()
                }
                .size(MarkSize)
                .dropShadow(RoundedCornerShape(42.dp), Shadow(28.dp, c.sh3, offset = DpOffset(0.dp, 12.dp))),
        )
        LogoMark(
            Modifier.align(Alignment.Center).graphicsLayer(markMotion),
            size = MarkSize,
            ink = ink,
            shine = shine,
        )

        Column(
            Modifier.align(Alignment.Center).offset(y = 50.dp).graphicsLayer { translationY = (1f - lift()) * 24f },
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
