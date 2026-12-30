package com.creatineapp.android.domain.model

import java.time.LocalDate
import java.time.LocalTime
import java.util.Locale

enum class AppLanguage(val tag: String?) {
    SYSTEM(null),
    SPANISH("es"),
    ENGLISH("en");

    fun isEnglish(systemLocale: Locale = Locale.getDefault()): Boolean = when (this) {
        SPANISH -> false
        ENGLISH -> true
        SYSTEM -> !systemLocale.language.equals("es", ignoreCase = true)
    }

    fun toLocale(systemLocale: Locale = Locale.getDefault()): Locale = when (this) {
        SPANISH -> Locale.forLanguageTag("es-ES")
        ENGLISH -> Locale.ENGLISH
        SYSTEM -> systemLocale
    }
}

enum class AppThemeMode {
    SYSTEM,
    DARK,
    LIGHT
}

enum class DosePhase(val label: String, val defaultDosesPerDay: Int) {
    MAINTENANCE("Mantenimiento", 1),
    LOADING("Fase de carga", 4)
}

enum class NotificationStyle(
    val label: String,
    val description: String,
    val channelId: String
) {
    HIGH_PRIORITY(
        "Prioritario",
        "Aviso emergente con sonido y vibración",
        "creatine_reminders_high"
    ),
    NORMAL(
        "Normal",
        "Sonido y vibración estándar",
        "creatine_reminders_normal"
    ),
    SILENT(
        "Silencioso",
        "Solo aviso visual sin sonido",
        "creatine_reminders_silent"
    )
}

data class ReminderSettings(
    val enabled: Boolean = true,
    val reminderHour: Int = 9,
    val reminderMinute: Int = 0,
    val activeDays: Set<Int> = setOf(1, 2, 3, 4, 5, 6, 7),
    val smartNagEnabled: Boolean = true,
    val smartNagIntervalMinutes: Int = 30,
    val smartNagMaxCount: Int = 4,
    val snoozeMinutes: Int = 15,
    val quietHoursEnabled: Boolean = true,
    val quietStartHour: Int = 22,
    val quietStartMinute: Int = 0,
    val notificationStyle: NotificationStyle = NotificationStyle.HIGH_PRIORITY,
    val reminderTone: ReminderTone = ReminderTone.RANDOM_FUNNY,
    val customMessage: String = "¡Hora de tu dosis de creatina! Mantén tu racha activa.",
    val customPhrases: List<String> = emptyList(),
    val mutedBuiltinPhrases: Set<String> = emptySet(),
    val dosePhase: DosePhase = DosePhase.MAINTENANCE,
    val gramsPerDose: Double = 5.0,
    val dosesPerDay: Int = 1,
    val loadingIntervalHours: Int = 4,
    val loadingStartDateIso: String? = null,
    val loadingDurationDays: Int = 5,
    val autoSwitchToMaintenance: Boolean = true,
    val pauseUntilDateIso: String? = null,
    val pausedDatesIso: Set<String> = emptySet(),
    val stockEnabled: Boolean = true,
    val containerTotalGrams: Double = 300.0,
    val stockRemainingGrams: Double = 300.0,
    val lowStockThresholdGrams: Double = 50.0,
    val currentContainerStartDateIso: String = LocalDate.now().toString(),
    val onboardingCompleted: Boolean = false,
    val appLanguage: AppLanguage = AppLanguage.SYSTEM,
    val customReminderTimes: List<String> = emptyList(),
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM
) {
    val effectiveDosesPerDay: Int
        get() = when {
            customReminderTimes.isNotEmpty() -> customReminderTimes.size.coerceIn(1, 8)
            dosePhase == DosePhase.MAINTENANCE -> 1
            else -> dosesPerDay.coerceIn(2, 8)
        }

    val dailyGramsTarget: Double
        get() = gramsPerDose * effectiveDosesPerDay
}

data class IntakeRecord(
    val id: String,
    val date: LocalDate,
    val timestampEpochMillis: Long,
    val grams: Double,
    val targetDosesForDay: Int
)

data class ContainerHistoryEntry(
    val id: String,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val totalGrams: Double,
    val daysLasted: Int
)

data class WeeklyAdherencePoint(
    val weekLabel: String,
    val adherencePercent: Float,
    val completedDays: Int,
    val activeDays: Int
)

enum class AchievementId {
    FIRST_DOSE,
    WEEK_PERFECT,
    MONTH_TITAN,
    CENTURION,
    HALF_KILO,
    FIRST_TUB
}

data class Achievement(
    val id: AchievementId,
    val title: String,
    val description: String,
    val unlocked: Boolean,
    val currentProgress: Int,
    val targetProgress: Int
)

enum class DayStatus {
    COMPLETED,
    PARTIAL,
    MISSED,
    REST_DAY,
    PENDING,
    FUTURE
}

data class CreatineMetrics(
    val currentStreak: Int,
    val bestStreak: Int,
    val adherence7Days: Float,
    val adherence30Days: Float,
    val adherenceAllTime: Float,
    val totalCompletedDays: Int,
    val totalGramsConsumed: Double,
    val totalDosesLogged: Int,
    val estimatedDaysRemaining: Int,
    val isLowStock: Boolean,
    val todayTakenDoses: Int,
    val todayTargetDoses: Int,
    val todayGramsTaken: Double,
    val todayTargetGrams: Double,
    val averageIntakeTime: LocalTime? = null,
    val suggestedReminderTime: LocalTime? = null,
    val weeklyAdherence: List<WeeklyAdherencePoint> = emptyList(),
    val achievements: List<Achievement> = emptyList(),
    val loadingDayNumber: Int? = null,
    val loadingDaysRemaining: Int? = null,
    val isPausedToday: Boolean = false
)

fun formatGrams(value: Double, isEnglish: Boolean = false): String {
    val rounded = kotlin.math.round(value * 10.0) / 10.0
    return if (rounded % 1.0 == 0.0) {
        rounded.toInt().toString()
    } else {
        val formatted = String.format(Locale.US, "%.1f", rounded)
        if (isEnglish) formatted else formatted.replace('.', ',')
    }
}
