package com.okanm.folio.ui.screens.showcase

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.okanm.folio.domain.model.CoverVariant
import com.okanm.folio.domain.model.Kind
import com.okanm.folio.domain.model.Paper
import com.okanm.folio.domain.model.Priority
import com.okanm.folio.ui.components.Avatar
import com.okanm.folio.ui.components.BottomNav
import com.okanm.folio.ui.components.Eyebrow
import com.okanm.folio.ui.components.Fab
import com.okanm.folio.ui.components.FolioCard
import com.okanm.folio.ui.components.FolioIconButton
import com.okanm.folio.ui.components.FolioSheet
import com.okanm.folio.ui.components.FolioSwitch
import com.okanm.folio.ui.components.HandNote
import com.okanm.folio.ui.components.Hairline
import com.okanm.folio.ui.components.Logo
import com.okanm.folio.ui.components.NotebookCover
import com.okanm.folio.ui.components.Pill
import com.okanm.folio.ui.components.PriorityBadge
import com.okanm.folio.ui.components.Ring
import com.okanm.folio.ui.components.Tab
import com.okanm.folio.ui.components.TaskItem
import com.okanm.folio.ui.components.ThemeToggle
import com.okanm.folio.ui.components.ToastHost
import com.okanm.folio.ui.components.ToastMessage
import com.okanm.folio.ui.components.pressable
import com.okanm.folio.ui.icons.Icon
import com.okanm.folio.ui.icons.Lucide
import com.okanm.folio.ui.theme.ContentFont
import com.okanm.folio.ui.theme.DarkColors
import com.okanm.folio.ui.theme.Folio
import com.okanm.folio.ui.theme.FolioFonts
import com.okanm.folio.ui.theme.LightColors
import com.okanm.folio.ui.theme.colors
import com.okanm.folio.ui.theme.paper

/**
 * Bileşen vitrini — prototipteki `ComponentsFrame` karşılığı.
 * Tasarım sistemini cihazda doğrulamak için; uygulama kabuğu gelince geliştirici menüsüne taşınacak.
 */
