/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 * Copyright (c) 2024-2026. The LibreFit Contributors
 *
 * LibreFit is subject to additional terms covering author attribution and trademark usage;
 * see the ADDITIONAL_TERMS.md and TRADEMARK_POLICY.md files in the project root.
 */

package org.librefit.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.librefit.db.entity.ExerciseDC
import org.librefit.db.repository.DatasetRepository
import org.librefit.db.repository.MeasurementRepository
import org.librefit.db.repository.UserPreferencesRepository
import org.librefit.db.repository.WorkoutRepository
import org.librefit.enums.userPreferences.AppColorScheme
import org.librefit.enums.userPreferences.DialogPreference
import org.librefit.enums.userPreferences.Language
import org.librefit.enums.userPreferences.RoutineUpdateMode
import org.librefit.enums.userPreferences.ThemeMode
import org.librefit.enums.userPreferences.UnitSystem
import org.librefit.enums.exercise.Category
import org.librefit.enums.exercise.Equipment
import org.librefit.enums.exercise.Level
import org.librefit.enums.exercise.Mechanic
import org.librefit.enums.exercise.Muscle
import org.librefit.ui.models.mappers.toEntity
import org.librefit.ui.models.mappers.toUi
import org.librefit.util.Csv
import org.librefit.util.ExerciseTableMapper
import org.librefit.util.MeasurementCsv
import org.librefit.util.MuscleScoreCalculator
import org.librefit.util.OdsExerciseImporter
import org.librefit.util.WorkoutCsv
import org.librefit.util.WorkoutJsonExporter

