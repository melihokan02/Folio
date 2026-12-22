package com.okanm.folio.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.okanm.folio.ui.icons.Icon
import com.okanm.folio.ui.icons.Lucide
import com.okanm.folio.ui.icons.LucideIcon
import com.okanm.folio.ui.theme.Folio
import com.okanm.folio.ui.theme.tint

/** Alt sekmeler. */
enum class Tab(val label: String, val icon: LucideIcon) {
    Today("Bugün", Lucide.Sun),
    Agenda("Ajanda", Lucide.CalendarDays),
    Notebooks("Defterler", Lucide.BookOpen),
    Focus("Odak", Lucide.Timer),
    Import("İçe Aktar", Lucide.FileUp),
}

/** Yarı saydam, ince üst çizgili alt gezinme; etkin sekmede yumuşak terrakota hap. */
@Composable
fun BottomNav(active: Tab, onChange: (Tab) -> Unit, modifier: Modifier = Modifier) {
    val c = Folio.colors
    Row(
        modifier
            .fillMaxWidth()
            .background(c.surface.copy(alpha = 0.94f))
            .drawBehind { drawRect(c.line, Offset.Zero, androidx.compose.ui.geometry.Size(size.width, 1.dp.toPx())) }
            .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        Tab.entries.forEach { tab ->
            val on = tab == active
            val pill by animateColorAsState(if (on) c.accent.tint(12) else c.accent.tint(0), tween(300), label = "pill")
            val iconTint by animateColorAsState(if (on) c.accentInk else c.muted, tween(300), label = "icon")
            // Seçilen sekmenin hapı ortadan iki yana açılır; simge yaylanarak oturur.
            val pillW by androidx.compose.animation.core.animateDpAsState(
                if (on) 44.dp else 18.dp,
                androidx.compose.animation.core.spring(dampingRatio = 0.6f, stiffness = 420f),
                label = "pillW",
            )
            val bounce = remember { androidx.compose.animation.core.Animatable(1f) }
            var seen by remember { androidx.compose.runtime.mutableStateOf(false) }
            androidx.compose.runtime.LaunchedEffect(on) {
                if (on && seen) {
                    bounce.snapTo(0.78f)
                    bounce.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = 0.38f, stiffness = 520f))
                }
                seen = true
            }
            Column(
                Modifier
                    .weight(1f)
                    .height(56.dp)
                    .semantics { selected = on }
                    .clickable(remember { MutableInteractionSource() }, null, role = Role.Tab) { onChange(tab) },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
            ) {
                Box(Modifier.size(44.dp, 28.dp), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(pillW, 28.dp).clip(CircleShape).background(pill))
                    Icon(
                        tab.icon, size = 21.dp, strokeWidth = 1.75f, tint = iconTint,
                        modifier = Modifier.graphicsLayer {
                            scaleX = bounce.value
                            scaleY = bounce.value
                            rotationZ = (1f - bounce.value) * -40f
                        },
                    )
                }
                Text(
                    tab.label,
                    fontSize = 10.5.sp,
                    letterSpacing = 0.01.em,
                    fontFamily = Folio.type.body.fontFamily,
                    fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (on) c.ink else c.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
