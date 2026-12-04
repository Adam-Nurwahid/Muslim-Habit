package com.kilas.muslimhabit

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.kilas.muslimhabit.ui.theme.TABULAR
import java.time.LocalDate

@Composable
fun SettingsScreen() {
    // null = dialog tertutup; Habit kosong (id "") = tambah baru
    var editing by remember { mutableStateOf<Habit?>(null) }
    var deleting by remember { mutableStateOf<Habit?>(null) }
    val times = Store.prayerTimes(LocalDate.now())
    val cs = MaterialTheme.colorScheme

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(start = ScreenPadding, end = ScreenPadding, top = 20.dp, bottom = 28.dp),
    ) {
        Text(S.t("nav_settings"), style = MaterialTheme.typography.headlineMedium)
        Group(Modifier.padding(top = 20.dp)) {
            Picker(S.t("language"), Store.lang, S.supported.toList()) { Store.update { lang = it } }
            GroupDivider()
            Picker(S.t("location"), Store.cityId, cities.map { it.id to it.name }) { Store.update { cityId = it } }
            GroupDivider()
            Picker(S.t("calc_method"), Store.method, CalcMethod.entries.map { it to it.label }) { Store.update { method = it } }
            GroupDivider()
            SwitchRow(S.t("hanafi"), Store.hanafi) { Store.update { hanafi = it } }
            GroupDivider()
            Row(
                Modifier.fillMaxWidth().padding(start = 18.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(S.t("hijri_adjust"), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                Adjuster(
                    text = if (Store.hijriAdjust > 0) "+${Store.hijriAdjust}" else "${Store.hijriAdjust}",
                    canMinus = Store.hijriAdjust > -2,
                    canPlus = Store.hijriAdjust < 2,
                    onMinus = { Store.update { hijriAdjust = (hijriAdjust - 1).coerceAtLeast(-2) } },
                    onPlus = { Store.update { hijriAdjust = (hijriAdjust + 1).coerceAtMost(2) } },
                )
            }
            GroupDivider()
            SwitchRow(S.t("haid_option"), Store.showHaidOption, subtitle = S.t("haid_desc")) {
                Store.update { showHaidOption = it }
            }
        }

        SectionHeader(S.t("notif_section"))
        Group { NotificationSection() }

        SectionHeader("${S.t("prayer_times")}, ${Store.city.name}")
        Group {
            listOf(
                "fajr" to times.fajr, "sunrise" to times.sunrise, "dhuhr" to times.dhuhr,
                "asr" to times.asr, "maghrib" to times.maghrib, "isha" to times.isha,
            ).forEachIndexed { i, (k, t) ->
                if (i > 0) GroupDivider()
                Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 13.dp)) {
                    Text(
                        S.t("h.$k"),
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (k == "sunrise") cs.onSurfaceVariant else cs.onSurface,
                    )
                    Text(hhmm(t), style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = TABULAR))
                }
            }
        }

        SectionHeader(S.t("manage_habits")) {
            TextButton(onClick = { editing = Habit("", "", "", HabitKind.CUSTOM) }) { Text(S.t("add_habit")) }
        }
        Group {
            Store.habits.forEachIndexed { i, h ->
                if (i > 0) GroupDivider()
                Row(
                    Modifier.fillMaxWidth().padding(start = 18.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                        Text(h.label, style = MaterialTheme.typography.bodyLarge)
                        Text(
                            if (h.isCounter) "${S.t("target")}: ${h.target}" else sectionTitle(h.kind),
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                        )
                    }
                    TextButton(onClick = { editing = h }) { Text(S.t("edit")) }
                    if (h.kind != HabitKind.PRAYER) {
                        TextButton(onClick = { deleting = h }) { Text(S.t("delete"), color = cs.tertiary) }
                    }
                }
            }
        }
    }

    editing?.let { h -> HabitDialog(h) { editing = null } }
    deleting?.let { h ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("${S.t("delete")} \"${h.label}\"?") },
            confirmButton = { Button(onClick = { Store.removeHabit(h); deleting = null }) { Text(S.t("delete")) } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text(S.t("cancel")) } },
        )
    }
}

