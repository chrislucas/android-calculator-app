package com.br.persistentcalculator.core.expression.lexer

import com.br.persistentcalculator.core.expression.model.BinaryOperator
import com.br.persistentcalculator.core.expression.model.ExpressionResult
import com.br.persistentcalculator.core.expression.model.GroupingKind
import com.br.persistentcalculator.core.expression.model.MathConstant
import com.br.persistentcalculator.core.expression.model.MathFunction
import com.br.persistentcalculator.core.expression.model.PostfixOperator
import com.br.persistentcalculator.core.expression.model.SyntaxError
import com.br.persistentcalculator.core.expression.model.Token
import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Test

class LexerTest {
    private fun tokens(input: String, variables: Set<String> = emptySet()): List<Token> {
        val result = Lexer.tokenize(input, variables)
        check(result is ExpressionResult.Success) { "falhou: $result" }
        return result.value
    }

    private fun error(input: String, variables: Set<String> = emptySet()) =
        (Lexer.tokenize(input, variables) as ExpressionResult.Failure).error

    private fun number(value: String, position: Int) = Token.Number(BigDecimal(value), position)

    @Test
    fun `given decimal numbers when tokenized then each one keeps its value and position`() {
        assertEquals(
            listOf(number("12", 0), Token.Binary(BinaryOperator.ADD, false, 2), number("0.5", 3)),
            tokens("12+0.5"),
        )
        assertEquals(listOf(number(".5", 0)), tokens(".5"))
        assertEquals(listOf(number("3.", 0)), tokens("3."))
    }

    @Test
    fun `given scientific notation with upper case E when tokenized then it is a single number`() {
        assertEquals(listOf(number("1.2E15", 0)), tokens("1.2E15"))
        assertEquals(listOf(number("3E-4", 0)), tokens("3E-4"))
    }

    @Test
    fun `given every operator and grouping when tokenized then each one has its kind and position`() {
        assertEquals(
            listOf(
                Token.OpenGroup(GroupingKind.PARENTHESIS, 0),
                number("1", 1),
                Token.Binary(BinaryOperator.SUBTRACT, false, 2),
                number("2", 3),
                Token.CloseGroup(GroupingKind.PARENTHESIS, 4),
                Token.Binary(BinaryOperator.MULTIPLY, false, 5),
                number("3", 6),
                Token.Binary(BinaryOperator.DIVIDE, false, 7),
                number("4", 8),
                Token.Binary(BinaryOperator.POWER, false, 9),
                number("5", 10),
                Token.Postfix(PostfixOperator.FACTORIAL, 11),
                Token.Postfix(PostfixOperator.PERCENT, 12),
            ),
            tokens("(1-2)*3/4^5!%"),
        )
    }

    @Test
    fun `given brackets and braces when tokenized then each one has its grouping kind`() {
        assertEquals(
            listOf(
                Token.OpenGroup(GroupingKind.BRACE, 0),
                Token.OpenGroup(GroupingKind.BRACKET, 1),
                number("1", 2),
                Token.CloseGroup(GroupingKind.BRACKET, 3),
                Token.CloseGroup(GroupingKind.BRACE, 4),
            ),
            tokens("{[1]}"),
        )
    }

    @Test
    fun `given spaces when tokenized then they are ignored and positions stay in the original input`() {
        assertEquals(listOf(number("2", 1), Token.Binary(BinaryOperator.ADD, false, 3), number("3", 6)), tokens(" 2 +  3"))
    }

    @Test
    fun `given constants and their spellings when tokenized then they become constants`() {
        assertEquals(
            listOf(Token.Constant(MathConstant.PI, 0), Token.Constant(MathConstant.PI, 1), Token.Constant(MathConstant.E, 3)),
            tokens("πpie"),
        )
    }

    @Test
    fun `given functions and display synonyms when tokenized then they become canonical functions`() {
        val functions = tokens("sin(cos(tan(asin(acos(atan(ln(log(sqrt(abs(exp(sin⁻¹(cos⁻¹(tan⁻¹(√(")
            .filterIsInstance<Token.Function>()
            .map { it.function }

        assertEquals(MathFunction.entries + listOf(MathFunction.ASIN, MathFunction.ACOS, MathFunction.ATAN, MathFunction.SQRT), functions)
    }

    @Test
    fun `given pt-BR spellings when tokenized then they become the same functions`() {
        val functions = tokens("sen(tg(sen⁻¹(tg⁻¹(")
            .filterIsInstance<Token.Function>()
            .map { it.function }

        assertEquals(listOf(MathFunction.SIN, MathFunction.TAN, MathFunction.ASIN, MathFunction.ATAN), functions)
    }

    @Test
    fun `given sen glued to x when tokenized then the function wins over the constant e`() {
        assertEquals(listOf(Token.Function(MathFunction.SIN, 0), Token.Variable("x", 3)), tokens("senx", setOf("x")))
    }

    @Test
    fun `given glued identifiers when tokenized then the longest known prefix is taken each time`() {
        assertEquals(
            listOf(number("2", 0), Token.Constant(MathConstant.PI, 1), Token.Variable("x", 2)),
            tokens("2πx", setOf("x")),
        )
        assertEquals(listOf(Token.Function(MathFunction.EXP, 0), Token.OpenGroup(GroupingKind.PARENTHESIS, 3)), tokens("exp("))
    }

    @Test
    fun `given allowed variable when tokenized then it becomes a variable`() {
        assertEquals(listOf(Token.Variable("x", 0)), tokens("x", setOf("x")))
    }

    @Test
    fun `given variable not allowed when tokenized then it is an unknown identifier`() {
        assertEquals(SyntaxError.UnknownIdentifier("x", 1), error("2x"))
    }

    @Test
    fun `given unknown identifier when tokenized then error names it with its position`() {
        assertEquals(SyntaxError.UnknownIdentifier("foo", 0), error("foo(2)"))
        assertEquals(SyntaxError.UnknownIdentifier("h", 5), error("2+sinh(1)"))
    }

    @Test
    fun `given unexpected character when tokenized then error has its position`() {
        assertEquals(SyntaxError.UnexpectedCharacter(1), error("2#3"))
    }

    @Test
    fun `given malformed number when tokenized then error points to the extra dot`() {
        assertEquals(SyntaxError.MalformedNumber(3), error("1.2.3"))
    }

    @Test
    fun `given blank input when tokenized then there are no tokens`() {
        assertEquals(emptyList<Token>(), tokens("   "))
    }
}
