/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 * Copyright (c) 2025-2026. The LibreFit Contributors
 *
 * LibreFit is subject to additional terms covering author attribution and trademark usage;
 * see the ADDITIONAL_TERMS.md and TRADEMARK_POLICY.md files in the project root.
 */

package org.librefit.util

import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import org.librefit.ui.models.UiExerciseDC
import org.librefit.ui.models.UiExerciseWithSets
import org.librefit.ui.models.UiWorkoutWithExercisesAndSets

/**
 * Serializable representations used to export exercises and workouts as JSON.
 */
object WorkoutJsonExporter {

    @Serializable
    data class ExportedSet(
        val loadInKilograms: Double,
        val reps: Int,
        val elapsedTime: Int,
        val completed: Boolean
    )

    @Serializable
    data class ExportedExercise(
        val idExerciseDC: String,
        val name: String,
        val notes: String,
        val setMode: String,
        val restTime: Int,
        val muscleScores: Map<String, Int> = emptyMap(),
        val sets: List<ExportedSet> = emptyList()
    )

    @Serializable
    data class ExportedWorkout(
        val title: String,
        val notes: String,
        val state: String,
        val timeElapsed: Int,
        val folder: String,
        val created: String,
        val completed: String,
        val exercises: List<ExportedExercise>
    )

    private val json = Json { prettyPrint = true }

    fun exercisesToJson(exercises: List<UiExerciseDC>): String {
        return json.encodeToString(
            ListSerializer(ExportedExercise.serializer()),
            exercises.map { it.toExported() }
        )
    }

    fun workoutsToJson(workouts: List<UiWorkoutWithExercisesAndSets>): String {
        return json.encodeToString(
            ListSerializer(ExportedWorkout.serializer()),
            workouts.map { it.toExported() }
        )
    }

    private fun UiExerciseDC.toExported(): ExportedExercise {
        return ExportedExercise(
            idExerciseDC = id,
            name = name,
            notes = "",
            setMode = "",
            restTime = 0,
            muscleScores = muscleScores.mapKeys { it.key.name }
        )
    }

    private fun UiWorkoutWithExercisesAndSets.toExported(): ExportedWorkout {
        return ExportedWorkout(
            title = workout.title,
            notes = workout.notes,
            state = workout.state.name,
            timeElapsed = workout.timeElapsed,
            folder = workout.folder,
            created = workout.created.toString(),
            completed = workout.completed.toString(),
            exercises = exercisesWithSets.map { it.toExported() }
        )
    }

    private fun UiExerciseWithSets.toExported(): ExportedExercise {
        return ExportedExercise(
            idExerciseDC = exercise.idExerciseDC,
            name = exerciseDC.name,
            notes = exercise.notes,
            setMode = exercise.setMode.name,
            restTime = exercise.restTime,
            muscleScores = exerciseDC.muscleScores.mapKeys { it.key.name },
            sets = sets.map { set ->
                ExportedSet(
                    loadInKilograms = set.load.inKilograms,
                    reps = set.reps,
                    elapsedTime = set.elapsedTime,
                    completed = set.completed
                )
            }
        )
    }
}
