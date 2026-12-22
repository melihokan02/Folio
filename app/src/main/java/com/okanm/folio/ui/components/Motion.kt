package com.okanm.folio.ui.components

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

/** Ortak hareket eğrileri — tüm uygulamada aynı "kâğıt" hissi. */
object FolioEase {
    /** Hızlı başlayıp yumuşak oturan (öğe girişleri). */
    val Out: Easing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
    /** Hafif taşan (logo, rozetler). */
    val Back: Easing = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f)
    /** Simetrik (çizgi yazımı). */
    val InOut: Easing = CubicBezierEasing(0.65f, 0f, 0.35f, 1f)
}

/** Sistemde "animasyonları kaldır" açık mı (animatör ölçeği 0)? Etkinlik açılırken bir kez okunur. */
fun readReduceMotion(ctx: Context): Boolean =
    runCatching { Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
        .getOrDefault(false)

/** Kökte bir kez sağlanır; her öğe ayrı ayrı sistem ayarı sorgulamasın. */
val LocalReduceMotion = staticCompositionLocalOf { false }

private val AlwaysOpen: State<Boolean> = mutableStateOf(true)

/**
 * Giriş perdesi: açılış sahnesi sürerken kapalıdır. İçerik sahnenin altında önceden kurulur ama
 * giriş animasyonları perde açılınca başlar — böylece hem kasma olmaz hem de girişler görünür.
 */
val LocalEntrance = staticCompositionLocalOf { AlwaysOpen }

@Composable
fun rememberReduceMotion(): Boolean = LocalReduceMotion.current

/** Perde açılana kadar bekler. */
suspend fun State<Boolean>.awaitOpen() {
    if (!value) snapshotFlow { value }.first { it }
}

/**
 * Basamaklı giriş: öğe ilk göründüğünde aşağıdan hafifçe yükselip belirir.
 * [index] sıradaki yerini verir (gecikme en fazla 8 öğeye kadar artar). Değer yalnızca
 * çizim katmanında okunur; animasyon boyunca yeniden oluşturma (recomposition) olmaz.
 */
fun Modifier.rise(index: Int = 0, distance: Int = 18): Modifier = composed {
    val reduce = rememberReduceMotion()
    val gate = LocalEntrance.current
    val a = remember { Animatable(if (reduce) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (a.value < 1f) {
            gate.awaitOpen()
            delay(40L * index.coerceAtMost(8))
            a.animateTo(1f, tween(520, easing = FolioEase.Out))
        }
    }
    graphicsLayer {
        val v = a.value
        alpha = (v * 1.6f).coerceAtMost(1f)
        translationY = (1f - v) * distance * density
    }
}

/** 0..1 arası ilerlemeyi [from]..[to] aralığına göre yeniden ölçekler (aşama zamanlaması için). */
fun Float.phase(from: Float, to: Float): Float = ((this - from) / (to - from)).coerceIn(0f, 1f)
