package com.br.persistentcalculator.feature.calculator.presentation.state

import java.math.BigDecimal

/** Linha da fita da sessão (spec 06, R2.1): `expression = result`. [timestamp] é a chave da fita; a tela formata os valores. */
data class TapeEntryUi(val timestamp: Long, val expression: String, val result: BigDecimal)
