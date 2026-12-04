package com.kilas.muslimhabit.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Lapis,
    onPrimary = Color.White,
    primaryContainer = LapisMuda,
    onPrimaryContainer = LapisTua,
    secondary = Kabut,
    onSecondary = Color.White,
    secondaryContainer = SiangVarian,
    onSecondaryContainer = Malam,
    tertiary = Senja,
    onTertiary = Color.White,
    tertiaryContainer = SenjaMuda,
    onTertiaryContainer = Color(0xFF4A1A2E),
    background = Siang,
    onBackground = Malam,
    surface = SiangPermukaan,
    onSurface = Malam,
    surfaceVariant = SiangVarian,
    onSurfaceVariant = Kabut,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = SiangPermukaan,
    surfaceContainer = SiangPermukaan,
    surfaceContainerHigh = Color.White,
    surfaceContainerHighest = SiangVarian,
    outline = Color(0xFF8E96AD),
    outlineVariant = KabutGaris,
)

private val DarkColors = darkColorScheme(
    primary = LapisTerang,
    onPrimary = LapisTua,
    primaryContainer = LapisKontainerGelap,
    onPrimaryContainer = LapisMuda,
    secondary = KabutTerang,
    onSecondary = Malam,
    secondaryContainer = MalamVarian,
    onSecondaryContainer = BulanTeks,
    tertiary = SenjaTerang,
    onTertiary = Color(0xFF4A1A2E),
    tertiaryContainer = SenjaKontainerGelap,
    onTertiaryContainer = SenjaMuda,
    background = MalamLatar,
    onBackground = BulanTeks,
    surface = MalamPermukaan,
    onSurface = BulanTeks,
    surfaceVariant = MalamVarian,
    onSurfaceVariant = KabutTerang,
    surfaceContainerLowest = MalamLatar,
    surfaceContainerLow = MalamPermukaan,
    surfaceContainer = MalamPermukaan,
    surfaceContainerHigh = MalamVarian,
    surfaceContainerHighest = MalamVarian,
    outline = Color(0xFF5A668A),
    outlineVariant = KabutGarisGelap,
)

/** Warna tambahan di luar skema Material. */
@Immutable
data class ExtraColors(
    /** Emas: hanya untuk "selesai" dan streak. */
    val gold: Color,
    /** Emas yang cukup kontras untuk teks kecil. */
    val goldText: Color,
    val isDark: Boolean,
)

val LocalExtra = staticCompositionLocalOf { ExtraColors(Emas, EmasTeks, false) }

object Extra {
    val colors: ExtraColors @Composable get() = LocalExtra.current
}

@Composable
fun MuslimHabitTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val extra = if (darkTheme) ExtraColors(EmasTerang, EmasTerang, true) else ExtraColors(Emas, EmasTeks, false)
    CompositionLocalProvider(LocalExtra provides extra) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = Typography,
            content = content,
        )
    }
}
