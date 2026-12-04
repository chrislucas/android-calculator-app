package com.br.persistentcalculator.core.testing

import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.Description
import org.junit.runners.model.Statement

class MainDispatcherRuleTest {
    @Test
    fun `given rule when test runs then main dispatcher is the test dispatcher and is restored after`() {
        val rule = MainDispatcherRule()
        var ranInside = false
        var ranAfter = false

        rule.apply(
            object : Statement() {
                override fun evaluate() {
                    CoroutineScope(Dispatchers.Main).launch { ranInside = true }
                    rule.testDispatcher.scheduler.advanceUntilIdle()
                }
            },
            Description.EMPTY,
        ).evaluate()
        // Depois do rule, Dispatchers.Main não é mais o dispatcher de teste (na JVM, nem existe). A falha de despacho vai para
        // o handler local: sem ele, ela vaza como exceção não capturada para o próximo `runTest` da mesma JVM.
        var dispatchFailure: Throwable? = null
        val handler = CoroutineExceptionHandler { _, error -> dispatchFailure = error }
        val afterRule = runCatching { CoroutineScope(Dispatchers.Main + handler).launch { ranAfter = true } }
        rule.testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(ranInside)
        assertFalse("Main ainda é o dispatcher de teste (${afterRule.exceptionOrNull() ?: dispatchFailure})", ranAfter)
    }
}
