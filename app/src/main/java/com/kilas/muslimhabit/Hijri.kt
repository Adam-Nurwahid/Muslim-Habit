package com.kilas.muslimhabit
import java.time.LocalDate

/** Tanggal Hijriah (kalender tabular). Bisa selisih ±1 hari dari rukyat → ada koreksi di Pengaturan. */
data class HijriDate(val year: Int, val month: Int, val day: Int) {
    val isAyyamulBidh get() = day in 13..15
    val isRamadan get() = month == 9

    companion object {
        fun from(date: LocalDate, adjustDays: Int = 0): HijriDate {
            val jdn = date.plusDays(adjustDays.toLong()).toEpochDay() + 2440588
            var l = jdn - 1948440 + 10632
            val n = (l - 1) / 10631
            l = l - 10631 * n + 354
            val j = ((10985 - l) / 5316) * ((50 * l) / 17719) + (l / 5670) * ((43 * l) / 15238)
            l = l - ((30 - j) / 15) * ((17719 * j) / 50) - (j / 16) * ((15238 * j) / 43) + 29
            val m = (24 * l) / 709
            val d = l - (709 * m) / 24
            val y = 30 * n + j - 30
            return HijriDate(y.toInt(), m.toInt(), d.toInt())
        }
    }
}
