package com.br.persistentcalculator.core.ui.error

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.br.persistentcalculator.R
import com.br.persistentcalculator.core.expression.model.ExpressionError
import com.br.persistentcalculator.core.expression.model.MathError
import com.br.persistentcalculator.core.expression.model.MathFunction
import com.br.persistentcalculator.core.expression.model.SyntaxError
import com.br.persistentcalculator.core.ui.format.functionName

/** Argumento de uma mensagem: texto vindo da entrada (um nome digitado, um agrupador) ou uma função, escrita no idioma. */
sealed interface MessageArg {
    data class Text(val value: String) : MessageArg

    data class FunctionName(val function: MathFunction) : MessageArg
}

/** Mensagem de erro para a tela: resource e argumentos de formatação (nunca `e.message`). */
data class ErrorMessage(@param:StringRes val resId: Int, val formatArgs: List<MessageArg> = emptyList())

/** A mensagem pronta, com o nome da função no idioma da tela (`sen` em pt-BR). */
@Composable
fun errorMessageText(message: ErrorMessage): String {
    val args = message.formatArgs.map { arg ->
        when (arg) {
            is MessageArg.Text -> arg.value
            is MessageArg.FunctionName -> functionName(arg.function)
        }
    }
    return stringResource(message.resId, *args.toTypedArray())
}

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

        is SyntaxError.UnknownIdentifier -> ErrorMessage(R.string.error_unknown_identifier, listOf(MessageArg.Text(error.name)))

        is SyntaxError.MissingOperand -> ErrorMessage(
            if (error.isIncomplete) R.string.error_incomplete_expression else R.string.error_missing_operand,
        )

        is SyntaxError.UnbalancedParentheses -> ErrorMessage(R.string.error_unbalanced_parentheses)

        is SyntaxError.EmptyParentheses -> ErrorMessage(R.string.error_empty_parentheses)

        is SyntaxError.MismatchedGrouping -> ErrorMessage(
            R.string.error_mismatched_grouping,
            listOf(MessageArg.Text(error.expected.close.toString()), MessageArg.Text(error.found.close.toString())),
        )

        is SyntaxError.FunctionWithoutParenthesis -> ErrorMessage(
            R.string.error_function_without_parenthesis,
            listOf(MessageArg.FunctionName(error.function)),
        )
    }

    private fun mathMessage(error: MathError): ErrorMessage = when (error) {
        MathError.DivisionByZero -> ErrorMessage(R.string.error_division_by_zero)

        is MathError.DomainError ->
            error.function
                ?.let { ErrorMessage(R.string.error_domain_function, listOf(MessageArg.FunctionName(it))) }
                ?: ErrorMessage(R.string.error_domain_power_factorial)

        MathError.Overflow -> ErrorMessage(R.string.error_overflow)

        is MathError.UndefinedVariable -> ErrorMessage(R.string.error_undefined_variable, listOf(MessageArg.Text(error.name)))
    }
}
