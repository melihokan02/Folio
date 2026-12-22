package com.okanm.folio.ui.screens.studio

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.okanm.folio.data.settings.WidgetId
import com.okanm.folio.domain.model.CoverVariant
import com.okanm.folio.domain.model.Paper
import com.okanm.folio.ui.components.Eyebrow
import com.okanm.folio.ui.components.FolioIconButton
import com.okanm.folio.ui.components.FolioSheet
import com.okanm.folio.ui.components.FolioSwitch
import com.okanm.folio.ui.components.Hairline
import com.okanm.folio.ui.components.LocalAppActions
import com.okanm.folio.ui.components.NotebookCover
import com.okanm.folio.ui.components.OutlineButton
import com.okanm.folio.ui.components.PrimaryButton
import com.okanm.folio.ui.components.pressable
import com.okanm.folio.ui.icons.Icon
import com.okanm.folio.ui.icons.Lucide
import com.okanm.folio.ui.icons.LucideIcon
import com.okanm.folio.ui.shell.ShellState
import com.okanm.folio.ui.shell.StudioTab
import com.okanm.folio.ui.theme.ContentFont
import com.okanm.folio.ui.theme.DarkColors
import com.okanm.folio.ui.theme.Folio
import com.okanm.folio.ui.theme.FolioColors
import com.okanm.folio.ui.theme.FolioFonts
import com.okanm.folio.ui.theme.forField
import com.okanm.folio.ui.theme.LightColors
import com.okanm.folio.ui.theme.ThemeMode
import com.okanm.folio.ui.theme.paper
import com.okanm.folio.ui.theme.tint
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Çıkartma paketleri (prototipteki PACKS; renkler yeni palete uyarlandı). */
private data class Pack(val id: String, val name: String, val count: Int, val stickers: List<Triple<LucideIcon, (FolioColors) -> Color, Float>>)

private val Packs = listOf(
    Pack("exam", "Sınav Haftası", 24, listOf(Triple(Lucide.Flame, { c -> c.rose }, -10f), Triple(Lucide.Star, { c -> c.ochre }, 8f), Triple(Lucide.Target, { c -> c.accent }, -4f))),
    Pack("coffee", "Kahve & Odak", 18, listOf(Triple(Lucide.Coffee, { _ -> Color(0xFFB8844A) }, 6f), Triple(Lucide.Zap, { c -> c.ochre }, -8f), Triple(Lucide.Heart, { c -> c.rose }, 10f))),
    Pack("nature", "Doğa Defteri", 30, listOf(Triple(Lucide.Leaf, { c -> c.sage }, -6f), Triple(Lucide.Sun, { c -> c.ochre }, 12f), Triple(Lucide.Sparkles, { c -> c.slate }, -12f))),
)

private data class WidgetInfo(val id: WidgetId, val name: String, val desc: String, val icon: LucideIcon, val color: (FolioColors) -> Color)

private val Widgets = listOf(
    WidgetInfo(WidgetId.Progress, "İlerleme Halkası", "Görev + odak süresi", Lucide.CircleDot) { it.accent },
    WidgetInfo(WidgetId.Countdown, "Sınav Geri Sayımı", "Sıradaki teslim tarihi", Lucide.Timer) { it.ochre },
    WidgetInfo(WidgetId.Sketch, "Hızlı Eskiz", "Sabitlenmiş çizim alanı", Lucide.PenLine) { it.slate },
    WidgetInfo(WidgetId.Tasks, "Öncelikli Görevler", "Bugünün kontrol listesi", Lucide.ListChecks) { it.sage },
    WidgetInfo(WidgetId.Habits, "Alışkanlık Takibi", "Haftalık işaretleme", Lucide.Flame) { it.rose },
    WidgetInfo(WidgetId.Weather, "Hava Durumu", "Konumuna göre · canlı", Lucide.CloudSun) { it.ochre },
)

