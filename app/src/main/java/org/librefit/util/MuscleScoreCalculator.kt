/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 * Copyright (c) 2025-2026. The LibreFit Contributors
 *
 * LibreFit is subject to additional terms covering author attribution and trademark usage;
 * see the ADDITIONAL_TERMS.md and TRADEMARK_POLICY.md files in the project root.
 */

package org.librefit.util

import org.librefit.enums.exercise.Muscle
import org.librefit.ui.models.UiExerciseWithSets

/**
 * Aggregates per-muscle scores of exercises, taking the number of performed sets into account.
 *
 * The scores of a single exercise rate how strongly it trains a [Muscle] on a 0-9 scale.
 * The first set of an exercise contributes the full score; every additional set contributes
 * only half of the previous one (floored), e.g. a score of 9 gives 9 + 4 + 2 + 1 + 0 ...
 * across the sets. Summing the contributions of every exercise of a workout plan gives the
 * plan's total load per muscle group.
 */
object MuscleScoreCalculator {

    /**
     * The muscle groups used by the user's exercise rating table, in display order.
     */
    val ratedMuscles: List<Muscle> = listOf(
        Muscle.LATS,
        Muscle.TRAPS,
        Muscle.LOWER_BACK,
        Muscle.CHEST,
        Muscle.SHOULDERS,
        Muscle.BICEPS,
        Muscle.FOREARMS,
        Muscle.TRICEPS,
        Muscle.ABDOMINALS,
        Muscle.QUADRICEPS,
        Muscle.HAMSTRINGS,
        Muscle.GLUTES,
        Muscle.CALVES
    )

    /**
     * Sums the decayed scores of all given exercises per [Muscle]. Each set after the first
     * halves the exercise's score (floored). Muscles with a total score of 0 are omitted.
     */
    fun aggregate(exercises: List<UiExerciseWithSets>): Map<Muscle, Int> {
        val totals = mutableMapOf<Muscle, Int>()
        for (entry in exercises) {
            val sets = entry.sets.size
            if (sets == 0) continue
            for ((muscle, score) in entry.exerciseDC.muscleScores) {
                var contribution = 0
                var current = score
                repeat(minOf(sets, 31)) {
                    if (current > 0) {
                        contribution += current
                        current /= 2
                    }
                }
                if (contribution > 0) {
                    totals[muscle] = (totals[muscle] ?: 0) + contribution
                }
            }
        }
        return totals.filterValues { it > 0 }
    }
}
