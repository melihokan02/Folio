package com.okanm.folio.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.okanm.folio.domain.model.Kind
import com.okanm.folio.domain.model.Priority
import com.okanm.folio.ui.icons.Icon
import com.okanm.folio.ui.icons.Lucide
import com.okanm.folio.ui.icons.LucideIcon
import com.okanm.folio.ui.theme.Folio
import com.okanm.folio.ui.theme.colors
import com.okanm.folio.ui.theme.floatShadow
import com.okanm.folio.ui.theme.softShadow
import com.okanm.folio.ui.theme.tint

/* ---------- Dokunma geri bildirimi ---------- */

/** Prototipteki `active:scale-95` davranışı: basılıyken hafifçe küçülür, dalga efekti yok. */
@Composable
fun Modifier.pressable(
    onClick: () -> Unit,
    pressedScale: Float = 0.95f,
    enabled: Boolean = true,
    role: Role = Role.Button,
): Modifier {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed) pressedScale else 1f, tween(120), label = "press")
    return this
        .scale(s)
        .clickable(source, indication = null, enabled = enabled, role = role, onClick = onClick)
}

/* ---------- Kart ---------- */

@Composable
fun FolioCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = Folio.colors
    Column(
        modifier
            .softShadow(Folio.shapes.card, c)
            .clip(Folio.shapes.card)
            .background(c.surface)
            .border(1.dp, c.line, Folio.shapes.card),
        content = content,
    )
}

/* ---------- Üst etiket ---------- */

@Composable
fun Eyebrow(text: String, modifier: Modifier = Modifier, color: Color = Folio.colors.muted) {
    Text(
        text.uppercase(java.util.Locale.forLanguageTag("tr")),
        modifier = modifier,
        style = Folio.type.eyebrow,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/* ---------- Yuvarlak ikon düğmesi ---------- */

@Composable
fun FolioIconButton(
    icon: LucideIcon,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    ghost: Boolean = false,
    tint: Color = Folio.colors.ink,
) {
    val c = Folio.colors
    Box(
        modifier
            .then(if (ghost) Modifier else Modifier.softShadow(CircleShape, c))
            .size(size)
            .clip(CircleShape)
            .then(if (ghost) Modifier else Modifier.background(c.surface).border(1.dp, c.line, CircleShape))
            .pressable(onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, size = if (size > 36.dp) 18.dp else 16.dp, tint = tint)
    }
}

/* ---------- İlerleme halkası ---------- */

@Composable
fun Ring(
    value: Float,
    size: Dp,
    stroke: Dp,
    modifier: Modifier = Modifier,
    color: Color = Folio.colors.accent,
    track: Color = Folio.colors.line,
    content: @Composable () -> Unit = {},
) {
    // İlk görünüşte sıfırdan dolar, sonra değer değiştikçe yumuşakça ilerler.
    val reduce = rememberReduceMotion()
    val gate = LocalEntrance.current
    val anim = androidx.compose.runtime.remember { androidx.compose.animation.core.Animatable(if (reduce) value.coerceIn(0.001f, 1f) else 0.001f) }
    androidx.compose.runtime.LaunchedEffect(value) {
        val first = anim.value <= 0.001f
        if (first) gate.awaitOpen()
        anim.animateTo(value.coerceIn(0.001f, 1f), tween(1100, delayMillis = if (first) 250 else 0, easing = FolioEase.Out))
    }
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val sw = stroke.toPx()
            val inset = sw / 2
            val arcSize = androidx.compose.ui.geometry.Size(this.size.width - sw, this.size.height - sw)
            drawArc(track, 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(sw))
            // Değer çizimde okunur: dolma animasyonu yalnızca yeniden çizer, yeniden oluşturmaz.
            drawArc(color, -90f, 360f * anim.value, false, Offset(inset, inset), arcSize, style = Stroke(sw, cap = StrokeCap.Round))
        }
        content()
    }
}

