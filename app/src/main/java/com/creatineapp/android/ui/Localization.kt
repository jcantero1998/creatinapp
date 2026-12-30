package com.creatineapp.android.ui

import android.content.Context
import android.content.res.Configuration
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import com.creatineapp.android.R
import com.creatineapp.android.domain.model.AchievementId
import com.creatineapp.android.domain.model.AppLanguage
import com.creatineapp.android.domain.model.AppThemeMode
import com.creatineapp.android.domain.model.DosePhase
import com.creatineapp.android.domain.model.NotificationStyle
import com.creatineapp.android.domain.model.ReminderTone
import java.util.Locale

val LocalLocalizedContext = compositionLocalOf<Context> {
    error("LocalLocalizedContext not provided")
}

val LocalIsEnglish = compositionLocalOf { false }

fun Context.systemLocale(): Locale {
    val locales = resources.configuration.locales
    return if (!locales.isEmpty) locales[0] else Locale.getDefault()
}

fun Context.isEnglishFor(language: AppLanguage): Boolean {
    return language.isEnglish(systemLocale())
}

fun Context.withAppLanguage(language: AppLanguage): Context {
    if (language == AppLanguage.SYSTEM) return this
    val targetLocale = language.toLocale(systemLocale())
    val config = Configuration(resources.configuration)
    config.setLocale(targetLocale)
    return createConfigurationContext(config)
}

@Composable
fun tr(@StringRes id: Int, vararg formatArgs: Any): String {
    val ctx = LocalLocalizedContext.current
    return if (formatArgs.isEmpty()) {
        ctx.getString(id)
    } else {
        ctx.getString(id, *formatArgs)
    }
}

@StringRes
fun AppLanguage.labelRes(): Int = when (this) {
    AppLanguage.SYSTEM -> R.string.lang_system
    AppLanguage.SPANISH -> R.string.lang_spanish
    AppLanguage.ENGLISH -> R.string.lang_english
}

@StringRes
fun AppThemeMode.labelRes(): Int = when (this) {
    AppThemeMode.SYSTEM -> R.string.theme_system
    AppThemeMode.DARK -> R.string.theme_dark
    AppThemeMode.LIGHT -> R.string.theme_light
}

@StringRes
fun DosePhase.labelRes(): Int = when (this) {
    DosePhase.MAINTENANCE -> R.string.phase_maintenance
    DosePhase.LOADING -> R.string.phase_loading
}

@StringRes
fun NotificationStyle.labelRes(): Int = when (this) {
    NotificationStyle.HIGH_PRIORITY -> R.string.style_high_label
    NotificationStyle.NORMAL -> R.string.style_normal_label
    NotificationStyle.SILENT -> R.string.style_silent_label
}

@StringRes
fun NotificationStyle.descriptionRes(): Int = when (this) {
    NotificationStyle.HIGH_PRIORITY -> R.string.style_high_desc
    NotificationStyle.NORMAL -> R.string.style_normal_desc
    NotificationStyle.SILENT -> R.string.style_silent_desc
}

@StringRes
fun ReminderTone.labelRes(): Int = when (this) {
    ReminderTone.RANDOM_FUNNY -> R.string.tone_random_label
    ReminderTone.GYMBRO -> R.string.tone_gymbro_label
    ReminderTone.SARCASTIC -> R.string.tone_sarcastic_label
    ReminderTone.MOTIVATIONAL -> R.string.tone_motivational_label
    ReminderTone.CUSTOM -> R.string.tone_custom_label
}

@StringRes
fun ReminderTone.descriptionRes(): Int = when (this) {
    ReminderTone.RANDOM_FUNNY -> R.string.tone_random_desc
    ReminderTone.GYMBRO -> R.string.tone_gymbro_desc
    ReminderTone.SARCASTIC -> R.string.tone_sarcastic_desc
    ReminderTone.MOTIVATIONAL -> R.string.tone_motivational_desc
    ReminderTone.CUSTOM -> R.string.tone_custom_desc
}

@StringRes
fun AchievementId.titleRes(): Int = when (this) {
    AchievementId.FIRST_DOSE -> R.string.ach_first_dose_title
    AchievementId.WEEK_PERFECT -> R.string.ach_week_perfect_title
    AchievementId.MONTH_TITAN -> R.string.ach_month_titan_title
    AchievementId.CENTURION -> R.string.ach_centurion_title
    AchievementId.HALF_KILO -> R.string.ach_half_kilo_title
    AchievementId.FIRST_TUB -> R.string.ach_first_tub_title
}

@StringRes
fun AchievementId.descriptionRes(): Int = when (this) {
    AchievementId.FIRST_DOSE -> R.string.ach_first_dose_desc
    AchievementId.WEEK_PERFECT -> R.string.ach_week_perfect_desc
    AchievementId.MONTH_TITAN -> R.string.ach_month_titan_desc
    AchievementId.CENTURION -> R.string.ach_centurion_desc
    AchievementId.HALF_KILO -> R.string.ach_half_kilo_desc
    AchievementId.FIRST_TUB -> R.string.ach_first_tub_desc
}
