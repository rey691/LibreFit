/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 * Copyright (c) 2025-2026. The LibreFit Contributors
 *
 * LibreFit is subject to additional terms covering author attribution and trademark usage;
 * see the ADDITIONAL_TERMS.md and TRADEMARK_POLICY.md files in the project root.
 */

package org.librefit.enums

import androidx.annotation.StringRes
import org.librefit.R

/**
 * The body circumferences that can be tracked per measurement. Arms and legs are
 * tracked separately for the left and right side. Values are stored in centimeters.
 */
enum class CircumferenceType(
    val columnName: String,
    @StringRes val labelRes: Int
) {
    FOREARM_LEFT("forearmLeft", R.string.forearm_left),
    FOREARM_RIGHT("forearmRight", R.string.forearm_right),
    UPPER_ARM_LEFT("upperArmLeft", R.string.upper_arm_left),
    UPPER_ARM_RIGHT("upperArmRight", R.string.upper_arm_right),
    THIGH_LEFT("thighLeft", R.string.thigh_left),
    THIGH_RIGHT("thighRight", R.string.thigh_right),
    CALF_LEFT("calfLeft", R.string.calf_left),
    CALF_RIGHT("calfRight", R.string.calf_right),
    HIP("hip", R.string.hip),
    WAIST("waist", R.string.waist),
    CHEST("chest", R.string.chest),
    SHOULDER("shoulder", R.string.shoulder);

    companion object {
        fun fromColumnName(name: String): CircumferenceType? {
            return entries.firstOrNull { it.columnName == name }
        }
    }
}
