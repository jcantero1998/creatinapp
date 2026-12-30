package com.creatineapp.android.domain

import com.creatineapp.android.domain.model.AppLanguage
import com.creatineapp.android.domain.model.AppThemeMode
import com.creatineapp.android.domain.model.ContainerHistoryEntry
import com.creatineapp.android.domain.model.DosePhase
import com.creatineapp.android.domain.model.IntakeRecord
import com.creatineapp.android.domain.model.NotificationStyle
import com.creatineapp.android.domain.model.ReminderSettings
import com.creatineapp.android.domain.model.ReminderTone
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

data class BackupData(
    val settings: ReminderSettings,
    val records: List<IntakeRecord>,
    val containerHistory: List<ContainerHistoryEntry>
)

object BackupSerializer {
    private const val BACKUP_VERSION = "1"

    fun exportJson(data: BackupData): String {
        val s = data.settings
        val sb = StringBuilder()
        sb.append("{\n")
        sb.append("  \"version\": ").append(jsonString(BACKUP_VERSION)).append(",\n")
        sb.append("  \"settings\": {\n")
        sb.append("    \"enabled\": ").append(s.enabled).append(",\n")
        sb.append("    \"reminderHour\": ").append(s.reminderHour).append(",\n")
        sb.append("    \"reminderMinute\": ").append(s.reminderMinute).append(",\n")
        sb.append("    \"activeDays\": ").append(jsonIntArray(s.activeDays.sorted())).append(",\n")
        sb.append("    \"smartNagEnabled\": ").append(s.smartNagEnabled).append(",\n")
        sb.append("    \"smartNagIntervalMinutes\": ").append(s.smartNagIntervalMinutes).append(",\n")
        sb.append("    \"smartNagMaxCount\": ").append(s.smartNagMaxCount).append(",\n")
        sb.append("    \"snoozeMinutes\": ").append(s.snoozeMinutes).append(",\n")
        sb.append("    \"quietHoursEnabled\": ").append(s.quietHoursEnabled).append(",\n")
        sb.append("    \"quietStartHour\": ").append(s.quietStartHour).append(",\n")
        sb.append("    \"quietStartMinute\": ").append(s.quietStartMinute).append(",\n")
        sb.append("    \"notificationStyle\": ").append(jsonString(s.notificationStyle.name)).append(",\n")
        sb.append("    \"reminderTone\": ").append(jsonString(s.reminderTone.name)).append(",\n")
        sb.append("    \"customMessage\": ").append(jsonString(s.customMessage)).append(",\n")
        sb.append("    \"customPhrases\": ").append(jsonStringArray(s.customPhrases)).append(",\n")
        sb.append("    \"mutedBuiltinPhrases\": ").append(jsonStringArray(s.mutedBuiltinPhrases.sorted())).append(",\n")
        sb.append("    \"dosePhase\": ").append(jsonString(s.dosePhase.name)).append(",\n")
        sb.append("    \"gramsPerDose\": ").append(s.gramsPerDose).append(",\n")
        sb.append("    \"dosesPerDay\": ").append(s.dosesPerDay).append(",\n")
        sb.append("    \"loadingIntervalHours\": ").append(s.loadingIntervalHours).append(",\n")
        sb.append("    \"loadingStartDateIso\": ").append(jsonNullableString(s.loadingStartDateIso)).append(",\n")
        sb.append("    \"loadingDurationDays\": ").append(s.loadingDurationDays).append(",\n")
        sb.append("    \"autoSwitchToMaintenance\": ").append(s.autoSwitchToMaintenance).append(",\n")
        sb.append("    \"pauseUntilDateIso\": ").append(jsonNullableString(s.pauseUntilDateIso)).append(",\n")
        sb.append("    \"pausedDatesIso\": ").append(jsonStringArray(s.pausedDatesIso.sorted())).append(",\n")
        sb.append("    \"stockEnabled\": ").append(s.stockEnabled).append(",\n")
        sb.append("    \"containerTotalGrams\": ").append(s.containerTotalGrams).append(",\n")
        sb.append("    \"stockRemainingGrams\": ").append(s.stockRemainingGrams).append(",\n")
        sb.append("    \"lowStockThresholdGrams\": ").append(s.lowStockThresholdGrams).append(",\n")
        sb.append("    \"currentContainerStartDateIso\": ").append(jsonString(s.currentContainerStartDateIso)).append(",\n")
        sb.append("    \"onboardingCompleted\": ").append(s.onboardingCompleted).append(",\n")
        sb.append("    \"appLanguage\": ").append(jsonString(s.appLanguage.name)).append(",\n")
        sb.append("    \"customReminderTimes\": ").append(jsonStringArray(s.customReminderTimes)).append(",\n")
        sb.append("    \"themeMode\": ").append(jsonString(s.themeMode.name)).append("\n")
        sb.append("  },\n")

        sb.append("  \"records\": [\n")
        data.records.forEachIndexed { index, r ->
            sb.append("    {")
            sb.append("\"id\": ").append(jsonString(r.id)).append(", ")
            sb.append("\"date\": ").append(jsonString(r.date.toString())).append(", ")
            sb.append("\"timestampEpochMillis\": ").append(r.timestampEpochMillis).append(", ")
            sb.append("\"grams\": ").append(r.grams).append(", ")
            sb.append("\"targetDosesForDay\": ").append(r.targetDosesForDay)
            sb.append("}")
            if (index < data.records.lastIndex) sb.append(",")
            sb.append("\n")
        }
        sb.append("  ],\n")

        sb.append("  \"containerHistory\": [\n")
        data.containerHistory.forEachIndexed { index, h ->
            sb.append("    {")
            sb.append("\"id\": ").append(jsonString(h.id)).append(", ")
            sb.append("\"startDate\": ").append(jsonString(h.startDate.toString())).append(", ")
            sb.append("\"endDate\": ").append(jsonString(h.endDate.toString())).append(", ")
            sb.append("\"totalGrams\": ").append(h.totalGrams).append(", ")
            sb.append("\"daysLasted\": ").append(h.daysLasted)
            sb.append("}")
            if (index < data.containerHistory.lastIndex) sb.append(",")
            sb.append("\n")
        }
        sb.append("  ]\n")
        sb.append("}")
        return sb.toString()
    }

