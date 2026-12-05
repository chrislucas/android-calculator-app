package com.br.persistentcalculator.feature.calculator.presentation.viewmodel

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.br.persistentcalculator.R
import com.br.persistentcalculator.core.expression.ExpressionEngine
import com.br.persistentcalculator.core.expression.model.AngleMode
import com.br.persistentcalculator.core.expression.model.EvaluationContext
import com.br.persistentcalculator.core.expression.model.ExpressionError
import com.br.persistentcalculator.core.expression.model.ExpressionResult
import com.br.persistentcalculator.core.expression.model.flatMap
import com.br.persistentcalculator.core.expression.model.map
import com.br.persistentcalculator.core.operation.domain.model.NewOperation
import com.br.persistentcalculator.core.operation.domain.repository.OperationRepository
import com.br.persistentcalculator.core.operation.domain.session.SessionOperationLog
import com.br.persistentcalculator.feature.calculator.domain.editor.CalculatorKey
import com.br.persistentcalculator.feature.calculator.domain.editor.EditorState
import com.br.persistentcalculator.feature.calculator.domain.editor.ExpressionEditor
import com.br.persistentcalculator.feature.calculator.domain.editor.ScientificKeyLayout
import com.br.persistentcalculator.feature.calculator.domain.editor.TapeInsertion
import com.br.persistentcalculator.feature.calculator.domain.model.CalculatorPreferences
import com.br.persistentcalculator.feature.calculator.domain.repository.CalculatorPreferencesRepository
import com.br.persistentcalculator.feature.calculator.presentation.effect.CalculatorUiEffect
import com.br.persistentcalculator.feature.calculator.presentation.event.CalculatorUiEvent
import com.br.persistentcalculator.feature.calculator.presentation.event.CalculatorUiEvent.EditEvent
import com.br.persistentcalculator.feature.calculator.presentation.event.CalculatorUiEvent.InputEvent
import com.br.persistentcalculator.feature.calculator.presentation.event.CalculatorUiEvent.NavigationEvent
import com.br.persistentcalculator.feature.calculator.presentation.event.CalculatorUiEvent.ScientificEvent
import com.br.persistentcalculator.feature.calculator.presentation.event.CalculatorUiEvent.TapeEvent
import com.br.persistentcalculator.feature.calculator.presentation.state.CalculatorUiState
import com.br.persistentcalculator.feature.calculator.presentation.state.ContinuationUi
import com.br.persistentcalculator.feature.calculator.presentation.state.PreviewPolicy
import com.br.persistentcalculator.feature.calculator.presentation.state.ResultPreview
import com.br.persistentcalculator.feature.calculator.presentation.state.TapeEntryUi
import com.br.persistentcalculator.feature.calculator.presentation.viewmodel.CalculatorEditorSession.UndoRedo
import java.math.BigDecimal
import kotlin.coroutines.cancellation.CancellationException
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
 * Calculadora (specs 03 a 06): tecla → [ExpressionEditor] → [ExpressionEngine] no dispatcher `DEFAULT` → visor.
 * A expressão, o "resultado exibido" e os ids da cadeia ficam no [SavedStateHandle] (sobrevivem à morte do processo); modo
 * de ângulo e painel científico vêm do [CalculatorPreferencesRepository]; cada `=` bem-sucedido é gravado no
 * [OperationRepository], que também o põe na fita da sessão, observada no [SessionOperationLog]. Repositórios e fita são
 * usados direto (sem UseCase: só delegação). O estado do editor, o desfazer/refazer (Memento) e a gravação no
 * [SavedStateHandle] ficam na [CalculatorEditorSession].
 */
