package com.br.persistentcalculator.core.expression.model

/** Resultado do motor: nunca há exceção para entrada inválida nem para erro matemático. */
sealed interface ExpressionResult<out T> {
    data class Success<T>(val value: T) : ExpressionResult<T>

    data class Failure(val error: ExpressionError) : ExpressionResult<Nothing>
}

inline fun <T, R> ExpressionResult<T>.flatMap(transform: (T) -> ExpressionResult<R>): ExpressionResult<R> = when (this) {
    is ExpressionResult.Success -> transform(value)
    is ExpressionResult.Failure -> this
}

inline fun <T, R> ExpressionResult<T>.map(transform: (T) -> R): ExpressionResult<R> = flatMap { ExpressionResult.Success(transform(it)) }

fun <T> ExpressionResult<T>.getOrNull(): T? = (this as? ExpressionResult.Success)?.value