/** Şablon Stüdyosu — tam boy alt sayfa; sekmeler bölümlere kaydırır, kaydırdıkça etkin sekme değişir. */
@Composable
fun BoxScope.StudioSheet(shell: ShellState, vm: StudioViewModel = hiltViewModel()) {
    val c = Folio.colors
    val open = shell.studio
    var last by remember { mutableStateOf(open) }
    if (open != null) last = open
    val close = { shell.studio = null }
    val s by vm.state.collectAsStateWithLifecycle()

    FolioSheet(open != null, close, "Şablon Stüdyosu", full = true) {
        val nb = s.active
        val scroll = rememberScrollState()
        val scope = rememberCoroutineScope()
        val tops = remember { mutableStateMapOf<StudioTab, Int>() }
        // Kaydırma konumuna göre etkin sekme.
        val current = when {
            scroll.maxValue > 0 && scroll.value >= scroll.maxValue - 4 -> StudioTab.Board
            else -> StudioTab.entries.lastOrNull { (tops[it] ?: Int.MAX_VALUE) - 40 <= scroll.value } ?: StudioTab.Cover
        }
        fun jump(t: StudioTab, animate: Boolean = true) = scope.launch {
            val y = ((tops[t] ?: 0) - 8).coerceAtLeast(0)
            if (animate) scroll.animateScrollTo(y) else scroll.scrollTo(y)
        }
        LaunchedEffect(last, tops.size) {
            val t = last
            if (t != null && t != StudioTab.Cover && tops.containsKey(t)) {
                delay(50)
                jump(t, animate = false)
            }
        }

        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 16.dp), verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text("Şablon Stüdyosu", fontFamily = FolioFonts.Serif, fontWeight = FontWeight.Medium, fontSize = 22.sp, lineHeight = 28.sp, color = c.ink)
                Text("defter · ${nb?.title?.ifBlank { "adsız" } ?: "yok"}", style = Folio.type.mono, color = c.muted)
            }
            FolioIconButton(Lucide.X, "Kapat", close, size = 36.dp)
        }
        Row(Modifier.padding(horizontal = 16.dp).padding(bottom = 12.dp).fillMaxWidth().clip(CircleShape).background(c.sunken).padding(4.dp)) {
            StudioTab.entries.forEach { t ->
                val on = t == current
                val bg by animateColorAsState(if (on) c.surface else c.surface.copy(alpha = 0f), tween(200), label = "stab")
                Box(
                    Modifier.weight(1f).height(32.dp).clip(CircleShape).background(bg).semantics { selected = on }
                        .pressable({ jump(t) }, 0.97f, role = Role.Tab),
                    contentAlignment = Alignment.Center,
                ) { Text(t.label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = FolioFonts.Sans, color = if (on) c.ink else c.muted) }
            }
        }

        Column(Modifier.weight(1f).verticalScroll(scroll).padding(horizontal = 16.dp).padding(bottom = 24.dp)) {
            /* ---------- Kapak ---------- */
            Section(StudioTab.Cover, tops, top = 8) {
                SectionTitle("Defter Kapağı", "${s.notebooks.size} defter")
                if (nb == null) {
                    Text("Henüz defter yok. Defterler sekmesinden bir defter oluştur.", fontSize = 13.sp, fontFamily = FolioFonts.Sans, color = c.muted)
                } else {
                    Row(Modifier.horizontalScroll(rememberScrollState()).padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        s.notebooks.forEach { n ->
                            val on = n.id == nb.id
                            Text(
                                n.title.ifBlank { "Adsız" },
                                Modifier.height(32.dp).clip(CircleShape).background(if (on) c.ink else c.ink.copy(alpha = 0f))
                                    .border(1.dp, if (on) c.ink else c.line, CircleShape).pressable({ vm.select(n.id) }, 0.97f)
                                    .padding(horizontal = 12.dp, vertical = 7.dp),
                                fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = FolioFonts.Sans, color = if (on) c.bg else c.muted,
                            )
                        }
                    }
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(c.sunken).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        NotebookCover(nb.cover, Modifier.width(112.dp), nb.title.ifBlank { "Adsız" }, nb.subtitle)
                        Column(Modifier.weight(1f).padding(start = 16.dp)) {
                            Text(nb.cover.label, fontSize = 15.sp, fontWeight = FontWeight.Bold, fontFamily = FolioFonts.Sans, color = c.ink)
                            Text(nb.cover.texture, style = Folio.type.mono, color = c.muted)
                            Text("Kapak başlığı", Modifier.padding(top = 16.dp), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, fontFamily = FolioFonts.Sans, color = c.muted)
                            TitleField(nb.id, nb.title) { vm.setTitle(nb, it) }
                        }
                    }
                    Row(Modifier.padding(top = 12.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CoverVariant.entries.forEach { v ->
                            val on = nb.cover == v
                            Box(Modifier.weight(1f).widthIn(max = 60.dp)) {
                                Box(
                                    Modifier.clip(RoundedCornerShape(12.dp)).background(if (on) c.accent.tint(5) else c.accent.tint(0))
                                        .border(1.dp, if (on) c.accent else c.accent.tint(0), RoundedCornerShape(12.dp))
                                        .semantics {
                                            selected = on
                                            contentDescription = v.label
                                        }
                                        .pressable({ vm.setCover(nb, v) }, 0.95f).padding(4.dp),
                                ) { NotebookCover(v, Modifier.fillMaxWidth(), compact = true) }
                                if (on) CheckBadge(Modifier.align(Alignment.TopEnd).offset(6.dp, (-6).dp), 20)
                            }
                        }
                    }
                }
            }

            /* ---------- Kâğıt + yazı tipi ---------- */
            Section(StudioTab.Paper, tops, top = 32) {
                SectionTitle("Kâğıt Şablonu", "yeni notlar için")
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Paper.entries.forEach { p ->
                        val on = nb?.paper == p
                        Column(Modifier.weight(1f).pressable({ nb?.let { vm.setPaper(it, p) } }, 0.96f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(if (on) c.accent.tint(5) else c.accent.tint(0))
                                    .border(1.dp, if (on) c.accent else c.accent.tint(0), RoundedCornerShape(12.dp)).padding(4.dp),
                            ) {
                                Box(Modifier.fillMaxWidth().height(80.dp).clip(RoundedCornerShape(10.dp)).background(c.bg).paper(p, c).border(1.dp, c.line, RoundedCornerShape(10.dp)))
                                if (on) CheckBadge(Modifier.align(Alignment.TopEnd).padding(6.dp), 16)
                            }
                            Text(p.label, Modifier.padding(top = 6.dp), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, fontFamily = FolioFonts.Sans, color = if (on) c.accentInk else c.muted)
                        }
                    }
                }
                Spacer(Modifier.height(32.dp))
                SectionTitle("Varsayılan Yazı Tipi", "tüm notlar")
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.bg).paper(nb?.paper ?: Paper.Dotted, c)
                        .border(1.dp, c.line, RoundedCornerShape(16.dp)).padding(16.dp),
                ) {
                    Eyebrow("Önizleme · ${Folio.contentFont.label}")
                    Text("Bugünkü ders notları ve haftalık planlama hedefleri.", Modifier.padding(top = 8.dp), style = Folio.type.noteBody, color = c.ink)
                }
                FontCards(Modifier.padding(top = 12.dp))
            }

            /* ---------- Çıkartmalar ---------- */
            Section(StudioTab.Stickers, tops, top = 32) {
                val added = s.settings?.stickerPacks.orEmpty()
                SectionTitle("Çıkartma Paketleri", "${Packs.count { it.id in added }} eklendi")
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Packs.forEach { pk ->
                        val on = pk.id in added
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).border(1.dp, c.line, RoundedCornerShape(16.dp)).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Row(Modifier.width(92.dp).padding(start = 4.dp)) {
                                pk.stickers.forEachIndexed { i, (icon, col, rot) ->
                                    Box(
                                        Modifier.offset(x = (-8 * i).dp).size(40.dp).rotate(rot).clip(CircleShape).background(Color(0xFFFFFEFC)).padding(3.dp).clip(CircleShape).background(col(c)),
                                        contentAlignment = Alignment.Center,
                                    ) { Icon(icon, size = 18.dp, strokeWidth = 2.4f, tint = Color(0xFFFFFEFC), filled = i == 1) }
                                }
                            }
                            Column(Modifier.weight(1f)) {
                                Text(pk.name, fontSize = 14.sp, fontWeight = FontWeight.Bold, fontFamily = FolioFonts.Sans, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${pk.count} çıkartma", style = Folio.type.mono, color = c.muted)
                            }
                            Row(
                                Modifier.height(32.dp).clip(CircleShape).background(if (on) c.sunken else c.accent).pressable({ vm.togglePack(pk.id) }).padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (on) Icon(Lucide.Check, size = 12.dp, strokeWidth = 3f, tint = c.muted)
                                Text(if (on) " Eklendi" else "Ekle", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = FolioFonts.Sans, color = if (on) c.muted else c.onAccent)
                            }
                        }
                    }
                }
            }

            /* ---------- Görünüm + pano ---------- */
            Section(StudioTab.Board, tops, top = 32) {
                SectionTitle("Görünüm", "tüm uygulama")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(ThemeMode.Light to LightColors, ThemeMode.Dark to DarkColors).forEach { (mode, pal) ->
                        val on = (mode == ThemeMode.Dark) == c.isDark
                        ThemeCard(mode, pal, on, Modifier.weight(1f)) { vm.setTheme(mode) }
                    }
                }
                Spacer(Modifier.height(24.dp))
                val visible = s.settings?.widgets.orEmpty()
                SectionTitle("Pano Bileşenleri", "${Widgets.count { it.id in visible }}/${Widgets.size} görünür")
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).border(1.dp, c.line, RoundedCornerShape(16.dp))) {
                    Widgets.forEachIndexed { i, w ->
                        if (i > 0) Hairline()
                        val on = w.id in visible
                        val col = w.color(c)
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(col.tint(14)), contentAlignment = Alignment.Center) {
                                Icon(w.icon, size = 17.dp, strokeWidth = 2f, tint = col)
                            }
                            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                Text(w.name, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFamily = FolioFonts.Sans, color = if (on) c.ink else c.ink.copy(alpha = 0.55f))
                                Text(w.desc, fontSize = 12.sp, fontFamily = FolioFonts.Sans, color = c.muted)
                            }
                            FolioSwitch(on, { vm.setWidget(w.id, it) }, w.name)
                        }
                    }
                }
            }
        }

        Hairline()
        Row(
            Modifier.fillMaxWidth().background(c.surface).windowInsetsPadding(WindowInsets.navigationBars).padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlineButton("Sıfırla", {
                vm.resetWidgets()
                shell.notify("Pano varsayılana döndü")
            })
            PrimaryButton("Uygula", {
                close()
                shell.notify("Değişiklikler kaydedildi")
            }, Modifier.weight(1f).height(48.dp))
        }
    }
}

