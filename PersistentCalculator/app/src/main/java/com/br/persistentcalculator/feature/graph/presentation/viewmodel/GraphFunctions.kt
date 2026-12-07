package com.br.persistentcalculator.feature.graph.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import com.br.persistentcalculator.core.common.IdProvider
import com.br.persistentcalculator.core.expression.CompiledExpression
import com.br.persistentcalculator.core.expression.model.ExpressionError
import com.br.persistentcalculator.core.expression.model.ExpressionResult
import com.br.persistentcalculator.feature.graph.domain.model.StoredGraphFunction
import com.br.persistentcalculator.feature.graph.domain.parser.FunctionDefinitionParser
import com.br.persistentcalculator.feature.graph.presentation.state.FunctionInputUi
import com.br.persistentcalculator.feature.graph.presentation.state.GraphUiState
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Função da lista com o resultado da última validação: [compiled] e [error] nunca existem juntos. */
internal data class FunctionEntry(
    val id: String,
    val text: String,
    val colorIndex: Int,
    val isVisible: Boolean,
    val compiled: CompiledExpression? = null,
    val error: ExpressionError? = null,
    val revision: Int = 0,
) {
    fun toUi() = FunctionInputUi(id, text, colorIndex, isVisible, error, revision)

    /** Erro tira a curva; expressão válida a substitui e sobe a [revision]; `null` (campo vazio) limpa as duas. */
    fun validated(result: ExpressionResult<CompiledExpression>?): FunctionEntry = when (result) {
        null -> copy(compiled = null, error = null)
        is ExpressionResult.Success -> copy(compiled = result.value, error = null, revision = revision + 1)
        is ExpressionResult.Failure -> copy(compiled = null, error = result.error)
    }
}

/**
 * Lista de funções do gráfico (spec 11, R1), dona do [GraphViewModel] (arquitetura §4: classe do pacote para o ViewModel
 * não passar do `TooManyFunctions`).
 *
 * - O texto muda na hora; a validação roda [VALIDATION_DELAY_MILLIS] depois da última tecla (R1.3), no [defaultDispatcher].
 *   Erro tira a curva; expressão válida a substitui e sobe a `revision`. Campo vazio não é erro: só não desenha.
 * - Cada função nova recebe a menor cor livre, e com ela o rótulo `fₙ`.
 * - Texto, cor e visibilidade vão para o [SavedStateHandle] a cada mudança; na restauração, as funções são validadas na hora.
 * - Sem nada no [SavedStateHandle] ([hasSavedState] falso), o [GraphViewModel] traz as funções gravadas com [restoreStored]
 *   (spec 12, R3.3).
 */
internal class GraphFunctions(
    private val savedStateHandle: SavedStateHandle,
    private val parser: FunctionDefinitionParser,
    private val idProvider: IdProvider,
    private val scope: CoroutineScope,
    private val mainDispatcher: CoroutineDispatcher,
    private val defaultDispatcher: CoroutineDispatcher,
) {
    private val savedEntries = restore()

    /** O processo morreu com a tela aberta: o [SavedStateHandle] tem prioridade sobre o armazenamento (spec 12, R3.3). */
    val hasSavedState: Boolean = savedEntries != null

    private val _entries = MutableStateFlow(savedEntries ?: listOf(newEntry(colorIndex = 0)))
    val entries: StateFlow<List<FunctionEntry>> = _entries.asStateFlow()

    private val pendingValidations = mutableMapOf<String, Job>()

    /** Devolve `false` no limite de [GraphUiState.MAX_FUNCTIONS]. */
    fun add(): Boolean {
        val current = _entries.value
        if (current.size >= GraphUiState.MAX_FUNCTIONS) return false
        val freeColor = (0 until GraphUiState.MAX_FUNCTIONS).first { color -> current.none { it.colorIndex == color } }
        update { it + newEntry(freeColor) }
        return true
    }

    fun changeText(id: String, text: String) {
        if (_entries.value.none { it.id == id && it.text != text }) return
        update { entries -> entries.map { if (it.id == id) it.copy(text = text) else it } }
        pendingValidations.remove(id)?.cancel()
        pendingValidations[id] = scope.launch(mainDispatcher) {
            delay(VALIDATION_DELAY_MILLIS)
            val result = withContext(defaultDispatcher) { validate(text) }
            update { entries -> entries.map { if (it.id == id) it.validated(result) else it } }
            pendingValidations.remove(id)
        }
    }

    fun toggleVisibility(id: String) = update { entries -> entries.map { if (it.id == id) it.copy(isVisible = !it.isVisible) else it } }

    fun remove(id: String) {
        pendingValidations.remove(id)?.cancel()
        update { entries -> entries.filterNot { it.id == id } }
    }

    /** Funções lidas do `graph.db`, validadas na hora; lista vazia deixa uma função vazia na primeira cor. */
    fun restoreStored(stored: List<StoredGraphFunction>) {
        if (stored.isEmpty()) return
        update { stored.map { FunctionEntry(it.id, it.source, it.colorIndex, it.isVisible).validated(validate(it.source)) } }
    }

    /** **Limpar gráficos** (spec 12, R3.4): volta a uma função vazia na primeira cor. */
    fun clear() {
        pendingValidations.values.forEach(Job::cancel)
        pendingValidations.clear()
        update { listOf(newEntry(colorIndex = 0)) }
    }

    private fun newEntry(colorIndex: Int) = FunctionEntry(id = idProvider.newId(), text = "", colorIndex = colorIndex, isVisible = true)

    /** `null` para o campo vazio: sem curva e sem erro. */
    private fun validate(text: String): ExpressionResult<CompiledExpression>? = text.takeIf { it.isNotBlank() }?.let(parser::parse)

    private fun update(transform: (List<FunctionEntry>) -> List<FunctionEntry>) {
        _entries.update(transform)
        save(_entries.value)
    }

    private fun save(entries: List<FunctionEntry>) {
        savedStateHandle[KEY_IDS] = ArrayList(entries.map { it.id })
        savedStateHandle[KEY_TEXTS] = ArrayList(entries.map { it.text })
        savedStateHandle[KEY_COLORS] = entries.map { it.colorIndex }.toIntArray()
        savedStateHandle[KEY_VISIBILITY] = entries.map { it.isVisible }.toBooleanArray()
    }

    /** As quatro chaves são gravadas juntas em [save]; basta conferir os ids. */
    private fun restore(): List<FunctionEntry>? {
        val ids = savedStateHandle.get<ArrayList<String>>(KEY_IDS) ?: return null
        val texts = savedStateHandle.get<ArrayList<String>>(KEY_TEXTS).orEmpty()
        val colors = savedStateHandle.get<IntArray>(KEY_COLORS) ?: IntArray(0)
        val visibility = savedStateHandle.get<BooleanArray>(KEY_VISIBILITY) ?: BooleanArray(0)
        return ids.mapIndexed { index, id ->
            val text = texts.getOrElse(index) { "" }
            FunctionEntry(id, text, colors.getOrElse(index) { index }, visibility.getOrElse(index) { true }).validated(validate(text))
        }
    }

    companion object {
        const val VALIDATION_DELAY_MILLIS = 300L
        private const val KEY_IDS = "graph.function_ids"
        private const val KEY_TEXTS = "graph.function_texts"
        private const val KEY_COLORS = "graph.function_colors"
        private const val KEY_VISIBILITY = "graph.function_visibility"
    }
}
