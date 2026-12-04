package com.kilas.muslimhabit
import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.util.Locale

fun dateKey(d: LocalDate): String = d.toString() // yyyy-MM-dd

/**
 * Semua data aplikasi, disimpan lokal di SharedPreferences (offline & privat).
 * Properti memakai mutableStateOf sehingga UI Compose otomatis ter-update.
 */
object Store {
    private lateinit var prefs: SharedPreferences
    private lateinit var app: Context

    var habits by mutableStateOf(Habit.defaults())
    /** dateKey -> (habitId -> nilai) */
    var logs by mutableStateOf(mapOf<String, Map<String, Int>>())
    var haidDays by mutableStateOf(setOf<String>())

    var lang by mutableStateOf("id")
    var cityId by mutableStateOf("jakarta")
    var method by mutableStateOf(CalcMethod.KEMENAG)
    var hanafi by mutableStateOf(false)
    var hijriAdjust by mutableStateOf(0)
    var showHaidOption by mutableStateOf(false)

    // Notifikasi
    var notifEnabled by mutableStateOf(false)
    var mutedPrayers by mutableStateOf(setOf<String>())
    var preMinutes by mutableStateOf(0)
    var remindDzikir by mutableStateOf(true)
    var remindDhuha by mutableStateOf(true)
    var remindFasting by mutableStateOf(true)
    var remindCheckin by mutableStateOf(true)

    val city: City get() = cities.firstOrNull { it.id == cityId } ?: cities.first()

    fun init(context: Context) {
        if (::prefs.isInitialized) return
        app = context.applicationContext
        prefs = app.getSharedPreferences("istiqomah", Context.MODE_PRIVATE)
        val raw = prefs.getString("data", null)
        if (raw == null) {
            val loc = Locale.getDefault()
            lang = when (loc.language) { "en", "ar" -> loc.language; "in", "id", "ms" -> "id"; else -> "en" }
            method = when (loc.country) {
                "ID" -> CalcMethod.KEMENAG
                "MY", "SG", "BN" -> CalcMethod.JAKIM
                "SA" -> CalcMethod.UMM_AL_QURA
                "US", "CA" -> CalcMethod.ISNA
                "EG" -> CalcMethod.EGYPT
                "PK", "IN", "BD" -> CalcMethod.KARACHI
                "TR" -> CalcMethod.DIYANET
                else -> if (lang == "id") CalcMethod.KEMENAG else CalcMethod.MWL
            }
        } else {
            load(JSONObject(raw))
        }
    }

    /** Ubah pengaturan, simpan, lalu jadwalkan ulang notifikasi. Contoh: Store.update { lang = "en" } */
    fun update(block: Store.() -> Unit) {
        block()
        save()
        Notifications.reschedule(app)
    }

    // ---------- jadwal sholat ----------
    fun prayerTimes(day: LocalDate) = PrayerTimes.compute(day, city.lat, city.lng, method, hanafi)

    // ---------- log harian ----------
    fun valueOf(h: Habit, day: LocalDate) = logs[dateKey(day)]?.get(h.id) ?: 0
    fun isDone(h: Habit, day: LocalDate) = valueOf(h, day) >= h.target
    fun isHaid(day: LocalDate) = dateKey(day) in haidDays
    fun isExcused(h: Habit, day: LocalDate) = h.excusedOnHaid && isHaid(day)

    fun setValue(h: Habit, day: LocalDate, value: Int) {
        val key = dateKey(day)
        val dayLog = (logs[key] ?: emptyMap()).toMutableMap()
        if (value <= 0) dayLog.remove(h.id) else dayLog[h.id] = value
        logs = logs + (key to dayLog)
        save()
        if (day == LocalDate.now() && dayProgress(day) >= 1f) Notifications.cancelTodayCheckin(app)
    }

    fun toggle(h: Habit, day: LocalDate) = setValue(h, day, if (isDone(h, day)) 0 else h.target)
    fun increment(h: Habit, day: LocalDate, delta: Int) = setValue(h, day, valueOf(h, day) + delta)

    fun toggleHaid(day: LocalDate) {
        val k = dateKey(day)
        haidDays = if (k in haidDays) haidDays - k else haidDays + k
        save()
    }

    // ---------- statistik ----------
    /** Hari berturut-turut. Hari ini yang belum selesai tidak memutus streak. */
    fun streak(h: Habit): Int {
        var day = LocalDate.now()
        if (!isDone(h, day) && !isExcused(h, day)) day = day.minusDays(1)
        var count = 0
        repeat(3650) {
            if (isDone(h, day)) count++ else if (!isExcused(h, day)) return count
            day = day.minusDays(1)
        }
        return count
    }

