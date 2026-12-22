package com.okanm.folio.ui.screens.login

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.runtime.LaunchedEffect
import com.okanm.folio.ui.components.rememberReduceMotion
import com.okanm.folio.ui.components.rise
import com.okanm.folio.ui.components.awaitOpen
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.okanm.folio.domain.model.CoverVariant
import com.okanm.folio.domain.model.Profile
import com.okanm.folio.ui.components.Avatar
import com.okanm.folio.ui.components.ChoiceChip
import com.okanm.folio.ui.components.FieldLabel
import com.okanm.folio.ui.components.FolioTextField
import com.okanm.folio.ui.components.Logo
import com.okanm.folio.ui.components.NotebookCover
import com.okanm.folio.ui.components.OutlineButton
import com.okanm.folio.ui.components.PrimaryButton
import com.okanm.folio.ui.components.ThemeToggle
import com.okanm.folio.ui.components.pressable
import com.okanm.folio.ui.icons.Icon
import com.okanm.folio.ui.icons.Lucide
import com.okanm.folio.ui.theme.Folio
import com.okanm.folio.ui.theme.FolioFonts
import com.okanm.folio.ui.theme.paper
import com.okanm.folio.ui.theme.tint

private val Grades = listOf("Hazırlık", "1. sınıf", "2. sınıf", "3. sınıf", "4. sınıf", "Yüksek lisans")
private val Goals = listOf(60, 90, 120, 180)

/** Profil renkleri — yeni paletle uyumlu (ultramarin, deniz yeşili, lavanta, gül, safran). */
val ProfileColors = listOf(0xFF4C52D9, 0xFF1E8C72, 0xFF8B67D6, 0xFFE0567C, 0xFFE3A32A)

/**
 * Giriş / profil düzenleme ekranı.
 * [initial] doluysa "Profilini düzenle" kipindedir ve Vazgeç düğmesi görünür.
 */
