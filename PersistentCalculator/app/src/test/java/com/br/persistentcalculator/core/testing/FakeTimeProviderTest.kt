package com.br.persistentcalculator.core.testing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class FakeTimeProviderTest {
    @Test
    fun `given start time when advanced then now moves by the given amount`() {
        val time = FakeTimeProvider(startMillis = 1_000L)

        time.advanceBy(250L)

        assertEquals(1_250L, time.nowMillis())
    }

    @Test
    fun `given fake time when not advanced then now stays the same`() {
        val time = FakeTimeProvider(startMillis = 42L)

        assertEquals(time.nowMillis(), time.nowMillis())
    }

    @Test
    fun `given negative amount when advanced then it fails`() {
        val time = FakeTimeProvider()

        assertThrows(IllegalArgumentException::class.java) { time.advanceBy(-1L) }
    }
}
