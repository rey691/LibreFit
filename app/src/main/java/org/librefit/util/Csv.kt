/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 * Copyright (c) 2025-2026. The LibreFit Contributors
 *
 * LibreFit is subject to additional terms covering author attribution and trademark usage;
 * see the ADDITIONAL_TERMS.md and TRADEMARK_POLICY.md files in the project root.
 */

package org.librefit.util

/**
 * Minimal RFC 4180-style CSV reader and writer.
 *
 * Parsing auto-detects the delimiter (`;` or `,`) from the first non-empty line and
 * supports quoted fields containing delimiters, line breaks and escaped quotes (`""`).
 */
object Csv {

    fun parse(content: String): List<List<String>> {
        val delimiter = detectDelimiter(content)
        val rows = mutableListOf<List<String>>()
        var row = mutableListOf<String>()
        var field = StringBuilder()
        var inQuotes = false
        var i = 0

        fun endField() {
            row.add(field.toString())
            field = StringBuilder()
        }

        fun endRow() {
            endField()
            rows.add(row)
            row = mutableListOf()
        }

        while (i < content.length) {
            val c = content[i]
            when {
                inQuotes -> when {
                    c == '"' && i + 1 < content.length && content[i + 1] == '"' -> {
                        field.append('"')
                        i++
                    }

                    c == '"' -> inQuotes = false
                    else -> field.append(c)
                }

                c == '"' && field.isEmpty() -> inQuotes = true
                c == delimiter -> endField()
                (c == '\n') || (c == '\r' && content.getOrNull(i + 1) != '\n') -> {
                    if (c == '\r') i++
                    if (field.isNotEmpty() || row.isNotEmpty()) endRow()
                }

                else -> field.append(c)
            }
            i++
        }
        if (field.isNotEmpty() || row.isNotEmpty()) endRow()
        return rows
    }

    fun escape(field: String, delimiter: Char = ';'): String {
        val needsQuotes = field.contains(delimiter) || field.contains('"') ||
            field.contains('\n') || field.contains('\r')
        if (!needsQuotes) return field
        return "\"" + field.replace("\"", "\"\"") + "\""
    }

    fun join(fields: List<String>, delimiter: Char = ';'): String {
        return fields.joinToString(delimiter.toString()) { escape(it, delimiter) }
    }

    private fun detectDelimiter(content: String): Char {
        val firstLine = content.lineSequence().firstOrNull { it.isNotBlank() } ?: return ';'
        val inQuotes = { segment: String ->
            segment.count { it == '"' } % 2 != 0
        }
        var semicolons = 0
        var commas = 0
        var quoted = false
        for (c in firstLine) {
            when {
                c == '"' -> quoted = !quoted
                c == ';' && !quoted -> semicolons++
                c == ',' && !quoted -> commas++
            }
        }
        return if (commas > semicolons) ',' else ';'
    }
}
