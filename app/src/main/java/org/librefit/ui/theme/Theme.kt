/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 * Copyright (c) 2024-2026. The LibreFit Contributors
 *
 * LibreFit is subject to additional terms covering author attribution and trademark usage;
 * see the ADDITIONAL_TERMS.md and TRADEMARK_POLICY.md files in the project root.
 */

package org.librefit.ui.theme

// import androidx.compose.runtime.Immutable
// import androidx.compose.ui.graphics.Color
import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import org.librefit.enums.userPreferences.AppColorScheme
import org.librefit.enums.userPreferences.ThemeMode

private fun lightSchemeFor(scheme: AppColorScheme) = scheme.lightColors()

private fun darkSchemeFor(scheme: AppColorScheme) = scheme.darkColors()

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LibreFitTheme(
    dynamicColor: Boolean,
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    appColorScheme: AppColorScheme = AppColorScheme.AMBER,
    content: @Composable () -> Unit
) {
    val useDarkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val useDynamicColor = dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val colors = animateColorScheme(
        colorScheme = when {
            useDynamicColor && useDarkTheme -> dynamicDarkColorScheme(LocalContext.current)
            useDynamicColor && !useDarkTheme -> dynamicLightColorScheme(LocalContext.current)
            useDarkTheme -> darkSchemeFor(appColorScheme)
            else -> lightSchemeFor(appColorScheme)
        }
    )

    MaterialExpressiveTheme(
        colorScheme = colors,
        typography = AppTypography
    ) {
        val view = LocalView.current

        if (!view.isInEditMode) {
            SideEffect {
                val window = (view.context as Activity).window
                
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !useDarkTheme
                    isAppearanceLightNavigationBars = !useDarkTheme
                }
            }
        }
        content()
    }
}