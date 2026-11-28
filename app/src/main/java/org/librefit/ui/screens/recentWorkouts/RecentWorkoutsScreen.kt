/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 * Copyright (c) 2025-2026. The LibreFit Contributors
 *
 * LibreFit is subject to additional terms covering author attribution and trademark usage;
 * see the ADDITIONAL_TERMS.md and TRADEMARK_POLICY.md files in the project root.
 */

package org.librefit.ui.screens.recentWorkouts

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import org.librefit.R
import org.librefit.enums.userPreferences.ThemeMode
import org.librefit.ui.components.animations.EmptyLottie
import org.librefit.ui.components.HeadlineText
import org.librefit.ui.components.LibreFitLazyColumn
import org.librefit.ui.components.LibreFitScaffold
import org.librefit.ui.components.MuscleScoreChips
import org.librefit.ui.models.UiWorkoutWithExercisesAndSets
import org.librefit.ui.theme.LibreFitTheme
import org.librefit.util.Formatter
import org.librefit.util.MuscleScoreCalculator
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/**
 * Replacement of the former "Library" main page: lists every completed workout,
 * newest first. Each workout can be opened to review the performed exercises with
 * repetitions and load. Workouts can be selected via checkboxes and exported as JSON.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun SharedTransitionScope.RecentWorkoutsScreen(
    onNavigateToInfoWorkout: (Long) -> Unit,
    animatedVisibilityScope: AnimatedVisibilityScope,
    viewModel: RecentWorkoutsViewModel = koinViewModel(),
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val workouts by viewModel.completedWorkouts.collectAsStateWithLifecycle()
    val selectedIds by viewModel.selectedIds.collectAsStateWithLifecycle()
    val isSelectionMode by viewModel.isSelectionMode.collectAsStateWithLifecycle()

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            val json = viewModel.buildExportJson()
            scope.launch(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(json.toByteArray())
                    }
                }
            }
        }
    }

    val csvExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            val csv = viewModel.buildExportCsv()
            scope.launch(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(csv.toByteArray())
                    }
                }
            }
        }
    }

    RecentWorkoutsScreenContent(
        workouts = workouts,
        selectedIds = selectedIds,
        isSelectionMode = isSelectionMode,
        onToggleSelection = viewModel::toggleSelection,
        onEnterSelectionMode = viewModel::enterSelectionMode,
        onClearSelection = viewModel::clearSelection,
        onExportClick = {
            exportLauncher.launch("librefit_workouts.json")
        },
        onExportCsvClick = {
            csvExportLauncher.launch("librefit_workouts.csv")
        },
        onOpenWorkout = onNavigateToInfoWorkout,
        animatedVisibilityScope = animatedVisibilityScope
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalSharedTransitionApi::class)
@Composable
private fun SharedTransitionScope.RecentWorkoutsScreenContent(
    workouts: List<UiWorkoutWithExercisesAndSets>,
    selectedIds: Set<Long>,
    isSelectionMode: Boolean,
    onToggleSelection: (Long) -> Unit,
    onEnterSelectionMode: () -> Unit,
    onClearSelection: () -> Unit,
    onExportClick: () -> Unit,
    onExportCsvClick: () -> Unit,
    onOpenWorkout: (Long) -> Unit,
    animatedVisibilityScope: AnimatedVisibilityScope
) {
    LibreFitScaffold(
        title = AnnotatedString(stringResource(R.string.recent_workouts)),
        actions = persistentListOf(
            {
                if (isSelectionMode && selectedIds.isNotEmpty()) {
                    onExportClick()
                }
            },
            {
                if (isSelectionMode && selectedIds.isNotEmpty()) {
                    onExportCsvClick()
                }
            },
            {
                if (isSelectionMode) {
                    onClearSelection()
                } else {
                    onEnterSelectionMode()
                }
            }
        ),
        actionsIcons = persistentListOf(
            painterResource(R.drawable.ic_export),
            painterResource(R.drawable.ic_export),
            painterResource(if (isSelectionMode) R.drawable.ic_close else R.drawable.ic_check)
        ),
        actionsEnabled = persistentListOf(
            isSelectionMode && selectedIds.isNotEmpty(),
            isSelectionMode && selectedIds.isNotEmpty(),
            true
        ),
        actionsDescription = persistentListOf(
            stringResource(R.string.export),
            stringResource(if (isSelectionMode) R.string.cancel else R.string.select_workouts)
        )
    ) { innerPadding ->
        LibreFitLazyColumn(innerPadding = innerPadding) {
            if (workouts.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        EmptyLottie()
                        Text(text = stringResource(R.string.start_completing_workout))
                    }
                }
            } else {
                if (isSelectionMode) {
                    item {
                        HeadlineText(
                            stringResource(R.string.selected_workouts, selectedIds.size)
                        )
                    }
                }

                items(workouts, key = { it.workout.id }) { entry ->
                    val workout = entry.workout
                    val isSelected = workout.id in selectedIds
                    val muscleScores = MuscleScoreCalculator.aggregate(
                        entry.exercisesWithSets
                    )

                    ElevatedCard(
                        shape = MaterialTheme.shapes.extraLarge,
                        onClick = {
                            if (isSelectionMode) {
                                onToggleSelection(workout.id)
                            } else {
                                onOpenWorkout(workout.id)
                            }
                        },
                        modifier = Modifier
                            .animateItem()
                            .sharedBounds(
                                sharedContentState = rememberSharedContentState(workout.id),
                                animatedVisibilityScope = animatedVisibilityScope
                            )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = workout.title,
                                        style = MaterialTheme.typography.titleLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.sharedElement(
                                            sharedContentState = rememberSharedContentState(
                                                key = workout.id.toString() + workout.title
                                            ),
                                            animatedVisibilityScope = animatedVisibilityScope
                                        )
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = workout.completed.format(
                                            DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
                                        ),
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Text(
                                        text = stringResource(R.string.duration) + ": " +
                                            Formatter.formatTime(workout.timeElapsed),
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                                if (isSelectionMode) {
                                    Checkbox(
                                        checked = isSelected,
                                        onCheckedChange = { onToggleSelection(workout.id) }
                                    )
                                } else {
                                    IconButton(
                                        shapes = IconButtonDefaults.shapes(),
                                        onClick = { onOpenWorkout(workout.id) }
                                    ) {
                                        Icon(
                                            painterResource(R.drawable.ic_info),
                                            contentDescription = stringResource(R.string.details)
                                        )
                                    }
                                }
                            }

                            MuscleScoreChips(
                                scores = muscleScores,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Preview
@Composable
private fun RecentWorkoutsScreenPreview() {
    LibreFitTheme(dynamicColor = false, themeMode = ThemeMode.DARK) {
        SharedTransitionLayout {
            androidx.compose.animation.AnimatedVisibility(visible = true) {
                RecentWorkoutsScreenContent(
                    workouts = emptyList(),
                    selectedIds = emptySet(),
                    isSelectionMode = false,
                    onToggleSelection = {},
                    onEnterSelectionMode = {},
                    onClearSelection = {},
                    onExportClick = {},
                    onExportCsvClick = {},
                    onOpenWorkout = {},
                    animatedVisibilityScope = this
                )
            }
        }
    }
}
