/*
 * SPDX-License-Identifier: Apache-2.0
 * Copyright 2026 Aaron Kreis (aaron.de)
 */
package de.aaron.moonlight.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import de.aaron.moonlight.R

/** Farben des Designs "Dämmerung" */
object Dusk {
    val Top = Color(0xFF3B2F6B)
    val Mid = Color(0xFF7A4F8E)
    val Bottom = Color(0xFF9E5E86)
    val Text = Color(0xFFFFF6F8)
    val TextSoft = Color(0xFFF6E6F0)
    val Card = Color(0x612E1E50) // rgba(46,30,80,0.38)
    val Light = Color(0x26FFFFFF) // rgba(255,255,255,0.15)
    val Bar = Color(0x8C2E1E50) // rgba(46,30,80,0.55)
    val BarActive = Color(0x38FFFFFF) // rgba(255,255,255,0.22)
    val ButtonText = Color(0xFF5A3570)
    val Plum = Color(0xFF7A4F8E)
    val PlumText = Color(0xFF5A2F6E)
    val Chevron = Color(0xFFB79BC9)
    val Pink = Color(0xFFFFC2D6)
    val Berry = Color(0xFFC2185B)
    val Undo = Color(0xFF8E2F6B)
    val NightButton = Color(0xFF6B3A6E)
    val Moon = Color(0xFFFFE9B8)
    val Rose = Color(0xFFFFD6E4)
    val Cheek = Color(0xFFF4A7C0)
    val Overlay = Color(0x73140E28) // rgba(20,14,40,0.45)

    val background = Brush.verticalGradient(0f to Top, 0.45f to Mid, 1f to Bottom)
}

@OptIn(ExperimentalTextApi::class)
private fun nunito(w: Int) = Font(R.font.nunito, FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w)))

@OptIn(ExperimentalTextApi::class)
val Nunito = FontFamily(nunito(400), nunito(600), nunito(700), nunito(800))

private val typo = Typography(
    displaySmall = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.ExtraBold, fontSize = 34.sp, lineHeight = 40.sp, color = Dusk.Text),
    headlineSmall = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, lineHeight = 28.sp),
    titleMedium = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, lineHeight = 23.sp),
    titleSmall = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 23.sp),
    bodyMedium = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.Bold, fontSize = 15.sp),
    labelMedium = TextStyle(fontFamily = Nunito, fontWeight = FontWeight.Bold, fontSize = 12.sp)
)

private val colors = darkColorScheme(
    primary = Color.White, onPrimary = Dusk.ButtonText,
    secondary = Dusk.Pink, background = Dusk.Top, surface = Dusk.Card,
    onBackground = Dusk.Text, onSurface = Dusk.Text, surfaceVariant = Dusk.Light, onSurfaceVariant = Dusk.TextSoft,
    error = Color(0xFFFFB4C8)
)

@Composable
fun MoonlightTheme(content: @Composable () -> Unit) = MaterialTheme(colorScheme = colors, typography = typo, content = content)
