package com.example.bahrainspeedcamera.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.DeviceFontFamilyName
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** Motorway-sign blues, with the red and white of the Bahrain flag kept for speed limits and warnings. */
object Sign {
    val Night = Color(0xFF08132B)
    val Panel = Color(0xFF10224A)
    val Raised = Color(0xFF1C3570)
    val Line = Color(0xFF34508F)
    val Ink = Color(0xFFFFFFFF)
    val Soft = Color(0xFFB2C0DE)
    val Link = Color(0xFF8DBBFF)
    val Red = Color(0xFFC8102E)
    val RedText = Color(0xFFFF8A8F)
    val Amber = Color(0xFFFFC145)
    val Clear = Color(0xFF5BD998)
}

/** Narrow, heavy numerals like the ones on road signs. Falls back to Roboto where it's missing. */
val SignFace = FontFamily(Font(DeviceFontFamilyName("sans-serif-condensed"), FontWeight.Bold))

val NumberStyle = TextStyle(fontFamily = SignFace, fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum")

private val Colors = darkColorScheme(
    primary = Sign.Link, onPrimary = Sign.Night,
    primaryContainer = Sign.Raised, onPrimaryContainer = Sign.Ink,
    secondaryContainer = Sign.Raised, onSecondaryContainer = Sign.Ink,
    background = Sign.Night, onBackground = Sign.Ink,
    surface = Sign.Night, onSurface = Sign.Ink,
    surfaceVariant = Sign.Panel, onSurfaceVariant = Sign.Soft,
    surfaceContainer = Sign.Panel, surfaceContainerHigh = Sign.Panel, surfaceContainerHighest = Sign.Raised,
    outline = Sign.Line, outlineVariant = Sign.Line,
    error = Sign.RedText, onError = Sign.Night,
)

private val Type = Typography(
    headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 32.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 23.sp),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
)

@Composable
fun BahrainSpeedCameraTheme(content: @Composable () -> Unit) =
    MaterialTheme(colorScheme = Colors, typography = Type, content = content)
