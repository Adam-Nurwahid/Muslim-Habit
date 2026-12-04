package com.kilas.muslimhabit

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.kilas.muslimhabit.ui.theme.Extra
import com.kilas.muslimhabit.ui.theme.TABULAR
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime

@Composable
fun HomeScreen() {
    // Perbarui hitung mundur sholat setiap 30 detik.
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            now = LocalDateTime.now()
        }
    }

    val day = now.toLocalDate()
    val hijri = HijriDate.from(day, Store.hijriAdjust)
    val times = Store.prayerTimes(day)
    val progress = Store.dayProgress(day)
    val timeById = times.fard.toMap()
    val side = Modifier.padding(horizontal = ScreenPadding)

    LazyColumn(contentPadding = PaddingValues(bottom = 28.dp)) {
        item { SkyBand(now, day, hijri, times, progress) }

        val notes = reminders(day, hijri)
        if (notes.isNotEmpty() || progress >= 1f) {
            item {
                Column(side.padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (progress >= 1f) {
                        Note(S.t("all_done"), Extra.colors.gold.copy(alpha = 0.18f), Extra.colors.goldText)
                    }
                    notes.forEach {
                        Note(it, MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer)
                    }
                }
            }
        }

        if (Store.showHaidOption) {
            item {
                Group(side.padding(top = 16.dp)) {
                    SwitchRow(S.t("haid_today"), Store.isHaid(day), subtitle = S.t("haid_desc")) { Store.toggleHaid(day) }
                }
            }
        }

        HabitKind.entries.forEach { kind ->
            val list = Store.habits.filter { it.kind == kind }
            if (list.isNotEmpty()) {
                item(key = "section_$kind") {
                    Column(side) {
                        SectionHeader(sectionTitle(kind))
                        Group {
                            list.forEachIndexed { i, h ->
                                if (i > 0) GroupDivider()
                                HabitRow(h, day, timeById[h.id])
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun reminders(day: LocalDate, h: HijriDate): List<String> = buildList {
    if (h.isRamadan) add(S.t("reminder_ramadan"))
    if (!h.isRamadan && h.isAyyamulBidh) add(S.t("reminder_bidh"))
    if (!h.isRamadan && (day.dayOfWeek.value == 1 || day.dayOfWeek.value == 4)) add(S.t("reminder_monthu"))
}

@Composable
private fun Note(text: String, background: Color, color: Color) {
    Text(
        text,
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(background)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        style = MaterialTheme.typography.bodyMedium,
        color = color,
    )
}

// ---------- langit ----------

/** Warna langit per rentang waktu sholat. lightText = teks putih. */
private data class Sky(val top: Color, val bottom: Color, val lightText: Boolean)

private val SkyNight = Sky(Color(0xFF0F1638), Color(0xFF26326E), true)
private val SkyFajr = Sky(Color(0xFF1E2A66), Color(0xFF7A5C8E), true)
private val SkyMorning = Sky(Color(0xFF8DB3E2), Color(0xFFDCE8F5), false)
private val SkyNoon = Sky(Color(0xFF9CC0EA), Color(0xFFE6EFF9), false)
private val SkyAsr = Sky(Color(0xFF31508F), Color(0xFFA8683A), true)
private val SkyMaghrib = Sky(Color(0xFF2A2660), Color(0xFF9C4A6E), true)

private fun skyAt(now: LocalDateTime, t: PrayerTimes): Sky = when {
    now.isBefore(t.fajr) -> SkyNight
    now.isBefore(t.sunrise) -> SkyFajr
    now.isBefore(t.dhuhr) -> SkyMorning
    now.isBefore(t.asr) -> SkyNoon
    now.isBefore(t.maghrib) -> SkyAsr
    now.isBefore(t.isha) -> SkyMaghrib
    else -> SkyNight
}

@Composable
private fun SkyBand(now: LocalDateTime, day: LocalDate, hijri: HijriDate, times: PrayerTimes, progress: Float) {
    val sky = skyAt(now, times)
    val ink = if (sky.lightText) Color.White else Color(0xFF16213E)
    val soft = ink.copy(alpha = 0.78f)

    // Setelah Isya, tampilkan Subuh besok.
    val (nextKey, nextTime) = times.fard.firstOrNull { it.second.isAfter(now) }
        ?: Store.prayerTimes(day.plusDays(1)).fard.first()

    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
            .background(Brush.verticalGradient(listOf(sky.top, sky.bottom)))
            .statusBarsPadding()
            .padding(start = ScreenPadding, end = ScreenPadding, top = 14.dp, bottom = 22.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(hijriLabel(hijri), style = MaterialTheme.typography.titleSmall, color = ink)
                Text(gregorianLabel(day), style = MaterialTheme.typography.bodySmall, color = soft)
            }
            Text(Store.city.name, style = MaterialTheme.typography.labelMedium, color = soft)
        }

        Spacer(Modifier.height(30.dp))
        Text(S.t("next_prayer"), style = MaterialTheme.typography.labelLarge, color = soft)
        Row(verticalAlignment = Alignment.Bottom) {
            Text(S.t("h.$nextKey"), Modifier.weight(1f), style = MaterialTheme.typography.displaySmall, color = ink)
            Text(
                hhmm(nextTime),
                style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = TABULAR),
                fontWeight = FontWeight.Medium,
                color = ink,
            )
        }
        Text(
            "${S.t("in")} ${durationLabel(Duration.between(now, nextTime))}",
            style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = TABULAR),
            color = soft,
        )

        Spacer(Modifier.height(26.dp))
        PrayerLine(now, day, times, ink)

        Spacer(Modifier.height(22.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(S.t("today_progress"), Modifier.weight(1f), style = MaterialTheme.typography.labelMedium, color = soft)
            Text(
                "${(progress * 100).toInt()}%",
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = TABULAR),
                color = ink,
            )
        }
        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(ink.copy(alpha = 0.22f))) {
            Box(
                Modifier
                    .fillMaxWidth(progress.coerceIn(0f, 1f))
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Extra.colors.gold),
            )
        }
    }
}

/**
 * Garis lima sholat: titik emas = sudah dikerjakan, cincin = waktunya lewat,
 * titik redup = belum masuk. Garis penanda = posisi waktu sekarang.
 */
@Composable
private fun PrayerLine(now: LocalDateTime, day: LocalDate, times: PrayerTimes, ink: Color) {
    val gold = Extra.colors.gold
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val fard = times.fard
    val habitsById = Store.habits.associateBy { it.id }
    val n = fard.size

    // Posisi "sekarang" dalam satuan kolom (0..n), pusat kolom i = i + 0.5.
    val pos: Float = run {
        val firstIdx = fard.indexOfLast { !it.second.isAfter(now) }
        when {
            firstIdx < 0 -> {
                val start = day.atStartOfDay()
                0.5f * frac(start, fard.first().second, now)
            }
            firstIdx == n - 1 -> {
                val end = day.plusDays(1).atStartOfDay()
                (n - 0.5f) + 0.5f * frac(fard.last().second, end, now)
            }
            else -> (firstIdx + 0.5f) + frac(fard[firstIdx].second, fard[firstIdx + 1].second, now)
        }
    }

    Canvas(Modifier.fillMaxWidth().height(18.dp)) {
        val col = size.width / n
        val y = size.height / 2
        fun x(c: Float) = if (rtl) size.width - c * col else c * col
        val sw = 1.5.dp.toPx()

        drawLine(ink.copy(alpha = 0.28f), Offset(x(0.5f), y), Offset(x(n - 0.5f), y), sw, StrokeCap.Round)
        val reached = pos.coerceIn(0.5f, n - 0.5f)
        drawLine(ink.copy(alpha = 0.85f), Offset(x(0.5f), y), Offset(x(reached), y), sw, StrokeCap.Round)

        fard.forEachIndexed { i, (key, time) ->
            val c = Offset(x(i + 0.5f), y)
            val h = habitsById[key]
            val done = h != null && Store.isDone(h, day)
            when {
                done -> drawCircle(gold, 5.5.dp.toPx(), c)
                !time.isAfter(now) -> {
                    drawCircle(ink, 5.dp.toPx(), c, style = Stroke(1.6.dp.toPx()))
                }
                else -> drawCircle(ink.copy(alpha = 0.45f), 3.dp.toPx(), c)
            }
        }
        // Penanda sekarang.
        val nx = x(pos)
        drawLine(ink, Offset(nx, y - 8.dp.toPx()), Offset(nx, y + 8.dp.toPx()), 2.dp.toPx(), StrokeCap.Round)
    }
    Spacer(Modifier.height(6.dp))
    Row(Modifier.fillMaxWidth()) {
        fard.forEach { (key, time) ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    S.t("h.$key"),
                    style = MaterialTheme.typography.labelSmall,
                    color = ink.copy(alpha = 0.78f),
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                )
                Text(
                    hhmm(time),
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = TABULAR),
                    color = ink,
                )
            }
        }
    }
}

