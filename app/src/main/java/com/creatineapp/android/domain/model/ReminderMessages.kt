package com.creatineapp.android.domain.model

import kotlin.random.Random

enum class ReminderTone(val label: String, val description: String) {
    RANDOM_FUNNY("Aleatorio gracioso", "Rota entre frases originales y divertidas"),
    GYMBRO("Modo Gymbro", "Energía de gimnasio y humor fitness"),
    SARCASTIC("Sarcástico", "Toques graciosos para que no pongas excusas"),
    MOTIVATIONAL("Motivador", "Directo, positivo y enfocado en tu racha"),
    CUSTOM("Personalizado", "Usa tus propias frases guardadas")
}

object ReminderMessages {
    private const val DEFAULT_FALLBACK_ES = "¡Hora de tu dosis de creatina! Mantén tu racha activa."
    private const val DEFAULT_FALLBACK_EN = "Time for your creatine dose! Keep your streak alive."
    private const val MOTIVATIONAL_NAG_ES =
        "¡Todavía estás a tiempo de salvar tu racha hoy! Solo te lleva 10 segundos."
    private const val MOTIVATIONAL_NAG_EN =
        "You still have time to save your streak today! It only takes 10 seconds."

    val gymbroMessages: List<String> = listOf(
        "¡A darle, máquina! Tu yo de dentro de 3 meses te está aplaudiendo por esta dosis.",
        "La creatina no se toma sola, bro. ¡A recargar los depósitos de ATP!",
        "Hoy toca récord personal… de constancia. ¡Scoop al agua y para adentro!",
        "Tus músculos acaban de mandar un WhatsApp: «¿y mi creatina qué?».",
        "Si te acuerdas de entrenar, acuérdate de la gasolina. ¡Toca creatina!",
        "Un scoop al día mantiene las excusas lejos del gimnasio."
    )

    val sarcasticMessages: List<String> = listOf(
        "El bote de creatina te mira desde la estantería con decepción silenciosa.",
        "Son 5 gramos, no un maratón. Tienes 10 segundos para redimirte.",
        "¿Otra vez pensando «luego me la tomo»? Spoiler: luego nunca llega.",
        "Aviso científico: mirar el bote en la cocina no aumenta tu fuerza.",
        "Tus fibras musculares han abierto una hoja de reclamaciones.",
        "No hace falta hacer dieta estricta para tomarte un vaso de agua con creatina."
    )

    val motivationalMessages: List<String> = listOf(
        "Un vaso de agua, una dosis y un paso más cerca de tu mejor versión.",
        "La constancia gana al talento cuando el talento se olvida la creatina.",
        "Cinco segundos hoy, un punto más para tu racha. ¡Vamos!",
        "Pequeño hábito diario, resultados gigantes. ¡Tu dosis te espera!",
        "Racha en juego: mantén el nivel y suma otro día cumplido."
    )

    val allFunnyMessages: List<String> =
        gymbroMessages + sarcasticMessages + motivationalMessages

    val smartNagEscalationMessages: List<String> = listOf(
        "Ejem… sigo aquí. Tu creatina sigue esperando pacientemente en el bote 👀",
        "Segundo aviso: el polvo blanco más legal del gym reclama tu atención.",
        "Tercer aviso: no me obligues a ponerme pesado… (vale, demasiado tarde).",
        "Cuarto aviso: si ignoras esto también, le cuento a tu entrenador que te saltas la dosis.",
        "Última llamada del día 🚨 ¡Salva esa racha antes de que pase a la historia!"
    )

    val gymbroMessagesEn: List<String> = listOf(
        "Let's go, champ! Your future self in 3 months is applauding this dose.",
        "Creatine doesn't take itself, bro. Time to top off those ATP tanks!",
        "Today's PR is consistency. One scoop, some water, down it goes!",
        "Your muscles just texted: \"Hey, where's my creatine?\"",
        "If you remember to lift, remember the fuel. Creatine o'clock!",
        "A scoop a day keeps the gym excuses away."
    )

    val sarcasticMessagesEn: List<String> = listOf(
        "The creatine tub is staring at you from the shelf in quiet disappointment.",
        "It's 5 grams, not a marathon. You have 10 seconds to redeem yourself.",
        "Thinking \"I'll take it later\" again? Spoiler: later never comes.",
        "Scientific notice: staring at the tub on the counter doesn't build strength.",
        "Your muscle fibers have officially filed a complaint.",
        "You don't need a strict diet to drink a single glass of water with creatine."
    )

