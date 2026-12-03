package com.br.persistentcalculator.core.navigation

import kotlinx.serialization.Serializable

/** Calculadora; `continueFromOperationId` abre continuando de uma operação salva (spec 08). */
@Serializable
data class CalculatorRoute(val continueFromOperationId: String? = null)

/** Histórico de operações (spec 07). */
@Serializable
data object HistoryRoute

/** Cadeia (linhagem) de uma operação (spec 08). */
@Serializable
data class OperationLineageRoute(val operationId: String)

/** Gráficos de funções (spec 11). */
@Serializable
data object GraphRoute