    fun bestStreak(h: Habit): Int {
        val first = logs.keys.minOrNull() ?: return 0
        var day = LocalDate.parse(first)
        val end = LocalDate.now()
        var best = 0
        var cur = 0
        while (!day.isAfter(end)) {
            if (isDone(h, day)) { cur++; best = maxOf(best, cur) } else if (!isExcused(h, day)) cur = 0
            day = day.plusDays(1)
        }
        return best
    }

    /** Rasio selesai (0..1) satu kebiasaan dalam [days] hari terakhir. */
    fun completion(h: Habit, days: Int = 30): Float {
        var done = 0
        var total = 0
        for (i in 0 until days) {
            val d = LocalDate.now().minusDays(i.toLong())
            if (isExcused(h, d)) continue
            total++
            if (isDone(h, d)) done++
        }
        return if (total == 0) 0f else done.toFloat() / total
    }

    /** Rasio selesai (0..1) seluruh kebiasaan pada satu hari. */
    fun dayProgress(day: LocalDate): Float {
        val active = habits.filter { !isExcused(it, day) }
        if (active.isEmpty()) return 1f
        return active.count { isDone(it, day) }.toFloat() / active.size
    }

    // ---------- kelola kebiasaan ----------
    fun addHabit(name: String, emoji: String, target: Int) = update {
        habits = habits + Habit(
            id = "c${System.currentTimeMillis()}",
            name = name,
            emoji = emoji.ifBlank { "✅" },
            kind = HabitKind.CUSTOM,
            target = target.coerceAtLeast(1),
        )
    }

    fun editHabit(old: Habit, new: Habit) = update { habits = habits.map { if (it.id == old.id) new else it } }
    fun removeHabit(h: Habit) = update { habits = habits.filter { it.id != h.id } }

    // ---------- simpan / muat (JSON) ----------
    private fun save() {
        val o = JSONObject()
        o.put("habits", JSONArray(habits.map {
            JSONObject().put("id", it.id).put("name", it.name).put("emoji", it.emoji)
                .put("kind", it.kind.name).put("target", it.target).put("haid", it.excusedOnHaid)
        }))
        o.put("logs", JSONObject(logs.mapValues { JSONObject(it.value) }))
        o.put("haidDays", JSONArray(haidDays.toList()))
        o.put("lang", lang).put("city", cityId).put("method", method.name).put("hanafi", hanafi)
        o.put("hijriAdjust", hijriAdjust).put("showHaid", showHaidOption)
        o.put("notif", notifEnabled).put("mutedPrayers", JSONArray(mutedPrayers.toList()))
        o.put("preMinutes", preMinutes).put("remindDzikir", remindDzikir).put("remindDhuha", remindDhuha)
        o.put("remindFasting", remindFasting).put("remindCheckin", remindCheckin)
        prefs.edit().putString("data", o.toString()).apply()
    }

    private fun load(o: JSONObject) {
        o.optJSONArray("habits")?.let { arr ->
            habits = (0 until arr.length()).map { i ->
                val h = arr.getJSONObject(i)
                Habit(
                    id = h.getString("id"),
                    name = h.getString("name"),
                    emoji = h.optString("emoji", "✅"),
                    kind = HabitKind.entries.firstOrNull { it.name == h.optString("kind") } ?: HabitKind.CUSTOM,
                    target = h.optInt("target", 1),
                    excusedOnHaid = h.optBoolean("haid", false),
                )
            }
        }
        o.optJSONObject("logs")?.let { l ->
            logs = l.keys().asSequence().associateWith { k ->
                val day = l.getJSONObject(k)
                day.keys().asSequence().associateWith { day.getInt(it) }
            }
        }
        haidDays = o.optJSONArray("haidDays").toStringSet()
        lang = o.optString("lang", lang)
        cityId = o.optString("city", cityId)
        method = CalcMethod.entries.firstOrNull { it.name == o.optString("method") } ?: method
        hanafi = o.optBoolean("hanafi", false)
        hijriAdjust = o.optInt("hijriAdjust", 0)
        showHaidOption = o.optBoolean("showHaid", false)
        notifEnabled = o.optBoolean("notif", false)
        mutedPrayers = o.optJSONArray("mutedPrayers").toStringSet()
        preMinutes = o.optInt("preMinutes", 0)
        remindDzikir = o.optBoolean("remindDzikir", true)
        remindDhuha = o.optBoolean("remindDhuha", true)
        remindFasting = o.optBoolean("remindFasting", true)
        remindCheckin = o.optBoolean("remindCheckin", true)
    }

    private fun JSONArray?.toStringSet(): Set<String> =
        if (this == null) emptySet() else (0 until length()).map { getString(it) }.toSet()
}
