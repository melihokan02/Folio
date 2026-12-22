package com.okanm.folio.ui.screens.today

import android.Manifest
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.okanm.folio.ui.components.awaitOpen
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.okanm.folio.ui.components.Eyebrow
import com.okanm.folio.ui.components.FolioCard
import com.okanm.folio.ui.components.PrimaryButton
import com.okanm.folio.ui.components.pressable
import com.okanm.folio.ui.icons.Icon
import com.okanm.folio.ui.icons.Lucide
import com.okanm.folio.ui.icons.LucideIcon
import com.okanm.folio.ui.theme.Folio
import com.okanm.folio.ui.theme.FolioFonts
import com.okanm.folio.ui.theme.tint
import com.okanm.folio.weather.Sky
import com.okanm.folio.weather.WeatherData
import com.okanm.folio.weather.WeatherViewModel
import com.okanm.folio.weather.skyOf
import com.okanm.folio.weather.weatherText
import java.time.Instant
import java.time.ZoneId

/** Telefonda yüklü yaygın hava durumu uygulamaları (üreticiye göre). */
private val WeatherApps = listOf(
    "com.miui.weather2", "com.google.android.apps.weather", "com.sec.android.daemonapp", "com.coloros.weather2",
    "com.oplus.weather2", "com.huawei.android.totemweather", "com.vivo.weather", "com.oneplus.weather",
)

private fun phoneWeatherApp(context: Context): Intent? =
    WeatherApps.firstNotNullOfOrNull { context.packageManager.getLaunchIntentForPackage(it) }

private fun skyIcon(code: Int, day: Boolean): LucideIcon = when (skyOf(code)) {
    Sky.Clear -> if (day) Lucide.Sun else Lucide.Moon
    Sky.PartlyCloudy -> if (day) Lucide.CloudSun else Lucide.CloudMoon
    Sky.Cloudy -> Lucide.Cloud
    Sky.Fog -> Lucide.CloudFog
    Sky.Drizzle -> Lucide.CloudDrizzle
    Sky.Rain -> Lucide.CloudRain
    Sky.Snow -> Lucide.CloudSnow
    Sky.Storm -> Lucide.CloudLightning
}

@Composable
private fun skyColor(code: Int, day: Boolean): Color {
    val c = Folio.colors
    return when (skyOf(code)) {
        Sky.Clear, Sky.PartlyCloudy -> if (day) c.ochre else c.accent
        Sky.Rain, Sky.Drizzle -> c.accent
        Sky.Storm -> c.rose
        Sky.Snow, Sky.Fog, Sky.Cloudy -> c.slate
    }
}

@Composable
fun WeatherWidget(modifier: Modifier = Modifier) {
    val vm: WeatherViewModel = hiltViewModel()
    val ui by vm.ui.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { vm.onPermission(it) }
    LaunchedEffect(ui.permission) { if (ui.permission) vm.onShown() }

    val data = ui.data
    FolioCard(modifier) {
        when {
            !ui.permission && data == null -> PermissionPrompt { ask.launch(Manifest.permission.ACCESS_COARSE_LOCATION) }
            data == null -> EmptyState(ui.loading, ui.error, vm::refresh)
            else -> WeatherBody(
                data, ui.loading, ui.error,
                onRefresh = { if (ui.permission) vm.refresh() else ask.launch(Manifest.permission.ACCESS_COARSE_LOCATION) },
                onOpen = phoneWeatherApp(context)?.let { i -> { context.startActivity(i) } },
            )
        }
    }
}

@Composable
private fun PermissionPrompt(onAllow: () -> Unit) {
    val c = Folio.colors
    Column(Modifier.padding(16.dp)) {
        Eyebrow("Hava")
        Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(CircleShape).background(c.ochre.tint(18)), contentAlignment = Alignment.Center) {
                Icon(Lucide.MapPin, size = 20.dp, tint = c.ochre)
            }
            Column(Modifier.padding(start = 12.dp).weight(1f)) {
                Text("Bulunduğun yerin havası", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, fontFamily = FolioFonts.Sans, color = c.ink)
                Text(
                    "Telefonun yaklaşık konumuyla canlı tahmin. Konum yalnızca hava servisine gider.",
                    fontSize = 12.sp, lineHeight = 16.sp, fontFamily = FolioFonts.Sans, color = c.muted,
                )
            }
        }
        PrimaryButton("Konumu kullan", onAllow, Modifier.padding(top = 14.dp).fillMaxWidth(), icon = Lucide.MapPin)
    }
}

