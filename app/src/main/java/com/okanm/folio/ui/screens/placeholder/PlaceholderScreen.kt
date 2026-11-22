package com.okanm.folio.ui.screens.placeholder

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.okanm.folio.ui.components.Eyebrow
import com.okanm.folio.ui.components.HandNote
import com.okanm.folio.ui.components.Tab
import com.okanm.folio.ui.components.ThemeToggle
import com.okanm.folio.ui.icons.Icon
import com.okanm.folio.ui.theme.Folio

/** Henüz yapılmamış sekmeler için geçici ekran. */
@Composable
fun PlaceholderScreen(tab: Tab, step: String, desc: String) {
    val c = Folio.colors
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 8.dp, bottom = 16.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            Column(Modifier.weight(1f)) {
                Eyebrow(step)
                Text(tab.label, Modifier.padding(top = 4.dp), style = Folio.type.title, color = c.ink)
            }
            ThemeToggle()
        }
        Column(
            Modifier.weight(1f).fillMaxWidth().padding(horizontal = 32.dp).padding(bottom = 120.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(tab.icon, size = 40.dp, strokeWidth = 1.5f, tint = c.muted)
            Spacer(Modifier.padding(top = 12.dp))
            HandNote("yapım aşamasında")
            Text(desc, Modifier.padding(top = 8.dp), style = Folio.type.small, color = c.muted)
        }
    }
}
