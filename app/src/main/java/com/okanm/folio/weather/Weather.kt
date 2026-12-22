package com.okanm.folio.weather

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.double
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.Executors
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.math.roundToInt

/*
 * Gerçek hava durumu: telefonun yaklaşık konumu + Open-Meteo (anahtar gerektirmez).
 * Telefondaki hava uygulamasının verisini okumak Android'de mümkün değil; bunun yerine
 * aynı konum için canlı tahmin gösterilir ve karta dokununca telefonun kendi hava
 * uygulaması açılır.
 */

@Serializable
data class WeatherHour(val hour: Int, val code: Int, val temp: Int, val pop: Int, val isDay: Boolean)

@Serializable
data class WeatherData(
    val place: String,
    val temp: Int,
    val feels: Int,
    val code: Int,
    val isDay: Boolean,
    val humidity: Int,
    val wind: Int,
    val hi: Int,
    val lo: Int,
    val popToday: Int,
    val hours: List<WeatherHour>,
    val updatedAt: Long,
    val lat: Double,
    val lon: Double,
)

/** WMO hava kodu → Türkçe açıklama. */
fun weatherText(code: Int): String = when (code) {
    0 -> "Açık"
    1 -> "Çoğunlukla açık"
    2 -> "Parçalı bulutlu"
    3 -> "Kapalı"
    45, 48 -> "Sisli"
    51, 53, 55 -> "Çisenti"
    56, 57 -> "Dondurucu çisenti"
    61 -> "Hafif yağmur"
    63 -> "Yağmurlu"
    65 -> "Kuvvetli yağmur"
    66, 67 -> "Dondurucu yağmur"
    71 -> "Hafif kar"
    73 -> "Karlı"
    75 -> "Yoğun kar"
    77 -> "Kar taneleri"
    80 -> "Hafif sağanak"
    81 -> "Sağanak"
    82 -> "Şiddetli sağanak"
    85, 86 -> "Kar sağanağı"
    95 -> "Gök gürültülü fırtına"
    96, 99 -> "Dolu ile fırtına"
    else -> "—"
}

/** Kod grubu — simge ve renk seçimi için. */
enum class Sky { Clear, PartlyCloudy, Cloudy, Fog, Drizzle, Rain, Snow, Storm }

fun skyOf(code: Int): Sky = when (code) {
    0, 1 -> Sky.Clear
    2 -> Sky.PartlyCloudy
    3 -> Sky.Cloudy
    45, 48 -> Sky.Fog
    51, 53, 55, 56, 57 -> Sky.Drizzle
    61, 63, 65, 66, 67, 80, 81, 82 -> Sky.Rain
    71, 73, 75, 77, 85, 86 -> Sky.Snow
    95, 96, 99 -> Sky.Storm
    else -> Sky.Cloudy
}

/** Open-Meteo yanıtını [WeatherData]'ya çevirir (saf; birim testli). */
object WeatherParser {
    private val json = Json { ignoreUnknownKeys = true }

    fun parse(body: String, place: String?, lat: Double, lon: Double, now: Long): WeatherData {
        val root = json.parseToJsonElement(body).jsonObject
        val cur = root.getValue("current").jsonObject
        val hourly = root.getValue("hourly").jsonObject
        val daily = root.getValue("daily").jsonObject

        fun JsonObject.ints(k: String) = getValue(k).jsonArray.map { it.jsonPrimitive.double.roundToInt() }
        val times = hourly.getValue("time").jsonArray.map { it.jsonPrimitive.content }
        val temps = hourly.ints("temperature_2m")
        val codes = hourly.ints("weather_code")
        val pops = hourly["precipitation_probability"]?.jsonArray?.map { runCatching { it.jsonPrimitive.int }.getOrDefault(0) }
            ?: List(times.size) { 0 }
        val days = hourly["is_day"]?.jsonArray?.map { it.jsonPrimitive.int == 1 } ?: List(times.size) { true }

        // Saatlik dizide "şimdi"nin konumu: current.time (yerel saat, "2026-12-22T12:15") ile aynı saat.
        val curTime = cur.getValue("time").jsonPrimitive.content
        val idx = times.indexOfFirst { it.take(13) == curTime.take(13) }.coerceAtLeast(0)
        val hours = listOf(1, 3, 6, 9).mapNotNull { off ->
            val i = idx + off
            if (i >= times.size) null else WeatherHour(times[i].substring(11, 13).toInt(), codes[i], temps[i], pops[i], days[i])
        }
        val tz = root["timezone"]?.jsonPrimitive?.content.orEmpty()
        return WeatherData(
            place = place ?: tz.substringAfterLast('/').replace('_', ' ').ifBlank { "Konumun" },
            temp = cur.getValue("temperature_2m").jsonPrimitive.double.roundToInt(),
            feels = cur.getValue("apparent_temperature").jsonPrimitive.double.roundToInt(),
            code = cur.getValue("weather_code").jsonPrimitive.int,
            isDay = cur["is_day"]?.jsonPrimitive?.int != 0,
            humidity = cur["relative_humidity_2m"]?.jsonPrimitive?.double?.roundToInt() ?: 0,
            wind = cur["wind_speed_10m"]?.jsonPrimitive?.double?.roundToInt() ?: 0,
            hi = daily.ints("temperature_2m_max").first(),
            lo = daily.ints("temperature_2m_min").first(),
            popToday = daily["precipitation_probability_max"]?.jsonArray?.firstOrNull()
                ?.let { runCatching { it.jsonPrimitive.int }.getOrNull() } ?: 0,
            hours = hours,
            updatedAt = now,
            lat = lat, lon = lon,
        )
    }
}

