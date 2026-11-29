/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 * Copyright (c) 2025-2026. The LibreFit Contributors
 *
 * LibreFit is subject to additional terms covering author attribution and trademark usage;
 * see the ADDITIONAL_TERMS.md and TRADEMARK_POLICY.md files in the project root.
 */

package org.librefit.util

import org.librefit.db.entity.ExerciseDC
import org.librefit.enums.exercise.Category
import org.librefit.enums.exercise.Equipment
import org.librefit.enums.exercise.Level
import org.librefit.enums.exercise.Mechanic
import org.librefit.enums.exercise.Muscle

/**
 * Maps the rows of the user's exercise rating table (header row plus one row per exercise)
 * to [ExerciseDC] entries flagged as custom exercises, with the scores stored in
 * [ExerciseDC.muscleScores].
 *
 * The header row must have a column named like "Übung" (the exercise name) and optionally
 * muscle group columns (see [muscleHeaderAliases]) holding integer scores from 0 to 9.
 * An optional "ID" column is ignored.
 */
object ExerciseTableMapper {

    val muscleHeaderAliases = mapOf(
        "r\u00fccken" to Muscle.LATS,
        "ruecken" to Muscle.LATS,
        "latissimus" to Muscle.LATS,
        "trapezius" to Muscle.TRAPS,
        "mittlerer/unterer r\u00fccken" to Muscle.LOWER_BACK,
        "unterer r\u00fccken" to Muscle.LOWER_BACK,
        "mittlerer r\u00fccken" to Muscle.MIDDLE_BACK,
        "brust" to Muscle.CHEST,
        "schulter" to Muscle.SHOULDERS,
        "bizeps" to Muscle.BICEPS,
        "unterarme" to Muscle.FOREARMS,
        "unterarm" to Muscle.FOREARMS,
        "trizeps" to Muscle.TRICEPS,
        "bauch" to Muscle.ABDOMINALS,
        "quadriceps" to Muscle.QUADRICEPS,
        "hamstrings" to Muscle.HAMSTRINGS,
        "glutes" to Muscle.GLUTES,
        "wade" to Muscle.CALVES,
        "waden" to Muscle.CALVES,
        "beine" to Muscle.QUADRICEPS
    )

    fun fromRows(rows: List<List<String>>): List<ExerciseDC> {
        val header = rows.firstOrNull { row -> row.any { it.isNotBlank() } }
            ?: throw IllegalArgumentException("Empty table")
        val nameIndex = header.indexOfFirst {
            it.equals("\u00dcbung", true) || it.equals("uebung", true) || it.equals("name", true)
        }
        if (nameIndex == -1) throw IllegalArgumentException("No \u00dcbung column")
        val scoreIndexes = mutableMapOf<Int, Muscle>()
        header.forEachIndexed { index, cell ->
            val muscle = muscleHeaderAliases[cell.trim().lowercase()]
            if (muscle != null) scoreIndexes[index] = muscle
        }

        return rows.drop(rows.indexOf(header) + 1)
            .mapNotNull { row ->
                val name = row.getOrNull(nameIndex)?.trim().orEmpty()
                if (name.isBlank()) return@mapNotNull null
                val scores = mutableMapOf<Muscle, Int>()
                scoreIndexes.forEach { (index, muscle) ->
                    val value = row.getOrNull(index)?.trim()?.replace(",", ".")?.toDoubleOrNull()
                    if (value != null && value > 0.0) {
                        scores[muscle] = value.toInt().coerceIn(1, 9)
                    }
                }
                val primary = scores.filterValues { it >= 7 }.keys.ifEmpty {
                    scores.maxByOrNull { it.value }?.let { setOf(it.key) } ?: emptySet()
                }
                val secondary = scores.filterValues { it > 0 }.filterKeys { it !in primary }.keys
                ExerciseDC(
                    id = idFromName(name),
                    name = name,
                    level = Level.BEGINNER,
                    mechanic = Mechanic.ISOLATION,
                    equipment = equipmentFromName(name),
                    primaryMuscles = primary.toList(),
                    secondaryMuscles = secondary.toList(),
                    category = Category.STRENGTH,
                    images = emptyList(),
                    muscleScores = scores
                )
            }
    }

    fun idFromName(name: String): String {
        val transliterated = name
            .replace('\u2013', '-')
            .replace("\u00e4", "a").replace("\u00f6", "o").replace("\u00fc", "u").replace("\u00df", "ss")
            .replace("\u00c4", "A").replace("\u00d6", "O").replace("\u00dc", "U")
        val slug = transliterated.map { c ->
            if (c.code < 128 && c.isLetterOrDigit()) c else if (c == '-' || c == '_') c else '_'
        }.joinToString("").replace(Regex("_+"), "_").trim('_')
        return slug.ifBlank { "custom" }
    }

    fun equipmentFromName(name: String): Equipment {
        val n = name.lowercase()
        return when {
            "langhantel" in n || "t-bar" in n || n == "bankdr\u00fccken" -> Equipment.BARBELL
            "kurzhantel" in n || "shrugs" in n || "farmers" in n -> Equipment.DUMBBELL
            "kabel" in n -> Equipment.CABLE
            "maschine" in n || "beincurls" in n || "beinstrecken" in n -> Equipment.MACHINE
            "klimmzug" in n -> Equipment.PULL_UP_BAR
            else -> Equipment.BODY_ONLY
        }
    }
}
