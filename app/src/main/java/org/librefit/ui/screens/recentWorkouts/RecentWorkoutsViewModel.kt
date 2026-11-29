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
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import org.librefit.db.repository.WorkoutRepository
import org.librefit.ui.models.mappers.toUi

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
}
