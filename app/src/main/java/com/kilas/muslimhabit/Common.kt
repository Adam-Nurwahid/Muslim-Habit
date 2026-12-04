package com.kilas.muslimhabit

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kilas.muslimhabit.ui.theme.TABULAR
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime

// ---------- format ----------
fun hhmm(t: LocalDateTime) = "%02d:%02d".format(t.hour, t.minute)

fun gregorianLabel(d: LocalDate) =
    "${S.weekdays[d.dayOfWeek.value - 1]}, ${d.dayOfMonth} ${S.months[d.monthValue - 1]} ${d.year}"

fun hijriLabel(h: HijriDate) = "${h.day} ${S.hijriMonths[h.month - 1]} ${h.year} H"

fun durationLabel(d: Duration): String {
    val h = d.toHours()
    val m = d.toMinutes() % 60
    return if (h > 0) "%d:%02d".format(h, m) else "$m min"
}

fun sectionTitle(k: HabitKind) = S.t(
    when (k) {
        HabitKind.PRAYER -> "sec_prayer"
        HabitKind.SUNNAH -> "sec_sunnah"
        HabitKind.QURAN -> "sec_quran"
        HabitKind.DZIKIR -> "sec_dzikir"
        HabitKind.CHARITY -> "sec_charity"
        HabitKind.CUSTOM -> "sec_custom"
    },
)

// ---------- tata letak ----------
val ScreenPadding = 20.dp
private val GroupShape = RoundedCornerShape(20.dp)

/** Judul kelompok: kecil, warna kabut, huruf biasa (bukan kapital semua). */
@Composable
fun SectionHeader(text: String, modifier: Modifier = Modifier, trailing: @Composable (() -> Unit)? = null) {
    Row(
        modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 22.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text,
            Modifier.weight(1f),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        trailing?.invoke()
    }
}

/** Satu permukaan untuk satu kelompok; baris di dalamnya dipisah garis tipis. */
@Composable
fun Group(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(GroupShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        content = content,
    )
}

@Composable
fun GroupDivider(inset: Dp = 18.dp) {
    HorizontalDivider(Modifier.padding(start = inset), thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
}

// ---------- kontrol ----------
@Composable
fun SwitchRow(
    title: String,
    checked: Boolean,
    subtitle: String? = null,
    enabled: Boolean = true,
    onChange: (Boolean) -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, role = Role.Switch) { onChange(!checked) }
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled,
            colors = SwitchDefaults.colors(uncheckedBorderColor = MaterialTheme.colorScheme.outlineVariant),
        )
    }
}

/** Baris pilihan: label di awal, nilai terpilih di akhir, membuka daftar. */
@Composable
fun <T> Picker(label: String, selected: T, options: List<Pair<T, String>>, onSelect: (T) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val cs = MaterialTheme.colorScheme
    Box {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(role = Role.DropdownList) { open = true }
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (label.isNotEmpty()) {
                Text(label, Modifier.weight(1f).padding(end = 12.dp), style = MaterialTheme.typography.bodyLarge)
            }
            Text(
                options.firstOrNull { it.first == selected }?.second.orEmpty(),
                Modifier.then(if (label.isEmpty()) Modifier.weight(1f) else Modifier),
                style = MaterialTheme.typography.labelLarge,
                color = cs.primary,
                textAlign = if (label.isEmpty()) TextAlign.Center else TextAlign.End,
            )
            Spacer(Modifier.width(6.dp))
            Chevron(cs.primary)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEach { (value, text) ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text,
                            fontWeight = if (value == selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (value == selected) cs.primary else Color.Unspecified,
                        )
                    },
                    onClick = { onSelect(value); open = false },
                )
            }
        }
    }
}

