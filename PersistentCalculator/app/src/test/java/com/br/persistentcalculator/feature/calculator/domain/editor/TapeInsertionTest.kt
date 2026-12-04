package com.br.persistentcalculator.feature.calculator.domain.editor

import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TapeInsertionTest {
    private fun insert(expression: String, value: String, parentId: String? = null) =
        TapeInsertion.insert(EditorState(expression = expression, parentOperationId = parentId), BigDecimal(value))

    @Test
    fun `given empty expression when a tape value is inserted then it becomes the expression`() {
        assertEquals("5", insert("", "5").expression)
        assertEquals("−3", insert("", "-3").expression)
    }

    @Test
    fun `given expression ending in an operator or opening when inserted then the value is appended`() {
        assertEquals("2+5", insert("2+", "5").expression)
        assertEquals("(5", insert("(", "5").expression)
        assertEquals("sin(0.5", insert("sin(", "0.5").expression)
    }

    @Test
    fun `given expression ending in an operand when inserted then a multiplication is implied`() {
        assertEquals("3×5", insert("3", "5").expression)
        assertEquals("(1+2)×5", insert("(1+2)", "5").expression)
        assertEquals("π×5", insert("π", "5").expression)
    }

    @Test
    fun `given negative value after something when inserted then it goes in parentheses`() {
        assertEquals("2+(−3)", insert("2+", "-3").expression)
        assertEquals("4×(−3)", insert("4", "-3").expression)
    }

    @Test
    fun `given full precision value when inserted then no digit is lost`() {
        assertEquals("0.3333333333333333333333333333333333", insert("", "0.3333333333333333333333333333333333").expression)
        assertEquals("1E+25", insert("", "1E+25").expression)
    }

    @Test
    fun `given continuation in progress when inserted then the parent is kept`() {
        assertEquals("parent", insert("5+", "2", parentId = "parent").parentOperationId)
    }

    @Test
    fun `given result shown when inserted then a new root expression starts with the value`() {
        val shown = EditorState(expression = "2+3", isResultShown = true, lastResult = BigDecimal(5), lastOperationId = "op-1")

        val inserted = TapeInsertion.insert(shown, BigDecimal(42))

        assertEquals(EditorState(expression = "42"), inserted)
        assertNull(inserted.parentOperationId)
    }
}