private fun frac(a: LocalDateTime, b: LocalDateTime, now: LocalDateTime): Float {
    val total = Duration.between(a, b).seconds.toFloat()
    if (total <= 0f) return 0f
    return (Duration.between(a, now).seconds / total).coerceIn(0f, 1f)
}

// ---------- baris kebiasaan ----------

@Composable
private fun HabitRow(h: Habit, day: LocalDate, time: LocalDateTime?) {
    val cs = MaterialTheme.colorScheme
    val excused = Store.isExcused(h, day)
    val done = Store.isDone(h, day)
    val streak = Store.streak(h)
    val toggles = !excused && !h.isCounter

    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clickable(enabled = toggles, role = Role.Checkbox) { Store.toggle(h, day) }
            .padding(start = 18.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                h.label,
                style = MaterialTheme.typography.bodyLarge,
                color = if (excused) cs.onSurfaceVariant else cs.onSurface,
            )
            val hasMeta = time != null || streak > 0 || excused
            if (hasMeta) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (time != null) {
                        Text(
                            hhmm(time),
                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = TABULAR),
                            color = cs.onSurfaceVariant,
                        )
                    }
                    if (excused) {
                        Text(S.t("excused"), style = MaterialTheme.typography.bodySmall, color = cs.tertiary)
                    } else if (streak > 0) {
                        Text(
                            "${S.t("streak")} $streak ${S.t("days")}",
                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = TABULAR),
                            color = Extra.colors.goldText,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.width(8.dp))
        when {
            excused -> Spacer(Modifier.width(44.dp))
            h.isCounter -> Stepper(
                value = Store.valueOf(h, day),
                target = h.target,
                done = done,
                onMinus = { Store.increment(h, day, -1) },
                onPlus = { Store.increment(h, day, if (h.target >= 50) 10 else 1) },
            )
            else -> CheckRing(done, onToggle = { Store.toggle(h, day) }, label = h.label)
        }
    }
}
