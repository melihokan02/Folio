package com.okanm.folio

import com.okanm.folio.domain.model.Kind
import com.okanm.folio.domain.model.Priority
import com.okanm.folio.reminders.ReminderPlan
import com.okanm.folio.weather.Sky
import com.okanm.folio.weather.WeatherParser
import com.okanm.folio.weather.skyOf
import com.okanm.folio.weather.weatherText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class RemindersWeatherTest {
    private val zone = ZoneId.of("Europe/Istanbul")
    private val day = LocalDate.of(2026, 12, 22)
    private fun at(min: Int) = day.atStartOfDay(zone).plusMinutes(min.toLong()).toInstant().toEpochMilli()

    private fun task(id: String, p: Priority?, start: Int, kind: Kind = Kind.Study) =
        ReminderPlan.Item(id, true, "Görev $id", kind, p, day, start, 30)

    @Test fun highPriorityGetsLeadAndOnTime() {
        val r = ReminderPlan.build(listOf(task("a", Priority.High, 14 * 60)), at(12 * 60), zone)
        assertEquals(listOf(15, 0), r.map { it.leadMin })
        assertEquals(at(14 * 60 - 15), r[0].at)
        assertEquals(at(14 * 60), r[1].at)
    }

    @Test fun mediumLowAndNoPriorityOnTimeOnly() {
        val r = ReminderPlan.build(
            listOf(task("m", Priority.Medium, 900), task("l", Priority.Low, 900), task("n", null, 900)),
            at(600), zone,
        )
        assertEquals(3, r.size)
        assertTrue(r.all { it.leadMin == 0 })
        assertEquals(Priority.Medium, r.first { it.itemId == "n" }.priority)
        assertEquals(Priority.Low, r.first { it.itemId == "l" }.priority)
    }

    @Test fun eventsRemindTenMinutesBefore() {
        val e = ReminderPlan.Item("e1", false, "Ders", Kind.Lecture, null, day, 600, 90)
        val r = ReminderPlan.build(listOf(e), at(500), zone).single()
        assertEquals(at(590), r.at)
        assertEquals("e:e1:10", r.key)
    }

    @Test fun pastAndFarFutureAreSkipped() {
        val past = task("p", Priority.High, 600)
        val far = ReminderPlan.Item("f", true, "Uzak", Kind.Study, Priority.Low, day.plusDays(30), 600, 30)
        // 09:50'de: 10:00 görevin 15 dk önceki uyarısı geçmiş, vaktindeki kalır; 30 gün sonrası ufkun dışında.
        val r = ReminderPlan.build(listOf(past, far), at(590), zone)
        assertEquals(listOf("t:p:0"), r.map { it.key })
    }

    @Test fun weatherCodesMapToTurkish() {
        assertEquals("Açık", weatherText(0))
        assertEquals("Sağanak", weatherText(81))
        assertEquals(Sky.Storm, skyOf(95))
        assertEquals(Sky.Snow, skyOf(73))
    }

    @Test fun parsesOpenMeteoResponse() {
        val hours = (0 until 24).joinToString(",") { "\"2026-12-22T%02d:00\"".format(it) }
        val temps = (0 until 24).joinToString(",") { "${it * 0.5}" }
        val codes = (0 until 24).joinToString(",") { if (it < 15) "2" else "61" }
        val pops = (0 until 24).joinToString(",") { "${it * 2}" }
        val days = (0 until 24).joinToString(",") { if (it in 7..17) "1" else "0" }
        val body = """
            {"timezone":"Europe/Istanbul",
             "current":{"time":"2026-12-22T12:15","temperature_2m":8.6,"apparent_temperature":6.2,"weather_code":3,"is_day":1,"relative_humidity_2m":71,"wind_speed_10m":12.4},
             "hourly":{"time":[$hours],"temperature_2m":[$temps],"weather_code":[$codes],"precipitation_probability":[$pops],"is_day":[$days]},
             "daily":{"temperature_2m_max":[11.4,9.0],"temperature_2m_min":[2.6,1.0],"precipitation_probability_max":[40,10]}}
        """.trimIndent()
        val d = WeatherParser.parse(body, null, 38.6, 34.7, 1L)
        assertEquals("Istanbul", d.place)
        assertEquals(9, d.temp)
        assertEquals(6, d.feels)
        assertEquals(11, d.hi)
        assertEquals(3, d.lo)
        assertEquals(40, d.popToday)
        assertEquals(listOf(13, 15, 18, 21), d.hours.map { it.hour })
        assertEquals(61, d.hours[1].code)
        assertEquals(false, d.hours[2].isDay)
    }
}
