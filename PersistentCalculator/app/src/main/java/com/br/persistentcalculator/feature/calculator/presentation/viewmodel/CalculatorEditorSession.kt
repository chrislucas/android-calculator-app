package com.br.persistentcalculator.feature.calculator.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import com.br.persistentcalculator.feature.calculator.domain.editor.EditHistory
import com.br.persistentcalculator.feature.calculator.domain.editor.EditorState
import java.math.BigDecimal
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Estado do editor da calculadora com memória (specs 03 a 06), usado só pelo [CalculatorViewModel].
 *
 * - É o *caretaker* do Memento: [apply] guarda o estado anterior no [EditHistory] (menos quando nada mudou, como numa tecla
 *   ignorada); [undo] e [redo] restauram sem criar passo.
 * - Cada estado novo vai para o [SavedStateHandle] (expressão, resultado exibido, ids da cadeia: sobrevivem à morte do
 *   processo). As pilhas não vão (decisão D2 da spec 06): sobrevivem à rotação porque o ViewModel sobrevive.
 */
internal class CalculatorEditorSession(private val savedStateHandle: SavedStateHandle) {
    private val history = EditHistory()
    private val mutableState = MutableStateFlow(restore())
    private val mutableUndoRedo = MutableStateFlow(UndoRedo(canUndo = false, canRedo = false))

    val state: StateFlow<EditorState> = mutableState.asStateFlow()
    val undoRedo: StateFlow<UndoRedo> = mutableUndoRedo.asStateFlow()
    val current: EditorState get() = mutableState.value

    fun apply(edited: EditorState) {
        if (edited != current) history.record(current)
        publish(edited)
    }

    /** `false` se não havia o que desfazer. */
    fun undo(): Boolean = history.undo(current)?.also(::publish) != null

    /** `false` se não havia o que refazer. */
    fun redo(): Boolean = history.redo(current)?.also(::publish) != null

    private fun publish(state: EditorState) {
        mutableState.value = state
        mutableUndoRedo.value = UndoRedo(history.canUndo, history.canRedo)
        savedStateHandle[KEY_EXPRESSION] = state.expression
        savedStateHandle[KEY_RESULT_SHOWN] = state.isResultShown
        savedStateHandle[KEY_LAST_RESULT] = state.lastResult?.toString()
        savedStateHandle[KEY_LAST_OPERATION_ID] = state.lastOperationId
        savedStateHandle[KEY_PARENT_OPERATION_ID] = state.parentOperationId
    }

    private fun restore(): EditorState = EditorState(
        expression = savedStateHandle[KEY_EXPRESSION] ?: "",
        isResultShown = savedStateHandle[KEY_RESULT_SHOWN] ?: false,
        lastResult = savedStateHandle.get<String>(KEY_LAST_RESULT)?.let(::BigDecimal),
        lastOperationId = savedStateHandle[KEY_LAST_OPERATION_ID],
        parentOperationId = savedStateHandle[KEY_PARENT_OPERATION_ID],
    )

    data class UndoRedo(val canUndo: Boolean, val canRedo: Boolean)

    companion object {
        const val KEY_EXPRESSION = "calculator.expression"
        const val KEY_RESULT_SHOWN = "calculator.result_shown"
        const val KEY_LAST_RESULT = "calculator.last_result"
        const val KEY_LAST_OPERATION_ID = "calculator.last_operation_id"
        const val KEY_PARENT_OPERATION_ID = "calculator.parent_operation_id"
    }
}
