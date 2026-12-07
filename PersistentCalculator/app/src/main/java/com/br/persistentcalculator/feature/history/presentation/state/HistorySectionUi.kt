package com.br.persistentcalculator.feature.history.presentation.state

import java.time.LocalDate

/** Um dia do histórico: cabeçalho ([day]) e as contas dele, da mais recente para a mais antiga. */
data class HistorySectionUi(val day: DayLabel, val items: List<OperationItemUi>)

/** Cabeçalho do dia. A UI escreve "Hoje"/"Ontem" pelas strings e a data por extenso no locale. */
sealed interface DayLabel {
    data object Today : DayLabel

    data object Yesterday : DayLabel

    data class Date(val date: LocalDate) : DayLabel
}
