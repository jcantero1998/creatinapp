package com.creatineapp.android.domain

import com.creatineapp.android.domain.model.ReminderMessages
import com.creatineapp.android.domain.model.ReminderSettings
import com.creatineapp.android.domain.model.ReminderTone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ReminderMessagesTest {

    @Test
    fun `all message pools are non-empty and contain only non-blank phrases`() {
        val pools = listOf(
            ReminderMessages.gymbroMessages,
            ReminderMessages.sarcasticMessages,
            ReminderMessages.motivationalMessages,
            ReminderMessages.smartNagEscalationMessages
        )
        pools.forEach { pool ->
            assertTrue(pool.isNotEmpty())
            assertTrue(pool.all { it.isNotBlank() })
        }
    }

    @Test
    fun `pickReminderMessage selects from matching pool for each tone`() {
        val random = Random(42)

        val gymbroMsg = ReminderMessages.pickReminderMessage(
            settings = ReminderSettings(reminderTone = ReminderTone.GYMBRO),
            random = random
        )
        assertTrue(gymbroMsg in ReminderMessages.gymbroMessages)

        val sarcasticMsg = ReminderMessages.pickReminderMessage(
            settings = ReminderSettings(reminderTone = ReminderTone.SARCASTIC),
            random = random
        )
        assertTrue(sarcasticMsg in ReminderMessages.sarcasticMessages)

        val motivationalMsg = ReminderMessages.pickReminderMessage(
            settings = ReminderSettings(reminderTone = ReminderTone.MOTIVATIONAL),
            random = random
        )
        assertTrue(motivationalMsg in ReminderMessages.motivationalMessages)

        val randomFunnyMsg = ReminderMessages.pickReminderMessage(
            settings = ReminderSettings(reminderTone = ReminderTone.RANDOM_FUNNY),
            random = random
        )
        assertTrue(randomFunnyMsg in ReminderMessages.allFunnyMessages)
    }

    @Test
    fun `custom tone returns user message or default fallback when blank`() {
        val customSettings = ReminderSettings(
            reminderTone = ReminderTone.CUSTOM,
            customMessage = "¡No te olvides del scoop!"
        )
        assertEquals(
            "¡No te olvides del scoop!",
            ReminderMessages.pickReminderMessage(customSettings)
        )

        val blankSettings = customSettings.copy(customMessage = "   ")
        assertEquals(
            "¡Hora de tu dosis de creatina! Mantén tu racha activa.",
            ReminderMessages.pickReminderMessage(blankSettings)
        )
    }

    @Test
    fun `smart nag messages escalate and clamp safely`() {
        val settings = ReminderSettings(reminderTone = ReminderTone.RANDOM_FUNNY)
        val expected = ReminderMessages.smartNagEscalationMessages

        for (nag in 1..5) {
            assertEquals(
                expected[nag - 1],
                ReminderMessages.pickReminderMessage(settings, isSmartNag = true, nagNumber = nag)
            )
        }
        assertEquals(
            expected.last(),
            ReminderMessages.pickReminderMessage(settings, isSmartNag = true, nagNumber = 10)
        )
    }

    @Test
    fun `motivational smart nag keeps motivational tone`() {
        val settings = ReminderSettings(reminderTone = ReminderTone.MOTIVATIONAL)
        val msg = ReminderMessages.pickReminderMessage(settings, isSmartNag = true, nagNumber = 2)
        assertTrue(msg.contains("racha"))
    }

    @Test
    fun `muted builtin phrases are excluded and fallback works when all muted`() {
        val firstMotivational = ReminderMessages.motivationalMessages.first()
        val settings = ReminderSettings(
            reminderTone = ReminderTone.MOTIVATIONAL,
            mutedBuiltinPhrases = setOf(firstMotivational)
        )
        assertTrue(firstMotivational !in ReminderMessages.activePoolFor(settings))

        val allMuted = settings.copy(mutedBuiltinPhrases = ReminderMessages.motivationalMessages.toSet())
        assertEquals(ReminderMessages.motivationalMessages, ReminderMessages.activePoolFor(allMuted))
    }

    @Test
    fun `custom phrases rotate in custom tone and mix into random funny`() {
        val customList = listOf("¡Hora del polvo mágico!", "Toca creatina, campeón")
        val customSettings = ReminderSettings(
            reminderTone = ReminderTone.CUSTOM,
            customPhrases = customList
        )
        val picked = ReminderMessages.pickReminderMessage(customSettings, random = Random(1))
        assertTrue(picked in customList)

        val mixedSettings = customSettings.copy(reminderTone = ReminderTone.RANDOM_FUNNY)
        assertTrue(customList.all { it in ReminderMessages.activePoolFor(mixedSettings) })
    }

    @Test
    fun `english message pools and smart nag escalation work properly`() {
        val enPools = listOf(
            ReminderMessages.gymbroMessagesEn,
            ReminderMessages.sarcasticMessagesEn,
            ReminderMessages.motivationalMessagesEn,
            ReminderMessages.smartNagEscalationMessagesEn
        )
        enPools.forEach { pool ->
            assertTrue(pool.isNotEmpty())
            assertTrue(pool.all { it.isNotBlank() })
        }

        val random = Random(7)
        val gymEn = ReminderMessages.pickReminderMessage(
            settings = ReminderSettings(reminderTone = ReminderTone.GYMBRO),
            isEnglish = true,
            random = random
        )
        assertTrue(gymEn in ReminderMessages.gymbroMessagesEn)

        val nagEn = ReminderMessages.pickReminderMessage(
            settings = ReminderSettings(reminderTone = ReminderTone.RANDOM_FUNNY),
            isSmartNag = true,
            nagNumber = 2,
            isEnglish = true
        )
        assertEquals(ReminderMessages.smartNagEscalationMessagesEn[1], nagEn)

        val motNagEn = ReminderMessages.pickReminderMessage(
            settings = ReminderSettings(reminderTone = ReminderTone.MOTIVATIONAL),
            isSmartNag = true,
            nagNumber = 1,
            isEnglish = true
        )
        assertTrue(motNagEn.contains("streak"))

        assertTrue(ReminderMessages.lowStockMessage(42.5, 8, isEnglish = true).contains("42.5 g"))
        assertTrue(ReminderMessages.lowStockMessage(42.5, 8, isEnglish = false).contains("42,5 g"))
    }
}
