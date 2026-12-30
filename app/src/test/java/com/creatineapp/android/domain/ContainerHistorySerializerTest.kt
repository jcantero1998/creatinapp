package com.creatineapp.android.domain

import com.creatineapp.android.domain.model.ContainerHistoryEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ContainerHistorySerializerTest {

    @Test
    fun `round-trip preserves entries and skips malformed lines`() {
        val original = listOf(
            ContainerHistoryEntry("c1", LocalDate.of(2026, 9, 1), LocalDate.of(2026, 10, 30), 300.0, 59),
            ContainerHistoryEntry("c2", LocalDate.of(2026, 11, 1), LocalDate.of(2026, 12, 28), 500.0, 57)
        )
        val raw = ContainerHistorySerializer.serialize(original) + "\nbad|line\n|2026-01-01|2026-02-01|300.0|31"
        val restored = ContainerHistorySerializer.deserialize(raw)
        assertEquals(original, restored)
    }

    @Test
    fun `empty list serializes to empty string`() {
        assertEquals("", ContainerHistorySerializer.serialize(emptyList()))
        assertTrue(ContainerHistorySerializer.deserialize("").isEmpty())
    }
}
