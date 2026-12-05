/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 * Copyright (c) 2025-2026. The LibreFit Contributors
 *
 * LibreFit is subject to additional terms covering author attribution and trademark usage;
 * see the ADDITIONAL_TERMS.md and TRADEMARK_POLICY.md files in the project root.
 */

package org.librefit.enums.userPreferences

/**
 * The color scheme (seed color) of the app theme.
 *
 * @see org.librefit.ui.theme.AppColorSchemes.kt for the generated color values.
 */
enum class AppColorScheme(val value: Int) : DialogPreference {
    AMBER(0),
    BLUE(1),
    GREEN(2),
    RED(3),
    PURPLE(4);
}