    fun importJson(raw: String): BackupData? {
        return try {
            val root = JsonParser(raw).parse() as? JsonValue.JObj ?: return null
            val settingsObj = root.obj("settings") ?: return null
            val defaults = ReminderSettings()

            val activeDays = settingsObj.arr("activeDays")
                ?.items
                ?.mapNotNull { (it as? JsonValue.JNum)?.toInt() }
                ?.filter { it in 1..7 }
                ?.toSet()
                ?: defaults.activeDays

            val notificationStyle = settingsObj.str("notificationStyle")
                ?.let { name -> NotificationStyle.entries.firstOrNull { it.name == name } }
                ?: defaults.notificationStyle

            val reminderTone = settingsObj.str("reminderTone")
                ?.let { name -> ReminderTone.entries.firstOrNull { it.name == name } }
                ?: defaults.reminderTone

            val dosePhase = settingsObj.str("dosePhase")
                ?.let { name -> DosePhase.entries.firstOrNull { it.name == name } }
                ?: defaults.dosePhase

            val appLanguage = settingsObj.str("appLanguage")
                ?.let { name -> AppLanguage.entries.firstOrNull { it.name == name } }
                ?: defaults.appLanguage

            val themeMode = settingsObj.str("themeMode")
                ?.let { name -> AppThemeMode.entries.firstOrNull { it.name == name } }
                ?: defaults.themeMode

            val customReminderTimes = settingsObj.arr("customReminderTimes")
                ?.items
                ?.mapNotNull { (it as? JsonValue.JStr)?.value }
                ?.let { list ->
                    ReminderTimeCalculator.parseCustomTimes(list)
                        .take(8)
                        .map { DateFormatting.formatHourMinute(it.hour, it.minute) }
                }
                ?: defaults.customReminderTimes

            val customPhrases = settingsObj.arr("customPhrases")
                ?.items
                ?.mapNotNull { (it as? JsonValue.JStr)?.value }
                ?.filter { it.isNotBlank() }
                ?: defaults.customPhrases

            val mutedBuiltinPhrases = settingsObj.arr("mutedBuiltinPhrases")
                ?.items
                ?.mapNotNull { (it as? JsonValue.JStr)?.value }
                ?.toSet()
                ?: defaults.mutedBuiltinPhrases

            val pausedDatesIso = settingsObj.arr("pausedDatesIso")
                ?.items
                ?.mapNotNull { (it as? JsonValue.JStr)?.value }
                ?.filter { runCatching { LocalDate.parse(it) }.isSuccess }
                ?.toSet()
                ?: defaults.pausedDatesIso

            val settings = ReminderSettings(
                enabled = settingsObj.bool("enabled") ?: defaults.enabled,
                reminderHour = (settingsObj.int("reminderHour") ?: defaults.reminderHour).coerceIn(0, 23),
                reminderMinute = (settingsObj.int("reminderMinute") ?: defaults.reminderMinute).coerceIn(0, 59),
                activeDays = activeDays,
                smartNagEnabled = settingsObj.bool("smartNagEnabled") ?: defaults.smartNagEnabled,
                smartNagIntervalMinutes = (settingsObj.int("smartNagIntervalMinutes") ?: defaults.smartNagIntervalMinutes).coerceIn(5, 240),
                smartNagMaxCount = (settingsObj.int("smartNagMaxCount") ?: defaults.smartNagMaxCount).coerceIn(1, 24),
                snoozeMinutes = (settingsObj.int("snoozeMinutes") ?: defaults.snoozeMinutes).coerceIn(1, 180),
                quietHoursEnabled = settingsObj.bool("quietHoursEnabled") ?: defaults.quietHoursEnabled,
                quietStartHour = (settingsObj.int("quietStartHour") ?: defaults.quietStartHour).coerceIn(0, 23),
                quietStartMinute = (settingsObj.int("quietStartMinute") ?: defaults.quietStartMinute).coerceIn(0, 59),
                notificationStyle = notificationStyle,
                reminderTone = reminderTone,
                customMessage = settingsObj.str("customMessage") ?: defaults.customMessage,
                customPhrases = customPhrases,
                mutedBuiltinPhrases = mutedBuiltinPhrases,
                dosePhase = dosePhase,
                gramsPerDose = (settingsObj.double("gramsPerDose") ?: defaults.gramsPerDose).coerceIn(0.5, 50.0),
                dosesPerDay = (settingsObj.int("dosesPerDay") ?: defaults.dosesPerDay).coerceIn(1, 8),
                loadingIntervalHours = (settingsObj.int("loadingIntervalHours") ?: defaults.loadingIntervalHours).coerceIn(1, 12),
                loadingStartDateIso = settingsObj.nullableStr("loadingStartDateIso"),
                loadingDurationDays = (settingsObj.int("loadingDurationDays") ?: defaults.loadingDurationDays).coerceIn(2, 30),
                autoSwitchToMaintenance = settingsObj.bool("autoSwitchToMaintenance") ?: defaults.autoSwitchToMaintenance,
                pauseUntilDateIso = settingsObj.nullableStr("pauseUntilDateIso"),
                pausedDatesIso = pausedDatesIso,
                stockEnabled = settingsObj.bool("stockEnabled") ?: defaults.stockEnabled,
                containerTotalGrams = (settingsObj.double("containerTotalGrams") ?: defaults.containerTotalGrams).coerceIn(10.0, 20000.0),
                stockRemainingGrams = (settingsObj.double("stockRemainingGrams") ?: defaults.stockRemainingGrams).coerceIn(0.0, 20000.0),
                lowStockThresholdGrams = (settingsObj.double("lowStockThresholdGrams") ?: defaults.lowStockThresholdGrams).coerceIn(1.0, 5000.0),
                currentContainerStartDateIso = settingsObj.str("currentContainerStartDateIso")
                    ?.takeIf { runCatching { LocalDate.parse(it) }.isSuccess }
                    ?: defaults.currentContainerStartDateIso,
                onboardingCompleted = settingsObj.bool("onboardingCompleted") ?: true,
                appLanguage = appLanguage,
                customReminderTimes = customReminderTimes,
                themeMode = themeMode
            )

            val records = root.arr("records")?.items?.mapNotNull { item ->
                val obj = item as? JsonValue.JObj ?: return@mapNotNull null
                val id = obj.str("id")?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val date = obj.str("date")?.let { LocalDate.parse(it) } ?: return@mapNotNull null
                val ts = obj.long("timestampEpochMillis") ?: return@mapNotNull null
                val grams = obj.double("grams")?.takeIf { it > 0.0 } ?: return@mapNotNull null
                val target = obj.int("targetDosesForDay")?.takeIf { it > 0 } ?: return@mapNotNull null
                IntakeRecord(id, date, ts, grams, target)
            }.orEmpty()

            val containerHistory = root.arr("containerHistory")?.items?.mapNotNull { item ->
                val obj = item as? JsonValue.JObj ?: return@mapNotNull null
                val id = obj.str("id")?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val startDate = obj.str("startDate")?.let { LocalDate.parse(it) } ?: return@mapNotNull null
                val endDate = obj.str("endDate")?.let { LocalDate.parse(it) } ?: return@mapNotNull null
                val totalGrams = obj.double("totalGrams")?.takeIf { it > 0.0 } ?: return@mapNotNull null
                val daysLasted = obj.int("daysLasted")?.takeIf { it > 0 } ?: return@mapNotNull null
                ContainerHistoryEntry(id, startDate, endDate, totalGrams, daysLasted)
            }.orEmpty()

            BackupData(settings = settings, records = records, containerHistory = containerHistory)
        } catch (_: Exception) {
            null
        }
    }

