/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 * Copyright (c) 2025-2026. The LibreFit Contributors
 *
 * LibreFit is subject to additional terms covering author attribution and trademark usage;
 * see the ADDITIONAL_TERMS.md and TRADEMARK_POLICY.md files in the project root.
 */

package org.librefit.util

import kotlinx.collections.immutable.toImmutableList
import org.librefit.db.entity.ExerciseDC
import org.librefit.enums.WorkoutState
import org.librefit.models.Weight
import org.librefit.ui.models.UiExercise
import org.librefit.ui.models.UiExerciseWithSets
import org.librefit.ui.models.UiSet
import org.librefit.ui.models.UiWorkout
import org.librefit.ui.models.UiWorkoutWithExercisesAndSets
import org.librefit.ui.models.mappers.toUi
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.random.Random

/**
 * Exports workouts (completed workouts and routines) as CSV and parses such a CSV
 * back into workouts that can be added to the database.
 *
 * Each row represents one set:
 * `Workout;Ordner;Art;Notizen;Datum;Übung;Satz;Wiederholungen;Gewicht (kg);Abgeschlossen`
 */
object WorkoutCsv {

    private const val DELIMITER = ';'

    val header = listOf(
        "Workout",
        "Ordner",
        "Art",
        "Notizen",
        "Datum",
        "Übung",
        "Satz",
        "Wiederholungen",
        "Gewicht (kg)",
        "Abgeschlossen"
    )

    private val dateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE_TIME

    fun workoutsToCsv(workouts: List<UiWorkoutWithExercisesAndSets>): String {
        val lines = mutableListOf(Csv.join(header, DELIMITER))
        for (entry in workouts) {
            val workout = entry.workout
            val kind = if (workout.state == WorkoutState.ROUTINE) "Plan" else "Workout"
            for (exercise in entry.exercisesWithSets) {
                for ((index, set) in exercise.sets.withIndex()) {
                    lines.add(
                        Csv.join(
                            listOf(
                                workout.title,
                                workout.folder,
                                kind,
                                workout.notes,
                                workout.completed.format(dateTimeFormatter),
                                exercise.exerciseDC.name,
                                (index + 1).toString(),
                                set.reps.toString(),
                                formatLoad(set.load),
                                if (set.completed) "ja" else "nein"
                            ),
                            DELIMITER
                        )
                    )
                }
            }
        }
        return lines.joinToString("\n")
    }

    /**
     * Parses a workout CSV produced by [workoutsToCsv] and groups its rows back into
     * workouts. [resolveExercise] maps an exercise name to its dataset entry; a fallback
     * entry is created for names that are not in the dataset yet.
     */
    fun csvToWorkouts(
        content: String,
        resolveExercise: (name: String) -> ExerciseDC
    ): List<UiWorkoutWithExercisesAndSets> {
        val rows = Csv.parse(content)
        val body = rows.dropWhile { row ->
            row.firstOrNull()?.trim()?.equals("Workout", ignoreCase = true) == true &&
                row.any { it.trim().equals("Übung", ignoreCase = true) }
        }
        if (body.isEmpty()) throw IllegalArgumentException("No workout rows")

        val workouts = mutableListOf<UiWorkoutWithExercisesAndSets>()
        var current: CurrentWorkout? = null

        fun flush() {
            current?.let { if (it.exercises.isNotEmpty()) workouts.add(it.toUiWorkout()) }
        }

        for (row in body) {
            if (row.size < 10) continue
            val title = row[0].trim()
            val folder = row[1].trim()
            val kind = row[2].trim()
            val notes = row[3].trim()
            val date = parseDateTime(row[4].trim())
            val exerciseName = row[5].trim()
            val reps = row[7].trim().toIntOrNull() ?: 0
            val load = parseLoad(row[8].trim())
            val completed = row[9].trim().lowercase(Locale.ROOT) in setOf("ja", "true", "yes", "1")

            if (title.isNotBlank() &&
                (current == null || current.title != title || current.date != date)
            ) {
                flush()
                current = CurrentWorkout(
                    title = title,
                    folder = folder,
                    isRoutine = kind.equals("Plan", ignoreCase = true),
                    notes = notes,
                    date = date
                )
            }
            if (exerciseName.isBlank() || current == null) continue
            val existingIndex = current.exercises.indexOfFirst { it.exerciseDC.name == exerciseName }
            if (existingIndex != -1) {
                val exercise = current.exercises[existingIndex]
                current.exercises[existingIndex] = exercise.copy(
                    sets = (exercise.sets + UiSet(
                        load = load,
                        reps = reps,
                        completed = completed
                    )).toImmutableList()
                )
            } else {
                val exerciseDC = resolveExercise(exerciseName)
                current.exercises.add(
                    UiExerciseWithSets(
                        exercise = UiExercise(
                            id = Random.nextLong(),
                            idExerciseDC = exerciseDC.id,
                            position = current.exercises.size
                        ),
                        sets = listOf(
                            UiSet(load = load, reps = reps, completed = completed)
                        ).toImmutableList(),
                        exerciseDC = exerciseDC.toUi()
                    )
                )
            }
        }
        flush()
        return workouts
    }

    private fun formatLoad(load: Weight): String {
        val kg = load.inKilograms
        return if (kg % 1.0 == 0.0) kg.toLong().toString() else kg.toString()
    }

    private fun parseLoad(value: String): Weight {
        val kg = value.replace(",", ".").toDoubleOrNull() ?: return Weight.zero()
        return Weight.kilograms(kg)
    }

    private fun parseDateTime(value: String): LocalDateTime {
        return runCatching { LocalDateTime.parse(value, dateTimeFormatter) }
            .recoverCatching { LocalDateTime.parse(value.take(19), dateTimeFormatter) }
            .getOrDefault(LocalDateTime.now())
    }

    private class CurrentWorkout(
        val title: String,
        val folder: String,
        val isRoutine: Boolean,
        val notes: String,
        val date: LocalDateTime
    ) {
        val exercises = mutableListOf<UiExerciseWithSets>()

        fun toUiWorkout(): UiWorkoutWithExercisesAndSets {
            return UiWorkoutWithExercisesAndSets(
                workout = UiWorkout(
                    id = 0L,
                    routineId = Random.nextLong(),
                    notes = notes,
                    title = title,
                    state = if (isRoutine) WorkoutState.ROUTINE else WorkoutState.COMPLETED,
                    folder = folder,
                    created = date,
                    completed = date
                ),
                exercisesWithSets = exercises.mapIndexed { index, exercise ->
                    exercise.copy(exercise = exercise.exercise.copy(position = index))
                }.toImmutableList()
            )
        }
    }
}