@Composable
fun LoginScreen(
    initial: Profile?,
    onSave: (Profile, Boolean) -> Unit,
    onCancel: (() -> Unit)? = null,
    accounts: List<com.okanm.folio.data.account.Account> = emptyList(),
    offerSamples: Boolean = false,
    onPick: (String) -> Unit = {},
    onRemove: (com.okanm.folio.data.account.Account) -> Unit = {},
) {
    val c = Folio.colors
    var name by rememberSaveable { mutableStateOf(initial?.name ?: "") }
    var age by rememberSaveable { mutableStateOf(initial?.age?.toString() ?: "") }
    var school by rememberSaveable { mutableStateOf(initial?.school ?: "") }
    var department by rememberSaveable { mutableStateOf(initial?.department ?: "") }
    var grade by rememberSaveable { mutableStateOf(initial?.grade ?: "2. sınıf") }
    var goal by rememberSaveable { mutableIntStateOf(initial?.goal ?: 120) }
    var color by rememberSaveable { mutableLongStateOf(initial?.color ?: ProfileColors[0]) }
    var touched by rememberSaveable { mutableStateOf(false) }
    // Cihazdaki ilk hesap örnek içerikle başlar; sonrakiler boş başlar (istenirse açılır).
    var withSamples by rememberSaveable { mutableStateOf(accounts.isEmpty()) }
    // Kayıtlı hesap varsa önce liste gösterilir; "Yeni hesap" formu açar.
    var creating by rememberSaveable { mutableStateOf(accounts.isEmpty()) }
    var removing by remember { mutableStateOf<com.okanm.folio.data.account.Account?>(null) }
    val focus = LocalFocusManager.current

    val ageNum = age.toIntOrNull()
    val nameOk = name.trim().length >= 2
    val ageOk = ageNum != null && ageNum in 10..99

    val submit = {
        if (!nameOk || !ageOk) {
            touched = true
        } else {
            focus.clearFocus()
            onSave(
                Profile(
                    name = name.trim().replace(Regex("\\s+"), " "),
                    age = ageNum!!,
                    school = school.trim(),
                    department = department.trim(),
                    grade = grade,
                    goal = goal,
                    color = color,
                ),
                withSamples,
            )
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(c.bg)) {
        val tall = maxHeight >= 720.dp
        // Marka alanı logoyu kesmeyecek kadar yer korur; form kalanı kullanır ve kayar.
        val brandMin = 252.dp
        val formMax = maxHeight - brandMin
        Column(Modifier.fillMaxSize()) {
            /* ---------- Marka alanı ---------- */
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = brandMin)
                    .fillMaxWidth()
                    .paper(com.okanm.folio.domain.model.Paper.Dotted, c)
                    .windowInsetsPadding(WindowInsets.statusBars),
                contentAlignment = Alignment.Center,
            ) {
                if (tall) Decorations()
                Logo(Modifier.padding(top = 8.dp, bottom = 24.dp).rise(0, distance = 30).floating(5f, 4200))
                Row(
                    Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (onCancel != null) OutlineButton("Vazgeç", onCancel, Modifier.height(40.dp).background(c.surface, CircleShape))
                    Spacer(Modifier.weight(1f))
                    ThemeToggle()
                }
            }

            /* ---------- Form ---------- */
            val sheet = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
            Column(
                Modifier
                    .heightIn(max = formMax)
                    .fillMaxWidth()
                    .rise(2, distance = 120)
                    .dropShadow(sheet, Shadow(40.dp, c.sh3, offset = DpOffset(0.dp, (-16).dp), spread = (-16).dp))
                    .clip(sheet)
                    .background(c.surface)
                    .drawBehind { drawRect(c.line, size = androidx.compose.ui.geometry.Size(size.width, 1.dp.toPx())) }
                    .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(top = 24.dp, bottom = 8.dp),
            ) {
                Column(Modifier.align(Alignment.CenterHorizontally).widthIn(max = 440.dp)) {
                    if (initial == null && accounts.isNotEmpty() && !creating) {
                        AccountPicker(accounts, onPick, { removing = it }, onNew = { creating = true })
                        return@Column
                    }
                    if (initial == null && accounts.isNotEmpty()) {
                        Row(
                            Modifier.padding(bottom = 12.dp).clip(CircleShape).pressable({ creating = false }, 0.97f).padding(vertical = 4.dp, horizontal = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Lucide.ChevronLeft, size = 14.dp, tint = c.accentInk)
                            Text(" Kayıtlı hesaplar", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = FolioFonts.Sans, color = c.accentInk)
                        }
                    }
                    Text(
                        when {
                            initial != null -> "Profilini düzenle"
                            accounts.isNotEmpty() -> "Yeni hesap"
                            else -> "Oturumunu başlat"
                        },
                        fontFamily = FolioFonts.Serif, fontWeight = FontWeight.Medium,
                        fontSize = 22.sp, lineHeight = 28.sp, color = c.ink,
                    )
                    Text(
                        "Planlayıcını sana göre ayarlamak için birkaç bilgi yeterli.",
                        Modifier.padding(top = 4.dp),
                        fontSize = 14.sp, lineHeight = 20.sp, fontFamily = FolioFonts.Sans, color = c.muted,
                    )

                    Row(Modifier.padding(top = 20.dp), verticalAlignment = Alignment.Bottom) {
                        Avatar(name.ifBlank { "?" }, Color(color), size = 48.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            FieldLabel("Ad Soyad")
                            FolioTextField(
                                name, { name = it.take(40) },
                                placeholder = "Elif Yılmaz",
                                error = touched && !nameOk,
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                                keyboardActions = KeyboardActions(onNext = { focus.moveFocus(FocusDirection.Next) }),
                            )
                        }
                    }

                    Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(Modifier.width(96.dp)) {
                            FieldLabel("Yaş")
                            FolioTextField(
                                age, { v -> age = v.filter(Char::isDigit).take(2) },
                                placeholder = "20", mono = true, center = true,
                                error = touched && !ageOk,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                                keyboardActions = KeyboardActions(onNext = { focus.moveFocus(FocusDirection.Next) }),
                            )
                        }
                        Column(Modifier.weight(1f)) {
                            FieldLabel("Okul / Üniversite")
                            FolioTextField(
                                school, { school = it.take(60) }, placeholder = "ODTÜ",
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                                keyboardActions = KeyboardActions(onNext = { focus.moveFocus(FocusDirection.Next) }),
                            )
                        }
                    }

                    Column(Modifier.padding(top = 16.dp)) {
                        FieldLabel("Bölüm")
                        FolioTextField(
                            department, { department = it.take(60) }, placeholder = "Kimya Mühendisliği",
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
                        )
                    }

                    Column(Modifier.padding(top = 20.dp)) {
                        FieldLabel("Sınıf")
                        Row(
                            Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Grades.forEach { g -> ChoiceChip(g, grade == g, { grade = g }) }
                        }
                    }

                    Column(Modifier.padding(top = 20.dp)) {
                        FieldLabel("Günlük odak hedefi")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Goals.forEach { g -> GoalTile(g, goal == g, Modifier.weight(1f)) { goal = g } }
                        }
                    }

                    Row(Modifier.padding(top = 20.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Profil rengi", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = FolioFonts.Sans, color = c.muted)
                        Spacer(Modifier.weight(1f))
                        ProfileColors.forEach { col -> ColorDot(Color(col), color == col) { color = col } }
                    }

                    AnimatedVisibility(
                        touched && (!nameOk || !ageOk),
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically(),
                    ) {
                        Text(
                            if (!nameOk) "Lütfen adını yaz (en az 2 harf)." else "Yaş 10 ile 99 arasında olmalı.",
                            Modifier
                                .padding(top = 16.dp)
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(c.rose.tint(10))
                                .border(1.dp, c.rose.tint(25), RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            fontSize = 13.sp, fontWeight = FontWeight.Medium, fontFamily = FolioFonts.Sans, color = c.roseInk,
                        )
                    }

                    if (initial == null && offerSamples) {
                        Row(
                            Modifier.padding(top = 20.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(c.sunken.copy(alpha = 0.6f))
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("Örnek içerikle başla", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFamily = FolioFonts.Sans, color = c.ink)
                                Text(
                                    "Uygulamayı tanımak için örnek defter ve görevler. Sonra silebilirsin.",
                                    fontSize = 12.sp, lineHeight = 16.sp, fontFamily = FolioFonts.Sans, color = c.muted,
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            com.okanm.folio.ui.components.FolioSwitch(withSamples, { withSamples = it }, "Örnek içerikle başla")
                        }
                    }

                    PrimaryButton(
                        if (initial != null) "Kaydet" else if (accounts.isNotEmpty()) "Hesabı oluştur" else "Başla",
                        submit,
                        Modifier.padding(top = 24.dp),
                        icon = Lucide.ArrowRight,
                    )
                    Row(
                        Modifier.padding(top = 12.dp, bottom = 8.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Lucide.Lock, size = 12.dp, tint = c.muted)
                        Text(
                            "  Bilgilerin yalnızca bu cihazda saklanır.",
                            fontSize = 12.sp, fontFamily = FolioFonts.Sans, color = c.muted,
                        )
                    }
                }
            }
        }
    }
    removing?.let { acc ->
        com.okanm.folio.ui.components.ConfirmDialog(
            title = "Hesap kaldırılsın mı?",
            text = "${acc.profile?.name ?: "Bu hesap"} ve tüm defterleri, görevleri, eskizleri bu cihazdan silinir. Geri alınamaz.",
            confirm = "Kaldır",
            onConfirm = { onRemove(acc) },
            onDismiss = { removing = null },
        )
    }
}

/** Kayıtlı hesaplar: dokunarak aç, çöp kutusuyla kaldır. */
@Composable
private fun AccountPicker(
    accounts: List<com.okanm.folio.data.account.Account>,
    onPick: (String) -> Unit,
    onRemove: (com.okanm.folio.data.account.Account) -> Unit,
    onNew: () -> Unit,
) {
    val c = Folio.colors
    Text("Tekrar hoş geldin", fontFamily = FolioFonts.Serif, fontWeight = FontWeight.Medium, fontSize = 22.sp, lineHeight = 28.sp, color = c.ink)
    Text(
        "Hesabını seç. Her hesabın defterleri ve planları ayrı tutulur.",
        Modifier.padding(top = 4.dp), fontSize = 14.sp, lineHeight = 20.sp, fontFamily = FolioFonts.Sans, color = c.muted,
    )
    val shape = RoundedCornerShape(18.dp)
    Column(Modifier.padding(top = 18.dp).fillMaxWidth().clip(shape).border(1.dp, c.line, shape)) {
        accounts.forEachIndexed { i, acc ->
            val p = acc.profile ?: return@forEachIndexed
            if (i > 0) com.okanm.folio.ui.components.Hairline()
            Row(
                Modifier.fillMaxWidth().pressable({ onPick(acc.id) }, 0.98f).padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Avatar(p.name, Color(p.color), size = 44.dp)
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(p.name, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, fontFamily = FolioFonts.Sans, color = c.ink, maxLines = 1)
                    Text(
                        listOf(p.school, p.grade).filter { it.isNotBlank() }.joinToString(" · ").ifEmpty { "${p.age} yaş" },
                        fontSize = 12.sp, fontFamily = FolioFonts.Sans, color = c.muted, maxLines = 1,
                    )
                }
                Box(
                    Modifier.size(40.dp).clip(CircleShape).pressable({ onRemove(acc) }, 0.9f)
                        .semantics { contentDescription = "${p.name} hesabını kaldır" },
                    contentAlignment = Alignment.Center,
                ) { Icon(Lucide.Trash2, size = 16.dp, tint = c.muted) }
                Icon(Lucide.ChevronRight, size = 18.dp, tint = c.muted)
            }
        }
    }
    OutlineButton("Yeni hesap oluştur", onNew, Modifier.padding(top = 16.dp).fillMaxWidth(), icon = Lucide.Plus)
    Row(
        Modifier.padding(top = 12.dp, bottom = 8.dp).fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Lucide.Lock, size = 12.dp, tint = c.muted)
        Text("  Bilgilerin yalnızca bu cihazda saklanır.", fontSize = 12.sp, fontFamily = FolioFonts.Sans, color = c.muted)
    }
}

