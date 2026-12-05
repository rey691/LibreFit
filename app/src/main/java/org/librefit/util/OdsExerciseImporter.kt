/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 * Copyright (c) 2025-2026. The LibreFit Contributors
 *
 * LibreFit is subject to additional terms covering author attribution and trademark usage;
 * see the ADDITIONAL_TERMS.md and TRADEMARK_POLICY.md files in the project root.
 */

package org.librefit.util

import org.librefit.db.entity.ExerciseDC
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

    /**
     * Reads [input] (the raw bytes of an `.ods` file) and returns the exercises
     * it contains. Throws [IllegalArgumentException] when the file contains no
     * parsable exercise table.
     */
    fun import(input: InputStream): List<ExerciseDC> {
        val contentXml = readContentXml(input) ?: throw IllegalArgumentException("No content.xml")
        return ExerciseTableMapper.fromRows(parseTable(contentXml))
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
}
