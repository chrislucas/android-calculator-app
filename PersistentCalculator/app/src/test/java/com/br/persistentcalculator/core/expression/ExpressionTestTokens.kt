package com.br.persistentcalculator.core.expression

import com.br.persistentcalculator.core.expression.lexer.ExpressionNormalizer
import com.br.persistentcalculator.core.expression.lexer.Lexer
import com.br.persistentcalculator.core.expression.lexer.TokenPostProcessor
import com.br.persistentcalculator.core.expression.model.ExpressionResult
import com.br.persistentcalculator.core.expression.model.Token

/** Tokens de [expression] já normalizados e pós-processados (falha o teste se o lexer recusar a entrada). */
internal fun processedTokens(expression: String, allowedVariables: Set<String> = emptySet()): List<Token> {
    val result = Lexer.tokenize(ExpressionNormalizer.normalize(expression), allowedVariables)
    check(result is ExpressionResult.Success) { "lexer recusou \"$expression\": $result" }
    return TokenPostProcessor.process(result.value)
}