@Composable
private fun Adjuster(text: String, canMinus: Boolean, canPlus: Boolean, onMinus: () -> Unit, onPlus: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = onMinus, enabled = canMinus) { Text("−", style = MaterialTheme.typography.titleMedium) }
        Text(text, style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = TABULAR))
        TextButton(onClick = onPlus, enabled = canPlus) { Text("+", style = MaterialTheme.typography.titleMedium) }
    }
}

@Composable
private fun HabitDialog(h: Habit, onClose: () -> Unit) {
    val isNew = h.id.isEmpty()
    var name by remember { mutableStateOf(h.label) }
    var target by remember { mutableStateOf(h.target.toString()) }

    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(if (isNew) S.t("add_habit") else h.label) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text(S.t("habit_name")) }, singleLine = true)
                OutlinedTextField(
                    target, { target = it.filter(Char::isDigit) },
                    label = { Text(S.t("target")) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                val t = target.toIntOrNull()?.coerceAtLeast(1) ?: 1
                val n = name.trim()
                if (isNew) {
                    if (n.isNotEmpty()) Store.addHabit(n, h.emoji, t)
                } else {
                    // Nama bawaan ("h.xxx") tetap diterjemahkan otomatis jika tidak diubah.
                    val newName = if (n.isEmpty() || n == h.label) h.name else n
                    Store.editHabit(h, h.copy(name = newName, target = t))
                }
                onClose()
            }) { Text(S.t("save")) }
        },
        dismissButton = { TextButton(onClick = onClose) { Text(S.t("cancel")) } },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NotificationSection() {
    val ctx = LocalContext.current
    val on = Store.notifEnabled

    fun enable() {
        Store.update { notifEnabled = true }
        // Android 12+: minta izin "Alarm & pengingat" agar adzan tepat waktu.
        if (Build.VERSION.SDK_INT >= 31 && !Notifications.canScheduleExact(ctx)) {
            ctx.startActivity(
                Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${ctx.packageName}")),
            )
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) enable() else Toast.makeText(ctx, S.t("notif_denied"), Toast.LENGTH_LONG).show()
    }

    SwitchRow(S.t("notif_enable"), on) { wantOn ->
        when {
            !wantOn -> Store.update { notifEnabled = false }
            Build.VERSION.SDK_INT >= 33 && !Notifications.hasPermission(ctx) ->
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            else -> enable()
        }
    }
    if (!on) return

    GroupDivider()
    Column(Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
        Text(S.t("notif_prayers"), style = MaterialTheme.typography.bodyLarge)
        FlowRow(
            Modifier.padding(top = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf("fajr", "dhuhr", "asr", "maghrib", "isha").forEach { k ->
                Pill(S.t("h.$k"), selected = k !in Store.mutedPrayers) {
                    Store.update { mutedPrayers = if (k in mutedPrayers) mutedPrayers - k else mutedPrayers + k }
                }
            }
        }
    }
    GroupDivider()
    Picker(
        S.t("notif_pre"),
        Store.preMinutes,
        listOf(0, 5, 10, 15, 30).map { it to if (it == 0) S.t("off") else "$it ${S.t("minutes_before")}" },
    ) { Store.update { preMinutes = it } }
    GroupDivider()
    SwitchRow(S.t("notif_dzikir"), Store.remindDzikir) { Store.update { remindDzikir = it } }
    GroupDivider()
    SwitchRow(S.t("notif_dhuha"), Store.remindDhuha) { Store.update { remindDhuha = it } }
    GroupDivider()
    SwitchRow(S.t("notif_fasting"), Store.remindFasting) { Store.update { remindFasting = it } }
    GroupDivider()
    SwitchRow(S.t("notif_checkin"), Store.remindCheckin) { Store.update { remindCheckin = it } }
    GroupDivider()
    TextButton(
        onClick = { Notifications.show(ctx, 999999, S.t("app_title"), S.t("n_test"), adzan = true) },
        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
    ) { Text(S.t("notif_test")) }
}
