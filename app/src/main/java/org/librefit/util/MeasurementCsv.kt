/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 * Copyright (c) 2025-2026. The LibreFit Contributors
 *
 * LibreFit is subject to additional terms covering author attribution and trademark usage;
 * see the ADDITIONAL_TERMS.md and TRADEMARK_POLICY.md files in the project root.
 */

package org.librefit.util

import org.librefit.db.entity.Measurement
import java.time.format.DateTimeFormatter

/**
 * Exports measurements as CSV, one row per measurement:
 * `Datum;Gewicht (kg);Körperfett (%);Muskulatur (%);Unterarm links;Unterarm rechts;Oberarm links;Oberarm rechts;Oberschenkel links;Oberschenkel rechts;Wade links;Wade rechts;Hüfte;Bauch;Brust;Schulter;Notizen`
 */
object MeasurementCsv {

    private const val DELIMITER = ';'

    private val dateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE_TIME

    private val header = listOf(
        "Datum",
        "Gewicht (kg)",
        "Körperfett (%)",
        "Muskulatur (%)",
        "Unterarm links",
        "Unterarm rechts",
        "Oberarm links",
        "Oberarm rechts",
        "Oberschenkel links",
        "Oberschenkel rechts",
        "Wade links",
        "Wade rechts",
        "Hüfte",
        "Bauch",
        "Brust",
        "Schulter",
        "Notizen"
    )

    fun measurementsToCsv(measurements: List<Measurement>): String {
        val lines = mutableListOf(Csv.join(header, DELIMITER))
        for (m in measurements) {
            lines.add(
                Csv.join(
                    listOf(
                        m.date.format(dateTimeFormatter),
                        format(m.bodyWeight.inKilograms),
                        if (m.bodyFatPercentage != 0) m.bodyFatPercentage.toString() else "",
                        if (m.muscleMassPercentage != 0) m.muscleMassPercentage.toString() else "",
                        format(m.forearmLeft),
                        format(m.forearmRight),
                        format(m.upperArmLeft),
                        format(m.upperArmRight),
                        format(m.thighLeft),
                        format(m.thighRight),
                        format(m.calfLeft),
                        format(m.calfRight),
                        format(m.hip),
                        format(m.waist),
                        format(m.chest),
                        format(m.shoulder),
                        m.notes
                    ),
                    DELIMITER
                )
            )
        }
        return lines.joinToString("\n")
    }

    private fun format(value: Double): String {
        if (value == 0.0) return ""
        return if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()
    }
}