/** Sayının 0'dan (ya da önceki değerinden) hedefe sayarak gelmesi. */
@Composable
fun animatedInt(target: Int, durationMs: Int = 1100): Int {
    val reduce = rememberReduceMotion()
    val gate = LocalEntrance.current
    val a = androidx.compose.runtime.remember { androidx.compose.animation.core.Animatable(if (reduce) target.toFloat() else 0f) }
    androidx.compose.runtime.LaunchedEffect(target) {
        val first = a.value == 0f
        if (first) gate.awaitOpen()
        // 0 → 0 için animasyon (ve ona bağlı yeniden oluşturmalar) çalıştırılmaz.
        if (a.value != target.toFloat()) a.animateTo(target.toFloat(), tween(durationMs, delayMillis = if (first) 250 else 0, easing = FolioEase.Out))
    }
    return a.value.toInt()
}

/* ---------- Anahtar ---------- */

@Composable
fun FolioSwitch(on: Boolean, onChange: (Boolean) -> Unit, label: String, modifier: Modifier = Modifier) {
    val c = Folio.colors
    val bg by animateColorAsState(if (on) c.accent else c.ink.copy(alpha = 0.15f), tween(200), label = "sw")
    val x by animateDpAsState(if (on) 18.dp else 0.dp, tween(200), label = "swx")
    Box(
        modifier
            .size(46.dp, 28.dp)
            .clip(CircleShape)
            .background(bg)
            .clickable(role = Role.Switch, onClickLabel = label) { onChange(!on) }
            .semantics {
                contentDescription = label
                stateDescription = if (on) "Açık" else "Kapalı"
            },
    ) {
        Box(
            Modifier
                .offset(x = 3.dp + x, y = 3.dp)
                .size(22.dp)
                .softShadow(CircleShape, c)
                .clip(CircleShape)
                .background(Color(0xFFFCFBF8)),
        )
    }
}

/* ---------- Hap etiket ---------- */

/** %10 renk yıkaması, ince çerçeve, koyu mürekkep metin. */
@Composable
fun Pill(
    text: String,
    color: Color,
    ink: Color,
    modifier: Modifier = Modifier,
    dot: Boolean = false,
) {
    Row(
        modifier
            .clip(CircleShape)
            .background(color.tint(10))
            .border(1.dp, color.tint(24), CircleShape)
            .padding(horizontal = 8.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (dot) Box(Modifier.size(6.dp).clip(CircleShape).background(color))
        Text(text, color = ink, fontSize = 11.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold, fontFamily = Folio.type.body.fontFamily)
    }
}

@Composable
fun PriorityBadge(priority: Priority, modifier: Modifier = Modifier) {
    val p = priority.colors()
    Pill(priority.label, p.color, p.ink, modifier, dot = true)
}

/* ---------- Mürekkep onay kutusu ---------- */

private val InkEase = CubicBezierEasing(0.3f, 0.9f, 0.3f, 1.1f)

/** Analog onay kutusu: işaretlenince sol alttan mürekkeple dolar. */
@Composable
fun InkCheck(checked: Boolean, onToggle: () -> Unit, label: String, modifier: Modifier = Modifier) {
    val c = Folio.colors
    val fill by animateFloatAsState(if (checked) 1f else 0f, tween(300, easing = InkEase), label = "fill")
    val tick by animateFloatAsState(if (checked) 1f else 0f, tween(200, delayMillis = if (checked) 100 else 0), label = "tick")
    val border by animateColorAsState(if (checked) c.ink else c.ink.copy(alpha = 0.3f), tween(300), label = "b")
    val shape = RoundedCornerShape(6.dp)
    Box(
        modifier
            .size(22.dp)
            .clip(shape)
            .border(1.5.dp, border, shape)
            .pressable(onToggle, 0.9f, role = Role.Checkbox)
            .semantics {
                contentDescription = label
                stateDescription = if (checked) "Tamamlandı" else "Tamamlanmadı"
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = fill
                    scaleY = fill
                    transformOrigin = TransformOrigin(0f, 1f)
                }
                .background(c.ink),
        )
        Icon(
            Lucide.Check,
            size = 14.dp,
            strokeWidth = 2.75f,
            tint = c.bg,
            modifier = Modifier.alpha(tick).scale(0.5f + tick * 0.5f),
        )
    }
}