@Composable
private fun GoalTile(mins: Int, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = Folio.colors
    val shape = RoundedCornerShape(14.dp)
    val bg by animateColorAsState(if (on) c.accent.tint(10) else c.accent.tint(0), tween(150), label = "goal")
    Column(
        modifier
            .height(56.dp)
            .clip(shape)
            .background(bg)
            .border(1.dp, if (on) c.accent else c.line, shape)
            .semantics { selected = on }
            .pressable(onClick, 0.96f),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        val ink = if (on) c.accentInk else c.muted
        Text("$mins", fontFamily = FolioFonts.Mono, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 20.sp, color = ink)
        Text("dakika", fontFamily = FolioFonts.Sans, fontWeight = FontWeight.SemiBold, fontSize = 10.sp, color = ink)
    }
}

@Composable
private fun ColorDot(color: Color, on: Boolean, onClick: () -> Unit) {
    val surface = Folio.colors.surface
    Box(
        Modifier
            .size(36.dp)
            .semantics {
                selected = on
                contentDescription = "Profil rengi"
            }
            .pressable(onClick, 0.9f),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(24.dp)
                .drawBehind {
                    if (on) {
                        drawCircle(color, radius = size.minDimension / 2 + 4.dp.toPx())
                        drawCircle(surface, radius = size.minDimension / 2 + 2.dp.toPx())
                    }
                    drawCircle(color)
                },
        )
    }
}

