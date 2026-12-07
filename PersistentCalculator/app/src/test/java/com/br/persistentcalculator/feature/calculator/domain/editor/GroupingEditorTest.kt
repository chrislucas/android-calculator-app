package com.br.persistentcalculator.feature.calculator.domain.editor

import com.br.persistentcalculator.core.expression.model.BinaryOperator
import com.br.persistentcalculator.core.expression.model.GroupingKind
import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Test

/** Spec 09: abrir `[`/`{` e o `( )` inteligente fechando pelo tipo do último aberto. */
class GroupingEditorTest {
    private val editor = ExpressionEditor()

    private fun press(expression: String, key: CalculatorKey) = editor.press(EditorState(expression = expression), key).expression

    @Test
    fun `given last open grouping is a bracket when smart parenthesis is pressed then it closes with a bracket`() {
        assertEquals("2×(3+[4−1]", press("2×(3+[4−1", CalculatorKey.Parenthesis))
        assertEquals("2×(3+[4−1])", press("2×(3+[4−1]", CalculatorKey.Parenthesis))
    }

    @Test
    fun `given last open grouping is a brace when smart parenthesis is pressed then it closes with a brace`() {
        assertEquals("{2+3}", press("{2+3", CalculatorKey.Parenthesis))
    }

    @Test
    fun `given open grouping without operand at the end when smart parenthesis is pressed then it opens a parenthesis`() {
        assertEquals("[2+(", press("[2+", CalculatorKey.Parenthesis))
    }

    @Test
    fun `given any expression when an open grouping key is pressed then that opening is appended`() {
        assertEquals("[", press("", CalculatorKey.OpenGroup(GroupingKind.BRACKET)))
        assertEquals("2{", press("2", CalculatorKey.OpenGroup(GroupingKind.BRACE)))
        assertEquals("(2+(", press("(2+", CalculatorKey.OpenGroup(GroupingKind.PARENTHESIS)))
    }

    @Test
    fun `given result shown when an open grouping key is pressed then a new expression starts`() {
        val shown = EditorState(expression = "2+3", isResultShown = true, lastResult = BigDecimal(5), lastOperationId = "id-1")

        assertEquals(EditorState(expression = "{"), editor.press(shown, CalculatorKey.OpenGroup(GroupingKind.BRACE)))
    }

    @Test
    fun `given bracket or brace when operators follow then they behave like parentheses`() {
        assertEquals("[−", press("[", CalculatorKey.Operator(BinaryOperator.SUBTRACT)))
        assertEquals("{2×−", press("{2×", CalculatorKey.Operator(BinaryOperator.SUBTRACT)))
        assertEquals("[2]+", press("[2]", CalculatorKey.Operator(BinaryOperator.ADD)))
        assertEquals("{2}^2", press("{2}", CalculatorKey.Square))
        assertEquals("[2]%", press("[2]", CalculatorKey.Percent))
    }

    @Test
    fun `given typed closing when backspace is pressed then it is removed`() {
        assertEquals("[2", editor.backspace(EditorState(expression = "[2]")).expression)
    }
}
