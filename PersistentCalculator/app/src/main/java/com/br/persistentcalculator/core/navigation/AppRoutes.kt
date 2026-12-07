package com.br.persistentcalculator.core.navigation

import androidx.annotation.Keep
import kotlinx.serialization.Serializable

/**
 * Como a calculadora abre a partir de uma operação salva (spec 08). `@Keep`: a navegação acha o serializer do enum por
 * reflexão, e o R8 o renomearia no build minificado (Lint `MissingKeepAnnotation`).
 */
@Keep
@Serializable
enum class ContinueMode {
    /** Resultado exibido; o próximo operador continua dele (a filha nasce pela regra da spec 05). */
    FROM_RESULT,

    /** Expressão no visor, pronta para editar; o `=` grava uma filha da operação. */
    EDIT_EXPRESSION,
}

/**
 * Calculadora. Com [continueFromOperationId], abre continuando daquela operação no modo [continueMode]; o argumento é
 * consumido uma vez (spec 08, R1.3).
 */
@Serializable
data class CalculatorRoute(val continueFromOperationId: String? = null, val continueMode: ContinueMode = ContinueMode.FROM_RESULT)

/** Histórico de operações (spec 07). */
@Serializable
data object HistoryRoute

/** Cadeia (linhagem) de uma operação (spec 08). */
@Serializable
data class OperationLineageRoute(val operationId: String)

/** Gráficos de funções (spec 11). */
@Serializable
data object GraphRoute