@Composable
fun ComponentsScreen(onClose: () -> Unit) {
    val c = Folio.colors
    val actions = com.okanm.folio.ui.components.LocalAppActions.current
    val contentFont = Folio.contentFont
    val onContentFont = actions.setContentFont
    var tab by remember { mutableStateOf(Tab.Today) }
    var sheet by remember { mutableStateOf(false) }
    var toast by remember { mutableStateOf<ToastMessage?>(null) }
    val notify = { msg: String -> toast = ToastMessage(System.nanoTime(), msg) }

    Box(Modifier.fillMaxSize().background(c.bg)) {
        Column(Modifier.fillMaxSize()) {
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 16.dp)
                    .padding(top = 8.dp, bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Eyebrow("Frame · Components")
                        Text("Bileşen Kütüphanesi", style = Folio.type.display, color = c.ink)
                    }
                    ThemeToggle()
                    androidx.compose.foundation.layout.Spacer(Modifier.width(8.dp))
                    FolioIconButton(Lucide.X, "Vitrini kapat", onClose)
                }
                Text(
                    "Tüm ekranlar bu parçalardan kurulur. Her bileşen tema tokenlarına bağlıdır; " +
                        "Açık/Koyu geçişinde otomatik uyum sağlar. Hepsi etkileşimlidir, deneyin.",
                    style = Folio.type.body,
                    color = c.muted,
                )

                Panel("Veri Katmanı · Room + DataStore") { DataPanel(notify) }

                Panel("Logo") {
                    Logo(Modifier.align(Alignment.CenterHorizontally))
                }

                Panel("Renk Tokenları · Açık / Koyu") { Tokens() }

                Panel("Tipografi") { Typography() }

                Panel("Not Yazı Tipi") {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ContentFont.entries.forEach { f ->
                            val on = f == contentFont
                            Text(
                                f.label,
                                Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(if (on) c.ink else c.sunken)
                                    .pressable({ onContentFont(f) })
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                color = if (on) c.bg else c.ink,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = FolioFonts.Sans,
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("Temel Kavramlar", style = Folio.type.noteH2, color = c.ink)
                    Text(
                        "Entropi (S), bir sistemdeki düzensizliğin ve kullanılamayan enerjinin ölçüsüdür. ΔS ≥ 0",
                        style = Folio.type.noteBody,
                        color = c.ink,
                    )
                }

                Panel("Görevler · Öncelik · Etiketler") {
                    var a by remember { mutableStateOf(false) }
                    var b by remember { mutableStateOf(true) }
                    var d by remember { mutableStateOf(false) }
                    TaskItem("Termodinamik problem seti 4", a, { a = !a }, time = "13:30", priority = Priority.High, kind = Kind.Study)
                    Hairline()
                    TaskItem("Lineer Cebir özetini çıkar", b, { b = !b }, time = "09:15", kind = Kind.Study)
                    Hairline()
                    TaskItem("Organik Kimya lab raporu", d, { d = !d }, priority = Priority.Medium, kind = Kind.Deadline)
                    Spacer(Modifier.height(12.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Priority.entries.forEach { PriorityBadge(it) }
                        Kind.entries.forEach { k -> k.colors().let { Pill(k.label, it.color, it.ink) } }
                    }
                }

                Panel("Kontroller") {
                    var s1 by remember { mutableStateOf(true) }
                    var s2 by remember { mutableStateOf(false) }
                    var ring by remember { mutableFloatStateOf(0.6f) }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        FolioSwitch(s1, { s1 = it }, "Örnek anahtar 1")
                        FolioSwitch(s2, { s2 = it }, "Örnek anahtar 2")
                        FolioIconButton(Lucide.Palette, "Palet", { notify("Değişiklikler kaydedildi") })
                        FolioIconButton(Lucide.X, "Kapat", {}, ghost = true)
                        Avatar("Elif Yılmaz", c.accent)
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Ring(ring, 88.dp, 8.dp, Modifier.pressable({ ring = if (ring >= 1f) 0.1f else ring + 0.2f })) {
                            Text("${(ring * 100).toInt()}%", style = Folio.type.heading, color = c.ink)
                        }
                        Column {
                            Text("Halkaya dokun", style = Folio.type.bodyStrong, color = c.ink)
                            HandNote("ilerleme yumuşakça dolar")
                        }
                        Spacer(Modifier.weight(1f))
                        Fab({ sheet = true })
                    }
                }

                Panel("Defter Kapakları") {
                    Row(
                        Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        val titles = listOf("Termodinamik", "Lineer Cebir", "Org. Kimya", "Günlük", "Yeni Defter")
                        CoverVariant.entries.forEachIndexed { i, v ->
                            Column(Modifier.width(120.dp)) {
                                NotebookCover(v, Modifier.fillMaxWidth(), titles[i], "Hafta 1–14")
                                Text(v.label, Modifier.padding(top = 8.dp), style = Folio.type.label, color = c.ink)
                                Text(v.texture, style = Folio.type.mono, color = c.muted)
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CoverVariant.entries.forEach { NotebookCover(it, Modifier.width(44.dp), compact = true) }
                    }
                }

                Panel("Kâğıt Şablonları") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Paper.entries.forEach { p ->
                            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .height(96.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(c.canvas)
                                        .paper(p, c)
                                        .border(1.dp, c.line, RoundedCornerShape(12.dp)),
                                )
                                Text(p.label, Modifier.padding(top = 6.dp), style = Folio.type.mono, color = c.muted)
                            }
                        }
                    }
                }

                Panel("İkonlar") {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        listOf(
                            Lucide.Sun, Lucide.Moon, Lucide.CalendarDays, Lucide.BookOpen, Lucide.Timer, Lucide.FileUp,
                            Lucide.Pen, Lucide.Highlighter, Lucide.Eraser, Lucide.Lasso, Lucide.Shapes, Lucide.Palette,
                            Lucide.CloudRain, Lucide.Coffee, Lucide.Trees, Lucide.Waves, Lucide.Flame, Lucide.Target,
                            Lucide.Sigma, Lucide.Table2, Lucide.Image, Lucide.Trash2, Lucide.TriangleAlert, Lucide.Sparkles,
                        ).forEach { Icon(it, size = 22.dp, tint = c.ink) }
                    }
                }
            }
            BottomNav(tab, { tab = it; notify("${it.label} sekmesi") })
        }

        FolioSheet(sheet, { sheet = false }, "Örnek alt sayfa") {
            Column(Modifier.padding(20.dp)) {
                Eyebrow("Alt sayfa")
                Text("Hızlı Ekle", style = Folio.type.title, color = c.ink)
                Text(
                    "Hızlı ekleme, profil ve stüdyo bu yüzeyi kullanır. Arka plana dokun ya da geri tuşuna bas.",
                    Modifier.padding(top = 8.dp, bottom = 24.dp),
                    style = Folio.type.body,
                    color = c.muted,
                )
            }
        }
        ToastHost(toast) { toast = null }
    }
}

