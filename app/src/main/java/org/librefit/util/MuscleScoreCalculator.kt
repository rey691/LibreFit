/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 * Copyright (c) 2025-2026. The LibreFit Contributors
 *
 * LibreFit is subject to additional terms covering author attribution and trademark usage;
 * see the ADDITIONAL_TERMS.md and TRADEMARK_POLICY.md files in the project root.
 */

package org.librefit.util

import org.librefit.enums.exercise.Muscle
import org.librefit.ui.models.UiExerciseDC

/**
 * Aggregates per-muscle scores of exercises.
 *
 * The scores of a single exercise rate how strongly it trains a [Muscle] on a 0-9 scale.
 * Summing the scores of every exercise of a workout plan gives the plan's total load
 * per muscle group.
 */
object MuscleScoreCalculator {

    /**
     * The muscle groups used by the user's exercise rating table, in display order.
     */
    val ratedMuscles: List<Muscle> = listOf(
        Muscle.LATS,
        Muscle.CHEST,
        Muscle.SHOULDERS,
        Muscle.BICEPS,
        Muscle.TRICEPS,
        Muscle.ABDOMINALS,
        Muscle.QUADRICEPS
    )

    /**
     * Sums the [UiExerciseDC.muscleScores] of all given exercises per [Muscle].
     * Muscles with a total score of 0 are omitted.
     */
    fun aggregate(exercises: List<UiExerciseDC>): Map<Muscle, Int> {
        val totals = mutableMapOf<Muscle, Int>()
        for (exercise in exercises) {
            for ((muscle, score) in exercise.muscleScores) {
                totals[muscle] = (totals[muscle] ?: 0) + score
            }
        }
        return totals.filterValues { it > 0 }
    }
}
