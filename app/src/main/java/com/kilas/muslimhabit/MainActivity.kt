package com.kilas.muslimhabit

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.kilas.muslimhabit.ui.theme.MuslimHabitTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Store.init(this)
        Notifications.createChannels(this)
        // Jadwal sholat berubah tiap hari: perbarui alarm setiap aplikasi dibuka.
        Notifications.reschedule(this)
        enableEdgeToEdge()
        setContent { IstiqomahApp() }
    }
}

@Composable
fun IstiqomahApp() {
    val direction = if (Store.lang == "ar") LayoutDirection.Rtl else LayoutDirection.Ltr
    MuslimHabitTheme {
        CompositionLocalProvider(LocalLayoutDirection provides direction) {
            var tab by rememberSaveable { mutableIntStateOf(0) }
            val tabs = listOf(
                NavGlyph.TODAY to "nav_today",
                NavGlyph.STATS to "nav_stats",
                NavGlyph.TASBIH to "nav_tasbih",
                NavGlyph.SETTINGS to "nav_settings",
            )
            val cs = MaterialTheme.colorScheme
            Scaffold(
                containerColor = cs.background,
                // Tiap layar mengatur sendiri jarak status bar (langit di Beranda menembus ke atas).
                contentWindowInsets = WindowInsets(0),
                bottomBar = {
                    NavigationBar(containerColor = cs.surface, tonalElevation = 0.dp) {
                        tabs.forEachIndexed { i, (glyph, key) ->
                            val selected = tab == i
                            val tint = if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant
                            NavigationBarItem(
                                selected = selected,
                                onClick = { tab = i },
                                icon = { NavIcon(glyph, tint, if (selected) cs.primaryContainer else cs.surface) },
                                label = { Text(S.t(key), style = MaterialTheme.typography.labelMedium) },
                                colors = NavigationBarItemDefaults.colors(
                                    indicatorColor = cs.primaryContainer,
                                    selectedTextColor = cs.onSurface,
                                    unselectedTextColor = cs.onSurfaceVariant,
                                ),
                            )
                        }
                    }
                },
            ) { padding ->
                Box(Modifier.padding(bottom = padding.calculateBottomPadding())) {
                    when (tab) {
                        0 -> HomeScreen()
                        1 -> StatsScreen()
                        2 -> TasbihScreen()
                        else -> SettingsScreen()
                    }
                }
            }
        }
    }
}
