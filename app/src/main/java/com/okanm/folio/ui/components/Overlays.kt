package com.okanm.folio.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.okanm.folio.ui.theme.Folio
import com.okanm.folio.ui.theme.floatShadow
import kotlinx.coroutines.delay

private val SheetEase = CubicBezierEasing(0.2f, 0.9f, 0.3f, 1f)
private val ToastEase = CubicBezierEasing(0.2f, 0.9f, 0.3f, 1.2f)

/**
 * Alt sayfa — karartılmış arka plan, 28dp üst köşeler, tutamaç.
 * Ekranın kök Box'ı içinde katman olarak çizilir; geri tuşu ve arka plana dokunma kapatır.
 * [full] true ise durum çubuğunun hemen altına kadar uzanır.
 */
@Composable
fun BoxScope.FolioSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    full: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = Folio.colors
    if (visible) BackHandler(onBack = onDismiss)
    AnimatedVisibility(visible, enter = fadeIn(tween(200)), exit = fadeOut(tween(200))) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color(0xFF191816).copy(alpha = 0.35f))
                .clickable(remember { MutableInteractionSource() }, null, onClick = onDismiss),
        )
    }
    AnimatedVisibility(
        visible,
        modifier = Modifier.align(Alignment.BottomCenter),
        enter = slideInVertically(tween(340, easing = SheetEase)) { it },
        exit = slideOutVertically(tween(240)) { it },
    ) {
        Column(
            modifier
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(top = 8.dp)
                .then(if (full) Modifier.fillMaxHeight() else Modifier)
                .fillMaxWidth()
                .floatShadow(Folio.shapes.sheet, c)
                .clip(Folio.shapes.sheet)
                .background(c.surface)
                .border(1.dp, c.line, Folio.shapes.sheet)
                .clickable(remember { MutableInteractionSource() }, null) {}
                .imePadding()
                .semantics { paneTitle = label },
        ) {
            Box(
                Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(top = 8.dp)
                    .size(40.dp, 4.dp)
                    .clip(CircleShape)
                    .background(c.line),
            )
            content()
        }
    }
}

/* ---------- Bildirim balonu (toast) ---------- */

@Immutable
data class ToastMessage(
    val id: Long,
    val text: String,
    /** Varsa hapın sağında düğme olarak görünür ("Geri al" gibi). */
    val action: String? = null,
    val onAction: (() -> Unit)? = null,
)

/** Ekranın üstünde 2.4 sn (eylemliyse 4.5 sn) görünen koyu hap. */
@Composable
fun BoxScope.ToastHost(message: ToastMessage?, onTimeout: () -> Unit) {
    val c = Folio.colors
    var shown by remember { mutableStateOf(message) }
    if (message != null) shown = message
    LaunchedEffect(message?.id) {
        if (message != null) {
            delay(if (message.action != null) 5000 else 2400)
            onTimeout()
        }
    }
    AnimatedVisibility(
        visible = message != null,
        modifier = Modifier
            .align(Alignment.TopCenter)
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(top = 8.dp, start = 16.dp, end = 16.dp),
        enter = fadeIn(tween(260)) + slideInVertically(tween(260, easing = ToastEase)) { -it / 2 },
        exit = fadeOut(tween(200)),
    ) {
        androidx.compose.foundation.layout.Row(
            Modifier
                .widthIn(max = 520.dp)
                .floatShadow(CircleShape, c)
                .clip(CircleShape)
                .background(c.ink)
                // Hapın boş kısmına dokunmak alttaki düğmelere geçmesin.
                .pointerInput(Unit) { detectTapGestures { } }
                .semantics { liveRegion = LiveRegionMode.Polite },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                shown?.text.orEmpty(),
                Modifier.weight(1f, fill = false).padding(start = 16.dp, end = if (shown?.action != null) 4.dp else 16.dp, top = 10.dp, bottom = 10.dp),
                color = c.bg,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = Folio.type.body.fontFamily,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val act = shown?.action
            if (act != null) {
                Text(
                    act,
                    Modifier
                        .clip(CircleShape)
                        .pressable({
                            shown?.onAction?.invoke()
                            onTimeout()
                        })
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    color = if (c.isDark) c.accentInk else c.accent.copy(alpha = 1f).let { androidx.compose.ui.graphics.lerp(it, Color.White, 0.45f) },
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = Folio.type.body.fontFamily,
                )
            }
        }
    }
}
