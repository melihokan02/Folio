package com.okanm.folio.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.okanm.folio.ui.icons.Icon
import com.okanm.folio.ui.icons.LucideIcon
import com.okanm.folio.ui.theme.Folio
import com.okanm.folio.ui.theme.FolioFonts
import com.okanm.folio.ui.theme.forField

/** Form alanı etiketi (12sp, kalın, soluk). */
@Composable
fun FieldLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier.padding(bottom = 6.dp),
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        fontFamily = FolioFonts.Sans,
        color = Folio.colors.muted,
    )
}

/** 48dp yüksekliğinde, odakta vurgu çerçeveli metin alanı. */
@Composable
fun FolioTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    error: Boolean = false,
    mono: Boolean = false,
    center: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    singleLine: Boolean = true,
) {
    val c = Folio.colors
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val border by animateColorAsState(
        when {
            error -> c.rose
            focused -> c.accent
            else -> c.line
        },
        tween(150), label = "fieldBorder",
    )
    val shape = RoundedCornerShape(14.dp)
    val style = TextStyle(
        fontFamily = if (mono) FolioFonts.Mono else FolioFonts.Sans,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        color = c.ink,
        textAlign = if (center) TextAlign.Center else TextAlign.Start,
    )
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (focused && !error) {
                    Modifier.dropShadow(shape, Shadow(0.dp, c.accent.copy(alpha = 0.2f), spread = 2.dp))
                } else {
                    Modifier
                },
            )
            .height(48.dp)
            .clip(shape)
            .background(c.bg)
            .border(1.dp, border, shape),
        textStyle = style.forField(),
        singleLine = singleLine,
        cursorBrush = SolidColor(c.accent),
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        interactionSource = source,
        decorationBox = { inner ->
            Box(Modifier.padding(horizontal = 16.dp), contentAlignment = if (center) Alignment.Center else Alignment.CenterStart) {
                if (value.isEmpty()) {
                    Text(placeholder, style = style.copy(color = c.muted.copy(alpha = 0.7f)))
                }
                inner()
            }
        },
    )
}

/** Seçilebilir hap (sınıf, kategori…). */
@Composable
fun ChoiceChip(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = Folio.colors
    val bg by animateColorAsState(if (selected) c.accent.copy(alpha = 0.1f) else c.accent.copy(alpha = 0f), tween(150), label = "chipBg")
    Box(
        modifier
            .height(36.dp)
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, if (selected) c.accent else c.line, CircleShape)
            .semantics { this.selected = selected }
            .pressable(onClick, 0.96f, role = Role.RadioButton)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = FolioFonts.Sans,
            color = if (selected) c.accentInk else c.muted,
        )
    }
}

/** Tam genişlikte birincil düğme (52dp, hap). */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: LucideIcon? = null,
    enabled: Boolean = true,
) {
    val c = Folio.colors
    Row(
        modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(CircleShape)
            .background(if (enabled) c.accent else c.accent.copy(alpha = 0.4f))
            .pressable(onClick, 0.98f, enabled = enabled),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, fontSize = 16.sp, fontWeight = FontWeight.Bold, fontFamily = FolioFonts.Sans, color = c.onAccent)
        if (icon != null) {
            Box(Modifier.padding(start = 8.dp)) { Icon(icon, size = 18.dp, strokeWidth = 2.5f, tint = c.onAccent) }
        }
    }
}

/** Çerçeveli ikincil düğme (48dp). */
@Composable
fun OutlineButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: LucideIcon? = null,
    danger: Boolean = false,
) {
    val c = Folio.colors
    val ink = if (danger) c.roseInk else c.ink
    Row(
        modifier
            .height(48.dp)
            .clip(CircleShape)
            .border(1.dp, c.line, CircleShape)
            .pressable(onClick, 0.97f)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, size = 15.dp, tint = ink)
            Box(Modifier.padding(start = 8.dp))
        }
        Text(text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFamily = FolioFonts.Sans, color = ink)
    }
}