/** Marka alanındaki dağınık kırtasiye süsleri (kısa ekranlarda gizlenir): uçarak gelir, havada salınır. */
@Composable
private fun Decorations() {
    val c = Folio.colors
    Box(Modifier.fillMaxSize()) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            NotebookCover(
                CoverVariant.Linen,
                Modifier.offset(maxWidth * 0.07f, maxHeight * 0.30f).width(60.dp)
                    .flyIn(-1f, 120).floating(6f, 3800, tilt = -12f),
                compact = true,
            )
            NotebookCover(
                CoverVariant.Indigo,
                Modifier.align(Alignment.TopEnd).offset(-(maxWidth * 0.08f), maxHeight * 0.24f).width(52.dp)
                    .flyIn(1f, 220).floating(7f, 4600, tilt = 14f, phase = 0.4f),
                compact = true,
            )
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .offset(-(maxWidth * 0.06f), -(maxHeight * 0.06f))
                    .flyIn(1f, 340)
                    .floating(5f, 3300, tilt = 12f, phase = 0.7f, swing = 8f)
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(c.rose)
                    .border(2.dp, Color(0xFFFFFEFC), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Lucide.Star, size = 16.dp, strokeWidth = 0f, tint = Color(0xFFFFFEFC), filled = true)
            }
            Box(
                Modifier
                    .align(Alignment.BottomStart)
                    .offset(maxWidth * 0.07f, -(maxHeight * 0.07f))
                    .flyIn(-1f, 420)
                    .floating(4f, 5000, tilt = -6f, phase = 0.2f)
                    .size(56.dp, 12.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(c.ochre.tint(45)),
            )
        }
    }
}

/**
 * Sürekli, belli belirsiz süzülme: [amp] dp yukarı-aşağı, [tilt] çevresinde [swing] derece salınım.
 * Her süs farklı süre ve evreyle döner ki hareket mekanik görünmesin.
 */
private fun Modifier.floating(amp: Float, periodMs: Int, tilt: Float = 0f, phase: Float = 0f, swing: Float = 2.5f): Modifier = composed {
    if (rememberReduceMotion()) return@composed this.rotate(tilt)
    val inf = rememberInfiniteTransition(label = "float")
    val p by inf.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(periodMs, easing = LinearEasing)),
        label = "p",
    )
    val density = LocalDensity.current.density
    graphicsLayer {
        val a = (p + phase) * 2f * PI.toFloat()
        translationY = sin(a) * amp * density
        rotationZ = tilt + cos(a) * swing * (if (tilt == 0f) 0.4f else 1f)
    }
}

/** Kenardan dönerek uçup yerine konma ([side] −1 sol, +1 sağ). */
private fun Modifier.flyIn(side: Float, delayMs: Int): Modifier = composed {
    val reduce = rememberReduceMotion()
    val gate = com.okanm.folio.ui.components.LocalEntrance.current
    val a = remember { Animatable(if (reduce) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (a.value < 1f) {
            gate.awaitOpen()
            delay(delayMs.toLong())
            a.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = 90f))
        }
    }
    graphicsLayer {
        val v = a.value
        alpha = v.coerceIn(0f, 1f)
        translationX = (1f - v) * side * 140f * density
        rotationZ = (1f - v) * side * 50f
        scaleX = 0.7f + 0.3f * v
        scaleY = 0.7f + 0.3f * v
    }
}
