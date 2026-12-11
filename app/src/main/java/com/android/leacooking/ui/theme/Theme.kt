package com.android.leacooking.ui.theme

import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.isSystemInDarkTheme

private val DarkColorScheme = darkColorScheme(
    primary = Purple80,
    secondary = PurpleGrey80,
    tertiary = Pink80
)

// Les composants Material (boutons, FAB, champs, menus, indicateurs...) prennent le rose de l'app
val LightColorScheme = lightColorScheme(
    primary = LeaPink,
    onPrimary = OnLeaPink,
    primaryContainer = LeaPink,
    onPrimaryContainer = OnLeaPink,
    secondary = LeaPink,
    onSecondary = OnLeaPink,
    secondaryContainer = LeaPinkLight,
    onSecondaryContainer = OnLeaPink,
    tertiary = LeaPink,
    onTertiary = OnLeaPink,
    tertiaryContainer = LeaPinkLight,
    onTertiaryContainer = OnLeaPink,
    surfaceTint = LeaPink
)

@Composable
fun LeaCookingTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = customTypography,
        content = content
    )
}
