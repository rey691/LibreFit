/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 * Copyright (c) 2025-2026. The LibreFit Contributors
 *
 * LibreFit is subject to additional terms covering author attribution and trademark usage;
 * see the ADDITIONAL_TERMS.md and TRADEMARK_POLICY.md files in the project root.
 */

package org.librefit.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.librefit.enums.exercise.Muscle
import org.librefit.util.Formatter

/**
 * Compact chips row showing a muscle score map, e.g. "Brust 8", "Rücken 7".
 * Rendered only when the map is not empty.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MuscleScoreChips(
    scores: Map<Muscle, Int>,
    modifier: Modifier = Modifier
) {
    if (scores.isEmpty()) return

    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        scores.forEach { (muscle, score) ->
            AssistChip(
                onClick = {},
                enabled = false,
                label = {
                    Text(
                        text = stringResource(Formatter.exerciseEnumToStringId(muscle)) + " " + score,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            )
        }
    }
}

/**
 * Full-width rows of "muscle — score" pairs used in detail views.
 */
@Composable
fun MuscleScoreList(
    scores: Map<Muscle, Int>,
    modifier: Modifier = Modifier
) {
    if (scores.isEmpty()) return

    Column(modifier = modifier.fillMaxWidth()) {
        scores.forEach { (muscle, score) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(Formatter.exerciseEnumToStringId(muscle)),
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    text = score.toString(),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
