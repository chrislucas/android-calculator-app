package com.br.persistentcalculator.feature.graph.domain.model

enum class CriticalPointType { ROOT, MINIMUM, MAXIMUM, INTERSECTION }

/**
 * Ponto notável de uma ou mais funções (spec 10, R5). Os buscadores trabalham sobre uma [RealFunction] anônima e devolvem
 * [functionIds] vazio; quem junta funções e análise (a 12) preenche os ids.
 */
data class CriticalPoint(val type: CriticalPointType, val x: Double, val y: Double, val functionIds: Set<String> = emptySet())
