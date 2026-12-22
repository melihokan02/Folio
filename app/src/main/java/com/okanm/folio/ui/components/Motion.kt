package com.okanm.folio.ui.components

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Ortak hareket eğrileri — tüm uygulamada aynı "kâğıt" hissi. */
object FolioEase {
    /** Hızlı başlayıp yumuşak oturan (öğe girişleri). */
    val Out: Easing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
    /** Hafif taşan (logo, rozetler). */
    val Back: Easing = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f)
    /** Simetrik (çizgi yazımı). */
    val InOut: Easing = CubicBezierEasing(0.65f, 0f, 0.35f, 1f)
}

/** Sistemde "animasyonları kaldır" açıksa (animatör ölçeği 0) hareketler atlanır. */
@Composable
fun rememberReduceMotion(): Boolean {
    val ctx = LocalContext.current
    return remember {
        runCatching { Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
            .getOrDefault(false)
    }
}

/**
 * Basamaklı giriş: öğe ilk göründüğünde aşağıdan hafifçe yükselip belirir.
 * [index] sıradaki yerini verir (gecikme en fazla 8 öğeye kadar artar).
 */
fun Modifier.rise(index: Int = 0, distance: Int = 18): Modifier = composed {
    val reduce = rememberReduceMotion()
    val px = with(LocalDensity.current) { distance.dp.toPx() }
    val a = remember { Animatable(if (reduce) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (a.value < 1f) {
            delay(40L * index.coerceAtMost(8))
            a.animateTo(1f, tween(520, easing = FolioEase.Out))
        }
    }
    graphicsLayer {
        val v = a.value
        alpha = (v * 1.6f).coerceAtMost(1f)
        translationY = (1f - v) * px
    }
}

/** Belirip hafifçe büyüyerek oturan giriş (rozetler, simgeler). */
fun Modifier.pop(delayMs: Int = 0): Modifier = composed {
    val reduce = rememberReduceMotion()
    val a = remember { Animatable(if (reduce) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (a.value < 1f) {
            delay(delayMs.toLong())
            launch { a.animateTo(1f, tween(460, easing = FolioEase.Back)) }
        }
    }
    graphicsLayer {
        val v = a.value
        alpha = v.coerceIn(0f, 1f)
        scaleX = 0.6f + 0.4f * v
        scaleY = 0.6f + 0.4f * v
    }
}

/** 0..1 arası ilerlemeyi [from]..[to] aralığına göre yeniden ölçekler (aşama zamanlaması için). */
fun Float.phase(from: Float, to: Float): Float = ((this - from) / (to - from)).coerceIn(0f, 1f)
