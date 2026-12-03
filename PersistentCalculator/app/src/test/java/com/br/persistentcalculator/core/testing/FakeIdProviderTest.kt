package com.br.persistentcalculator.core.testing

import org.junit.Assert.assertEquals
import org.junit.Test

class FakeIdProviderTest {
    @Test
    fun `given fake ids when requested then they are sequential and predictable`() {
        val ids = FakeIdProvider()

        assertEquals(listOf("id-1", "id-2", "id-3"), List(3) { ids.newId() })
    }

    @Test
    fun `given custom prefix when requested then ids use it`() {
        assertEquals("op-1", FakeIdProvider(prefix = "op-").newId())
    }
}
