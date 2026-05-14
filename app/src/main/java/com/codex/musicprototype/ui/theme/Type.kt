package com.codex.musicprototype.ui.theme

import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable

@Composable
fun appTypography(): Typography {
    val density = LocalDensity.current
    val scale = (density.fontScale * 0.92f).coerceIn(0.84f, 1.24f)
    return Typography().run {
        copy(
            displayLarge = displayLarge.copy(fontFamily = FontFamily.Default, fontSize = (displayLarge.fontSize.value * scale).sp),
            displayMedium = displayMedium.copy(fontFamily = FontFamily.Default, fontSize = (displayMedium.fontSize.value * scale).sp),
            displaySmall = displaySmall.copy(fontFamily = FontFamily.Default, fontSize = (displaySmall.fontSize.value * scale).sp),
            headlineLarge = headlineLarge.copy(fontFamily = FontFamily.Default, fontSize = (headlineLarge.fontSize.value * scale).sp),
            headlineMedium = headlineMedium.copy(fontFamily = FontFamily.Default, fontSize = (headlineMedium.fontSize.value * scale).sp),
            headlineSmall = headlineSmall.copy(fontFamily = FontFamily.Default, fontSize = (headlineSmall.fontSize.value * scale).sp),
            titleLarge = titleLarge.copy(fontFamily = FontFamily.Default, fontSize = (titleLarge.fontSize.value * scale).sp),
            titleMedium = titleMedium.copy(fontFamily = FontFamily.Default, fontSize = (titleMedium.fontSize.value * scale).sp),
            titleSmall = titleSmall.copy(fontFamily = FontFamily.Default, fontSize = (titleSmall.fontSize.value * scale).sp),
            bodyLarge = bodyLarge.copy(fontFamily = FontFamily.Default, fontSize = (bodyLarge.fontSize.value * scale).sp),
            bodyMedium = bodyMedium.copy(fontFamily = FontFamily.Default, fontSize = (bodyMedium.fontSize.value * scale).sp),
            bodySmall = bodySmall.copy(fontFamily = FontFamily.Default, fontSize = (bodySmall.fontSize.value * scale).sp),
            labelLarge = labelLarge.copy(fontFamily = FontFamily.Default, fontSize = (labelLarge.fontSize.value * scale).sp),
            labelMedium = labelMedium.copy(fontFamily = FontFamily.Default, fontSize = (labelMedium.fontSize.value * scale).sp),
            labelSmall = labelSmall.copy(fontFamily = FontFamily.Default, fontSize = (labelSmall.fontSize.value * scale).sp)
        )
    }
}