/* ---------- Görev satırı ---------- */

@Composable
fun TaskItem(
    title: String,
    done: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    time: String? = null,
    priority: Priority? = null,
    kind: Kind? = null,
) {
    val c = Folio.colors
    val a by animateFloatAsState(if (done) 0.45f else 1f, tween(500), label = "done")
    Row(modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.Top) {
        InkCheck(done, onToggle, title, Modifier.padding(top = 1.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f).alpha(a)) {
            Text(
                title,
                style = Folio.type.bodyStrong,
                color = c.ink,
                textDecoration = if (done) TextDecoration.LineThrough else null,
            )
            if (time != null || kind != null) {
                Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (time != null) {
                        Row(
                            Modifier
                                .border(1.dp, c.line, RoundedCornerShape(6.dp))
                                .padding(horizontal = 6.dp, vertical = 1.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Lucide.Clock, size = 11.dp, strokeWidth = 1.75f, tint = c.muted)
                            Text(time, style = Folio.type.mono, color = c.muted)
                        }
                        Spacer(Modifier.width(8.dp))
                    }
                    if (kind != null) {
                        val k = kind.colors()
                        Box(Modifier.size(6.dp).clip(CircleShape).background(k.color))
                        Spacer(Modifier.width(6.dp))
                        Text(kind.label, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = c.muted, fontFamily = Folio.type.body.fontFamily)
                    }
                }
            }
        }
        if (priority != null) {
            Spacer(Modifier.width(12.dp))
            PriorityBadge(priority)
        }
    }
}

/* ---------- Avatar ---------- */

fun initials(name: String): String =
    name.trim().split(Regex("\\s+")).take(2)
        .mapNotNull { it.firstOrNull()?.toString()?.uppercase(java.util.Locale.forLanguageTag("tr")) }
        .joinToString("").ifEmpty { "?" }

@Composable
fun Avatar(name: String, color: Color, modifier: Modifier = Modifier, size: Dp = 40.dp) {
    val c = Folio.colors
    Box(
        modifier
            .size(size)
            .drawBehind {
                drawCircle(c.surface, radius = this.size.minDimension / 2 + 2.dp.toPx())
                drawCircle(color)
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            initials(name),
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = (size.value * 0.38f).sp,
            fontFamily = Folio.type.body.fontFamily,
        )
    }
}

/* ---------- Hızlı ekle düğmesi ---------- */

@Composable
fun Fab(onClick: () -> Unit, modifier: Modifier = Modifier, label: String = "Hızlı ekle") {
    val c = Folio.colors
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier
            .floatShadow(shape, c)
            .size(56.dp)
            .clip(shape)
            .background(c.accent)
            .pressable(onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(Lucide.Plus, size = 24.dp, strokeWidth = 1.75f, tint = c.onAccent)
    }
}

/* ---------- Bölüm ayıracı ---------- */

@Composable
fun Hairline(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(1.dp).background(Folio.colors.line))
}

/** Döndürülmüş el yazısı satırı (prototipteki `-rotate-1 font-hand`). */
@Composable
fun HandNote(text: String, modifier: Modifier = Modifier, color: Color = Folio.colors.accentInk) {
    // El yazısı notlar ilk göründüklerinde (ve metin değiştiğinde) soldan sağa yazılır.
    val reduce = rememberReduceMotion()
    val gate = LocalEntrance.current
    val write = remember(text) { androidx.compose.animation.core.Animatable(if (reduce) 1f else 0f) }
    androidx.compose.runtime.LaunchedEffect(text) {
        if (write.value < 1f) {
            gate.awaitOpen()
            write.animateTo(1f, tween((300 + text.length * 18).coerceAtMost(900), easing = FolioEase.InOut))
        }
    }
    Text(text, modifier.graphicsLayer { rotationZ = -1f }.revealX { write.value }, style = Folio.type.hand, color = color)
}