class CalculatorViewModel(
    savedStateHandle: SavedStateHandle,
    private val engine: ExpressionEngine,
    private val editor: ExpressionEditor,
    private val preferencesRepository: CalculatorPreferencesRepository,
    private val operationRepository: OperationRepository,
    private val sessionLog: SessionOperationLog,
    private val defaultDispatcher: CoroutineDispatcher,
) : ViewModel() {
    private val session = CalculatorEditorSession(savedStateHandle)
    private val continuation = CalculatorContinuation(savedStateHandle, operationRepository, session.state.map { it.parentOperationId })
    private val livePreview = MutableStateFlow<ResultPreview>(ResultPreview.None)
    private val highlight = GroupingHighlight(viewModelScope, defaultDispatcher)

    /** Erro do último `=`; some na próxima edição. */
    private val equalsError = MutableStateFlow<ExpressionError?>(null)

    /** Nulo até a primeira leitura: a tela fica em `Loading` (R3.3). */
    private val preferences = MutableStateFlow<CalculatorPreferences?>(null)

    /** `2nd` vale para uma tecla científica só (decisão D2). */
    private val isSecondFunctionActive = MutableStateFlow(false)

    private val tape: Flow<List<TapeEntryUi>> =
        sessionLog.observe().map { operations -> operations.map { TapeEntryUi(it.timestamp, it.expression, it.result) } }

    val uiState: StateFlow<CalculatorUiState> =
        combine(
            combine(session.state, livePreview, equalsError, session.undoRedo, highlight.current, ::EditorView),
            combine(preferences, isSecondFunctionActive, tape, continuation.isLoading, continuation.parent, ::Surroundings),
            ::toUiState,
        ).stateIn(viewModelScope, SharingStarted.Eagerly, CalculatorUiState.Loading)

    private val _uiEffect = Channel<CalculatorUiEffect>(Channel.BUFFERED)
    val uiEffect: Flow<CalculatorUiEffect> = _uiEffect.receiveAsFlow()

    init {
        // Spec 08: abrir continuando de uma operação (uma vez por entrada de navegação).
        viewModelScope.launch {
            continuation.consume(
                onLoaded = ::edit,
                onNotFound = { _uiEffect.trySend(CalculatorUiEffect.ShowMessage(R.string.operation_not_found)) },
            )
        }
        viewModelScope.launch {
            preferencesRepository.preferences.collect { preferences.value = it }
        }
        // Só a prévia da última expressão (e do modo de ângulo atual) vale; a avaliação anterior é cancelada.
        viewModelScope.launch {
            combine(session.state.map { it.expression }, preferences.filterNotNull().map { it.angleMode }, ::Pair)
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
            is TapeEvent -> onTapeEvent(event)
            is NavigationEvent -> onNavigationEvent(event)
        }
    }

    private fun onInputEvent(event: InputEvent) {
        val key = when (event) {
            is InputEvent.DigitPressed -> CalculatorKey.Digit(event.digit)
            InputEvent.DecimalPointPressed -> CalculatorKey.DecimalPoint
            is InputEvent.OperatorPressed -> CalculatorKey.Operator(event.operator)
            InputEvent.ParenthesisPressed -> CalculatorKey.Parenthesis
            is InputEvent.OpenGroupPressed -> CalculatorKey.OpenGroup(event.kind)
            InputEvent.PercentPressed -> CalculatorKey.Percent
            InputEvent.ToggleSignPressed -> CalculatorKey.ToggleSign
        }
        edit(editor.press(session.current, key))
    }

    /** Desfazer/refazer (R3.2, R3.3) restauram sem criar passo; depois do `=`, voltam à expressão sem apagar a operação. */
    private fun onEditEvent(event: EditEvent) {
        when (event) {
            EditEvent.BackspacePressed -> edit(editor.backspace(session.current))
            EditEvent.ClearPressed -> edit(editor.clear())
            EditEvent.DiscardContinuationPressed -> edit(session.current.copy(parentOperationId = null))
            EditEvent.HistoryEditEvent.UndoPressed -> if (session.undo()) equalsError.value = null
            EditEvent.HistoryEditEvent.RedoPressed -> if (session.redo()) equalsError.value = null
        }
    }

    /** R2.2: insere o resultado completo da linha tocada (a fita guarda a `Operation`, não o texto exibido). */
    private fun onTapeEvent(event: TapeEvent) {
        when (event) {
            is TapeEvent.EntryClicked -> sessionLog.get(event.timestamp)?.let { operation ->
                edit(TapeInsertion.insert(session.current, operation.result))
            }
        }
    }

    /**
     * `=` (specs 03 e 05): sucesso grava a operação e exibe o resultado; falha (inclusive incompleta) exibe a mensagem e não
     * grava; vazio ou resultado já exibido (`=` repetido) é ignorado. Os fechamentos fantasmas entram na expressão avaliada,
     * gravada e exibida (spec 09, R2.3); na falha, continuam fantasmas.
     */
    private fun onEquals() {
        val state = session.current
        val angleMode = preferences.value?.angleMode ?: return
        if (state.expression.isEmpty() || state.isResultShown) return
        viewModelScope.launch {
            // Compila uma vez: a RPN vai para a operação gravada e a mesma árvore é avaliada.
            val (expression, evaluation) = withContext(defaultDispatcher) {
                val completed = state.expression + engine.ghostClosings(state.expression)
                completed to engine.compile(completed).flatMap { compiled ->
                    compiled.evaluate(EvaluationContext(angleMode)).map { value -> compiled to value }
                }
            }
            // Tecla apertada durante a avaliação: o `=` vale para uma expressão que não está mais no visor.
            if (session.current != state || preferences.value?.angleMode != angleMode) return@launch
            when (evaluation) {
                is ExpressionResult.Success -> {
                    val (compiled, value) = evaluation.value
                    val operationId =
                        record(NewOperation(expression, compiled.postfixNotation, value, angleMode, state.parentOperationId))
                    if (session.current == state) edit(editor.showResult(state.copy(expression = expression), value, operationId))
                }

                is ExpressionResult.Failure -> equalsError.value = evaluation.error
            }
        }
    }

    /**
     * Grava e devolve o id. Qualquer falha do banco (disco cheio, I/O, restrição) vira Snackbar e o resultado continua na
     * tela, sem id (R4.5); cancelamento segue adiante.
     */
    private suspend fun record(newOperation: NewOperation): String? = runCatching { operationRepository.record(newOperation).id }
        .getOrElse { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Falha ao gravar a operação", error)
            _uiEffect.send(CalculatorUiEffect.ShowMessage(R.string.operation_save_error))
            null
        }

    private fun onScientificEvent(event: ScientificEvent) {
        val current = preferences.value ?: return
        when (event) {
            is ScientificEvent.KeyPressed -> {
                val key = ScientificKeyLayout.resolve(event.key, isSecondFunctionActive.value)
                isSecondFunctionActive.value = false
                edit(editor.press(session.current, key))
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

    /** Mudança do editor feita pelo usuário (R3.1): vira um passo de desfazer e apaga o erro do último `=`. */
    private fun edit(edited: EditorState) {
        equalsError.value = null
        highlight.onEdited(before = session.current.expression, after = edited.expression)
        session.apply(edited)
    }

    /** Prévia com os fechamentos fantasmas acrescentados (spec 09, R2.2): `2×(3+4` já mostra `14`. */
    private suspend fun evaluate(expression: String, angleMode: AngleMode): ExpressionResult<BigDecimal> = withContext(defaultDispatcher) {
        engine.evaluate(expression + engine.ghostClosings(expression), EvaluationContext(angleMode))
    }

    private fun toUiState(view: EditorView, surroundings: Surroundings): CalculatorUiState {
        val (preferences, isSecondActive, tape, isLoadingContinuation, parent) = surroundings
        if (preferences == null || isLoadingContinuation) return CalculatorUiState.Loading
        val (state, preview, error, undoRedo, highlighted) = view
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
            canUndo = undoRedo.canUndo,
            canRedo = undoRedo.canRedo,
            tape = tape,
            continuation = parent.takeIf { state.parentOperationId != null },
            ghostClosings = engine.ghostClosings(state.expression),
            highlightedGroupingRange = highlighted?.takeIf { it.expression == state.expression }?.range,
        )
    }

    /** O que vem do editor, junto, para o `combine` final caber em cinco fluxos. */
    private data class EditorView(
        val state: EditorState,
        val preview: ResultPreview,
        val error: ExpressionError?,
        val undoRedo: UndoRedo,
        val highlight: GroupingHighlight.Highlight?,
    )

    /** O resto da tela: preferências, `2nd`, fita e a continuação (spec 08). */
    private data class Surroundings(
        val preferences: CalculatorPreferences?,
        val isSecondActive: Boolean,
        val tape: List<TapeEntryUi>,
        val isLoadingContinuation: Boolean,
        val parent: ContinuationUi?,
    )

    private companion object {
        const val TAG = "CalculatorViewModel"
    }
}
