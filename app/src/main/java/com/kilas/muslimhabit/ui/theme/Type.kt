package com.kilas.muslimhabit.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.kilas.muslimhabit.R

@OptIn(ExperimentalTextApi::class)
private fun jakarta(w: Int) = Font(
    R.font.plus_jakarta_sans,
    weight = FontWeight(w),
    variationSettings = FontVariation.Settings(FontVariation.weight(w)),
)

/** Plus Jakarta Sans (variable) — huruf antarmuka. */
val Jakarta = FontFamily(jakarta(400), jakarta(500), jakarta(600), jakarta(700))

/** Amiri — khusus teks Arab (dzikir). */
val Amiri = FontFamily(Font(R.font.amiri_regular))

/** Angka tabular agar jam & hitungan tidak "bergoyang". */
const val TABULAR = "tnum"

private fun style(size: Int, line: Int, w: Int, track: Double = 0.0) = TextStyle(
    fontFamily = Jakarta,
    fontWeight = FontWeight(w),
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = track.em,
)

// Skala ~1.2: 12 · 14 · 16 · 17 · 20 · 24 · 30 · 40
val Typography = Typography(
    displayLarge = style(56, 60, 600, -0.03),
    displayMedium = style(48, 52, 600, -0.025),
    displaySmall = style(40, 44, 600, -0.02),
    headlineLarge = style(30, 36, 600, -0.015),
    headlineMedium = style(26, 32, 600, -0.01),
    headlineSmall = style(24, 30, 600, -0.01),
    titleLarge = style(20, 26, 600, -0.005),
    titleMedium = style(17, 24, 600),
    titleSmall = style(14, 20, 600),
    bodyLarge = style(16, 24, 400),
    bodyMedium = style(14, 20, 400),
    bodySmall = style(12, 17, 400, 0.005),
    labelLarge = style(14, 20, 500),
    labelMedium = style(12, 16, 500, 0.01),
    labelSmall = style(11, 14, 500, 0.02),
)