@Composable
private fun EmptyState(loading: Boolean, error: String?, onRetry: () -> Unit) {
    val c = Folio.colors
    Column(Modifier.padding(16.dp)) {
        Eyebrow("Hava")
        Row(Modifier.padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            if (loading) Spinning(Lucide.LoaderCircle, 22.dp, 1100) else Icon(Lucide.CloudSun, size = 22.dp, tint = c.muted)
            Text(
                if (loading) "Konum alınıyor, hava yükleniyor…" else error ?: "Hava bilgisi yok",
                Modifier.padding(start = 10.dp).weight(1f), fontSize = 13.sp, fontFamily = FolioFonts.Sans, color = c.muted,
            )
            if (!loading) {
                Text("Tekrar dene", Modifier.clip(CircleShape).pressable(onRetry).padding(8.dp), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = c.accentInk)
            }
        }
    }
}

@Composable
private fun WeatherBody(d: WeatherData, loading: Boolean, error: String?, onRefresh: () -> Unit, onOpen: (() -> Unit)?) {
    val c = Folio.colors
    val tone = skyColor(d.code, d.isDay)
    Column(
        Modifier
            .drawBehind {
                drawRect(Brush.radialGradient(listOf(tone.copy(alpha = 0.16f), Color.Transparent), Offset(size.width * 0.12f, size.height * 0.25f), size.width * 0.7f))
            }
            .then(if (onOpen != null) Modifier.pressable(onOpen, 0.99f) else Modifier)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Eyebrow("Hava")
            Icon(Lucide.MapPin, Modifier.padding(start = 8.dp), size = 11.dp, tint = c.muted)
            Text(d.place, Modifier.padding(start = 3.dp).weight(1f), style = Folio.type.mono, color = c.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Box(Modifier.size(28.dp).clip(CircleShape).pressable(onRefresh), contentAlignment = Alignment.Center) {
                if (loading) Spinning(Lucide.RefreshCw, 14.dp, 1000) else Icon(Lucide.RefreshCw, size = 14.dp, tint = c.muted)
            }
        }

        Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            SkyGlyph(d.code, d.isDay, tone)
            AnimatedContent(
                d.temp, label = "temp",
                transitionSpec = { (slideInVertically { it / 2 } + fadeIn()) togetherWith (slideOutVertically { -it / 2 } + fadeOut()) },
            ) { t ->
                Text(
                    "$t°", Modifier.padding(start = 10.dp), fontFamily = FolioFonts.Serif, fontSize = 46.sp,
                    lineHeight = 46.sp, letterSpacing = (-0.02).em, color = c.ink,
                )
            }
            Column(Modifier.padding(start = 14.dp).weight(1f)) {
                Text(weatherText(d.code), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, fontFamily = FolioFonts.Sans, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("Y ${d.hi}°  ·  D ${d.lo}°", Modifier.padding(top = 2.dp), fontFamily = FolioFonts.Mono, fontSize = 11.sp, color = c.muted)
                Text("Hissedilen ${d.feels}°", fontFamily = FolioFonts.Mono, fontSize = 11.sp, color = c.muted)
            }
        }

        Row(Modifier.padding(top = 12.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Stat(Lucide.Droplet, "%${d.humidity}", "nem", Modifier.weight(1f))
            Stat(Lucide.Wind, "${d.wind} km/sa", "rüzgâr", Modifier.weight(1f))
            Stat(Lucide.CloudRain, "%${d.popToday}", "yağış", Modifier.weight(1f))
        }

        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            d.hours.forEach { h -> HourCell(h.hour, skyIcon(h.code, h.isDay), h.temp, h.pop, Modifier.weight(1f)) }
        }

        Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            val at = Instant.ofEpochMilli(d.updatedAt).atZone(ZoneId.systemDefault()).toLocalTime()
            Text(
                error?.let { "$it · son veri %02d:%02d".format(at.hour, at.minute) } ?: "güncellendi %02d:%02d · Open-Meteo".format(at.hour, at.minute),
                Modifier.weight(1f), fontFamily = FolioFonts.Mono, fontSize = 10.sp, color = if (error != null) c.roseInk else c.muted,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            if (onOpen != null) {
                Text("hava uygulamasında aç", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, fontFamily = FolioFonts.Sans, color = c.accentInk)
                Icon(Lucide.ArrowUpRight, Modifier.padding(start = 2.dp), size = 12.dp, tint = c.accentInk)
            }
        }
    }
}

