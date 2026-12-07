package com.br.persistentcalculator.core.expression

import com.br.persistentcalculator.core.expression.lexer.ExpressionNormalizer
import com.br.persistentcalculator.core.expression.lexer.Lexer
import com.br.persistentcalculator.core.expression.lexer.TokenPostProcessor
import com.br.persistentcalculator.core.expression.model.EvaluationContext
import com.br.persistentcalculator.core.expression.model.ExpressionResult
import com.br.persistentcalculator.core.expression.model.GroupingKind
import com.br.persistentcalculator.core.expression.model.flatMap
import com.br.persistentcalculator.core.expression.model.getOrNull
import com.br.persistentcalculator.core.expression.parser.ShuntingYardConverter
import com.br.persistentcalculator.core.expression.parser.SyntaxValidator
import java.math.BigDecimal

/**
 * Fachada do motor: normalizar → tokenizar (Regex) → pós-processar → validar → Shunting Yard → RPN.
 * Kotlin puro e sem estado; nunca lança para entrada inválida nem para erro matemático.
 */
class ExpressionEngine {
    fun compile(expression: String, allowedVariables: Set<String> = emptySet()): ExpressionResult<CompiledExpression> =
        Lexer.tokenize(ExpressionNormalizer.normalize(expression), allowedVariables).flatMap { lexed ->
            val tokens = TokenPostProcessor.process(lexed)
            SyntaxValidator.validate(tokens, endPosition = expression.length)
                ?.let { ExpressionResult.Failure(it) }
                ?: ExpressionResult.Success(CompiledExpression(ShuntingYardConverter.convert(tokens)))
        }

    /**
     * Fechamentos que faltam para [expression] ficar balanceada, do mais interno ao mais externo, sem avaliar:
     * `2×(3+[4−1` → `[BRACKET, PARENTHESIS]`. Vazio se o lexer recusar a entrada.
     */
    fun missingClosings(expression: String): List<GroupingKind> =
        Lexer.tokenize(ExpressionNormalizer.normalize(expression)).getOrNull()?.let(SyntaxValidator::missingClosings).orEmpty()

    /** As chaves de `context.variables` são as variáveis permitidas. */
    fun evaluate(expression: String, context: EvaluationContext = EvaluationContext()): ExpressionResult<BigDecimal> =
        compile(expression, context.variables.keys).flatMap { it.evaluate(context) }
}
