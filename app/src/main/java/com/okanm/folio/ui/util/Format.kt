package com.okanm.folio.ui.util

import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.IsoFields
import java.util.Locale

/** Türkçe biçimlendirme yardımcıları. */
val TR: Locale = Locale.forLanguageTag("tr")

fun String.upperTr(): String = uppercase(TR)
fun String.capitalizeTr(): String = replaceFirstChar { it.titlecase(TR) }

fun firstName(name: String): String = name.trim().split(Regex("\\s+")).firstOrNull().orEmpty()

/** 810 → "13:30" */
fun hhmm(minutes: Int): String = "%02d:%02d".format(minutes / 60, minutes % 60)

fun greeting(now: LocalTime = LocalTime.now()): String = when {
    now.hour < 12 -> "Günaydın"
    now.hour < 18 -> "İyi günler"
    else -> "İyi akşamlar"
}

fun dayName(d: LocalDate): String = d.dayOfWeek.getDisplayName(TextStyle.FULL, TR).capitalizeTr()
fun dayShort(d: LocalDate): String = d.dayOfWeek.getDisplayName(TextStyle.SHORT, TR).capitalizeTr()
fun monthName(d: LocalDate): String = d.month.getDisplayName(TextStyle.FULL_STANDALONE, TR).capitalizeTr()

fun isoWeek(d: LocalDate): Int = d.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)

/** "Pazar, 22 Kasım" */
fun dayHeadline(d: LocalDate): String = "${dayName(d)}, ${d.dayOfMonth} ${monthName(d)}"

/** "2026 · 47. hafta" */
fun yearWeek(d: LocalDate): String = "${d.year} · ${isoWeek(d)}. hafta"

/** "Kasım 2026 · 47. hafta" */
fun monthWeek(d: LocalDate): String = "${monthName(d)} ${d.year} · ${isoWeek(d)}. hafta"

private val NoteDate = DateTimeFormatter.ofPattern("dd.MM.yyyy · HH:mm", TR)
fun noteStamp(dt: java.time.LocalDateTime): String = dt.format(NoteDate)