/**
 * Yalnızca yükleme sürerken dönen simge. Dönme açısı çizim katmanında okunur (yeniden oluşturma yok)
 * ve bileşen ekrandan kalkınca sonsuz animasyon da durur.
 */
@Composable
private fun Spinning(icon: LucideIcon, size: androidx.compose.ui.unit.Dp, periodMs: Int) {
    val spin = rememberInfiniteTransition(label = "spin").animateFloat(0f, 360f, infiniteRepeatable(tween(periodMs, easing = LinearEasing)), label = "s")
    Icon(icon, Modifier.graphicsLayer { rotationZ = spin.value }, size = size, tint = Folio.colors.muted)
}

/**
 * Gökyüzüne göre canlanan büyük simge: güneş döner, bulut süzülüp durulur, yağmur titreyip durulur.
 * Hareket bileşen göründüğünde birkaç saniye sürer ve durur — sürekli çalışan bir animasyon ekranı
 * saniyede 120 kez yeniden çizdirip pili boşa harcardı.
 */
@Composable
private fun SkyGlyph(code: Int, day: Boolean, tone: Color) {
    val sky = skyOf(code)
    val reduce = com.okanm.folio.ui.components.rememberReduceMotion()
    val gate = com.okanm.folio.ui.components.LocalEntrance.current
    val p = androidx.compose.runtime.remember(code, day) { androidx.compose.animation.core.Animatable(if (reduce) 1f else 0f) }
    androidx.compose.runtime.LaunchedEffect(code, day) {
        if (p.value < 1f) {
            gate.awaitOpen()
            p.animateTo(1f, tween(if (sky == Sky.Storm || sky == Sky.Rain) 1600 else 5200, easing = LinearEasing))
        }
    }
    Box(
        Modifier
            .size(52.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(tone.tint(16)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            skyIcon(code, day),
            Modifier.graphicsLayer {
                val v = p.value
                val fade = 1f - v // hareket sona doğru sönümlenir
                when {
                    // Sekiz ışınlı güneş 90° dönünce başladığı görünüme oturur; yumuşak yavaşlayarak durur.
                    sky == Sky.Clear && day -> rotationZ = 90f * com.okanm.folio.ui.components.FolioEase.Out.transform(v)
                    sky == Sky.Storm || sky == Sky.Rain ->
                        translationX = kotlin.math.sin(v * 2f * kotlin.math.PI.toFloat() * 9f) * 1.2f * density * fade
                    else -> translationY = kotlin.math.sin(v * 2f * kotlin.math.PI.toFloat() * 2.5f) * 2.5f * density * fade
                }
            },
            size = 30.dp, strokeWidth = 1.7f, tint = tone,
        )
    }
}

@Composable
private fun Stat(icon: LucideIcon, value: String, label: String, modifier: Modifier) {
    val c = Folio.colors
    Row(
        modifier.clip(RoundedCornerShape(10.dp)).background(c.sunken).padding(horizontal = 8.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, size = 13.dp, tint = c.muted)
        Column(Modifier.padding(start = 6.dp)) {
            Text(value, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = FolioFonts.Sans, color = c.ink, maxLines = 1)
            Text(label, fontFamily = FolioFonts.Mono, fontSize = 9.sp, color = c.muted)
        }
    }
}

@Composable
private fun HourCell(hour: Int, icon: LucideIcon, temp: Int, pop: Int, modifier: Modifier) {
    val c = Folio.colors
    Column(
        modifier.clip(RoundedCornerShape(10.dp)).background(c.sunken).padding(vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text("%02d:00".format(hour), fontFamily = FolioFonts.Mono, fontSize = 9.sp, color = c.muted)
        Icon(icon, size = 16.dp, tint = c.ink)
        Text("$temp°", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = FolioFonts.Sans, color = c.ink)
        Text(if (pop > 0) "%$pop" else " ", fontFamily = FolioFonts.Mono, fontSize = 9.sp, color = c.accentInk)
    }
}
