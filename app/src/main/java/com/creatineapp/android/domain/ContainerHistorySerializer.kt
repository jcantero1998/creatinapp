package com.creatineapp.android.domain

import com.creatineapp.android.domain.model.ContainerHistoryEntry
import java.time.LocalDate

object ContainerHistorySerializer {
    private const val FIELD_DELIMITER = "|"
    private const val RECORD_DELIMITER = "\n"

    fun serialize(entries: List<ContainerHistoryEntry>): String {
        if (entries.isEmpty()) return ""
        return entries.joinToString(RECORD_DELIMITER) { entry ->
            val sanitizedId = entry.id.replace(FIELD_DELIMITER, "_").replace(RECORD_DELIMITER, "")
            listOf(
                sanitizedId,
                entry.startDate.toString(),
                entry.endDate.toString(),
                entry.totalGrams.toString(),
                entry.daysLasted.coerceAtLeast(1).toString()
            ).joinToString(FIELD_DELIMITER)
        }
    }

    fun deserialize(raw: String): List<ContainerHistoryEntry> {
        if (raw.isBlank()) return emptyList()
        return raw.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .mapNotNull { parseLine(it) }
            .toList()
    }

    private fun parseLine(line: String): ContainerHistoryEntry? {
        val parts = line.split(FIELD_DELIMITER)
        if (parts.size != 5) return null
        return try {
            val id = parts[0]
            if (id.isBlank()) return null
            val startDate = LocalDate.parse(parts[1])
            val endDate = LocalDate.parse(parts[2])
            val totalGrams = parts[3].toDouble()
            val daysLasted = parts[4].toInt()
            if (totalGrams <= 0.0 || daysLasted <= 0) return null
            ContainerHistoryEntry(
                id = id,
                startDate = startDate,
                endDate = endDate,
                totalGrams = totalGrams,
                daysLasted = daysLasted
            )
        } catch (_: Exception) {
            null
        }
    }
}
