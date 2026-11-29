/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 * Copyright (c) 2025-2026. The LibreFit Contributors
 *
 * LibreFit is subject to additional terms covering author attribution and trademark usage;
 * see the ADDITIONAL_TERMS.md and TRADEMARK_POLICY.md files in the project root.
 */

package org.librefit

import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import org.librefit.enums.exercise.Muscle
import org.librefit.ui.models.UiExerciseDC
import org.librefit.ui.models.UiExerciseWithSets
import org.librefit.ui.models.UiSet
import org.librefit.util.MuscleScoreCalculator
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MuscleScoreCalculatorTest {

    private fun exerciseWithSets(
        id: String,
        scores: Map<Muscle, Int>,
        sets: Int
    ) = UiExerciseWithSets(
        exerciseDC = UiExerciseDC(id = id, muscleScores = scores),
        sets = List(sets) { UiSet() }.toImmutableList()
    )

    @Test
    fun `first set gives full score and each additional set halves it`() {
        val result = MuscleScoreCalculator.aggregate(
            listOf(exerciseWithSets("a", mapOf(Muscle.CHEST to 9), sets = 3))
        )

        assertEquals(9 + 4 + 2, result[Muscle.CHEST])
    }

    @Test
    fun `aggregate sums scores per muscle across exercises`() {
        val exercises = listOf(
            exerciseWithSets("a", mapOf(Muscle.CHEST to 8, Muscle.TRICEPS to 7), sets = 1),
            exerciseWithSets("b", mapOf(Muscle.CHEST to 6, Muscle.BICEPS to 4), sets = 1)
        )

        val result = MuscleScoreCalculator.aggregate(exercises)

        assertEquals(14, result[Muscle.CHEST])
        assertEquals(7, result[Muscle.TRICEPS])
        assertEquals(4, result[Muscle.BICEPS])
        assertEquals(3, result.size)
    }

    @Test
    fun `aggregate omits muscles without score`() {
        val exercises = listOf(
            exerciseWithSets("a", mapOf(Muscle.LATS to 8), sets = 1),
            exerciseWithSets("b", emptyMap(), sets = 1)
        )

        val result = MuscleScoreCalculator.aggregate(exercises)

        assertEquals(mapOf(Muscle.LATS to 8), result)
        assertFalse(result.containsKey(Muscle.CHEST))
    }

    @Test
    fun `exercises without sets do not contribute`() {
        val result = MuscleScoreCalculator.aggregate(
            listOf(exerciseWithSets("a", mapOf(Muscle.LATS to 8), sets = 0))
        )

        assertTrue(result.isEmpty())
    }

    @Test
    fun `rated muscles contain the thirteen user groups`() {
        val rated = MuscleScoreCalculator.ratedMuscles

        assertEquals(13, rated.size)
        assertTrue(
            rated.containsAll(
                setOf(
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
            )
        )
    }
}