class SettingsScreenViewModel(
    private val userPreferences: UserPreferencesRepository,
    private val datasetRepository: DatasetRepository,
    private val workoutRepository: WorkoutRepository,
    private val measurementRepository: MeasurementRepository,
) : ViewModel() {
    val themeMode = userPreferences.themeMode
    val colorScheme = userPreferences.colorScheme
    val materialMode = userPreferences.materialMode
    val keepScreenOn = userPreferences.workoutScreenOn
    val language = userPreferences.language
    val restTimerSoundOn = userPreferences.restTimerSoundOn
    val isSupporter = userPreferences.isSupporter
    val isWorkoutHeaderSticky = userPreferences.isWorkoutHeaderSticky
    val useScrollWheelForInput = userPreferences.useScrollWheelForInput
    val showExercisesImages = userPreferences.showExercisesImages
    val dismissScrollWheelInputAutomatically = userPreferences.dismissScrollWheelInputAutomatically
    val unitSystem = userPreferences.unitSystem
    val routineUpdateMode = userPreferences.routineUpdateMode

    fun saveThemeMode(mode: ThemeMode) {
        viewModelScope.launch { userPreferences.saveThemeMode(mode) }
    }

    fun saveColorScheme(scheme: AppColorScheme) {
        viewModelScope.launch { userPreferences.saveColorScheme(scheme) }
    }

    fun saveLanguage(language: Language) {
        viewModelScope.launch { userPreferences.saveLanguage(language) }
    }

    fun saveMaterialMode(isEnabled: Boolean) {
        viewModelScope.launch { userPreferences.saveMaterialMode(isEnabled) }
    }

    fun saveWorkoutScreenOn(isOn: Boolean) {
        viewModelScope.launch { userPreferences.saveWorkoutScreenOn(isOn) }
    }

    fun saveRestTimerSoundOn(isOn: Boolean) {
        viewModelScope.launch { userPreferences.saveRestTimerSoundOn(isOn) }
    }

    fun saveIsWorkoutHeaderSticky(isSticky: Boolean) {
        viewModelScope.launch { userPreferences.saveIsWorkoutHeaderSticky(isSticky) }
    }

    fun saveUseScrollWheelForInput(useScroll: Boolean) {
        viewModelScope.launch { userPreferences.saveUseScrollWheelForInput(useScroll) }
    }

    fun saveDismissScrollWheelInputAutomatically(dismissAutomatically: Boolean) {
        viewModelScope.launch {
            userPreferences.saveDismissScrollWheelInputAutomatically(dismissAutomatically)
        }
    }

    fun saveShowExercisesImages(display: Boolean) {
        viewModelScope.launch {
            userPreferences.saveShowExercisesImages(display)
        }
    }

    fun saveUnitSystem(unitSystem: UnitSystem) {
        viewModelScope.launch { userPreferences.saveUnitSystem(unitSystem) }
    }

    fun saveRoutineUpdateMode(routineUpdateMode: RoutineUpdateMode) {
        viewModelScope.launch { userPreferences.saveRoutineUpdateMode(routineUpdateMode) }
    }

    private val _preferences = MutableStateFlow<List<DialogPreference>?>(null)
    val preferences = _preferences.asStateFlow()

    fun updatePreferences(preferences: List<DialogPreference>?) {
        _preferences.update { current ->
            preferences?.ifEmpty { current }
        }
    }

    val currentPreference: StateFlow<DialogPreference?> = combine(
        preferences,
        language,
        themeMode,
        colorScheme,
        unitSystem,
        routineUpdateMode
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val p = values[0] as? List<DialogPreference>
        p?.let {
            when (p.first()) {
                is Language -> values[1] as Language
                is ThemeMode -> values[2] as ThemeMode
                is AppColorScheme -> values[3] as AppColorScheme
                is UnitSystem -> values[4] as UnitSystem
                is RoutineUpdateMode -> values[5] as RoutineUpdateMode
            }
        }
    }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    fun updateDialogPreference(newPreference: DialogPreference) {
        when (newPreference) {
            is Language -> saveLanguage(newPreference)
            is ThemeMode -> saveThemeMode(newPreference)
            is AppColorScheme -> saveColorScheme(newPreference)
            is UnitSystem -> saveUnitSystem(newPreference)
            is RoutineUpdateMode -> saveRoutineUpdateMode(newPreference)
        }
    }

    /**
     * Builds the JSON export of the user's custom exercises, including their
     * muscle scores.
     */
    suspend fun buildCustomExercisesExportJson(): String {
        val custom = datasetRepository.customExercises.first()
        return WorkoutJsonExporter.exercisesToJson(custom.map { it.toUi() })
    }

    /**
     * Builds the JSON export of all workout plans (routines) with their
     * exercises and sets.
     */
    suspend fun buildWorkoutPlansExportJson(): String {
        val routines = workoutRepository.routines.first()
        val withExercises = routines.map { routine ->
            workoutRepository.getWorkoutWithExercisesAndSets(routine.id)
        }
        return WorkoutJsonExporter.workoutsToJson(withExercises)
    }

    /**
     * Parses an `.ods` exercise table and adds its exercises to the dataset.
     * Returns the number of imported exercises.
     */
    suspend fun importExercisesFromOds(content: ByteArray): Int {
        val exercises = OdsExerciseImporter.import(content.inputStream())
        datasetRepository.upsertExercises(exercises)
        return exercises.size
    }

    /**
     * German column headers of the muscle score CSV export, keyed by [Muscle].
     */
    private val muscleExportHeaders = mapOf(
        Muscle.LATS to "Latissimus",
        Muscle.TRAPS to "Trapezius",
        Muscle.LOWER_BACK to "Mittlerer/Unterer Rücken",
        Muscle.CHEST to "Brust",
        Muscle.SHOULDERS to "Schulter",
        Muscle.BICEPS to "Bizeps",
        Muscle.FOREARMS to "Unterarme",
        Muscle.TRICEPS to "Trizeps",
        Muscle.ABDOMINALS to "Bauch",
        Muscle.QUADRICEPS to "Quadriceps",
        Muscle.HAMSTRINGS to "Hamstrings",
        Muscle.GLUTES to "Glutes",
        Muscle.CALVES to "Wade"
    )

    /**
     * Builds the CSV export (semicolon separated) of the custom exercises
     * with their muscle scores.
     */
    suspend fun buildCustomExercisesExportCsv(): String {
        val custom = datasetRepository.customExercises.first()
        val lines = mutableListOf(
            Csv.join(
                listOf("Übung") + MuscleScoreCalculator.ratedMuscles.map { muscleExportHeaders.getValue(it) }
            )
        )
        for (exercise in custom) {
            val scores = exercise.muscleScores
            lines.add(
                Csv.join(
                    listOf(exercise.name) + MuscleScoreCalculator.ratedMuscles.map { score(scores, it) }
                )
            )
        }
        return lines.joinToString("\n")
    }

    /**
     * Parses a CSV exercise table (same columns as the `.ods` table) and adds its
     * exercises to the dataset. Returns the number of imported exercises.
     */
    suspend fun importExercisesFromCsv(content: ByteArray): Int {
        val rows = Csv.parse(content.decodeToString())
        val exercises = ExerciseTableMapper.fromRows(rows)
        datasetRepository.upsertExercises(exercises)
        return exercises.size
    }

    /**
     * Builds the CSV export (semicolon separated, one row per set) of all workout
     * plans (routines) and their exercises.
     */
    suspend fun buildWorkoutPlansExportCsv(): String {
        val routines = workoutRepository.routines.first()
        val withExercises = routines.map { routine ->
            workoutRepository.getWorkoutWithExercisesAndSets(routine.id)
        }
        return WorkoutCsv.workoutsToCsv(withExercises)
    }

    /**
     * Builds the CSV export (semicolon separated, one row per set) of all completed
     * workouts.
     */
    suspend fun buildCompletedWorkoutsExportCsv(): String {
        return WorkoutCsv.workoutsToCsv(
            workoutRepository.completedWorkoutsWithExercisesAndSets.first().map { it.toUi() }
        )
    }

    /**
     * Builds the CSV export (semicolon separated, one row per set) of all measurements.
     */
    suspend fun buildMeasurementsExportCsv(): String {
        return MeasurementCsv.measurementsToCsv(measurementRepository.measurements.first())
    }

    /**
     * Parses a workout CSV (one row per set, as produced by [WorkoutCsv.workoutsToCsv])
     * and adds its workouts to the database. Unknown exercise names are added to the
     * dataset as custom exercises. Returns the number of imported workouts.
     */
    suspend fun importWorkoutsFromCsv(content: ByteArray): Int {
        val dataset = datasetRepository.dataset.first()
        val byName = dataset.associateBy { it.name.lowercase() }

        val fallbacks = mutableMapOf<String, ExerciseDC>()

        val workouts = WorkoutCsv.csvToWorkouts(content.decodeToString()) { name ->
            byName[name.lowercase()]?.toEntity() ?: fallbacks.getOrPut(name) {
                ExerciseDC(
                    id = ExerciseTableMapper.idFromName(name),
                    name = name,
                    level = Level.BEGINNER,
                    mechanic = Mechanic.ISOLATION,
                    equipment = Equipment.BODY_ONLY,
                    category = Category.STRENGTH,
                    isCustomExercise = true
                )
            }
        }

        fallbacks.values.forEach { datasetRepository.upsertExercise(it) }

        workouts.forEach { workout ->
            workoutRepository.addWorkoutWithExercisesAndSets(workout.toEntity())
        }
        return workouts.size
    }

    private fun score(scores: Map<Muscle, Int>, muscle: Muscle): String {
        return scores[muscle]?.toString().orEmpty()
    }
}