class WeatherException(message: String) : Exception(message)

@Singleton
class WeatherRepository @Inject constructor(@ApplicationContext private val context: Context) {
    private val prefs = context.getSharedPreferences("folio_weather", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    fun hasPermission() = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

    fun cached(): WeatherData? = prefs.getString(K_DATA, null)?.let { runCatching { json.decodeFromString<WeatherData>(it) }.getOrNull() }

    suspend fun refresh(): WeatherData = withContext(Dispatchers.IO) {
        if (!hasPermission()) throw WeatherException("Konum izni yok")
        val loc = location() ?: cached()?.let { Location("cache").apply { latitude = it.lat; longitude = it.lon } }
            ?: throw WeatherException("Konum bulunamadı · konum servisini aç")
        val place = placeName(loc.latitude, loc.longitude)
        val url = URL(
            "https://api.open-meteo.com/v1/forecast?latitude=%.3f&longitude=%.3f".format(Locale.US, loc.latitude, loc.longitude) +
                "&current=temperature_2m,apparent_temperature,weather_code,is_day,relative_humidity_2m,wind_speed_10m" +
                "&hourly=temperature_2m,weather_code,precipitation_probability,is_day" +
                "&daily=temperature_2m_max,temperature_2m_min,precipitation_probability_max" +
                "&timezone=auto&forecast_days=2",
        )
        val body = (url.openConnection() as HttpURLConnection).run {
            connectTimeout = 8000
            readTimeout = 8000
            try {
                if (responseCode !in 200..299) throw WeatherException("Hava servisi yanıt vermedi")
                inputStream.bufferedReader().use { it.readText() }
            } catch (e: java.io.IOException) {
                throw WeatherException("İnternet bağlantısı yok")
            } finally {
                disconnect()
            }
        }
        WeatherParser.parse(body, place, loc.latitude, loc.longitude, System.currentTimeMillis()).also {
            prefs.edit().putString(K_DATA, json.encodeToString(WeatherData.serializer(), it)).apply()
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun location(): Location? {
        val lm = context.getSystemService(LocationManager::class.java) ?: return null
        val providers = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.FUSED_PROVIDER, LocationManager.GPS_PROVIDER, LocationManager.PASSIVE_PROVIDER)
            .filter { runCatching { lm.isProviderEnabled(it) || it == LocationManager.PASSIVE_PROVIDER }.getOrDefault(false) }
        val last = providers.mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }.maxByOrNull { it.time }
        if (last != null && System.currentTimeMillis() - last.time < 30 * 60_000L) return last
        // Taze konum iste (Android 11+); gelmezse eskisine razı ol.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val provider = providers.firstOrNull { it != LocationManager.PASSIVE_PROVIDER } ?: return last
            val fresh = withTimeoutOrNull(8000) {
                suspendCancellableCoroutine<Location?> { cont ->
                    val signal = android.os.CancellationSignal()
                    cont.invokeOnCancellation { signal.cancel() }
                    runCatching {
                        lm.getCurrentLocation(provider, signal, Executors.newSingleThreadExecutor()) { cont.resume(it) }
                    }.onFailure { cont.resume(null) }
                }
            }
            return fresh ?: last
        }
        return last
    }

    /** Şehir / ilçe adı (cihazın kendi coğrafi kodlayıcısı). */
    private suspend fun placeName(lat: Double, lon: Double): String? {
        if (!Geocoder.isPresent()) return null
        val g = Geocoder(context, Locale.forLanguageTag("tr-TR"))
        val addr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            withTimeoutOrNull(5000) {
                suspendCancellableCoroutine { cont ->
                    g.getFromLocation(lat, lon, 1, object : Geocoder.GeocodeListener {
                        override fun onGeocode(list: MutableList<android.location.Address>) = cont.resume(list.firstOrNull())
                        override fun onError(errorMessage: String?) = cont.resume(null)
                    })
                }
            }
        } else {
            @Suppress("DEPRECATION")
            runCatching { g.getFromLocation(lat, lon, 1)?.firstOrNull() }.getOrNull()
        }
        return addr?.let { it.subAdminArea ?: it.locality ?: it.adminArea }
    }

    companion object {
        private const val K_DATA = "data"
    }
}
