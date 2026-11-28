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
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.InputStream
import java.util.zip.ZipInputStream

/**
 * Parses the user's exercise rating table from an `.ods` file (OpenDocument Spreadsheet).
 *
 * The file must contain one table whose header row has a column named like
 * "Übung" (the exercise name) and optionally the muscle group columns
 * "Rücken", "Brust", "Schulter", "Bizeps", "Trizeps", "Bauch" and "Beine"
 * holding integer scores from 0 to 9. An optional "ID" column is ignored.
 *
 * The parsed exercises are returned as [ExerciseDC] entries flagged as
 * custom exercises, with the scores stored in [ExerciseDC.muscleScores].
 */
object OdsExerciseImporter {

    private val muscleHeaderAliases = mapOf(
        "rücken" to Muscle.LATS,
        "ruecken" to Muscle.LATS,
        "brust" to Muscle.CHEST,
        "schulter" to Muscle.SHOULDERS,
        "bizeps" to Muscle.BICEPS,
        "trizeps" to Muscle.TRICEPS,
        "bauch" to Muscle.ABDOMINALS,
        "beine" to Muscle.QUADRICEPS
    )

    /**
     * Reads [input] (the raw bytes of an `.ods` file) and returns the exercises
     * it contains. Throws [IllegalArgumentException] when the file contains no
     * parsable exercise table.
     */
    fun import(input: InputStream): List<ExerciseDC> {
        val contentXml = readContentXml(input) ?: throw IllegalArgumentException("No content.xml")
        val rows = parseTable(contentXml)
        val header = rows.firstOrNull { row -> row.any { it.isNotBlank() } }
            ?: throw IllegalArgumentException("Empty table")
        val nameIndex = header.indexOfFirst {
            it.equals("Übung", true) || it.equals("uebung", true) || it.equals("name", true)
        }
        if (nameIndex == -1) throw IllegalArgumentException("No Übung column")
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

    private fun readContentXml(input: InputStream): InputStream? {
        ZipInputStream(input.buffered()).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (entry.name == "content.xml") {
                    val bytes = zip.readBytes()
                    return bytes.inputStream()
                }
                entry = zip.nextEntry
            }
        }
        return null
    }

    private fun parseTable(contentXml: InputStream): List<List<String>> {
        val parser = XmlPullParserFactory.newInstance().newPullParser().apply {
            setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, true)
            setInput(contentXml, null)
        }
        val rows = mutableListOf<MutableList<String>>()
        var currentRow: MutableList<String>? = null
        var currentCell: StringBuilder? = null
        var repeat = 1

        fun flushCell() {
            val cellText = currentCell?.toString()?.trim().orEmpty()
            val row = currentRow
            if (row != null) {
                repeat(minOf(repeat, 64)) { row.add(cellText) }
            }
            currentCell = null
            repeat = 1
        }

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "table-row" -> {
                        currentRow = mutableListOf()
                    }

                    "table-cell", "covered-table-cell" -> {
                        currentCell = StringBuilder()
                        repeat = parser.getAttributeValue(
                            "urn:oasis:names:tc:opendocument:xmlns:table:1.0",
                            "number-columns-repeated"
                        )?.toIntOrNull() ?: 1
                    }

                    "p", "span" -> {
                        if (currentCell != null && parser.next() == XmlPullParser.TEXT) {
                            currentCell!!.append(parser.text)
                        }
                    }
                }

                XmlPullParser.END_TAG -> when (parser.name) {
                    "table-cell", "covered-table-cell" -> flushCell()

                    "table-row" -> {
                        currentRow?.let { rows.add(it) }
                        currentRow = null
                    }
                }

                XmlPullParser.TEXT -> {
                    if (currentCell != null) currentCell!!.append(parser.text)
                }
            }
            event = parser.next()
        }
        return rows
    }

    private fun idFromName(name: String): String {
        val transliterated = name
            .replace("ä", "ae").replace("ö", "oe").replace("ü", "ue").replace("ß", "ss")
            .replace("Ä", "Ae").replace("Ö", "Oe").replace("Ü", "Ue")
        val slug = transliterated.map { c ->
            if (c.code < 128 && c.isLetterOrDigit()) c else if (c == '-' || c == '_') c else '_'
        }.joinToString("").replace(Regex("_+"), "_").trim('_')
        return slug.ifBlank { "custom" }
    }

    private fun equipmentFromName(name: String): Equipment {
        val n = name.lowercase()
        return when {
            "langhantel" in n || "t-bar" in n || n == "bankdrücken" -> Equipment.BARBELL
            "kurzhantel" in n || "shrugs" in n || "farmers" in n -> Equipment.DUMBBELL
            "kabel" in n -> Equipment.CABLE
            "maschine" in n || "beincurls" in n || "beinstrecken" in n -> Equipment.MACHINE
            "klimmzug" in n -> Equipment.PULL_UP_BAR
            else -> Equipment.BODY_ONLY
        }
    }
}
