package com.creatineapp.android.domain

import com.creatineapp.android.domain.model.IntakeRecord
import java.time.LocalDate

object IntakeRecordSerializer {
    private const val FIELD_DELIMITER = "|"
    private const val RECORD_DELIMITER = "\n"

    fun serialize(records: List<IntakeRecord>): String {
        if (records.isEmpty()) return ""
        return records.joinToString(RECORD_DELIMITER) { record ->
            val sanitizedId = record.id.replace(FIELD_DELIMITER, "_").replace(RECORD_DELIMITER, "")
            listOf(
                sanitizedId,
                record.date.toString(),
                record.timestampEpochMillis.toString(),
                record.grams.toString(),
                record.targetDosesForDay.coerceAtLeast(1).toString()
            ).joinToString(FIELD_DELIMITER)
        }
    }

    fun deserialize(raw: String): List<IntakeRecord> {
        if (raw.isBlank()) return emptyList()
        return raw.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .mapNotNull { line -> parseLine(line) }
            .toList()
    }

    private fun parseLine(line: String): IntakeRecord? {
        val parts = line.split(FIELD_DELIMITER)
        if (parts.size != 5) return null
        return try {
            val id = parts[0]
            if (id.isBlank()) return null
            val date = LocalDate.parse(parts[1])
            val timestamp = parts[2].toLong()
            val grams = parts[3].toDouble()
            val targetDoses = parts[4].toInt()
            if (grams <= 0.0 || targetDoses <= 0) return null
            IntakeRecord(
                id = id,
                date = date,
                timestampEpochMillis = timestamp,
                grams = grams,
                targetDosesForDay = targetDoses
            )
        } catch (_: Exception) {
            null
        }
    }
}
