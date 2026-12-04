package com.kilas.muslimhabit

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kilas.muslimhabit.ui.theme.Extra
import com.kilas.muslimhabit.ui.theme.TABULAR
import java.time.LocalDate

@Composable
fun StatsScreen() {
    LazyColumn(
        Modifier.statusBarsPadding(),
        contentPadding = PaddingValues(start = ScreenPadding, end = ScreenPadding, top = 20.dp, bottom = 28.dp),
    ) {
        item {
            Text(S.t("nav_stats"), style = MaterialTheme.typography.headlineMedium)
            SectionHeader(S.t("overview"))
            Heatmap()
            Legend()
        }
        item {
            SectionHeader(S.t("last30"))
            Group {
                Store.habits.forEachIndexed { i, h ->
                    if (i > 0) GroupDivider()
                    HabitStatRow(h)
                }
            }
        }
    }
}

/** Kotak 5 minggu (35 hari): makin pekat lapis, makin lengkap ibadah hari itu. */
@Composable
private fun Heatmap() {
    val cs = MaterialTheme.colorScheme
    val today = LocalDate.now()
    val first = today.minusDays(34)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (dow in 0 until 7) {
                val d = first.plusDays(dow.toLong())
                Text(
                    S.weekdays[d.dayOfWeek.value - 1].take(if (Store.lang == "ar") 3 else 2),
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
            }
        }
        for (week in 0 until 5) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (dow in 0 until 7) {
                    val d = first.plusDays((week * 7 + dow).toLong())
                    val p = Store.dayProgress(d)
                    val shape = RoundedCornerShape(10.dp)
                    Box(
                        Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .background(heat(p), shape)
                            .then(if (d == today) Modifier.border(2.dp, cs.onSurface, shape) else Modifier),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "${d.dayOfMonth}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = TABULAR),
                            color = if (p > 0.5f) cs.onPrimary else cs.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun heat(p: Float): Color {
    val cs = MaterialTheme.colorScheme
    return if (p <= 0f) cs.surfaceVariant else lerp(cs.primaryContainer, cs.primary, p)
}

@Composable
private fun Legend() {
    Row(
        Modifier.fillMaxWidth().padding(top = 10.dp),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("0%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(6.dp))
        listOf(0f, 0.25f, 0.5f, 0.75f, 1f).forEach {
            Box(Modifier.padding(horizontal = 2.dp).size(12.dp).background(heat(it), RoundedCornerShape(3.dp)))
        }
        Spacer(Modifier.width(6.dp))
        Text("100%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun HabitStatRow(h: Habit) {
    val cs = MaterialTheme.colorScheme
    val today = LocalDate.now()
    val streak = Store.streak(h)
    Column(Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
        Row(verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Text(h.label, style = MaterialTheme.typography.bodyLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "${S.t("streak")} $streak",
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = TABULAR),
                        color = if (streak > 0) Extra.colors.goldText else cs.onSurfaceVariant,
                    )
                    Text(
                        "${S.t("best")} ${Store.bestStreak(h)} ${S.t("days")}",
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = TABULAR),
                        color = cs.onSurfaceVariant,
                    )
                }
            }
            Text(
                "${(Store.completion(h) * 100).toInt()}%",
                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = TABULAR),
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            for (i in 29 downTo 0) {
                val d = today.minusDays(i.toLong())
                val color = when {
                    Store.isDone(h, d) -> cs.primary
                    Store.isExcused(h, d) -> cs.tertiary.copy(alpha = 0.55f)
                    else -> cs.surfaceVariant
                }
                Box(Modifier.weight(1f).height(8.dp).background(color, RoundedCornerShape(2.dp)))
            }
        }
    }
}