    fun exportCsv(
        records: List<IntakeRecord>,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        val sb = StringBuilder()
        sb.append("fecha,hora,gramos,objetivo_dosis_dia\n")
        records.sortedBy { it.timestampEpochMillis }.forEach { record ->
            val time = Instant.ofEpochMilli(record.timestampEpochMillis)
                .atZone(zoneId)
                .toLocalTime()
            val timeStr = String.format(Locale.US, "%02d:%02d", time.hour, time.minute)
            val gramsStr = String.format(Locale.US, "%.1f", record.grams)
            sb.append(record.date.toString())
                .append(',')
                .append(timeStr)
                .append(',')
                .append(gramsStr)
                .append(',')
                .append(record.targetDosesForDay)
                .append('\n')
        }
        return sb.toString()
    }

    private fun jsonString(value: String): String {
        val sb = StringBuilder("\"")
        value.forEach { ch ->
            when (ch) {
                '\\' -> sb.append("\\\\")
                '"' -> sb.append("\\\"")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> {
                    if (ch.code < 0x20) {
                        sb.append(String.format(Locale.US, "\\u%04x", ch.code))
                    } else {
                        sb.append(ch)
                    }
                }
            }
        }
        sb.append("\"")
        return sb.toString()
    }

    private fun jsonNullableString(value: String?): String =
        if (value == null) "null" else jsonString(value)

