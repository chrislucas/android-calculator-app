package com.br.persistentcalculator.core.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CollectEffectsRobolectricTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val owner = object : LifecycleOwner {
        val registry = LifecycleRegistry(this)
        override val lifecycle: Lifecycle get() = registry
    }
    private val effects = Channel<Int>(Channel.BUFFERED)
    private val received = mutableListOf<Int>()

    private fun setContent() {
        composeRule.runOnIdle { owner.registry.currentState = Lifecycle.State.RESUMED }
        composeRule.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides owner) {
                CollectEffects(effects.receiveAsFlow()) { received += it }
            }
        }
    }

    @Test
    fun `given started screen when effect is sent then it is delivered once`() {
        setContent()

        effects.trySend(1)
        composeRule.waitForIdle()

        assertEquals(listOf(1), received)
    }

    @Test
    fun `given stopped screen when effect is sent then it is delivered once only after returning to started`() {
        setContent()
        composeRule.runOnIdle { owner.registry.currentState = Lifecycle.State.CREATED }

        effects.trySend(2)
        composeRule.waitForIdle()
        val whileStopped = received.toList()

        composeRule.runOnIdle { owner.registry.currentState = Lifecycle.State.RESUMED }
        composeRule.waitForIdle()

        assertEquals(emptyList<Int>(), whileStopped)
        assertEquals(listOf(2), received)
    }
}
