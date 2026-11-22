package com.okanm.folio.data

import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/** Güncel tarih/saat kaynağı — testlerde sabit saat verilebilsin diye soyutlandı. */
@Singleton
class TimeProvider @Inject constructor() {
    var clock: Clock = Clock.systemDefaultZone()

    val zone: ZoneId get() = clock.zone
    fun now(): Instant = clock.instant()
    fun today(): LocalDate = LocalDate.now(clock)
    fun dateTime(): LocalDateTime = LocalDateTime.now(clock)

    /** Gün başından beri geçen dakika. */
    fun nowMinutes(): Int = dateTime().let { it.hour * 60 + it.minute }

    fun startOf(day: LocalDate): Instant = day.atStartOfDay(zone).toInstant()
    fun at(day: LocalDate, minutes: Int): Instant =
        ZonedDateTime.of(day.atStartOfDay(), zone).plusMinutes(minutes.toLong()).toInstant()
}

fun newId(): String = UUID.randomUUID().toString()