    private fun jsonIntArray(values: List<Int>): String =
        values.joinToString(prefix = "[", postfix = "]", separator = ", ")

    private fun jsonStringArray(values: List<String>): String =
        values.joinToString(prefix = "[", postfix = "]", separator = ", ") { jsonString(it) }

    private sealed class JsonValue {
        data class JObj(val map: Map<String, JsonValue>) : JsonValue() {
            fun obj(key: String) = map[key] as? JObj
            fun arr(key: String) = map[key] as? JArr
            fun str(key: String) = (map[key] as? JStr)?.value
            fun nullableStr(key: String) = when (val v = map[key]) {
                is JStr -> v.value
                else -> null
            }
            fun bool(key: String) = (map[key] as? JBool)?.value
            fun int(key: String) = (map[key] as? JNum)?.toInt()
            fun long(key: String) = (map[key] as? JNum)?.toLong()
            fun double(key: String) = (map[key] as? JNum)?.value
        }

        data class JArr(val items: List<JsonValue>) : JsonValue()
        data class JStr(val value: String) : JsonValue()
        data class JNum(val value: Double, val raw: String) : JsonValue() {
            fun toInt(): Int? = raw.toIntOrNull() ?: value.toInt()
            fun toLong(): Long? = raw.toLongOrNull() ?: value.toLong()
        }

        data class JBool(val value: Boolean) : JsonValue()
        data object JNull : JsonValue()
    }

