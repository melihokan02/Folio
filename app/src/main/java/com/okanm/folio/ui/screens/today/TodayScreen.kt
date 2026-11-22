package com.okanm.folio.ui.screens.today

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.okanm.folio.domain.model.Profile
import com.okanm.folio.ui.components.Avatar
import com.okanm.folio.ui.components.FolioCard
import com.okanm.folio.ui.components.FolioIconButton
import com.okanm.folio.ui.components.HandNote
import com.okanm.folio.ui.components.ThemeToggle
import com.okanm.folio.ui.components.pressable
import com.okanm.folio.ui.icons.Lucide
import com.okanm.folio.ui.shell.LocalShell
import com.okanm.folio.ui.theme.Folio
import com.okanm.folio.ui.theme.FolioFonts
import com.okanm.folio.ui.util.dayHeadline
import com.okanm.folio.ui.util.firstName
import com.okanm.folio.ui.util.greeting
import com.okanm.folio.ui.util.yearWeek
import java.time.LocalDate

/** Bugün ekranı — üst bölüm. Pano bileşenleri Adım 4'te eklenecek. */
@Composable
fun TodayScreen(profile: Profile) {
    val c = Folio.colors
    val shell = LocalShell.current
    val today = LocalDate.now()

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(bottom = 180.dp),
    ) {
        Column(Modifier.padding(horizontal = 16.dp).padding(top = 8.dp, bottom = 24.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    Modifier
                        .weight(1f, fill = false)
                        .clip(CircleShape)
                        .pressable({ shell.profileOpen = true }, 0.98f)
                        .padding(start = 0.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Avatar(profile.name, Color(profile.color), size = 40.dp)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            dayHeadline(today), fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold,
                            fontFamily = FolioFonts.Sans, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                        Text(yearWeek(today), style = Folio.type.mono, color = c.muted, maxLines = 1)
                    }
                }
                Row(Modifier.padding(start = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeToggle()
                    FolioIconButton(Lucide.Palette, "Pano ve görünümü özelleştir", { shell.notify("Stüdyo · Adım 9'da geliyor") })
                }
            }
            Text(
                "${greeting()}, ${firstName(profile.name).ifEmpty { "dostum" }}",
                Modifier.padding(top = 24.dp),
                style = Folio.type.display,
                color = c.ink,
            )
            HandNote("panon yakında burada", Modifier.padding(top = 4.dp))
        }

        FolioCard(Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
            Box(Modifier.fillMaxWidth().background(c.surface).padding(24.dp), contentAlignment = Alignment.Center) {
                Text(
                    "Pano bileşenleri (ilerleme, sınav geri sayımı, eskiz, görevler…) Adım 4'te gelecek.",
                    style = Folio.type.small, color = c.muted,
                )
            }
        }
    }
}
