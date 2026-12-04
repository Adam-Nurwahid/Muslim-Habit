package com.kilas.muslimhabit
import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Notifikasi adzan & pengingat memakai AlarmManager (tanpa library tambahan).
 *
 * Jadwal sholat berubah tiap hari, jadi alarm dijadwalkan per tanggal untuk
 * 7 hari ke depan, dan dijadwalkan ulang setiap aplikasi dibuka, pengaturan
 * berubah, atau HP dinyalakan ulang.
 */
object Notifications {
    private const val CH_ADZAN = "adzan"
    private const val CH_REMINDER = "reminder"
    private const val DAYS_AHEAD = 7

    // Slot ID per hari (ID = nomorHari * 20 + slot)
    private const val SLOT_PRAYER = 0 // 0..4
    private const val SLOT_PRE = 5 // 5..9
    private const val SLOT_DZIKIR_PAGI = 10
    private const val SLOT_DZIKIR_PETANG = 11
    private const val SLOT_DHUHA = 12
    private const val SLOT_FASTING = 13
    private const val SLOT_CHECKIN = 14
    private const val SLOTS = 15

    private fun id(day: LocalDate, slot: Int) = ((day.toEpochDay() % 5000) * 20 + slot).toInt()

    fun createChannels(ctx: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CH_ADZAN, "Adzan", NotificationManager.IMPORTANCE_HIGH))
        nm.createNotificationChannel(NotificationChannel(CH_REMINDER, "Reminders", NotificationManager.IMPORTANCE_DEFAULT))
    }

    fun hasPermission(ctx: Context) = Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun canScheduleExact(ctx: Context) = Build.VERSION.SDK_INT < 31 ||
        ctx.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

    @SuppressLint("MissingPermission") // izin sudah dicek di hasPermission()
    fun show(ctx: Context, id: Int, title: String, body: String, adzan: Boolean) {
        if (!hasPermission(ctx)) return
        createChannels(ctx)
        val openApp = PendingIntent.getActivity(
            ctx, 0, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        val n = NotificationCompat.Builder(ctx, if (adzan) CH_ADZAN else CH_REMINDER)
            .setSmallIcon(android.R.drawable.ic_popup_reminder) // ganti dengan ikon Anda di res/drawable
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(if (adzan) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(ctx).notify(id, n)
    }

    fun cancelTodayCheckin(ctx: Context) = cancel(ctx, id(LocalDate.now(), SLOT_CHECKIN))

    fun reschedule(ctx: Context) {
        val today = LocalDate.now()
        // Hapus alarm lama (termasuk kemarin, kalau ada yang tersisa).
        for (d in -1..DAYS_AHEAD) for (slot in 0 until SLOTS) cancel(ctx, id(today.plusDays(d.toLong()), slot))
        if (!Store.notifEnabled) return

        val s = Store
        val city = s.city.name
        fun hasHabit(id: String) = s.habits.any { it.id == id }

        for (d in 0 until DAYS_AHEAD) {
            val day = today.plusDays(d.toLong())
            val times = s.prayerTimes(day)

            times.fard.forEachIndexed { i, (key, time) ->
                if (key in s.mutedPrayers) return@forEachIndexed
                val name = S.t("h.$key")
                val body = "$name ${hhmm(time)} · $city"
                schedule(ctx, time, id(day, SLOT_PRAYER + i), "${S.t("n_time_for")} $name", body, adzan = true)
                if (s.preMinutes > 0) {
                    schedule(ctx, time.minusMinutes(s.preMinutes.toLong()), id(day, SLOT_PRE + i),
                        "⏰ ${s.preMinutes} ${S.t("n_pre")} $name", body, adzan = false)
                }
            }

            val app = S.t("app_title")
            if (s.remindDzikir && hasHabit("dzikir_pagi")) {
                schedule(ctx, times.fajr.plusMinutes(25), id(day, SLOT_DZIKIR_PAGI), app, S.t("n_dzikir_pagi"), false)
            }
            if (s.remindDzikir && hasHabit("dzikir_petang")) {
                schedule(ctx, times.asr.plusMinutes(30), id(day, SLOT_DZIKIR_PETANG), app, S.t("n_dzikir_petang"), false)
            }
            if (s.remindDhuha && hasHabit("dhuha")) {
                schedule(ctx, times.sunrise.plusMinutes(30), id(day, SLOT_DHUHA), app, S.t("n_dhuha"), false)
            }
            if (s.remindFasting) {
                val tomorrow = day.plusDays(1)
                val h = HijriDate.from(tomorrow, s.hijriAdjust)
                val monThu = tomorrow.dayOfWeek.value == 1 || tomorrow.dayOfWeek.value == 4
                val tasyrik = h.month == 12 && h.day == 13 // dilarang puasa di hari tasyrik
                if (!h.isRamadan && !tasyrik && (h.isAyyamulBidh || monThu)) {
                    schedule(ctx, day.atTime(20, 0), id(day, SLOT_FASTING), S.t("n_fast_title"),
                        S.t(if (h.isAyyamulBidh) "n_fast_bidh" else "n_fast_monthu"), false)
                }
            }
            if (s.remindCheckin && !(d == 0 && s.dayProgress(day) >= 1f)) {
                schedule(ctx, day.atTime(21, 0), id(day, SLOT_CHECKIN), app, S.t("n_checkin"), false)
            }
        }
    }

    private fun intent(ctx: Context) = Intent(ctx, AlarmReceiver::class.java)

    @SuppressLint("MissingPermission") // exact alarm hanya dipakai jika canScheduleExact() true
    private fun schedule(ctx: Context, at: LocalDateTime, id: Int, title: String, body: String, adzan: Boolean) {
        val millis = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        if (millis <= System.currentTimeMillis()) return
        val i = intent(ctx).putExtra("id", id).putExtra("title", title).putExtra("body", body).putExtra("adzan", adzan)
        val pi = PendingIntent.getBroadcast(ctx, id, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val am = ctx.getSystemService(AlarmManager::class.java)
        if (canScheduleExact(ctx)) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi)
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi) // bisa telat beberapa menit
        }
    }

    private fun cancel(ctx: Context, id: Int) {
        val pi = PendingIntent.getBroadcast(ctx, id, intent(ctx), PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)
            ?: return
        ctx.getSystemService(AlarmManager::class.java).cancel(pi)
        pi.cancel()
    }
}

/** Menampilkan notifikasi saat alarm berbunyi. */
class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        Notifications.show(
            ctx,
            intent.getIntExtra("id", 0),
            intent.getStringExtra("title").orEmpty(),
            intent.getStringExtra("body").orEmpty(),
            intent.getBooleanExtra("adzan", false),
        )
    }
}

/** Alarm hilang saat HP restart / aplikasi di-update, jadi dijadwalkan ulang. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        Store.init(ctx)
        Notifications.reschedule(ctx)
    }
}
