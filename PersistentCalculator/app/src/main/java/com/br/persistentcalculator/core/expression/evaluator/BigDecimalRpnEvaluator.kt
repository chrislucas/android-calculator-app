package com.br.persistentcalculator.core.expression.evaluator

import com.br.persistentcalculator.core.expression.model.BinaryOperator
import com.br.persistentcalculator.core.expression.model.EvaluationContext
import com.br.persistentcalculator.core.expression.model.ExpressionResult
import com.br.persistentcalculator.core.expression.model.MathError
import com.br.persistentcalculator.core.expression.model.MathFunction
import com.br.persistentcalculator.core.expression.model.PostfixOperator
import com.br.persistentcalculator.core.expression.model.SyntaxError
import com.br.persistentcalculator.core.expression.model.Token
import com.br.persistentcalculator.core.expression.model.map
import java.math.BigDecimal

/**
 * Avalia a RPN com `BigDecimal` (calculadora). Nunca lança: erro matemático vira [MathError].
 *
 * Porcentagem contextual: `%` empilha `b/100` marcado como porcentagem; `+`/`-` com esse operando à direita
 * calculam `a ± a·b/100`. Qualquer outra operação usa o valor `b/100` e desfaz a marca.
 */
internal object BigDecimalRpnEvaluator {
    private data class Operand(val value: BigDecimal, val isPercent: Boolean = false)

    fun evaluate(rpn: List<Token>, context: EvaluationContext): ExpressionResult<BigDecimal> = try {
        run(rpn, context)
    } catch (_: ArithmeticException) {
        // Escala fora do alcance de Int (ex.: 1E-999999^9999): magnitude que o motor não representa.
        ExpressionResult.Failure(MathError.Overflow)
    }

    private fun run(rpn: List<Token>, context: EvaluationContext): ExpressionResult<BigDecimal> {
        val stack = ArrayDeque<Operand>()
        rpn.forEach { token ->
            when (val result = step(token, stack, context)) {
                is ExpressionResult.Success -> stack.addLast(result.value)
                is ExpressionResult.Failure -> return result
            }
        }
        return ExpressionResult.Success(BigDecimalMath.normalize(stack.single().value))
    }

    private fun step(token: Token, stack: ArrayDeque<Operand>, context: EvaluationContext): ExpressionResult<Operand> = when (token) {
        is Token.Number -> BigDecimalMath.checked(token.value).map(::Operand)

        is Token.Constant -> ExpressionResult.Success(Operand(token.constant.value))

        is Token.Variable -> context.variables[token.name]?.let { ExpressionResult.Success(Operand(it)) }
            ?: ExpressionResult.Failure(MathError.UndefinedVariable(token.name))

        is Token.UnaryMinus -> ExpressionResult.Success(Operand(stack.removeLast().value.negate()))

        is Token.UnaryPlus -> ExpressionResult.Success(Operand(stack.removeLast().value))

        is Token.Postfix -> postfix(token.operator, stack.removeLast().value)

        is Token.Function -> function(token.function, stack.removeLast().value, context)

        is Token.Binary -> {
            val right = stack.removeLast()
            binary(token.operator, stack.removeLast().value, right).map(::Operand)
        }

        // Agrupadores não chegam à RPN produzida pelo ShuntingYardConverter.
        is Token.OpenGroup, is Token.CloseGroup -> ExpressionResult.Failure(SyntaxError.UnexpectedCharacter(token.position))
    }

    private fun binary(operator: BinaryOperator, left: BigDecimal, right: Operand): ExpressionResult<BigDecimal> = when (operator) {
        BinaryOperator.ADD -> BigDecimalMath.checked(left.add(percentOf(left, right), BigDecimalMath.CONTEXT))
        BinaryOperator.SUBTRACT -> BigDecimalMath.checked(left.subtract(percentOf(left, right), BigDecimalMath.CONTEXT))
        BinaryOperator.MULTIPLY -> BigDecimalMath.checked(left.multiply(right.value, BigDecimalMath.CONTEXT))
        BinaryOperator.DIVIDE -> BigDecimalMath.divide(left, right.value)
        BinaryOperator.POWER -> BigDecimalMath.pow(left, right.value)
    }

    /** Operando direito de `+`/`-`: `b%` vale `a·b/100`; qualquer outro vale ele mesmo. */
    private fun percentOf(left: BigDecimal, right: Operand): BigDecimal =
        if (right.isPercent) left.multiply(right.value, BigDecimalMath.CONTEXT) else right.value

    private fun postfix(operator: PostfixOperator, value: BigDecimal): ExpressionResult<Operand> = when (operator) {
        PostfixOperator.FACTORIAL -> BigDecimalMath.factorial(value).map(::Operand)
        PostfixOperator.PERCENT -> ExpressionResult.Success(Operand(value.movePointLeft(2), isPercent = true))
    }

    private fun function(function: MathFunction, value: BigDecimal, context: EvaluationContext): ExpressionResult<Operand> {
        val result = if (function == MathFunction.ABS) {
            ExpressionResult.Success(value.abs())
        } else {
            BigDecimalMath.fromDouble(FunctionMath.apply(function, value.toDouble(), context.angleMode), function)
        }
        return result.map(::Operand)
    }
}
