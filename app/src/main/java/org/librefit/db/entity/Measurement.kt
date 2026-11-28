/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 * Copyright (c) 2025-2026. The LibreFit Contributors
 *
 * LibreFit is subject to additional terms covering author attribution and trademark usage;
 * see the ADDITIONAL_TERMS.md and TRADEMARK_POLICY.md files in the project root.
 */

package org.librefit.db.entity

import androidx.annotation.IntRange
import androidx.room.Entity
import androidx.room.PrimaryKey
import org.librefit.enums.CircumferenceType
import org.librefit.models.Weight
import java.time.LocalDateTime

@Entity(tableName = "measurements")
data class Measurement(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val bodyWeight: Weight = Weight.zero(),
    @get:IntRange(0, 100) val bodyFatPercentage: Int = 0,
    @get:IntRange(0, 100) val muscleMassPercentage: Int = 0,
    val forearmLeft: Double = 0.0,
    val forearmRight: Double = 0.0,
    val upperArmLeft: Double = 0.0,
    val upperArmRight: Double = 0.0,
    val thighLeft: Double = 0.0,
    val thighRight: Double = 0.0,
    val calfLeft: Double = 0.0,
    val calfRight: Double = 0.0,
    val hip: Double = 0.0,
    val waist: Double = 0.0,
    val chest: Double = 0.0,
    val shoulder: Double = 0.0,
    val date: LocalDateTime = LocalDateTime.now(),
    val notes: String = ""
) {

    /**
     * The recorded circumferences in centimeters as (type, value) pairs with a
     * value greater than 0.
     */
    val circumferences: List<Pair<CircumferenceType, Double>>
        get() = CircumferenceType.entries.mapNotNull { type ->
            circumferenceValue(type, this).takeIf { it > 0.0 }?.let { type to it }
        }

    companion object {
        fun circumferenceValue(type: CircumferenceType, measurement: Measurement): Double {
            return with(measurement) {
                when (type) {
                    CircumferenceType.FOREARM_LEFT -> forearmLeft
                    CircumferenceType.FOREARM_RIGHT -> forearmRight
                    CircumferenceType.UPPER_ARM_LEFT -> upperArmLeft
                    CircumferenceType.UPPER_ARM_RIGHT -> upperArmRight
                    CircumferenceType.THIGH_LEFT -> thighLeft
                    CircumferenceType.THIGH_RIGHT -> thighRight
                    CircumferenceType.CALF_LEFT -> calfLeft
                    CircumferenceType.CALF_RIGHT -> calfRight
                    CircumferenceType.HIP -> hip
                    CircumferenceType.WAIST -> waist
                    CircumferenceType.CHEST -> chest
                    CircumferenceType.SHOULDER -> shoulder
                }
            }
        }
    }
}
