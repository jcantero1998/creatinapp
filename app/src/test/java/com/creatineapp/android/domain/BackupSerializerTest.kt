package com.creatineapp.android.domain

import com.creatineapp.android.domain.model.AppLanguage
import com.creatineapp.android.domain.model.AppThemeMode
import com.creatineapp.android.domain.model.ContainerHistoryEntry
import com.creatineapp.android.domain.model.DosePhase
import com.creatineapp.android.domain.model.IntakeRecord
import com.creatineapp.android.domain.model.ReminderSettings
import com.creatineapp.android.domain.model.ReminderTone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class BackupSerializerTest {

    @Test
    fun `exportJson and importJson round-trip all fields including accents and quotes`() {
        val original = BackupData(
            settings = ReminderSettings(
                reminderHour = 10,
                reminderMinute = 30,
                quietHoursEnabled = true,
                quietStartHour = 21,
                quietStartMinute = 45,
                reminderTone = ReminderTone.RANDOM_FUNNY,
                customMessage = "Mensaje con \"comillas\"\ny acentos: ¡ánimo!",
                customPhrases = listOf("¡Hora del scoop, máquina!", "Sin excusas hoy"),
                mutedBuiltinPhrases = setOf("Frase silenciada"),
                dosePhase = DosePhase.LOADING,
                dosesPerDay = 4,
                loadingStartDateIso = "2026-12-25",
                loadingDurationDays = 5,
                pausedDatesIso = setOf("2026-12-24"),
                onboardingCompleted = true,
                appLanguage = AppLanguage.ENGLISH,
                customReminderTimes = listOf("08:15", "14:30", "20:00"),
                themeMode = AppThemeMode.DARK,
                gramsPerDose = 25.0,
                containerTotalGrams = 2000.0,
                stockRemainingGrams = 1850.0,
                lowStockThresholdGrams = 250.0
            ),
            records = listOf(
                IntakeRecord("r1", LocalDate.of(2026, 12, 28), 1_700_000_000_000L, 5.0, 4),
                IntakeRecord("r2", LocalDate.of(2026, 12, 29), 1_700_003_600_000L, 5.0, 4)
            ),
            containerHistory = listOf(
                ContainerHistoryEntry("c1", LocalDate.of(2026, 10, 1), LocalDate.of(2026, 11, 29), 300.0, 59)
            )
        )

        val json = BackupSerializer.exportJson(original)
        val restored = BackupSerializer.importJson(json)
        assertNotNull(restored)
        assertEquals(original, restored)
    }

    @Test
    fun `importJson returns null for corrupted input`() {
        assertNull(BackupSerializer.importJson("{not valid json"))
        assertNull(BackupSerializer.importJson("[]"))
        assertNull(BackupSerializer.importJson(""))
    }

    @Test
    fun `exportCsv writes header and formatted rows`() {
        val zone = ZoneId.of("UTC")
        val ts = LocalDate.of(2026, 12, 29).atTime(9, 15).atZone(zone).toInstant().toEpochMilli()
        val csv = BackupSerializer.exportCsv(
            records = listOf(IntakeRecord("r1", LocalDate.of(2026, 12, 29), ts, 5.0, 1)),
            zoneId = zone
        )
        assertTrue(csv.startsWith("fecha,hora,gramos,objetivo_dosis_dia\n"))
        assertTrue(csv.contains("2026-12-29,09:15,5.0,1"))
    }

    @Test
    fun `importJson defaults appLanguage to SYSTEM when missing from older backup`() {
        val legacyJson = """
            {
              "version": "1",
              "settings": {
                "enabled": true,
                "reminderHour": 8,
                "reminderMinute": 0
              },
              "records": [],
              "containerHistory": []
            }
        """.trimIndent()
        val parsed = BackupSerializer.importJson(legacyJson)
        assertNotNull(parsed)
        assertEquals(AppLanguage.SYSTEM, parsed!!.settings.appLanguage)
        assertEquals(AppThemeMode.SYSTEM, parsed.settings.themeMode)
        assertTrue(parsed.settings.customReminderTimes.isEmpty())
    }
}
