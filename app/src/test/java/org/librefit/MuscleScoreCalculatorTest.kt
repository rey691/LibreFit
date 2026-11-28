/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 * Copyright (c) 2025-2026. The LibreFit Contributors
 *
 * LibreFit is subject to additional terms covering author attribution and trademark usage;
 * see the ADDITIONAL_TERMS.md and TRADEMARK_POLICY.md files in the project root.
 */

package org.librefit

import org.librefit.enums.exercise.Muscle
import org.librefit.ui.models.UiExerciseDC
import org.librefit.util.MuscleScoreCalculator
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MuscleScoreCalculatorTest {

    @Test
    fun `aggregate sums scores per muscle across exercises`() {
        val exercises = listOf(
            UiExerciseDC(id = "a", muscleScores = mapOf(Muscle.CHEST to 8, Muscle.TRICEPS to 7)),
            UiExerciseDC(id = "b", muscleScores = mapOf(Muscle.CHEST to 6, Muscle.BICEPS to 4))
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
            UiExerciseDC(id = "a", muscleScores = mapOf(Muscle.LATS to 8)),
            UiExerciseDC(id = "b", muscleScores = emptyMap())
        )

        val result = MuscleScoreCalculator.aggregate(exercises)

        assertEquals(mapOf(Muscle.LATS to 8), result)
        assertFalse(result.containsKey(Muscle.CHEST))
    }

    @Test
    fun `rated muscles contain the seven user groups`() {
        val rated = MuscleScoreCalculator.ratedMuscles

        assertEquals(7, rated.size)
        assertTrue(rated.containsAll(setOf(Muscle.LATS, Muscle.CHEST, Muscle.QUADRICEPS)))
    }
}
