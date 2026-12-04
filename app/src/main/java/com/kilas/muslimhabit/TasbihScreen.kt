package com.kilas.muslimhabit

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kilas.muslimhabit.ui.theme.Amiri
import com.kilas.muslimhabit.ui.theme.Extra
import com.kilas.muslimhabit.ui.theme.TABULAR
import kotlin.math.cos
import kotlin.math.sin

private val dzikirList = listOf(
    "سُبْحَانَ اللّٰهِ" to "Subhanallah",
    "الْحَمْدُ لِلّٰهِ" to "Alhamdulillah",
    "اللّٰهُ أَكْبَرُ" to "Allahu Akbar",
    "أَسْتَغْفِرُ اللّٰهَ" to "Astaghfirullah",
    "لَا إِلٰهَ إِلَّا اللّٰهُ" to "La ilaha illallah",
)
private val targets = listOf(33, 99, 100, 1000)
private const val BEADS = 33

@Composable
fun TasbihScreen() {
    var count by rememberSaveable { mutableIntStateOf(0) }
    var total by rememberSaveable { mutableIntStateOf(0) }
    var target by rememberSaveable { mutableIntStateOf(33) }
    var phrase by rememberSaveable { mutableIntStateOf(0) }
    val haptic = LocalHapticFeedback.current

    fun tap() {
        count++
        total++
        if (count == target) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            // Ala tasbih setelah sholat: 33x lalu lanjut ke dzikir berikutnya.
            if (target == 33) {
                count = 0
                phrase = (phrase + 1) % 3
            }
        } else {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    Column(
        Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = ScreenPadding, vertical = 20.dp),
    ) {
        Text(S.t("nav_tasbih"), style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            targets.forEach { t -> Pill("$t", target == t) { target = t; count = 0 } }
        }
        Spacer(Modifier.height(12.dp))
        Group {
            Picker(S.t("sec_dzikir"), phrase, dzikirList.mapIndexed { i, d -> i to d.second }) { phrase = it; count = 0 }
        }

        Spacer(Modifier.height(24.dp))
        Text(
            dzikirList[phrase].first,
            Modifier.fillMaxWidth(),
            fontFamily = Amiri,
            fontSize = 36.sp,
            lineHeight = 60.sp,
            textAlign = TextAlign.Center,
        )
        Text(
            dzikirList[phrase].second,
            Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )

        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            BeadRing(count, target, onTap = ::tap)
        }

        Text(
            S.t("tap_to_count"),
            Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "${S.t("total")} $total",
                Modifier.weight(1f),
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = TABULAR),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(onClick = { count = 0; total = 0 }) { Text(S.t("reset")) }
        }
    }
}

/**
 * Untaian 33 butir. Untuk target lebih dari 33, satu butir mewakili
 * beberapa hitungan. Semua butir jadi emas saat target tercapai.
 */
@Composable
private fun BeadRing(count: Int, target: Int, onTap: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val gold = Extra.colors.gold
    val complete = count >= target
    val lit = if (complete) BEADS else (count.toLong() * BEADS / target).toInt()

    Box(
        Modifier
            .fillMaxWidth(0.86f)
            .widthIn(max = 320.dp)
            .aspectRatio(1f)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onTap)
            .semantics { contentDescription = "${S.t("tap_to_count")}: $count / $target" },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2, size.height / 2)
            val r = size.minDimension / 2 - 12.dp.toPx()
            drawCircle(cs.outlineVariant, r, c, style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx()))
            for (i in 0 until BEADS) {
                // Mulai dari atas, searah jarum jam.
                val a = Math.toRadians(-90.0 + i * 360.0 / BEADS)
                val p = Offset(c.x + r * cos(a).toFloat(), c.y + r * sin(a).toFloat())
                val isLit = i < lit
                val isHead = !complete && i == lit - 1
                val color = when {
                    complete -> gold
                    isLit -> cs.primary
                    else -> cs.surfaceVariant
                }
                drawCircle(color, (if (isHead) 9 else 7).dp.toPx(), p)
                if (!isLit && !complete) drawCircle(cs.outlineVariant, 7.dp.toPx(), p, style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx()))
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "$count",
                style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = TABULAR),
                color = if (complete) Extra.colors.goldText else cs.onBackground,
            )
            Text(
                "/ $target",
                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = TABULAR),
                color = cs.onSurfaceVariant,
            )
        }
    }
}
