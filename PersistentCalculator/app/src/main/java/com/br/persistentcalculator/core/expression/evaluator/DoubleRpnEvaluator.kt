package com.br.persistentcalculator.core.expression.evaluator

import com.br.persistentcalculator.core.expression.model.AngleMode
import com.br.persistentcalculator.core.expression.model.BinaryOperator
import com.br.persistentcalculator.core.expression.model.MathFunction
import com.br.persistentcalculator.core.expression.model.PostfixOperator
import com.br.persistentcalculator.core.expression.model.Token
import kotlin.math.floor

/**
 * Avalia a RPN em `Double` (gráficos): compilada uma vez para *opcodes* (`IntArray`) e constantes
 * (`DoubleArray`); cada avaliação só aloca a pilha, do tamanho máximo calculado na compilação.
 * Nunca lança: erro de domínio vira `NaN`; divisão por zero e estouro viram ±∞. Imutável e *thread-safe*.
 */
internal class DoubleRpnEvaluator(rpn: List<Token>) {
    /** Nomes na ordem dos índices esperados em `evaluate(variableValues, …)`. */
    val variableNames: List<String>
    private val opcodes = IntArray(rpn.size)
    private val arguments = IntArray(rpn.size)
    private val constants: DoubleArray
    private val stackSize: Int

    init {
        val names = mutableListOf<String>()
        val values = mutableListOf<Double>()
        var depth = 0
        var maxDepth = 0
        rpn.forEachIndexed { index, token ->
            val (opcode, argument) = encode(token, names, values)
            opcodes[index] = opcode
            arguments[index] = argument
            depth += stackEffect(opcode)
            maxDepth = maxOf(maxDepth, depth)
        }
        variableNames = names
        constants = values.toDoubleArray()
        stackSize = maxDepth
    }

    fun evaluate(variableValues: DoubleArray, angleMode: AngleMode): Double {
        if (stackSize == 0) return Double.NaN
        val stack = DoubleArray(stackSize)
        val percent = BooleanArray(stackSize)
        var top = -1
        for (index in opcodes.indices) {
            val argument = arguments[index]
            when (val opcode = opcodes[index]) {
                PUSH_CONSTANT -> stack[++top] = constants[argument]

                PUSH_VARIABLE -> stack[++top] = variableValues.getOrElse(argument) { Double.NaN }

                NEGATE -> stack[top] = -stack[top]

                FACTORIAL -> stack[top] = factorial(stack[top])

                PERCENT -> stack[top] /= HUNDRED

                FUNCTION -> stack[top] = FunctionMath.apply(FUNCTIONS[argument], stack[top], angleMode)

                else -> {
                    val right = stack[top]
                    val rightIsPercent = percent[top]
                    top--
                    stack[top] = binary(opcode, stack[top], right, rightIsPercent)
                }
            }
            percent[top] = opcodes[index] == PERCENT
        }
        return stack[0]
    }

    private fun encode(token: Token, names: MutableList<String>, values: MutableList<Double>): Pair<Int, Int> = when (token) {
        is Token.Number -> PUSH_CONSTANT to values.addAndIndex(token.value.toDouble())

        is Token.Constant -> PUSH_CONSTANT to values.addAndIndex(token.constant.doubleValue)

        is Token.Variable -> PUSH_VARIABLE to names.indexOf(token.name).takeIf { it >= 0 }.let { it ?: names.addAndIndex(token.name) }

        is Token.Binary -> BINARY_OPCODES.getValue(token.operator) to 0

        is Token.UnaryMinus -> NEGATE to 0

        is Token.Postfix -> (if (token.operator == PostfixOperator.FACTORIAL) FACTORIAL else PERCENT) to 0

        is Token.Function -> FUNCTION to token.function.ordinal

        // + unário e agrupadores não chegam à RPN produzida pelo ShuntingYardConverter.
        is Token.UnaryPlus, is Token.OpenGroup, is Token.CloseGroup -> error("token fora da RPN: $token")
    }

    private fun <T> MutableList<T>.addAndIndex(value: T): Int {
        add(value)
        return lastIndex
    }

    private fun stackEffect(opcode: Int): Int = when (opcode) {
        PUSH_CONSTANT, PUSH_VARIABLE -> 1
        NEGATE, FACTORIAL, PERCENT, FUNCTION -> 0
        else -> -1
    }

    private fun binary(opcode: Int, left: Double, right: Double, rightIsPercent: Boolean): Double = when (opcode) {
        ADD -> left + if (rightIsPercent) left * right else right
        SUBTRACT -> left - if (rightIsPercent) left * right else right
        MULTIPLY -> left * right
        DIVIDE -> left / right
        else -> Math.pow(left, right)
    }

    private fun factorial(n: Double): Double = when {
        n < 0.0 || n != floor(n) -> Double.NaN
        n > MAX_FINITE_FACTORIAL -> Double.POSITIVE_INFINITY
        else -> (2..n.toInt()).fold(1.0) { product, factor -> product * factor }
    }

    private companion object {
        const val PUSH_CONSTANT = 0
        const val PUSH_VARIABLE = 1
        const val NEGATE = 2
        const val FACTORIAL = 3
        const val PERCENT = 4
        const val FUNCTION = 5
        const val ADD = 6
        const val SUBTRACT = 7
        const val MULTIPLY = 8
        const val DIVIDE = 9
        const val POWER = 10

        const val HUNDRED = 100.0

        /** 171! já não cabe em `Double`. */
        const val MAX_FINITE_FACTORIAL = 170.0

        val FUNCTIONS = MathFunction.entries.toTypedArray()
        val BINARY_OPCODES = mapOf(
            BinaryOperator.ADD to ADD,
            BinaryOperator.SUBTRACT to SUBTRACT,
            BinaryOperator.MULTIPLY to MULTIPLY,
            BinaryOperator.DIVIDE to DIVIDE,
            BinaryOperator.POWER to POWER,
        )
    }
}