@Composable
private fun Chevron(color: Color) {
    Canvas(Modifier.size(10.dp, 6.dp)) {
        val p = Path().apply {
            moveTo(0f, 0f); lineTo(size.width / 2, size.height); lineTo(size.width, 0f)
        }
        drawPath(p, color, style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

/** Cincin centang: kosong = garis tipis; selesai = terisi lapis dengan centang. */
@Composable
fun CheckRing(checked: Boolean, onToggle: () -> Unit, label: String, enabled: Boolean = true) {
    val cs = MaterialTheme.colorScheme
    val fill by animateFloatAsState(if (checked) 1f else 0f, tween(220), label = "check")
    Box(
        Modifier
            .size(44.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Checkbox, onClick = onToggle)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(26.dp)) {
            val r = size.minDimension / 2
            drawCircle(cs.outline.copy(alpha = 0.55f * (1 - fill)), r - 1.dp.toPx(), style = Stroke(1.6.dp.toPx()))
            if (fill > 0f) {
                drawCircle(cs.primary, r * fill)
                val p = Path().apply {
                    moveTo(size.width * 0.29f, size.height * 0.52f)
                    lineTo(size.width * 0.44f, size.height * 0.67f)
                    lineTo(size.width * 0.72f, size.height * 0.37f)
                }
                drawPath(
                    p, cs.onPrimary.copy(alpha = fill),
                    style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }
        }
    }
}

/** Penghitung ringkas: − nilai/target + */
@Composable
fun Stepper(value: Int, target: Int, done: Boolean, onMinus: () -> Unit, onPlus: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Row(
        Modifier
            .clip(CircleShape)
            .border(1.dp, if (done) cs.primary else cs.outlineVariant, CircleShape),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StepButton("−", enabled = value > 0, onMinus)
        Text(
            "$value/$target",
            Modifier.defaultMinSize(minWidth = 44.dp),
            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = TABULAR),
            color = if (done) cs.primary else cs.onSurface,
            fontWeight = if (done) FontWeight.SemiBold else FontWeight.Medium,
            textAlign = TextAlign.Center,
        )
        StepButton("+", enabled = true, onPlus)
    }
}

@Composable
private fun StepButton(sign: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(40.dp).clip(CircleShape).clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            sign,
            style = MaterialTheme.typography.titleMedium,
            color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        )
    }
}

/** Pil pilihan untuk segmen kecil (target tasbih, adzan per sholat). */
@Composable
fun Pill(text: String, selected: Boolean, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Box(
        Modifier
            .height(36.dp)
            .clip(CircleShape)
            .background(if (selected) cs.primary else Color.Transparent)
            .border(1.dp, if (selected) cs.primary else cs.outlineVariant, CircleShape)
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = TABULAR),
            color = if (selected) cs.onPrimary else cs.onSurface,
        )
    }
}

// ---------- ikon garis untuk navigasi (pengganti emoji) ----------
enum class NavGlyph { TODAY, STATS, TASBIH, SETTINGS }

@Composable
fun NavIcon(glyph: NavGlyph, color: Color, background: Color) {
    Canvas(Modifier.size(24.dp)) {
        val s = size.width
        val stroke = Stroke(1.7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (glyph) {
            // Matahari di ufuk: garis cakrawala + setengah lingkaran.
            NavGlyph.TODAY -> {
                drawLine(color, Offset(s * 0.12f, s * 0.70f), Offset(s * 0.88f, s * 0.70f), stroke.width, StrokeCap.Round)
                drawArc(color, 180f, 180f, false, Offset(s * 0.28f, s * 0.38f), Size(s * 0.44f, s * 0.44f), style = stroke)
                drawLine(color, Offset(s * 0.5f, s * 0.14f), Offset(s * 0.5f, s * 0.24f), stroke.width, StrokeCap.Round)
                drawLine(color, Offset(s * 0.2f, s * 0.30f), Offset(s * 0.26f, s * 0.36f), stroke.width, StrokeCap.Round)
                drawLine(color, Offset(s * 0.8f, s * 0.30f), Offset(s * 0.74f, s * 0.36f), stroke.width, StrokeCap.Round)
                drawLine(color, Offset(s * 0.32f, s * 0.84f), Offset(s * 0.68f, s * 0.84f), stroke.width, StrokeCap.Round)
            }
            // Tiga batang.
            NavGlyph.STATS -> {
                listOf(0.25f to 0.55f, 0.5f to 0.22f, 0.75f to 0.40f).forEach { (x, top) ->
                    drawLine(color, Offset(s * x, s * 0.82f), Offset(s * x, s * top), stroke.width * 1.25f, StrokeCap.Round)
                }
            }
            // Untaian butir tasbih.
            NavGlyph.TASBIH -> {
                val c = Offset(s / 2, s * 0.44f)
                val r = s * 0.30f
                for (i in 0 until 9) {
                    val a = Math.toRadians(90.0 + 30 + i * 33.75)
                    drawCircle(color, s * 0.06f, Offset(c.x + r * kotlin.math.cos(a).toFloat(), c.y - r * kotlin.math.sin(a).toFloat()))
                }
                drawLine(color, Offset(s / 2, s * 0.74f), Offset(s / 2, s * 0.92f), stroke.width, StrokeCap.Round)
            }
            // Dua penggeser.
            NavGlyph.SETTINGS -> {
                listOf(0.34f to 0.36f, 0.66f to 0.64f).forEach { (y, knob) ->
                    drawLine(color, Offset(s * 0.14f, s * y), Offset(s * 0.86f, s * y), stroke.width, StrokeCap.Round)
                    drawCircle(background, s * 0.10f, Offset(s * knob, s * y))
                    drawCircle(color, s * 0.10f, Offset(s * knob, s * y), style = stroke)
                }
            }
        }
    }
}
