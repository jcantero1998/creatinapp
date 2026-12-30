package com.creatineapp.android.domain

import com.creatineapp.android.domain.model.IntakeRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class IntakeRecordSerializerTest {

    @Test
    fun `empty list round-trips cleanly`() {
        val serialized = IntakeRecordSerializer.serialize(emptyList())
        assertEquals("", serialized)
        assertTrue(IntakeRecordSerializer.deserialize(serialized).isEmpty())
    }

    @Test
    fun `multiple records round-trip cleanly`() {
        val original = listOf(
            IntakeRecord("id-1", LocalDate.of(2026, 12, 28), 1_700_000_001_000L, 5.0, 1),
            IntakeRecord("id-2", LocalDate.of(2026, 12, 29), 1_700_000_002_000L, 3.5, 4)
        )
        val raw = IntakeRecordSerializer.serialize(original)
        val restored = IntakeRecordSerializer.deserialize(raw)
        assertEquals(original, restored)
    }

    @Test
    fun `deserialize skips blank and malformed lines`() {
        val raw = """
            
            bad-line
            id-ok|2026-12-29|1700000003000|5.0|1
            id-bad-date|not-a-date|1700000004000|5.0|1
            id-negative|2026-12-29|1700000005000|-2.0|1
            |2026-12-29|1700000006000|5.0|1
        """.trimIndent()

        val parsed = IntakeRecordSerializer.deserialize(raw)
        assertEquals(1, parsed.size)
        assertEquals("id-ok", parsed.first().id)
        assertEquals(5.0, parsed.first().grams, 0.001)
    }
}
