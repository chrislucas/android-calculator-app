package com.br.persistentcalculator.feature.calculator.presentation.mapper

import androidx.annotation.StringRes
import com.br.persistentcalculator.R
import com.br.persistentcalculator.core.expression.model.ExpressionError
import com.br.persistentcalculator.core.expression.model.MathError
import com.br.persistentcalculator.core.expression.model.SyntaxError
import com.br.persistentcalculator.feature.calculator.domain.editor.ExpressionSymbols

/** Mensagem de erro para a tela: resource e argumentos de formatação (nunca `e.message`). */
data class ErrorMessage(@param:StringRes val resId: Int, val formatArgs: List<String> = emptyList())

/** `ExpressionError` → mensagem em `strings.xml` (R5). Erro incompleto vira "Expressão incompleta" (R3.2). */
object ExpressionErrorMessages {
    fun messageFor(error: ExpressionError): ErrorMessage = when (error) {
        is SyntaxError -> syntaxMessage(error)
        is MathError -> mathMessage(error)
    }

    private fun syntaxMessage(error: SyntaxError): ErrorMessage = when (error) {
        SyntaxError.EmptyExpression -> ErrorMessage(R.string.error_incomplete_expression)

        is SyntaxError.UnexpectedCharacter -> ErrorMessage(R.string.error_unexpected_character)

        is SyntaxError.MalformedNumber -> ErrorMessage(R.string.error_malformed_number)

        is SyntaxError.UnknownIdentifier -> ErrorMessage(R.string.error_unknown_identifier, listOf(error.name))

        is SyntaxError.MissingOperand -> ErrorMessage(
            if (error.isIncomplete) R.string.error_incomplete_expression else R.string.error_missing_operand,
        )

        is SyntaxError.UnbalancedParentheses -> ErrorMessage(R.string.error_unbalanced_parentheses)

        is SyntaxError.EmptyParentheses -> ErrorMessage(R.string.error_empty_parentheses)

        is SyntaxError.MismatchedGrouping -> ErrorMessage(
            R.string.error_mismatched_grouping,
            listOf(error.expected.close.toString(), error.found.close.toString()),
        )

        is SyntaxError.FunctionWithoutParenthesis -> ErrorMessage(
            R.string.error_function_without_parenthesis,
            listOf(ExpressionSymbols.functionText(error.function)),
        )
    }

    private fun mathMessage(error: MathError): ErrorMessage = when (error) {
        MathError.DivisionByZero -> ErrorMessage(R.string.error_division_by_zero)

        is MathError.DomainError ->
            error.function
                ?.let { ErrorMessage(R.string.error_domain_function, listOf(ExpressionSymbols.functionText(it))) }
                ?: ErrorMessage(R.string.error_domain_power_factorial)

        MathError.Overflow -> ErrorMessage(R.string.error_overflow)

        is MathError.UndefinedVariable -> ErrorMessage(R.string.error_undefined_variable, listOf(error.name))
    }
}
