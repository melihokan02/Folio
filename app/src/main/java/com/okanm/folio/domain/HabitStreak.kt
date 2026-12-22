package com.okanm.folio.domain

import java.time.LocalDate

/**
 * Alışkanlık serisi: bugünden (bugün henüz işaretlenmediyse dünden) geriye
 * kesintisiz işaretli gün sayısı. Bugün boşsa seri bozulmuş sayılmaz —
 * gün bitene kadar "devam ettirilebilir" kalır.
 */
fun habitStreak(days: Set<LocalDate>, today: LocalDate): Int {
    var d = if (today in days) today else today.minusDays(1)
    var n = 0
    while (d in days) {
        n++
        d = d.minusDays(1)
    }
    return n
}

/** Kayıtlardaki en uzun kesintisiz seri. */
fun bestStreak(days: Set<LocalDate>): Int {
    var best = 0
    for (d in days) {
        if (d.minusDays(1) in days) continue // yalnızca serilerin ilk gününden say
        var n = 0
        var x = d
        while (x in days) {
            n++
            x = x.plusDays(1)
        }
        if (n > best) best = n
    }
    return best
}