@Composable
private fun Panel(title: String, content: @Composable ColumnScope.() -> Unit) {
    FolioCard(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(20.dp)) {
            Eyebrow(title, Modifier.padding(bottom = 16.dp))
            content()
        }
    }
}

@Composable
private fun Tokens() {
    val c = Folio.colors
    val rows = listOf(
        Triple("bg", LightColors.bg, DarkColors.bg),
        Triple("surface", LightColors.surface, DarkColors.surface),
        Triple("sunken", LightColors.sunken, DarkColors.sunken),
        Triple("line", LightColors.line, DarkColors.line),
        Triple("ink", LightColors.ink, DarkColors.ink),
        Triple("muted", LightColors.muted, DarkColors.muted),
        Triple("accent", LightColors.accent, DarkColors.accent),
        Triple("sage", LightColors.sage, DarkColors.sage),
        Triple("ochre", LightColors.ochre, DarkColors.ochre),
        Triple("slate", LightColors.slate, DarkColors.slate),
        Triple("rose", LightColors.rose, DarkColors.rose),
        Triple("accentInk", LightColors.accentInk, DarkColors.accentInk),
    )
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        maxItemsInEachRow = 2,
    ) {
        rows.forEach { (name, l, d) ->
            Column(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, c.line, RoundedCornerShape(16.dp)),
            ) {
                Row(Modifier.height(40.dp)) {
                    Box(Modifier.weight(1f).height(40.dp).background(l))
                    Box(Modifier.weight(1f).height(40.dp).background(d))
                }
                Column(Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                    Text(name, style = Folio.type.label, color = c.ink)
                    Text("${l.hex()} · ${d.hex()}", style = Folio.type.mono, fontSize = 10.sp, color = c.muted)
                }
            }
        }
    }
}

@Composable
private fun Typography() {
    val c = Folio.colors
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Günaydın, Elif", style = Folio.type.display, color = c.ink)
        Text("Salı", style = Folio.type.title, color = c.ink)
        Text("Kart başlığı · Plus Jakarta Sans", style = Folio.type.heading, color = c.ink)
        Text("Gövde metni: ğüşıöç İĞÜŞÖÇ — Türkçe karakterler.", style = Folio.type.body, color = c.ink)
        Text("İkincil açıklama metni", style = Folio.type.small, color = c.muted)
        Eyebrow("Panom · 4 bileşen")
        Text("13:30 – 15:30 · JetBrains Mono", style = Folio.type.mono, color = c.muted)
        HandNote("bugün 3 görev seni bekliyor")
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(10.dp).clip(RoundedCornerShape(50)).background(c.ochre))
            Text("  Nunito · Yumuşak", fontFamily = FolioFonts.Soft, fontSize = 15.sp, color = c.ink)
        }
    }
}

private fun Color.hex(): String {
    val argb = android.graphics.Color.argb(
        (alpha * 255).toInt(), (red * 255).toInt(), (green * 255).toInt(), (blue * 255).toInt(),
    )
    return "#%06X".format(argb and 0xFFFFFF)
}
