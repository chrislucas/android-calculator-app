package com.br.persistentcalculator.core.di

import com.br.persistentcalculator.core.common.DispatcherNames
import com.br.persistentcalculator.core.common.IdProvider
import com.br.persistentcalculator.core.common.TimeProvider
import com.br.persistentcalculator.core.expression.ExpressionEngine
import com.br.persistentcalculator.core.expression.model.ExpressionResult
import com.br.persistentcalculator.core.testing.MainDispatcherRule
import java.math.BigDecimal
import java.util.UUID
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.koin.core.qualifier.named
import org.koin.test.KoinTest
import org.koin.test.KoinTestRule
import org.koin.test.get

class CoreModulesTest : KoinTest {
    private val mainDispatcherRule = MainDispatcherRule()

    // O Main de teste precisa estar no lugar antes de o Koin resolver Dispatchers.Main.immediate.
    @get:Rule
    val rules: TestRule = RuleChain
        .outerRule(mainDispatcherRule)
        .around(KoinTestRule.create { modules(coreModules) })

    @Test
    fun `given core modules when dispatchers are resolved by name then each one is the expected dispatcher`() {
        assertSame(Dispatchers.IO, get<CoroutineDispatcher>(named(DispatcherNames.IO)))
        assertSame(Dispatchers.Default, get<CoroutineDispatcher>(named(DispatcherNames.DEFAULT)))
        assertSame(Dispatchers.Main.immediate, get<CoroutineDispatcher>(named(DispatcherNames.MAIN)))
    }

    @Test
    fun `given core modules when time provider is resolved then it follows the system clock`() {
        val before = System.currentTimeMillis()
        val now = get<TimeProvider>().nowMillis()

        assertTrue(now in before..System.currentTimeMillis())
    }

    @Test
    fun `given core modules when ids are requested then they are distinct uuid v4`() {
        val ids = get<IdProvider>()
        val first = ids.newId()
        val second = ids.newId()

        assertNotEquals(first, second)
        assertEquals(UUID_V4, UUID.fromString(first).version())
    }

    @Test
    fun `given core modules when expression engine is resolved then it is a single working instance`() {
        val engine = get<ExpressionEngine>()

        assertSame(engine, get<ExpressionEngine>())
        assertEquals(ExpressionResult.Success(BigDecimal("14")), engine.evaluate("2+3*4"))
    }

    private companion object {
        const val UUID_V4 = 4
    }
}
