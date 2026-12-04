package com.kilas.muslimhabit
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.tan

/** Metode perhitungan: sudut Subuh, sudut Isya (null = menit setelah Maghrib), ihtiyat (menit). */
enum class CalcMethod(
    val label: String,
    val fajrAngle: Double,
    val ishaAngle: Double?,
    val ishaMinutes: Int = 0,
    val ihtiyat: Int = 0,
) {
    KEMENAG("Kemenag RI (Indonesia)", 20.0, 18.0, ihtiyat = 2),
    JAKIM("JAKIM (Malaysia)", 20.0, 18.0, ihtiyat = 2),
    MWL("Muslim World League", 18.0, 17.0),
    UMM_AL_QURA("Umm al-Qura (Makkah)", 18.5, null, ishaMinutes = 90),
    ISNA("ISNA (North America)", 15.0, 15.0),
    EGYPT("Egyptian General Authority", 19.5, 17.5),
    KARACHI("Univ. Islamic Sciences, Karachi", 18.0, 18.0),
    DIYANET("Diyanet (Türkiye)", 18.0, 17.0),
}

/** Jadwal sholat satu hari, dihitung offline (rumus astronomi PrayTimes). */
data class PrayerTimes(
    val fajr: LocalDateTime,
    val sunrise: LocalDateTime,
    val dhuhr: LocalDateTime,
    val asr: LocalDateTime,
    val maghrib: LocalDateTime,
    val isha: LocalDateTime,
) {
    /** 5 sholat wajib sebagai pasangan (id habit, waktu). */
    val fard: List<Pair<String, LocalDateTime>>
        get() = listOf("fajr" to fajr, "dhuhr" to dhuhr, "asr" to asr, "maghrib" to maghrib, "isha" to isha)

    companion object {
        fun compute(date: LocalDate, lat: Double, lng: Double, m: CalcMethod, hanafi: Boolean = false): PrayerTimes {
            val tz = ZoneId.systemDefault().rules.getOffset(date.atTime(12, 0)).totalSeconds / 3600.0
            val jd = date.toEpochDay() + 2440587.5 - lng / (15 * 24)
            val (decl, eqt) = sunPosition(jd + 0.5)
            val noon = fixHour(12 - eqt)

            fun angleTime(angle: Double, beforeNoon: Boolean): Double {
                val cosT = (-dsin(angle) - dsin(decl) * dsin(lat)) / (dcos(decl) * dcos(lat))
                val t = dacos(cosT.coerceIn(-1.0, 1.0)) / 15
                return if (beforeNoon) noon - t else noon + t
            }

            val asrAngle = -dacot((if (hanafi) 2 else 1) + dtan(abs(lat - decl)))
            val maghrib = angleTime(0.833, false)
            val isha = m.ishaAngle?.let { angleTime(it, false) } ?: (maghrib + m.ishaMinutes / 60.0)

            val adj = tz - lng / 15
            fun at(hours: Double, extraMinutes: Int): LocalDateTime =
                date.atStartOfDay().plusMinutes(((hours + adj) * 60).roundToLong() + extraMinutes)

            return PrayerTimes(
                fajr = at(angleTime(m.fajrAngle, true), m.ihtiyat),
                sunrise = at(angleTime(0.833, true), -m.ihtiyat),
                dhuhr = at(noon, m.ihtiyat),
                asr = at(angleTime(asrAngle, false), m.ihtiyat),
                maghrib = at(maghrib, m.ihtiyat),
                isha = at(isha, m.ihtiyat),
            )
        }

        /** Mengembalikan (deklinasi, equation of time). */
        private fun sunPosition(jd: Double): Pair<Double, Double> {
            val d = jd - 2451545.0
            val g = fixAngle(357.529 + 0.98560028 * d)
            val q = fixAngle(280.459 + 0.98564736 * d)
            val l = fixAngle(q + 1.915 * dsin(g) + 0.020 * dsin(2 * g))
            val e = 23.439 - 0.00000036 * d
            val ra = fixHour(datan2(dcos(e) * dsin(l), dcos(l)) / 15)
            return dasin(dsin(e) * dsin(l)) to (q / 15 - ra)
        }

        private fun dsin(d: Double) = sin(Math.toRadians(d))
        private fun dcos(d: Double) = cos(Math.toRadians(d))
        private fun dtan(d: Double) = tan(Math.toRadians(d))
        private fun dasin(x: Double) = Math.toDegrees(asin(x))
        private fun dacos(x: Double) = Math.toDegrees(acos(x))
        private fun datan2(y: Double, x: Double) = Math.toDegrees(atan2(y, x))
        private fun dacot(x: Double) = Math.toDegrees(atan(1 / x))
        private fun fixAngle(a: Double) = a - 360 * floor(a / 360)
        private fun fixHour(h: Double) = h - 24 * floor(h / 24)
    }
}
