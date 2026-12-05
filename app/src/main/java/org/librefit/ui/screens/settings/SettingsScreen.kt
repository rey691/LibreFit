/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 * Copyright (c) 2024-2026. The LibreFit Contributors
 *
 * LibreFit is subject to additional terms covering author attribution and trademark usage;
 * see the ADDITIONAL_TERMS.md and TRADEMARK_POLICY.md files in the project root.
 */

package org.librefit.ui.screens.settings

import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import org.librefit.R
import org.librefit.enums.userPreferences.DialogPreference
import org.librefit.enums.userPreferences.Language
import org.librefit.enums.userPreferences.RoutineUpdateMode
import org.librefit.enums.userPreferences.AppColorScheme
import org.librefit.enums.userPreferences.ThemeMode
import org.librefit.enums.userPreferences.UnitSystem
import org.librefit.ui.components.HeadlineText
import org.librefit.ui.components.LibreFitLazyColumn
import org.librefit.ui.components.LibreFitScaffold
import org.librefit.ui.components.dialogs.ConfirmDialog
import org.librefit.ui.components.dialogs.PreferenceDialog
import org.librefit.ui.theme.LibreFitTheme
import org.librefit.util.Formatter
import kotlin.random.Random

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    viewModel: SettingsScreenViewModel = koinViewModel()
) {
    val routineUpdateMode by viewModel.routineUpdateMode.collectAsStateWithLifecycle()

    val unitSystem by viewModel.unitSystem.collectAsStateWithLifecycle()

    val selectedLanguage by viewModel.language.collectAsStateWithLifecycle()

    val selectedTheme by viewModel.themeMode.collectAsStateWithLifecycle()

    val selectedColorScheme by viewModel.colorScheme.collectAsStateWithLifecycle()

    val keepWorkoutScreenOn by viewModel.keepScreenOn.collectAsStateWithLifecycle()

    val materialModeOn by viewModel.materialMode.collectAsStateWithLifecycle()

    val restTimerSoundOn by viewModel.restTimerSoundOn.collectAsStateWithLifecycle()

    val preferences by viewModel.preferences.collectAsStateWithLifecycle()

    val currentPreference by viewModel.currentPreference.collectAsStateWithLifecycle()

    val isWorkoutHeaderSticky by viewModel.isWorkoutHeaderSticky.collectAsStateWithLifecycle()

    val useScrollWheelForInput by viewModel.useScrollWheelForInput.collectAsStateWithLifecycle()

    val showExercisesImages by viewModel.showExercisesImages.collectAsStateWithLifecycle()

    val dismissScrollWheelInputAutomatically by viewModel.dismissScrollWheelInputAutomatically.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val exercisesExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                val json = viewModel.buildCustomExercisesExportJson()
                val ok = runCatching {
                    context.contentResolver.openOutputStream(uri)?.use {
                        it.write(json.toByteArray())
                    } != null
                }.getOrDefault(false)
                scope.launch(Dispatchers.Main) {
                    Toast.makeText(
                        context,
                        if (ok) R.string.export_done else R.string.export_error,
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    val plansExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                val json = viewModel.buildWorkoutPlansExportJson()
                val ok = runCatching {
                    context.contentResolver.openOutputStream(uri)?.use {
                        it.write(json.toByteArray())
                    } != null
                }.getOrDefault(false)
                scope.launch(Dispatchers.Main) {
                    Toast.makeText(
                        context,
                        if (ok) R.string.export_done else R.string.export_error,
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    val odsImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                val result = runCatching {
                    val bytes = context.contentResolver.openInputStream(uri)?.use {
                        it.readBytes()
                    } ?: throw IllegalArgumentException()
                    viewModel.importExercisesFromOds(bytes)
                }
                scope.launch(Dispatchers.Main) {
                    Toast.makeText(
                        context,
                        result.fold(
                            onSuccess = {
                                context.getString(R.string.import_exercises_success, it)
                            },
                            onFailure = { context.getString(R.string.import_exercises_error) }
                        ),
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    val csvExercisesImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                val result = runCatching {
                    val bytes = context.contentResolver.openInputStream(uri)?.use {
                        it.readBytes()
                    } ?: throw IllegalArgumentException()
                    viewModel.importExercisesFromCsv(bytes)
                }
                scope.launch(Dispatchers.Main) {
                    Toast.makeText(
                        context,
                        result.fold(
                            onSuccess = {
                                context.getString(R.string.import_exercises_success, it)
                            },
                            onFailure = { context.getString(R.string.import_exercises_error) }
                        ),
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    val csvExercisesExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                val csv = viewModel.buildCustomExercisesExportCsv()
                val ok = runCatching {
                    context.contentResolver.openOutputStream(uri)?.use {
                        it.write(csv.toByteArray())
                    } != null
                }.getOrDefault(false)
                scope.launch(Dispatchers.Main) {
                    Toast.makeText(
                        context,
                        if (ok) R.string.export_done else R.string.export_error,
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    val csvPlansExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                val csv = viewModel.buildWorkoutPlansExportCsv()
                val ok = runCatching {
                    context.contentResolver.openOutputStream(uri)?.use {
                        it.write(csv.toByteArray())
                    } != null
                }.getOrDefault(false)
                scope.launch(Dispatchers.Main) {
                    Toast.makeText(
                        context,
                        if (ok) R.string.export_done else R.string.export_error,
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    val csvWorkoutsImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                val result = runCatching {
                    val bytes = context.contentResolver.openInputStream(uri)?.use {
                        it.readBytes()
                    } ?: throw IllegalArgumentException()
                    viewModel.importWorkoutsFromCsv(bytes)
                }
                scope.launch(Dispatchers.Main) {
                    Toast.makeText(
                        context,
                        result.fold(
                            onSuccess = {
                                context.getString(R.string.import_workouts_success, it)
                            },
                            onFailure = { context.getString(R.string.import_workouts_error) }
                        ),
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    val csvWorkoutsExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                val csv = viewModel.buildCompletedWorkoutsExportCsv()
                val ok = runCatching {
                    context.contentResolver.openOutputStream(uri)?.use {
                        it.write(csv.toByteArray())
                    } != null
                }.getOrDefault(false)
                scope.launch(Dispatchers.Main) {
                    Toast.makeText(
                        context,
                        if (ok) R.string.export_done else R.string.export_error,
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    val measurementsExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                val csv = viewModel.buildMeasurementsExportCsv()
                val ok = runCatching {
                    context.contentResolver.openOutputStream(uri)?.use {
                        it.write(csv.toByteArray())
                    } != null
                }.getOrDefault(false)
                scope.launch(Dispatchers.Main) {
                    Toast.makeText(
                        context,
                        if (ok) R.string.export_done else R.string.export_error,
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    preferences?.let {
        PreferenceDialog(
            currentPreference = currentPreference,
            preferences = it,
            updatePreference = viewModel::updateDialogPreference,
        ) {
            viewModel.updatePreferences(null)
        }

    }


    var showConfirmDialogDisplayExerciseImages by rememberSaveable { mutableStateOf(false) }


    if (showConfirmDialogDisplayExerciseImages) {
        ConfirmDialog(
            title = stringResource(R.string.show_images),
            text = stringResource(R.string.ai_images_warning),
            confirmText = stringResource(R.string.show),
            onConfirm = {
                viewModel.saveShowExercisesImages(true)

                showConfirmDialogDisplayExerciseImages = false
            },
            onDismiss = {
                showConfirmDialogDisplayExerciseImages = false
            }
        )
    }

    SettingsScreenContent(
        onNavigateBack = onNavigateBack,
        selectedTheme = selectedTheme,
        selectedColorScheme = selectedColorScheme,
        materialModeOn = materialModeOn,
        selectedLanguage = selectedLanguage,
        keepWorkoutScreenOn = keepWorkoutScreenOn,
        restTimerSoundOn = restTimerSoundOn,
        useScrollWheelForInput = useScrollWheelForInput,
        showExercisesImages = showExercisesImages,
        isWorkoutHeaderSticky = isWorkoutHeaderSticky,
        dismissScrollWheelInputAutomatically = dismissScrollWheelInputAutomatically,
        unitSystem = unitSystem,
        routineUpdateMode = routineUpdateMode,
        updatePreferences = viewModel::updatePreferences,
        onMaterialModeChange = viewModel::saveMaterialMode,
        onKeepWorkoutScreenOnChange = viewModel::saveWorkoutScreenOn,
        onRestTimerSoundOnChange = viewModel::saveRestTimerSoundOn,
        onIsWorkoutHeaderStickyChange = viewModel::saveIsWorkoutHeaderSticky,
        onUseScrollWheelForInputChange = viewModel::saveUseScrollWheelForInput,
        onShowExercisesImagesChange = viewModel::saveShowExercisesImages,
        showConfirmDialogShowExerciseImages = {
            showConfirmDialogDisplayExerciseImages = true
        },
        onDismissScrollWhellInputAutomaticallyChange = viewModel::saveDismissScrollWheelInputAutomatically,
        onExportExercises = {
            exercisesExportLauncher.launch("librefit_exercises.json")
        },
        onExportWorkoutPlans = {
            plansExportLauncher.launch("librefit_workout_plans.json")
        },
        onImportExercisesOds = {
            odsImportLauncher.launch(arrayOf("application/vnd.oasis.opendocument.spreadsheet", "application/octet-stream"))
        },
        onImportExercisesCsv = {
            csvExercisesImportLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain", "application/csv", "application/octet-stream"))
        },
        onExportExercisesCsv = {
            csvExercisesExportLauncher.launch("librefit_exercises.csv")
        },
        onExportWorkoutPlansCsv = {
            csvPlansExportLauncher.launch("librefit_workout_plans.csv")
        },
        onImportWorkoutsCsv = {
            csvWorkoutsImportLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain", "application/csv", "application/octet-stream"))
        },
        onExportWorkoutsCsv = {
            csvWorkoutsExportLauncher.launch("librefit_workouts.csv")
        },
        onExportMeasurementsCsv = {
            measurementsExportLauncher.launch("librefit_measurements.csv")
        }
    )
}


@Composable
private fun SettingsScreenContent(
    onNavigateBack: () -> Unit,
    selectedTheme: ThemeMode,
    selectedColorScheme: AppColorScheme,
    materialModeOn: Boolean,
    selectedLanguage: Language,
    keepWorkoutScreenOn: Boolean,
    restTimerSoundOn: Boolean,
    isWorkoutHeaderSticky: Boolean,
    useScrollWheelForInput: Boolean,
    showExercisesImages: Boolean?,
    dismissScrollWheelInputAutomatically: Boolean,
    unitSystem: UnitSystem,
    routineUpdateMode: RoutineUpdateMode,
    updatePreferences: (List<DialogPreference>) -> Unit,
    onMaterialModeChange: (Boolean) -> Unit,
    onKeepWorkoutScreenOnChange: (Boolean) -> Unit,
    onRestTimerSoundOnChange: (Boolean) -> Unit,
    onIsWorkoutHeaderStickyChange: (Boolean) -> Unit,
    onUseScrollWheelForInputChange: (Boolean) -> Unit,
    onShowExercisesImagesChange: (Boolean) -> Unit,
    showConfirmDialogShowExerciseImages: () -> Unit,
    onDismissScrollWhellInputAutomaticallyChange: (Boolean) -> Unit,
    onExportExercises: () -> Unit,
    onExportWorkoutPlans: () -> Unit,
    onImportExercisesOds: () -> Unit,
    onImportExercisesCsv: () -> Unit,
    onExportExercisesCsv: () -> Unit,
    onExportWorkoutPlansCsv: () -> Unit,
    onImportWorkoutsCsv: () -> Unit,
    onExportWorkoutsCsv: () -> Unit,
    onExportMeasurementsCsv: () -> Unit,
) {
    LibreFitScaffold(
        title = AnnotatedString(stringResource(id = R.string.settings)),
        navigateBack = onNavigateBack
    ) { innerPadding ->
        LibreFitLazyColumn(innerPadding = innerPadding) {
            item { HeadlineText(text = stringResource(id = R.string.appearance)) }

            item {
                SettingItem(
                    onClick = { updatePreferences(ThemeMode.entries) },
                    icon = painterResource(R.drawable.ic_dark_mode),
                    settingName = stringResource(id = R.string.theme),
                    settingDesc = stringResource(
                        id = Formatter.preferenceToStringId(selectedTheme)
                    )
                )
            }

            item {
                SettingItem(
                    onClick = { updatePreferences(AppColorScheme.entries) },
                    icon = painterResource(R.drawable.ic_palette),
                    settingName = stringResource(id = R.string.color_scheme),
                    settingDesc = stringResource(
                        id = Formatter.preferenceToStringId(selectedColorScheme)
                    )
                )
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                item {
                    SettingItem(
                        onClick = { onMaterialModeChange(!materialModeOn) },
                        icon = painterResource(R.drawable.ic_material),
                        settingName = stringResource(id = R.string.material_you),
                        settingDesc = stringResource(
                            id = if (materialModeOn) R.string.dynamic_color_enabled else R.string.dynamic_color_disabled
                        ),
                        isChecked = materialModeOn
                    )
                }
            }


            item { HeadlineText(text = stringResource(id = R.string.settings_location)) }

            item {
                SettingItem(
                    onClick = { updatePreferences(Language.entries) },
                    icon = painterResource(R.drawable.ic_translate),
                    settingName = stringResource(id = R.string.language),
                    settingDesc = stringResource(
                        id = Formatter.preferenceToStringId(selectedLanguage)
                    )
                )
            }

            item {
                SettingItem(
                    onClick = { updatePreferences(UnitSystem.entries) },
                    icon = painterResource(R.drawable.ic_weight),
                    settingName = stringResource(id = R.string.unit_system),
                    settingDesc = stringResource(
                        id = Formatter.preferenceToStringId(unitSystem)
                    )
                )
            }

            item { HeadlineText(text = stringResource(id = R.string.settings_general)) }

            item {
                SettingItem(
                    onClick = { onKeepWorkoutScreenOnChange(!keepWorkoutScreenOn) },
                    icon = painterResource(R.drawable.ic_keep),
                    settingName = stringResource(id = R.string.keep_screen_on),
                    settingDesc = stringResource(
                        id = if (keepWorkoutScreenOn) R.string.screen_on_desc else R.string.screen_off_desc
                    ),
                    isChecked = keepWorkoutScreenOn
                )
            }

            item {
                SettingItem(
                    onClick = { onRestTimerSoundOnChange(!restTimerSoundOn) },
                    icon = painterResource(R.drawable.ic_notification_sound),
                    settingName = stringResource(id = R.string.rest_timer_sound),
                    settingDesc = stringResource(
                        id = if (restTimerSoundOn) R.string.rest_timer_sound_on_desc else R.string.rest_timer_sound_off_desc
                    ),
                    isChecked = restTimerSoundOn
                )
            }

            item {
                SettingItem(
                    isChecked = isWorkoutHeaderSticky,
                    onClick = { onIsWorkoutHeaderStickyChange(!isWorkoutHeaderSticky) },
                    icon = painterResource(R.drawable.ic_sticker),
                    settingDesc = stringResource(if (isWorkoutHeaderSticky) R.string.stick_status_bar_desc else R.string.not_stick_status_bar_desc),
                    settingName = stringResource(R.string.stick_status_bar)
                )
            }

            item {
                SettingItem(
                    isChecked = showExercisesImages == true,
                    onClick = {
                        if (showExercisesImages != null) {
                            onShowExercisesImagesChange(!showExercisesImages)
                        } else {
                            showConfirmDialogShowExerciseImages()
                        }
                    },
                    icon = painterResource(R.drawable.ic_image),
                    settingName = stringResource(R.string.show_images),
                    settingDesc = stringResource(if (showExercisesImages == true) R.string.show_images_desc else R.string.hide_images_desc)
                )
            }

            item {
                SettingItem(
                    onClick = { updatePreferences(RoutineUpdateMode.entries) },
                    icon = painterResource(R.drawable.ic_refresh),
                    settingName = stringResource(id = R.string.update_routine_after_workout),
                    settingDesc = stringResource(
                        id = Formatter.preferenceToStringId(routineUpdateMode)
                    )
                )
            }

            item {
                SettingItem(
                    isChecked = useScrollWheelForInput,
                    onClick = { onUseScrollWheelForInputChange(!useScrollWheelForInput) },
                    icon = painterResource(R.drawable.ic_scroll_vertical),
                    settingDesc = stringResource(if (useScrollWheelForInput) R.string.use_scroll_wheel_for_input_desc else R.string.not_use_scroll_wheel_for_input_desc),
                    settingName = stringResource(R.string.use_scroll_wheel_for_input)
                )
            }


            item {
                AnimatedVisibility(
                    visible = useScrollWheelForInput,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    SettingItem(
                        isChecked = dismissScrollWheelInputAutomatically,
                        onClick = { onDismissScrollWhellInputAutomaticallyChange(!dismissScrollWheelInputAutomatically) },
                        icon = painterResource(R.drawable.ic_bottom_panel_close),
                        settingDesc = stringResource(if (dismissScrollWheelInputAutomatically) R.string.dismiss_scroll_wheel_automatically_desc else R.string.dismiss_scroll_wheel_manually_desc),
                        settingName = stringResource(R.string.dismiss_scroll_wheel_automatically)
                    )
                }
            }

            item { HeadlineText(text = stringResource(id = R.string.data)) }

            item {
                SettingItem(
                    onClick = onImportExercisesOds,
                    icon = painterResource(R.drawable.ic_open_new),
                    settingName = stringResource(id = R.string.import_exercises_ods),
                    settingDesc = ""
                )
            }

            item {
                SettingItem(
                    onClick = onExportExercises,
                    icon = painterResource(R.drawable.ic_export),
                    settingName = stringResource(id = R.string.export_exercises),
                    settingDesc = ""
                )
            }

            item {
                SettingItem(
                    onClick = onExportWorkoutPlans,
                    icon = painterResource(R.drawable.ic_export),
                    settingName = stringResource(id = R.string.export_workout_plans),
                    settingDesc = ""
                )
            }

            item {
                SettingItem(
                    onClick = onImportExercisesCsv,
                    icon = painterResource(R.drawable.ic_open_new),
                    settingName = stringResource(id = R.string.import_exercises_csv),
                    settingDesc = ""
                )
            }

            item {
                SettingItem(
                    onClick = onExportExercisesCsv,
                    icon = painterResource(R.drawable.ic_export),
                    settingName = stringResource(id = R.string.export_exercises_csv),
                    settingDesc = ""
                )
            }

            item {
                SettingItem(
                    onClick = onImportWorkoutsCsv,
                    icon = painterResource(R.drawable.ic_open_new),
                    settingName = stringResource(id = R.string.import_workouts_csv),
                    settingDesc = ""
                )
            }

            item {
                SettingItem(
                    onClick = onExportWorkoutPlansCsv,
                    icon = painterResource(R.drawable.ic_export),
                    settingName = stringResource(id = R.string.export_workout_plans_csv),
                    settingDesc = ""
                )
            }

            item {
                SettingItem(
                    onClick = onExportWorkoutsCsv,
                    icon = painterResource(R.drawable.ic_export),
                    settingName = stringResource(id = R.string.export_workouts_csv),
                    settingDesc = ""
                )
            }

            item {
                SettingItem(
                    onClick = onExportMeasurementsCsv,
                    icon = painterResource(R.drawable.ic_export),
                    settingName = stringResource(id = R.string.export_measurements_csv),
                    settingDesc = ""
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SettingItem(
    onClick: () -> Unit,
    icon: Painter,
    settingName: String,
    settingDesc: String,
    isChecked: Boolean? = null
) {
    val haptic = LocalHapticFeedback.current

    Button(
        modifier = Modifier.animateContentSize(),
        onClick = {
            haptic.performHapticFeedback(
                hapticFeedbackType = isChecked?.let {
                    if (it) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff
                } ?: HapticFeedbackType.ContextClick
            )
            onClick()
        },
        shapes = ButtonDefaults.shapes(),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        contentPadding = ButtonDefaults.ContentPadding
    ) {
        Row(
            modifier = Modifier
                .padding(end = 10.dp)
                .weight(1f)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.Start,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = icon,
                contentDescription = null,
                modifier = Modifier.padding(start = 5.dp, end = 20.dp)
            )
            Column {
                Text(
                    text = settingName,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = settingDesc,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        isChecked?.let {
            Switch(
                checked = it,
                onCheckedChange = null
            )
        }
    }
}


@OptIn(ExperimentalSharedTransitionApi::class)
@Preview
@Composable
fun SettingsScreenPreview() {
    var materialModeOn by remember { mutableStateOf(Random.nextBoolean()) }
    var keepWorkoutScreenOn by remember { mutableStateOf(Random.nextBoolean()) }
    var restTimerSoundOn by remember { mutableStateOf(Random.nextBoolean()) }
    var isWorkoutHeaderSticky by remember { mutableStateOf(Random.nextBoolean()) }
    var dismissScrollWheelInputAutomatically by remember { mutableStateOf(Random.nextBoolean()) }
    var useScrollWheelForInput by remember { mutableStateOf(Random.nextBoolean()) }
    var displayExercisesImages by remember { mutableStateOf(Random.nextBoolean()) }

    val theme = ThemeMode.entries.random()

    LibreFitTheme(dynamicColor = materialModeOn, themeMode = theme) {
        SettingsScreenContent(
            onNavigateBack = {},
            selectedTheme = theme,
            selectedColorScheme = AppColorScheme.AMBER,
            materialModeOn = materialModeOn,
            selectedLanguage = Language.SYSTEM,
            keepWorkoutScreenOn = keepWorkoutScreenOn,
            restTimerSoundOn = restTimerSoundOn,
            updatePreferences = {},
            isWorkoutHeaderSticky = isWorkoutHeaderSticky,
            useScrollWheelForInput = useScrollWheelForInput,
            showExercisesImages = displayExercisesImages,
            dismissScrollWheelInputAutomatically = dismissScrollWheelInputAutomatically,
            unitSystem = UnitSystem.entries.random(),
            routineUpdateMode = RoutineUpdateMode.entries.random(),
            onMaterialModeChange = { materialModeOn = it },
            onKeepWorkoutScreenOnChange = { keepWorkoutScreenOn = it },
            onRestTimerSoundOnChange = { restTimerSoundOn = it },
            onIsWorkoutHeaderStickyChange = { isWorkoutHeaderSticky = it },
            onUseScrollWheelForInputChange = { useScrollWheelForInput = it },
            onShowExercisesImagesChange = { displayExercisesImages = it },
            showConfirmDialogShowExerciseImages = {},
            onDismissScrollWhellInputAutomaticallyChange = {
                dismissScrollWheelInputAutomatically = it
            },
            onExportExercises = {},
            onExportWorkoutPlans = {},
            onImportExercisesOds = {},
            onImportExercisesCsv = {},
            onExportExercisesCsv = {},
            onExportWorkoutPlansCsv = {},
            onImportWorkoutsCsv = {},
            onExportWorkoutsCsv = {},
            onExportMeasurementsCsv = {}
        )
    }
}
