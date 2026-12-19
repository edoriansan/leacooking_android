package com.android.leacooking.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import com.android.leacooking.R

// Police unique de l'application
val customFontFamily = FontFamily(
    Font(R.font.lora)
)

private val materialTypography = Typography()

private fun TextStyle.withAppFont() = copy(fontFamily = customFontFamily)

// Tous les styles Material (textes, boutons, champs, barre du haut...) utilisent la police de l'app
val customTypography = Typography(
    displayLarge = materialTypography.displayLarge.withAppFont(),
    displayMedium = materialTypography.displayMedium.withAppFont(),
    displaySmall = materialTypography.displaySmall.withAppFont(),
    headlineLarge = materialTypography.headlineLarge.withAppFont(),
    headlineMedium = materialTypography.headlineMedium.withAppFont(),
    headlineSmall = materialTypography.headlineSmall.withAppFont(),
    titleLarge = materialTypography.titleLarge.withAppFont(),
    titleMedium = materialTypography.titleMedium.withAppFont(),
    titleSmall = materialTypography.titleSmall.withAppFont(),
    bodyLarge = materialTypography.bodyLarge.withAppFont(),
    bodyMedium = materialTypography.bodyMedium.withAppFont(),
    bodySmall = materialTypography.bodySmall.withAppFont(),
    labelLarge = materialTypography.labelLarge.withAppFont(),
    labelMedium = materialTypography.labelMedium.withAppFont(),
    labelSmall = materialTypography.labelSmall.withAppFont(),
)
