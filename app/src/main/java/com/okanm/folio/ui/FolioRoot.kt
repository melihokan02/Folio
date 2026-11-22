package com.okanm.folio.ui

import androidx.compose.runtime.Composable
import com.okanm.folio.ui.screens.showcase.ComponentsScreen
import com.okanm.folio.ui.theme.ContentFont

/** Geçici kök ekran — Adım 3'te uygulama kabuğu ile değiştirilecek. */
@Composable
fun FolioRoot(
    onToggleTheme: () -> Unit,
    contentFont: ContentFont,
    onContentFont: (ContentFont) -> Unit,
) {
    ComponentsScreen(onToggleTheme, contentFont, onContentFont)
}
