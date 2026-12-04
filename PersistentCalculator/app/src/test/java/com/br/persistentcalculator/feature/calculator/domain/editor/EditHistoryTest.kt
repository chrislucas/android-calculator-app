package com.br.persistentcalculator.feature.calculator.domain.editor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EditHistoryTest {
    private val history = EditHistory()

    private fun state(expression: String) = EditorState(expression = expression)

    @Test
    fun `given new history when checked then there is nothing to undo or redo`() {
        assertFalse(history.canUndo)
        assertFalse(history.canRedo)
        assertNull(history.undo(state("1")))
        assertNull(history.redo(state("1")))
    }

    @Test
    fun `given recorded step when undone then the previous state returns and redo becomes available`() {
        history.record(state("1"))

        val restored = history.undo(current = state("12"))

        assertEquals(state("1"), restored)
        assertFalse(history.canUndo)
        assertTrue(history.canRedo)
    }

    @Test
    fun `given undone step when redone then the state from before the undo returns`() {
        history.record(state("1"))
        history.undo(current = state("12"))

        val redone = history.redo(current = state("1"))

        assertEquals(state("12"), redone)
        assertTrue(history.canUndo)
        assertFalse(history.canRedo)
    }

    @Test
    fun `given several steps when undone and redone then states come back in order`() {
        history.record(state(""))
        history.record(state("1"))
        history.record(state("12"))
        var current = state("12+")

        current = history.undo(current)!!
        assertEquals(state("12"), current)
        current = history.undo(current)!!
        assertEquals(state("1"), current)
        current = history.redo(current)!!
        assertEquals(state("12"), current)
        current = history.redo(current)!!
        assertEquals(state("12+"), current)
        assertNull(history.redo(current))
    }

    @Test
    fun `given undone step when a new edit is recorded then redo is cleared`() {
        history.record(state("1"))
        history.undo(current = state("12"))

        history.record(state("1"))

        assertFalse(history.canRedo)
        assertNull(history.redo(state("13")))
    }

    @Test
    fun `given more steps than the capacity when undone then only the last hundred come back`() {
        (0 until 150).forEach { history.record(state("$it")) }

        var current = state("150")
        var undone = 0
        while (history.canUndo) {
            current = history.undo(current)!!
            undone++
        }

        assertEquals(100, undone)
        assertEquals(state("50"), current)
    }

    @Test
    fun `given custom capacity when exceeded then the oldest step is dropped`() {
        val small = EditHistory(capacity = 2)
        listOf("a", "b", "c").forEach { small.record(state(it)) }

        assertEquals(state("c"), small.undo(state("d")))
        assertEquals(state("b"), small.undo(state("c")))
        assertFalse(small.canUndo)
    }
}
