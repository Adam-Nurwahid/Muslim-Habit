package com.kilas.muslimhabit

enum class HabitKind { PRAYER, SUNNAH, QURAN, DZIKIR, CHARITY, CUSTOM }

/**
 * name diawali "h." = nama bawaan yang diterjemahkan otomatis.
 * target 1 = centang; >1 = hitungan (halaman, jumlah dzikir, dst.).
 */
data class Habit(
    val id: String,
    val name: String,
    val emoji: String,
    val kind: HabitKind,
    val target: Int = 1,
    val excusedOnHaid: Boolean = false,
) {
    val label: String get() = if (name.startsWith("h.")) S.t(name) else name
    val isCounter: Boolean get() = target > 1

    companion object {
        fun defaults() = listOf(
            Habit("fajr", "h.fajr", "🌅", HabitKind.PRAYER, excusedOnHaid = true),
            Habit("dhuhr", "h.dhuhr", "☀️", HabitKind.PRAYER, excusedOnHaid = true),
            Habit("asr", "h.asr", "🌤️", HabitKind.PRAYER, excusedOnHaid = true),
            Habit("maghrib", "h.maghrib", "🌇", HabitKind.PRAYER, excusedOnHaid = true),
            Habit("isha", "h.isha", "🌙", HabitKind.PRAYER, excusedOnHaid = true),
            Habit("dhuha", "h.dhuha", "🌞", HabitKind.SUNNAH, excusedOnHaid = true),
            Habit("tahajud", "h.tahajud", "✨", HabitKind.SUNNAH, excusedOnHaid = true),
            Habit("witir", "h.witir", "⭐", HabitKind.SUNNAH, excusedOnHaid = true),
            Habit("quran", "h.quran", "📖", HabitKind.QURAN, target = 4),
            Habit("dzikir_pagi", "h.dzikir_pagi", "📿", HabitKind.DZIKIR),
            Habit("dzikir_petang", "h.dzikir_petang", "📿", HabitKind.DZIKIR),
            Habit("istighfar", "h.istighfar", "🤲", HabitKind.DZIKIR, target = 100),
            Habit("sedekah", "h.sedekah", "💝", HabitKind.CHARITY),
        )
    }
}

data class City(val id: String, val name: String, val lat: Double, val lng: Double)

/** Waktu ditampilkan dalam zona waktu HP, jadi pilih kota tempat Anda berada. */
val cities = listOf(
    City("jakarta", "Jakarta", -6.2088, 106.8456),
    City("bandung", "Bandung", -6.9175, 107.6191),
    City("surabaya", "Surabaya", -7.2575, 112.7521),
    City("yogyakarta", "Yogyakarta", -7.7956, 110.3695),
    City("medan", "Medan", 3.5952, 98.6722),
    City("makassar", "Makassar", -5.1477, 119.4327),
    City("banda_aceh", "Banda Aceh", 5.5483, 95.3238),
    City("kuala_lumpur", "Kuala Lumpur", 3.1390, 101.6869),
    City("singapore", "Singapore", 1.3521, 103.8198),
    City("brunei", "Bandar Seri Begawan", 4.9031, 114.9398),
    City("makkah", "Makkah", 21.4225, 39.8262),
    City("madinah", "Madinah", 24.4672, 39.6111),
    City("dubai", "Dubai", 25.2048, 55.2708),
    City("cairo", "Cairo", 30.0444, 31.2357),
    City("istanbul", "Istanbul", 41.0082, 28.9784),
    City("karachi", "Karachi", 24.8607, 67.0011),
    City("dhaka", "Dhaka", 23.8103, 90.4125),
    City("london", "London", 51.5074, -0.1278),
    City("paris", "Paris", 48.8566, 2.3522),
    City("new_york", "New York", 40.7128, -74.0060),
    City("sydney", "Sydney", -33.8688, 151.2093),
    City("tokyo", "Tokyo", 35.6762, 139.6503),
)