@Composable
private fun Section(tab: StudioTab, tops: MutableMap<StudioTab, Int>, top: Int, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.padding(top = top.dp).onGloballyPositioned { tops[tab] = it.positionInParent().y.toInt() }, content = content)
}

@Composable
private fun SectionTitle(title: String, hint: String) {
    val c = Folio.colors
    Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalAlignment = Alignment.Bottom) {
        Text(title, Modifier.weight(1f), fontFamily = FolioFonts.Serif, fontWeight = FontWeight.Medium, fontSize = 18.sp, lineHeight = 24.sp, color = c.ink)
        Text(hint, style = Folio.type.mono, color = c.muted)
    }
}

@Composable
private fun CheckBadge(modifier: Modifier, sizeDp: Int) {
    val c = Folio.colors
    Box(
        modifier.size(sizeDp.dp).clip(CircleShape).background(c.surface).padding(2.dp).clip(CircleShape).background(c.accent),
        contentAlignment = Alignment.Center,
    ) { Icon(Lucide.Check, size = (sizeDp * 0.55f).dp, strokeWidth = 3f, tint = c.onAccent) }
}

/** Kapak başlığı: yazarken yerel durumda tutulur, kısa bir gecikmeyle kaydedilir. */
@Composable
private fun TitleField(id: String, initial: String, onSave: (String) -> Unit) {
    val c = Folio.colors
    var text by remember(id) { mutableStateOf(initial) }
    LaunchedEffect(id, text) {
        if (text != initial) {
            delay(400)
            onSave(text)
        }
    }
    BasicTextField(
        text, { text = it.replace("\n", "").take(16) },
        Modifier.padding(top = 4.dp).fillMaxWidth().height(40.dp).clip(RoundedCornerShape(12.dp)).background(c.surface)
            .border(1.dp, c.line, RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 6.dp),
        textStyle = TextStyle(fontFamily = FolioFonts.Hand, fontWeight = FontWeight.Medium, fontSize = 20.sp, color = c.ink).forField(),
        singleLine = true,
        cursorBrush = SolidColor(c.accent),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
    )
}

