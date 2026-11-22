package com.okanm.folio.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class ThemeMode(val label: String) {
    Light("Krem Kâğıt"),
    Dark("Gece Atölyesi"),
}

private val LocalFolioColors = staticCompositionLocalOf { LightColors }
private val LocalFolioType = staticCompositionLocalOf { folioTypography(ContentFont.Serif) }
private val LocalContentFont = staticCompositionLocalOf { ContentFont.Serif }

/** Köşe yarıçapları — prototipteki 6–12–16–20–28px ölçeği. */
object FolioShapes {
    val xs = RoundedCornerShape(6.dp)
    val sm = RoundedCornerShape(12.dp)
    val md = RoundedCornerShape(16.dp)
    val card = RoundedCornerShape(20.dp)
    val lg = RoundedCornerShape(24.dp)
    val sheet = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    val pill = RoundedCornerShape(percent = 50)
}

object Folio {
    val colors: FolioColors
        @Composable @ReadOnlyComposable get() = LocalFolioColors.current
    val type: FolioTypography
        @Composable @ReadOnlyComposable get() = LocalFolioType.current
    val contentFont: ContentFont
        @Composable @ReadOnlyComposable get() = LocalContentFont.current
    val shapes = FolioShapes
}

@Composable
private fun anim(c: Color): Color = animateColorAsState(c, tween(300), label = "theme").value

/** Tema geçişinde renkleri 300 ms'de yumuşakça değiştirir (prototipteki `transition-colors duration-300`). */
@Composable
private fun animated(t: FolioColors): FolioColors = FolioColors(
    isDark = t.isDark,
    bg = anim(t.bg), surface = anim(t.surface), sunken = anim(t.sunken), line = anim(t.line),
    ink = anim(t.ink), muted = anim(t.muted), accent = anim(t.accent), accentInk = anim(t.accentInk),
    onAccent = anim(t.onAccent), sage = anim(t.sage), sageInk = anim(t.sageInk), ochre = anim(t.ochre),
    amberInk = anim(t.amberInk), slate = anim(t.slate), slateInk = anim(t.slateInk),
    rose = anim(t.rose), roseInk = anim(t.roseInk), canvas = anim(t.canvas), dot = anim(t.dot),
    sh1 = t.sh1, sh2 = t.sh2, sh3 = t.sh3,
)

@Composable
fun FolioTheme(
    mode: ThemeMode = ThemeMode.Light,
    contentFont: ContentFont = ContentFont.Serif,
    content: @Composable () -> Unit,
) {
    val colors = animated(if (mode == ThemeMode.Dark) DarkColors else LightColors)
    val type = remember(contentFont) { folioTypography(contentFont) }
    val scheme = if (colors.isDark) {
        darkColorScheme(
            primary = colors.accent, onPrimary = colors.onAccent, background = colors.bg,
            onBackground = colors.ink, surface = colors.surface, onSurface = colors.ink,
            surfaceVariant = colors.sunken, onSurfaceVariant = colors.muted, outline = colors.line,
            secondary = colors.sage, tertiary = colors.ochre, error = colors.accentInk,
        )
    } else {
        lightColorScheme(
            primary = colors.accent, onPrimary = colors.onAccent, background = colors.bg,
            onBackground = colors.ink, surface = colors.surface, onSurface = colors.ink,
            surfaceVariant = colors.sunken, onSurfaceVariant = colors.muted, outline = colors.line,
            secondary = colors.sage, tertiary = colors.ochre, error = colors.accentInk,
        )
    }
    val selection = TextSelectionColors(
        handleColor = colors.accent,
        backgroundColor = colors.accent.copy(alpha = 0.25f),
    )
    MaterialTheme(colorScheme = scheme, typography = Typography(bodyLarge = type.body)) {
        CompositionLocalProvider(
            LocalFolioColors provides colors,
            LocalFolioType provides type,
            LocalContentFont provides contentFont,
            LocalTextSelectionColors provides selection,
            content = content,
        )
    }
}
