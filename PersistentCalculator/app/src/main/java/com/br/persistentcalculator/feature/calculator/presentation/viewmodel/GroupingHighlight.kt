package com.br.persistentcalculator.feature.calculator.presentation.viewmodel

import com.br.persistentcalculator.feature.calculator.domain.editor.GroupingMatcher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Realce do par de um fechamento recém-digitado (spec 09, R3.2), usado só pelo [CalculatorViewModel]: dura
 * [HIGHLIGHT_MILLIS] e o fechamento seguinte recomeça a contagem. O realce guarda a expressão a que pertence: o
 * ViewModel só o mostra enquanto ela é a do visor (apagar, desfazer ou outra tecla o tiram na hora).
 */
internal class GroupingHighlight(private val scope: CoroutineScope, private val dispatcher: CoroutineDispatcher) {
    data class Highlight(val expression: String, val range: IntRange)

    private val mutableCurrent = MutableStateFlow<Highlight?>(null)
    val current: StateFlow<Highlight?> = mutableCurrent.asStateFlow()

    private var clearing: Job? = null

    /** Realça quando [after] é [before] com um fechamento a mais que casa com um aberto. */
    fun onEdited(before: String, after: String) {
        val closeIndex = before.length
        val typedOne = after.length == closeIndex + 1 && after.startsWith(before)
        val openIndex = (if (typedOne) GroupingMatcher.matchingOpen(after, closeIndex) else null) ?: return
        clearing?.cancel()
        mutableCurrent.value = Highlight(after, openIndex..closeIndex)
        clearing = scope.launch(dispatcher) {
            delay(HIGHLIGHT_MILLIS)
            mutableCurrent.value = null
        }
    }

    companion object {
        const val HIGHLIGHT_MILLIS = 600L
    }
}
