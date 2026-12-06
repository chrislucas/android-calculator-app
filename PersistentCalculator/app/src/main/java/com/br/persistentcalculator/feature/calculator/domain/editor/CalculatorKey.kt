package com.br.persistentcalculator.feature.calculator.domain.editor

import com.br.persistentcalculator.core.expression.model.BinaryOperator
import com.br.persistentcalculator.core.expression.model.GroupingKind
import com.br.persistentcalculator.core.expression.model.MathConstant
import com.br.persistentcalculator.core.expression.model.MathFunction

/** Teclas que editam a expressão. Apagar, limpar e `=` não editam por tecla: são operações do [ExpressionEditor]. */
sealed interface CalculatorKey {
    data class Digit(val value: Int) : CalculatorKey {
        init {
            require(value in 0..MAX_DIGIT) { "Dígito fora de 0..9: $value" }
        }

        private companion object {
            const val MAX_DIGIT = 9
        }
    }

    data object DecimalPoint : CalculatorKey

    data class Operator(val operator: BinaryOperator) : CalculatorKey

    /** Botão `( )`: abre ou fecha conforme o contexto (R1.4); fecha com o tipo do último aberto (spec 09, R2.4). */
    data object Parenthesis : CalculatorKey

    /** Abre `(`, `[` ou `{` sempre (menu do toque longo no `( )`, spec 09 R3.1). */
    data class OpenGroup(val kind: GroupingKind) : CalculatorKey

    data object Percent : CalculatorKey

    /** Botão `+/−`: alterna o sinal do último número (R1.6). */
    data object ToggleSign : CalculatorKey

    /** Teclas do painel científico (spec 04). A tecla visível vira uma destas pelo [ScientificKeyLayout]. */
    sealed interface ScientificKey : CalculatorKey

    /** Insere `nome(` com a grafia de exibição (`sin(`, `sin⁻¹(`, `√(`). */
    data class Function(val function: MathFunction) : ScientificKey

    data class Constant(val constant: MathConstant) : ScientificKey

    /** `x²`: `^2` depois de um operando. */
    data object Square : ScientificKey

    /** `xʸ`: o operador `^`. */
    data object Power : ScientificKey

    /** `1/x`: `^(−1)` depois de um operando. */
    data object Reciprocal : ScientificKey

    /** `n!`: `!` depois de um operando. */
    data object Factorial : ScientificKey

    /** `eˣ`: `e^(`. */
    data object ExpOfE : ScientificKey

    /** `10ˣ`: `10^(` (com `×` antes se vier depois de um operando, para não grudar no número). */
    data object TenToThePower : ScientificKey
}
