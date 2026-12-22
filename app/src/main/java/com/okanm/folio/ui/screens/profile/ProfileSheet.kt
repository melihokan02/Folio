package com.okanm.folio.ui.screens.profile

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.okanm.folio.domain.model.Profile
import com.okanm.folio.ui.components.Avatar
import com.okanm.folio.ui.components.Eyebrow
import com.okanm.folio.ui.components.FolioIconButton
import com.okanm.folio.ui.components.FolioSheet
import com.okanm.folio.ui.components.Hairline
import com.okanm.folio.ui.components.OutlineButton
import com.okanm.folio.ui.components.pressable
import com.okanm.folio.ui.icons.Icon
import com.okanm.folio.ui.icons.Lucide
import com.okanm.folio.ui.icons.LucideIcon
import com.okanm.folio.ui.theme.Folio
import com.okanm.folio.ui.theme.FolioFonts
import kotlinx.coroutines.delay

@Composable
fun BoxScope.ProfileSheet(
    visible: Boolean,
    profile: Profile,
    sampleCount: Int,
    onClose: () -> Unit,
    onEdit: () -> Unit,
    onSignOut: () -> Unit,
    onClearSamples: () -> Unit,
    onRestoreSamples: () -> Unit,
    onShowcase: () -> Unit,
) {
    val c = Folio.colors
    FolioSheet(visible, onClose, "Profil") {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 20.dp)
                .padding(top = 12.dp, bottom = 16.dp),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                FolioIconButton(Lucide.X, "Kapat", onClose, size = 36.dp)
            }
            Column(Modifier.fillMaxWidth().offset(y = (-16).dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Avatar(profile.name, Color(profile.color), size = 72.dp)
                Text(
                    profile.name,
                    Modifier.padding(top = 12.dp),
                    fontFamily = FolioFonts.Serif, fontWeight = FontWeight.Medium,
                    fontSize = 22.sp, lineHeight = 28.sp, color = c.ink,
                )
                Text("${profile.age} yaş · ${profile.grade}", fontSize = 14.sp, fontFamily = FolioFonts.Sans, color = c.muted)
            }

            val shape = RoundedCornerShape(16.dp)
            Column(Modifier.fillMaxWidth().border(1.dp, c.line, shape)) {
                InfoRow(
                    Lucide.GraduationCap, "Okul",
                    listOf(profile.school, profile.department).filter { it.isNotBlank() }.joinToString(" · ")
                        .ifEmpty { "Belirtilmedi" },
                )
                Hairline()
                InfoRow(Lucide.Target, "Günlük odak hedefi", "${profile.goal} dakika")
            }

            Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlineButton("Düzenle", onEdit, Modifier.weight(1f), icon = Lucide.Pencil)
                OutlineButton("Çıkış yap", onSignOut, Modifier.weight(1f), icon = Lucide.LogOut, danger = true)
            }

            Eyebrow("Veriler", Modifier.padding(top = 28.dp, bottom = 10.dp))
            Column(Modifier.fillMaxWidth().border(1.dp, c.line, shape)) {
                if (sampleCount > 0) {
                    ConfirmRow(
                        icon = Lucide.Trash2,
                        title = "Örnek verileri sil",
                        sub = "$sampleCount örnek kayıt · senin eklediklerin kalır",
                        confirmText = "Emin misin? Tekrar dokun",
                        onConfirm = onClearSamples,
                    )
                } else {
                    ActionRow(Lucide.RotateCcw, "Örnek verileri geri yükle", "Uygulamayı keşfetmek için", onRestoreSamples)
                }
                Hairline()
                val ctx = androidx.compose.ui.platform.LocalContext.current
                ActionRow(Lucide.Bell, "Bildirimler", "Kategori ve önceliğe göre ses, titreşim", onClick = {
                    ctx.startActivity(
                        android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, ctx.packageName),
                    )
                })
                Hairline()
                ActionRow(Lucide.Component, "Bileşen vitrini", "Tasarım sistemi · geliştirici", onShowcase)
            }
        }
    }
}

@Composable
private fun InfoRow(icon: LucideIcon, label: String, value: String) {
    val c = Folio.colors
    Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, size = 18.dp, tint = c.muted)
        Spacer(Modifier.width(12.dp))
        Column {
            Text(label, fontSize = 12.sp, fontFamily = FolioFonts.Sans, color = c.muted)
            Text(
                value, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, fontFamily = FolioFonts.Sans,
                color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ActionRow(icon: LucideIcon, title: String, sub: String, onClick: () -> Unit, danger: Boolean = false) {
    val c = Folio.colors
    Row(
        Modifier.fillMaxWidth().pressable(onClick, 0.99f).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, size = 18.dp, tint = if (danger) c.roseInk else c.muted)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, fontFamily = FolioFonts.Sans, color = if (danger) c.roseInk else c.ink)
            Text(sub, fontSize = 12.sp, fontFamily = FolioFonts.Sans, color = c.muted)
        }
        Icon(Lucide.ChevronRight, size = 16.dp, tint = c.muted)
    }
}

/** Geri alınamayan işlem: ilk dokunuş onay ister, 3 sn içinde ikinci dokunuş uygular. */
@Composable
private fun ConfirmRow(icon: LucideIcon, title: String, sub: String, confirmText: String, onConfirm: () -> Unit) {
    var armed by remember { mutableStateOf(false) }
    LaunchedEffect(armed) {
        if (armed) {
            delay(3000)
            armed = false
        }
    }
    Box {
        ActionRow(
            icon,
            if (armed) confirmText else title,
            sub,
            onClick = {
                if (armed) {
                    armed = false
                    onConfirm()
                } else {
                    armed = true
                }
            },
            danger = true,
        )
    }
}