    val motivationalMessagesEn: List<String> = listOf(
        "One glass of water, one dose, one step closer to your best self.",
        "Consistency beats talent when talent forgets its creatine.",
        "Five seconds today, one more day on your streak. Let's go!",
        "Tiny daily habit, massive long-term payoff. Your dose is waiting!",
        "Streak on the line: lock it in and add another green day."
    )

    val allFunnyMessagesEn: List<String> =
        gymbroMessagesEn + sarcasticMessagesEn + motivationalMessagesEn

    val smartNagEscalationMessagesEn: List<String> = listOf(
        "Ahem… still here. Your creatine is waiting patiently in the tub 👀",
        "Second reminder: the most legal white powder in the gym needs your attention.",
        "Third reminder: don't make me get annoying… (okay, too late).",
        "Fourth reminder: ignore this one and I'm telling your coach you skipped it.",
        "Final call of the day 🚨 Save that streak before it becomes history!"
    )

    fun allFunnyFor(isEnglish: Boolean = false): List<String> =
        if (isEnglish) allFunnyMessagesEn else allFunnyMessages

    fun isBuiltinPhrase(phrase: String): Boolean =
        phrase in allFunnyMessages || phrase in allFunnyMessagesEn

    fun poolFor(tone: ReminderTone, isEnglish: Boolean = false): List<String> = when (tone) {
        ReminderTone.RANDOM_FUNNY -> if (isEnglish) allFunnyMessagesEn else allFunnyMessages
        ReminderTone.GYMBRO -> if (isEnglish) gymbroMessagesEn else gymbroMessages
        ReminderTone.SARCASTIC -> if (isEnglish) sarcasticMessagesEn else sarcasticMessages
        ReminderTone.MOTIVATIONAL -> if (isEnglish) motivationalMessagesEn else motivationalMessages
        ReminderTone.CUSTOM -> emptyList()
    }

    fun activePoolFor(settings: ReminderSettings, isEnglish: Boolean = false): List<String> {
        val muted = settings.mutedBuiltinPhrases
        val custom = settings.customPhrases.map { it.trim() }.filter { it.isNotEmpty() }

        return when (settings.reminderTone) {
            ReminderTone.RANDOM_FUNNY -> {
                val base = poolFor(ReminderTone.RANDOM_FUNNY, isEnglish)
                val filteredBuiltin = base.filterNot { it in muted }
                (filteredBuiltin + custom).ifEmpty { base }
            }
            ReminderTone.GYMBRO,
            ReminderTone.SARCASTIC,
            ReminderTone.MOTIVATIONAL -> {
                val base = poolFor(settings.reminderTone, isEnglish)
                base.filterNot { it in muted }.ifEmpty { base }
            }
            ReminderTone.CUSTOM -> {
                custom.ifEmpty {
                    listOfNotNull(settings.customMessage.trim().takeIf { it.isNotEmpty() })
                }
            }
        }
    }

    fun pickReminderMessage(
        settings: ReminderSettings,
        isSmartNag: Boolean = false,
        nagNumber: Int = 0,
        isEnglish: Boolean = false,
        random: Random = Random.Default
    ): String {
        val fallback = if (isEnglish) DEFAULT_FALLBACK_EN else DEFAULT_FALLBACK_ES

        if (settings.reminderTone == ReminderTone.CUSTOM) {
            val pool = activePoolFor(settings, isEnglish)
            return if (pool.isEmpty()) fallback else pool[random.nextInt(pool.size)]
        }

        if (isSmartNag) {
            return if (settings.reminderTone == ReminderTone.MOTIVATIONAL) {
                if (isEnglish) MOTIVATIONAL_NAG_EN else MOTIVATIONAL_NAG_ES
            } else {
                val list = if (isEnglish) smartNagEscalationMessagesEn else smartNagEscalationMessages
                val index = (nagNumber - 1).coerceIn(0, list.lastIndex)
                list[index]
            }
        }

        val pool = activePoolFor(settings, isEnglish)
        return if (pool.isEmpty()) {
            fallback
        } else {
            pool[random.nextInt(pool.size)]
        }
    }

    fun lowStockMessage(
        remainingGrams: Double,
        estimatedDays: Int,
        isEnglish: Boolean = false
    ): String {
        val grams = formatGrams(remainingGrams, isEnglish)
        return if (isEnglish) {
            "Tub running low! You have $grams g left (~$estimatedDays days). Time to restock before running dry."
        } else {
            "¡Alerta de bote en las últimas! Te quedan $grams g (~$estimatedDays días). Toca reponer antes de quedarte seco."
        }
    }
}
