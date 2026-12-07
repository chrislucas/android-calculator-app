package com.br.persistentcalculator.core.ui.error

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.br.persistentcalculator.R
import com.br.persistentcalculator.core.expression.model.ExpressionError
import com.br.persistentcalculator.core.expression.model.GroupingKind
import com.br.persistentcalculator.core.expression.model.MathError
import com.br.persistentcalculator.core.expression.model.MathFunction
import com.br.persistentcalculator.core.expression.model.SyntaxError
import com.br.persistentcalculator.core.ui.format.FunctionNames
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
class ExpressionErrorMessagesRobolectricTest {
    /** Um exemplo de cada subtipo concreto de [ExpressionError] (conferido contra o `sealed` no primeiro teste). */
    private val everyError: List<ExpressionError> = listOf(
        SyntaxError.EmptyExpression,
        SyntaxError.UnexpectedCharacter(position = 0),
        SyntaxError.MalformedNumber(position = 0),
        SyntaxError.UnknownIdentifier(name = "foo", position = 0),
        SyntaxError.MissingOperand(position = 0, isIncomplete = false),
        SyntaxError.MissingOperand(position = 0, isIncomplete = true),
        SyntaxError.UnbalancedParentheses(position = 0, isIncomplete = false),
        SyntaxError.EmptyParentheses(position = 0),
        SyntaxError.MismatchedGrouping(position = 0, expected = GroupingKind.PARENTHESIS, found = GroupingKind.BRACKET),
        SyntaxError.FunctionWithoutParenthesis(function = MathFunction.SIN, position = 0),
        MathError.DivisionByZero,
        MathError.DomainError(function = MathFunction.SQRT),
        MathError.DomainError(function = null),
        MathError.Overflow,
        MathError.UndefinedVariable(name = "x"),
    )

    private val context: Context get() = ApplicationProvider.getApplicationContext()

    private fun ErrorMessage.text(): String {
        val args = formatArgs.map { arg ->
            when (arg) {
                is MessageArg.Text -> arg.value

                is MessageArg.FunctionName -> FunctionNames.resourceFor(arg.function)?.let(context::getString)
                    ?: arg.function.preferredSpelling
            }
        }
        return context.getString(resId, *args.toTypedArray())
    }

    @Test
    fun `given sealed error hierarchy when listed then every concrete subtype has a sample`() {
        val subtypes = leafSubclasses(ExpressionError::class.java)
        val sampled = everyError.map { it.javaClass }.toSet()

        assertTrue("o JVM não listou os subtipos do sealed", subtypes.isNotEmpty())
        assertEquals(subtypes, sampled)
    }

    @Test
    fun `given every error when mapped in english then each has a non blank message`() {
        everyError.forEach { error -> assertFalse(error.toString(), ExpressionErrorMessages.messageFor(error).text().isBlank()) }
    }

    @Test
    @Config(qualifiers = "pt-rBR")
    fun `given every error when mapped in portuguese then each has a non blank message`() {
        everyError.forEach { error -> assertFalse(error.toString(), ExpressionErrorMessages.messageFor(error).text().isBlank()) }
    }

    @Test
    @Config(qualifiers = "pt-rBR")
    fun `given spec examples when mapped in portuguese then messages match the requirements`() {
        assertEquals("Não é possível dividir por zero", ExpressionErrorMessages.messageFor(MathError.DivisionByZero).text())
        assertEquals("Fora do domínio de √", ExpressionErrorMessages.messageFor(MathError.DomainError(MathFunction.SQRT)).text())
        assertEquals("Número grande demais", ExpressionErrorMessages.messageFor(MathError.Overflow).text())
        assertEquals(
            "Parênteses não fecham",
            ExpressionErrorMessages.messageFor(SyntaxError.UnbalancedParentheses(position = 0, isIncomplete = true)).text(),
        )
        assertEquals(
            "Esperava ) e veio ]",
            ExpressionErrorMessages.messageFor(SyntaxError.MismatchedGrouping(4, GroupingKind.PARENTHESIS, GroupingKind.BRACKET)).text(),
        )
    }

    @Test
    @Config(qualifiers = "pt-rBR")
    fun `given errors with function names when mapped in portuguese then the names follow the language`() {
        assertEquals("Fora do domínio de sen⁻¹", ExpressionErrorMessages.messageFor(MathError.DomainError(MathFunction.ASIN)).text())
        assertEquals(
            "sen precisa de parênteses",
            ExpressionErrorMessages.messageFor(SyntaxError.FunctionWithoutParenthesis(MathFunction.SIN, 0)).text(),
        )
        assertEquals("Fora do domínio de ln", ExpressionErrorMessages.messageFor(MathError.DomainError(MathFunction.LN)).text())
    }

    @Test
    fun `given incomplete errors when mapped then they read as incomplete expression`() {
        val incomplete = ExpressionErrorMessages.messageFor(SyntaxError.MissingOperand(position = 2, isIncomplete = true))

        assertEquals(ErrorMessage(R.string.error_incomplete_expression), incomplete)
        assertEquals(ErrorMessage(R.string.error_incomplete_expression), ExpressionErrorMessages.messageFor(SyntaxError.EmptyExpression))
        assertNotEquals(incomplete, ExpressionErrorMessages.messageFor(SyntaxError.MissingOperand(position = 2, isIncomplete = false)))
    }

    @Test
    fun `given errors with names when mapped in english then the name is in the message`() {
        assertEquals("Outside the domain of ln", ExpressionErrorMessages.messageFor(MathError.DomainError(MathFunction.LN)).text())
        assertEquals("Outside the domain of sin⁻¹", ExpressionErrorMessages.messageFor(MathError.DomainError(MathFunction.ASIN)).text())
        assertEquals("Unknown name: foo", ExpressionErrorMessages.messageFor(SyntaxError.UnknownIdentifier("foo", 0)).text())
        assertEquals("No value for x", ExpressionErrorMessages.messageFor(MathError.UndefinedVariable("x")).text())
        assertEquals(
            "Expected ] but found }",
            ExpressionErrorMessages.messageFor(SyntaxError.MismatchedGrouping(6, GroupingKind.BRACKET, GroupingKind.BRACE)).text(),
        )
    }

    /** Classes concretas sob um `sealed` (o Kotlin grava `PermittedSubclasses` com JVM 17). */
    private fun leafSubclasses(type: Class<*>): Set<Class<*>> {
        val permitted = type.permittedSubclasses ?: return setOf(type)
        return permitted.flatMap { leafSubclasses(it) }.toSet()
    }
}
