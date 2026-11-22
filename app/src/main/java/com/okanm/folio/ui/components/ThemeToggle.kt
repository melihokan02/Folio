package com.okanm.folio.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import com.okanm.folio.ui.icons.Lucide
import com.okanm.folio.ui.theme.ContentFont
import com.okanm.folio.ui.theme.Folio
import com.okanm.folio.ui.theme.ThemeMode

/** Uygulama genelindeki görünüm eylemleri (MainActivity sağlar). */
@Immutable
data class AppActions(
    val toggleTheme: () -> Unit = {},
    val setContentFont: (ContentFont) -> Unit = {},
)

val LocalAppActions = staticCompositionLocalOf { AppActions() }

@Composable
fun ThemeToggle(modifier: Modifier = Modifier, onToggle: (() -> Unit)? = null) {
    val dark = Folio.colors.isDark
    val actions = LocalAppActions.current
    FolioIconButton(
        icon = if (dark) Lucide.Sun else Lucide.Moon,
        label = if (dark) {
            "${ThemeMode.Light.label} (açık) temaya geç"
        } else {
            "${ThemeMode.Dark.label} (koyu) temaya geç"
        },
        onClick = onToggle ?: actions.toggleTheme,
        modifier = modifier,
    )
}
