package com.br.persistentcalculator.feature.calculator.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.br.persistentcalculator.core.expression.ExpressionEngine
import com.br.persistentcalculator.core.expression.model.AngleMode
import com.br.persistentcalculator.core.expression.model.EvaluationContext
import com.br.persistentcalculator.core.expression.model.ExpressionError
import com.br.persistentcalculator.core.expression.model.ExpressionResult
import com.br.persistentcalculator.feature.calculator.domain.editor.CalculatorKey
import com.br.persistentcalculator.feature.calculator.domain.editor.EditorState
import com.br.persistentcalculator.feature.calculator.domain.editor.ExpressionEditor
import com.br.persistentcalculator.feature.calculator.domain.editor.ScientificKeyLayout
import com.br.persistentcalculator.feature.calculator.domain.model.CalculatorPreferences
import com.br.persistentcalculator.feature.calculator.domain.repository.CalculatorPreferencesRepository
import com.br.persistentcalculator.feature.calculator.presentation.effect.CalculatorUiEffect
import com.br.persistentcalculator.feature.calculator.presentation.event.CalculatorUiEvent
import com.br.persistentcalculator.feature.calculator.presentation.event.CalculatorUiEvent.EditEvent
import com.br.persistentcalculator.feature.calculator.presentation.event.CalculatorUiEvent.InputEvent
import com.br.persistentcalculator.feature.calculator.presentation.event.CalculatorUiEvent.NavigationEvent
import com.br.persistentcalculator.feature.calculator.presentation.event.CalculatorUiEvent.ScientificEvent
import com.br.persistentcalculator.feature.calculator.presentation.state.CalculatorUiState
import com.br.persistentcalculator.feature.calculator.presentation.state.PreviewPolicy
import com.br.persistentcalculator.feature.calculator.presentation.state.ResultPreview
import java.math.BigDecimal
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Calculadora (specs 03 e 04): tecla → [ExpressionEditor] → [ExpressionEngine] no dispatcher `DEFAULT` → visor.
 * A expressão e o "resultado exibido" ficam no [SavedStateHandle] (sobrevivem à morte do processo); modo de ângulo e
 * painel científico vêm do [CalculatorPreferencesRepository] (sem UseCase: só delegação).
 */
class CalculatorViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val engine: ExpressionEngine,
    private val editor: ExpressionEditor,
    private val preferencesRepository: CalculatorPreferencesRepository,
    private val defaultDispatcher: CoroutineDispatcher,
) : ViewModel() {
    private val editorState = MutableStateFlow(restoreEditorState())
    private val livePreview = MutableStateFlow<ResultPreview>(ResultPreview.None)

    /** Erro do último `=`; some na próxima edição. */
    private val equalsError = MutableStateFlow<ExpressionError?>(null)

    /** Nulo até a primeira leitura: a tela fica em `Loading` (R3.3). */
    private val preferences = MutableStateFlow<CalculatorPreferences?>(null)

    /** `2nd` vale para uma tecla científica só (decisão D2). */
    private val isSecondFunctionActive = MutableStateFlow(false)

    val uiState: StateFlow<CalculatorUiState> =
        combine(editorState, livePreview, equalsError, preferences, isSecondFunctionActive, ::toUiState)
            .stateIn(viewModelScope, SharingStarted.Eagerly, CalculatorUiState.Loading)

    private val _uiEffect = Channel<CalculatorUiEffect>(Channel.BUFFERED)
    val uiEffect: Flow<CalculatorUiEffect> = _uiEffect.receiveAsFlow()

    init {
        viewModelScope.launch {
            preferencesRepository.preferences.collect { preferences.value = it }
        }
        // Só a prévia da última expressão (e do modo de ângulo atual) vale; a avaliação anterior é cancelada.
        viewModelScope.launch {
            combine(editorState.map { it.expression }, preferences.filterNotNull().map { it.angleMode }, ::Pair)
                .distinctUntilChanged()
                .collectLatest { (expression, angleMode) ->
                    livePreview.value = PreviewPolicy.livePreview(expression, evaluate(expression, angleMode))
                }
        }
    }

    fun onEvent(event: CalculatorUiEvent) {
        when (event) {
            is InputEvent -> onInputEvent(event)
            is EditEvent -> onEditEvent(event)
            CalculatorUiEvent.EqualsPressed -> onEquals()
            is ScientificEvent -> onScientificEvent(event)
            is NavigationEvent -> onNavigationEvent(event)
        }
    }

    private fun onInputEvent(event: InputEvent) {
        val key = when (event) {
            is InputEvent.DigitPressed -> CalculatorKey.Digit(event.digit)
            InputEvent.DecimalPointPressed -> CalculatorKey.DecimalPoint
            is InputEvent.OperatorPressed -> CalculatorKey.Operator(event.operator)
            InputEvent.ParenthesisPressed -> CalculatorKey.Parenthesis
            InputEvent.PercentPressed -> CalculatorKey.Percent
            InputEvent.ToggleSignPressed -> CalculatorKey.ToggleSign
        }
        updateEditor(editor.press(editorState.value, key))
    }

    private fun onEditEvent(event: EditEvent) {
        val edited = when (event) {
            EditEvent.BackspacePressed -> editor.backspace(editorState.value)
            EditEvent.ClearPressed -> editor.clear()
        }
        updateEditor(edited)
    }

    /** R3: sucesso exibe o resultado; falha (inclusive incompleta) exibe a mensagem; vazio é ignorado. */
    private fun onEquals() {
        val state = editorState.value
        val angleMode = preferences.value?.angleMode ?: return
        if (state.expression.isEmpty() || state.isResultShown) return
        viewModelScope.launch {
            val result = evaluate(state.expression, angleMode)
            // Tecla apertada durante a avaliação: o `=` vale para uma expressão que não está mais no visor.
            if (editorState.value != state || preferences.value?.angleMode != angleMode) return@launch
            when (result) {
                is ExpressionResult.Success -> updateEditor(editor.showResult(state, result.value))
                is ExpressionResult.Failure -> equalsError.value = result.error
            }
        }
    }

    private fun onScientificEvent(event: ScientificEvent) {
        val current = preferences.value ?: return
        when (event) {
            is ScientificEvent.KeyPressed -> {
                val key = ScientificKeyLayout.resolve(event.key, isSecondFunctionActive.value)
                isSecondFunctionActive.value = false
                updateEditor(editor.press(editorState.value, key))
            }

            ScientificEvent.SecondFunctionToggled -> isSecondFunctionActive.value = !isSecondFunctionActive.value

            ScientificEvent.AngleModeToggled -> viewModelScope.launch {
                preferencesRepository.setAngleMode(if (current.angleMode == AngleMode.DEG) AngleMode.RAD else AngleMode.DEG)
            }

            ScientificEvent.ScientificPanelToggled -> viewModelScope.launch {
                preferencesRepository.setScientificPanelVisible(!current.isScientificPanelVisible)
            }
        }
    }

    private fun onNavigationEvent(event: NavigationEvent) {
        val effect = when (event) {
            NavigationEvent.HistoryClicked -> CalculatorUiEffect.NavigateToHistory
            NavigationEvent.GraphClicked -> CalculatorUiEffect.NavigateToGraph
        }
        viewModelScope.launch { _uiEffect.send(effect) }
    }

    private fun updateEditor(state: EditorState) {
        equalsError.value = null
        editorState.value = state
        savedStateHandle[KEY_EXPRESSION] = state.expression
        savedStateHandle[KEY_RESULT_SHOWN] = state.isResultShown
        savedStateHandle[KEY_LAST_RESULT] = state.lastResult?.toString()
    }

    private suspend fun evaluate(expression: String, angleMode: AngleMode): ExpressionResult<BigDecimal> =
        withContext(defaultDispatcher) { engine.evaluate(expression, EvaluationContext(angleMode)) }

    private fun restoreEditorState(): EditorState = EditorState(
        expression = savedStateHandle[KEY_EXPRESSION] ?: "",
        isResultShown = savedStateHandle[KEY_RESULT_SHOWN] ?: false,
        lastResult = savedStateHandle.get<String>(KEY_LAST_RESULT)?.let(::BigDecimal),
    )

    private fun toUiState(
        state: EditorState,
        preview: ResultPreview,
        error: ExpressionError?,
        preferences: CalculatorPreferences?,
        isSecondActive: Boolean,
    ): CalculatorUiState {
        if (preferences == null) return CalculatorUiState.Loading
        val lastResult = state.lastResult
        val shownPreview = when {
            error != null -> ResultPreview.Error(error, isFinal = true)
            state.isResultShown && lastResult != null -> ResultPreview.Value(lastResult)
            else -> preview
        }
        return CalculatorUiState.Ready(
            expression = state.expression,
            preview = shownPreview,
            isResultShown = state.isResultShown,
            angleMode = preferences.angleMode,
            isSecondFunctionActive = isSecondActive,
            isScientificPanelVisible = preferences.isScientificPanelVisible,
        )
    }

    internal companion object {
        const val KEY_EXPRESSION = "calculator.expression"
        const val KEY_RESULT_SHOWN = "calculator.result_shown"
        const val KEY_LAST_RESULT = "calculator.last_result"
    }
}