    private class JsonParser(private val input: String) {
        private var pos = 0

        fun parse(): JsonValue {
            skipWhitespace()
            val value = parseValue()
            skipWhitespace()
            if (pos != input.length) {
                throw IllegalArgumentException("Unexpected trailing characters at $pos")
            }
            return value
        }

        private fun parseValue(): JsonValue {
            skipWhitespace()
            if (pos >= input.length) throw IllegalArgumentException("Unexpected EOF")
            return when (input[pos]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> JsonValue.JStr(parseString())
                't' -> parseLiteral("true", JsonValue.JBool(true))
                'f' -> parseLiteral("false", JsonValue.JBool(false))
                'n' -> parseLiteral("null", JsonValue.JNull)
                '-', in '0'..'9' -> parseNumber()
                else -> throw IllegalArgumentException("Unexpected char '${input[pos]}' at $pos")
            }
        }

        private fun parseObject(): JsonValue.JObj {
            expect('{')
            skipWhitespace()
            val map = LinkedHashMap<String, JsonValue>()
            if (peek() == '}') {
                pos++
                return JsonValue.JObj(map)
            }
            while (true) {
                skipWhitespace()
                val key = parseString()
                skipWhitespace()
                expect(':')
                val value = parseValue()
                map[key] = value
                skipWhitespace()
                when (peek()) {
                    ',' -> pos++
                    '}' -> {
                        pos++
                        return JsonValue.JObj(map)
                    }
                    else -> throw IllegalArgumentException("Expected ',' or '}' at $pos")
                }
            }
        }

        private fun parseArray(): JsonValue.JArr {
            expect('[')
            skipWhitespace()
            val items = mutableListOf<JsonValue>()
            if (peek() == ']') {
                pos++
                return JsonValue.JArr(items)
            }
            while (true) {
                items.add(parseValue())
                skipWhitespace()
                when (peek()) {
                    ',' -> pos++
                    ']' -> {
                        pos++
                        return JsonValue.JArr(items)
                    }
                    else -> throw IllegalArgumentException("Expected ',' or ']' at $pos")
                }
            }
        }

        private fun parseString(): String {
            expect('"')
            val sb = StringBuilder()
            while (pos < input.length) {
                val ch = input[pos++]
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (pos >= input.length) throw IllegalArgumentException("Unterminated escape")
                        when (val esc = input[pos++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (pos + 4 > input.length) throw IllegalArgumentException("Bad unicode escape")
                                val hex = input.substring(pos, pos + 4)
                                sb.append(hex.toInt(16).toChar())
                                pos += 4
                            }
                            else -> throw IllegalArgumentException("Invalid escape \\$esc")
                        }
                    }
                    else -> sb.append(ch)
                }
            }
            throw IllegalArgumentException("Unterminated string")
        }

        private fun parseNumber(): JsonValue.JNum {
            val start = pos
            if (peek() == '-') pos++
            while (pos < input.length && input[pos].isDigit()) pos++
            if (pos < input.length && input[pos] == '.') {
                pos++
                while (pos < input.length && input[pos].isDigit()) pos++
            }
            if (pos < input.length && (input[pos] == 'e' || input[pos] == 'E')) {
                pos++
                if (pos < input.length && (input[pos] == '+' || input[pos] == '-')) pos++
                while (pos < input.length && input[pos].isDigit()) pos++
            }
            val raw = input.substring(start, pos)
            val value = raw.toDoubleOrNull() ?: throw IllegalArgumentException("Invalid number $raw")
            return JsonValue.JNum(value, raw)
        }

        private fun parseLiteral(literal: String, result: JsonValue): JsonValue {
            if (!input.startsWith(literal, pos)) {
                throw IllegalArgumentException("Expected $literal at $pos")
            }
            pos += literal.length
            return result
        }

        private fun expect(expected: Char) {
            if (pos >= input.length || input[pos] != expected) {
                throw IllegalArgumentException("Expected '$expected' at $pos")
            }
            pos++
        }

        private fun peek(): Char? = if (pos < input.length) input[pos] else null

        private fun skipWhitespace() {
            while (pos < input.length && input[pos].isWhitespace()) pos++
        }
    }
}
