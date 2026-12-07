package com.br.persistentcalculator.core.common

import com.br.persistentcalculator.core.testing.FakeTimeProvider
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MonotonicTimeProviderTest {
    @Test
    fun `given stopped clock when timestamps are issued then they are t then t plus one then t plus two`() {
        val provider = MonotonicTimeProvider(FakeTimeProvider(startMillis = 5_000L))

        assertEquals(listOf(5_000L, 5_001L, 5_002L), List(3) { provider.nextTimestamp() })
    }

    @Test
    fun `given clock that moves forward when timestamps are issued then they follow the clock`() {
        val clock = FakeTimeProvider(startMillis = 1_000L)
        val provider = MonotonicTimeProvider(clock)

        val first = provider.nextTimestamp()
        clock.advanceBy(500)
        val second = provider.nextTimestamp()

        assertEquals(1_000L, first)
        assertEquals(1_500L, second)
    }

    @Test
    fun `given clock that goes back when timestamps are issued then no key repeats`() {
        var now = 10_000L
        val provider = MonotonicTimeProvider { now }

        val first = provider.nextTimestamp()
        now = 9_000L // ajuste de relógio do sistema
        val second = provider.nextTimestamp()
        val third = provider.nextTimestamp()

        assertEquals(listOf(10_000L, 10_001L, 10_002L), listOf(first, second, third))
    }

    @Test
    fun `given many threads when timestamps are issued at the same time then every timestamp is unique`() {
        val provider = MonotonicTimeProvider(FakeTimeProvider(startMillis = 0L))
        val issued = ConcurrentHashMap.newKeySet<Long>()
        val pool = Executors.newFixedThreadPool(THREADS)
        val start = CountDownLatch(1)
        repeat(THREADS) {
            pool.execute {
                start.await()
                repeat(PER_THREAD) { issued += provider.nextTimestamp() }
            }
        }

        start.countDown()
        pool.shutdown()

        assertTrue(pool.awaitTermination(10, TimeUnit.SECONDS))
        assertEquals(THREADS * PER_THREAD, issued.size)
    }

    private companion object {
        const val THREADS = 8
        const val PER_THREAD = 1_000
    }
}
