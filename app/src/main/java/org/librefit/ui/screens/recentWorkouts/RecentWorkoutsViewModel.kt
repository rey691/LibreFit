/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 * Copyright (c) 2025-2026. The LibreFit Contributors
 *
 * LibreFit is subject to additional terms covering author attribution and trademark usage;
 * see the ADDITIONAL_TERMS.md and TRADEMARK_POLICY.md files in the project root.
 */

package org.librefit.ui.screens.recentWorkouts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import org.librefit.db.repository.WorkoutRepository
import org.librefit.ui.models.mappers.toUi
import org.librefit.util.WorkoutCsv
import org.librefit.util.WorkoutJsonExporter

class RecentWorkoutsViewModel(
    workoutRepository: WorkoutRepository,
) : ViewModel() {

    val completedWorkouts = workoutRepository.completedWorkoutsWithExercisesAndSets
        .map { workouts -> workouts.map { it.toUi() } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyList()
        )

    private val _isSelectionMode = MutableStateFlow(false)
    val isSelectionMode: StateFlow<Boolean> = _isSelectionMode.asStateFlow()

    private val _selectedIds = MutableStateFlow<Set<Long>>(emptySet())
    val selectedIds: StateFlow<Set<Long>> = _selectedIds.asStateFlow()

    fun toggleSelection(workoutId: Long) {
        _selectedIds.value = if (workoutId in _selectedIds.value) {
            _selectedIds.value - workoutId
        } else {
            _selectedIds.value + workoutId
        }
    }

    fun enterSelectionMode() {
        _isSelectionMode.value = true
    }

    fun selectAll() {
        _isSelectionMode.value = true
        _selectedIds.value = completedWorkouts.value.map { it.workout.id }.toSet()
    }

    fun clearSelection() {
        _isSelectionMode.value = false
        _selectedIds.value = emptySet()
    }

    /**
     * Builds the JSON export document for the currently selected workouts.
     */
    fun buildExportJson(): String {
        val selected = completedWorkouts.value.filter { it.workout.id in _selectedIds.value }
        return WorkoutJsonExporter.workoutsToJson(selected)
    }

    /**
     * Builds the CSV export (one row per set) for the currently selected workouts.
     */
    fun buildExportCsv(): String {
        val selected = completedWorkouts.value.filter { it.workout.id in _selectedIds.value }
        return WorkoutCsv.workoutsToCsv(selected)
    }
}