/** Yazı tipi kartları — her biri kendi yazı tipiyle. */
@Composable
private fun FontCards(modifier: Modifier) {
    val c = Folio.colors
    val actions = LocalAppActions.current
    val current = Folio.contentFont
    Row(modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ContentFont.entries.forEach { f ->
            val on = f == current
            Column(
                Modifier.width(108.dp).height(104.dp).clip(RoundedCornerShape(16.dp)).background(if (on) c.accent.tint(10) else c.bg)
                    .border(1.dp, if (on) c.accent else c.line, RoundedCornerShape(16.dp)).semantics { selected = on }
                    .pressable({ actions.setContentFont(f) }, 0.97f).padding(12.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Ağş", fontFamily = f.family, fontSize = (30 * f.scale).sp, lineHeight = (30 * f.scale).sp, fontWeight = if (f == ContentFont.Hand) FontWeight.Medium else FontWeight.Normal, color = if (on) c.accentInk else c.ink)
                Column {
                    Text(f.label, fontFamily = f.family, fontSize = (14 * f.scale).sp, fontWeight = FontWeight.Medium, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(f.desc, fontSize = 10.5.sp, fontFamily = FolioFonts.Sans, color = c.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun ThemeCard(mode: ThemeMode, p: FolioColors, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = Folio.colors
    Column(
        modifier.clip(RoundedCornerShape(16.dp)).background(if (on) c.accent.tint(5) else c.accent.tint(0))
            .border(1.dp, if (on) c.accent else c.accent.tint(0), RoundedCornerShape(16.dp)).semantics { selected = on }
            .pressable(onClick, 0.97f).padding(4.dp),
    ) {
        Row(Modifier.fillMaxWidth().height(72.dp).clip(RoundedCornerShape(12.dp)).background(p.bg).border(1.dp, p.line, RoundedCornerShape(12.dp)).padding(8.dp)) {
            Column(Modifier.weight(1f).height(56.dp).clip(RoundedCornerShape(8.dp)).background(p.surface).border(1.dp, p.line, RoundedCornerShape(8.dp)).padding(6.dp)) {
                Box(Modifier.size(32.dp, 6.dp).clip(CircleShape).background(p.ink))
                Box(Modifier.padding(top = 4.dp).size(20.dp, 4.dp).clip(CircleShape).background(p.ink.copy(alpha = 0.4f)))
                Box(Modifier.padding(top = 8.dp).size(20.dp).clip(CircleShape).background(p.accent).padding(3.dp).clip(CircleShape).background(p.surface))
            }
            Column(Modifier.padding(start = 6.dp).width(24.dp).height(56.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(p.surface).border(1.dp, p.line, RoundedCornerShape(6.dp)))
                Box(Modifier.height(12.dp).fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(p.rose))
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp).padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(mode.label, Modifier.weight(1f), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = FolioFonts.Sans, color = c.ink)
            if (on) Icon(Lucide.Check, size = 14.dp, strokeWidth = 3f, tint = c.accentInk)
        }
    }
}
