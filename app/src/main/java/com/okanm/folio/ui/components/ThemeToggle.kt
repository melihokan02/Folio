package com.okanm.folio.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.okanm.folio.ui.icons.Lucide
import com.okanm.folio.ui.theme.Folio
import com.okanm.folio.ui.theme.ThemeMode

@Composable
fun ThemeToggle(onToggle: () -> Unit, modifier: Modifier = Modifier) {
    val dark = Folio.colors.isDark
    FolioIconButton(
        icon = if (dark) Lucide.Sun else Lucide.Moon,
        label = if (dark) {
            "${ThemeMode.Light.label} (açık) temaya geç"
        } else {
            "${ThemeMode.Dark.label} (koyu) temaya geç"
        },
        onClick = onToggle,
        modifier = modifier,
    )
}
