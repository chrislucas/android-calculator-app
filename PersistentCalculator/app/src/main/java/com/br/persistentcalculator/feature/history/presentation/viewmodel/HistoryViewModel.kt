package com.br.persistentcalculator.feature.history.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.br.persistentcalculator.R
import com.br.persistentcalculator.core.operation.domain.model.Operation
import com.br.persistentcalculator.core.operation.domain.model.OperationWithChildCount
import com.br.persistentcalculator.core.operation.domain.repository.OperationRepository
import com.br.persistentcalculator.feature.history.presentation.effect.HistoryUiEffect
import com.br.persistentcalculator.feature.history.presentation.event.HistoryUiEvent
import com.br.persistentcalculator.feature.history.presentation.event.HistoryUiEvent.DeleteEvent
import com.br.persistentcalculator.feature.history.presentation.event.HistoryUiEvent.NavigationEvent
import com.br.persistentcalculator.feature.history.presentation.mapper.HistorySectionMapper
import com.br.persistentcalculator.feature.history.presentation.state.HistoryUiState
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Histórico de operações (spec 07). Usa o [OperationRepository] direto, sem UseCase.
 *
 * Exclusão com desfazer (R3.1): o id vai para [pendingDeletionIds] e some da lista na hora; o banco só é tocado quando o
 * Snackbar some sem desfazer. Pendentes que sobrarem ao sair da tela são confirmados em [applicationScope] no [onCleared],
 * que sobrevive ao `viewModelScope`.
 */
class HistoryViewModel(
    private val operationRepository: OperationRepository,
    private val sectionMapper: HistorySectionMapper,
    private val applicationScope: CoroutineScope,
    defaultDispatcher: CoroutineDispatcher,
) : ViewModel() {
    /** `null` até a primeira leitura do banco. Cada operação vem com o número de filhas (consulta agregada, spec 08). */
    private val operations: StateFlow<List<OperationWithChildCount>?> =
        operationRepository.observeAllWithChildCount().stateIn(viewModelScope, SharingStarted.Eagerly, null)
    private val pendingDeletionIds = MutableStateFlow<Set<String>>(emptySet())

    /** Já apagados no banco: seguem escondidos até o Room emitir a lista nova, para o item não piscar de volta. */
    private val deletedIds = MutableStateFlow<Set<String>>(emptySet())
    private val selectedId = MutableStateFlow<String?>(null)

    val uiState: StateFlow<HistoryUiState> =
        combine(operations, pendingDeletionIds, deletedIds, selectedId, ::toUiState)
            .flowOn(defaultDispatcher)
            .stateIn(viewModelScope, SharingStarted.Eagerly, HistoryUiState.Loading)

    private val _uiEffect = Channel<HistoryUiEffect>(Channel.BUFFERED)
    val uiEffect: Flow<HistoryUiEffect> = _uiEffect.receiveAsFlow()

    fun onEvent(event: HistoryUiEvent) {
        when (event) {
            is HistoryUiEvent.ItemClicked -> selectedId.value = event.operationId

            HistoryUiEvent.DetailDismissed -> selectedId.value = null

            is HistoryUiEvent.CopyResultClicked -> visibleOperation(event.operationId)?.let { operation ->
                _uiEffect.trySend(HistoryUiEffect.CopyToClipboard(operation.result.stripTrailingZeros().toPlainString()))
            }

            HistoryUiEvent.BackPressed -> _uiEffect.trySend(HistoryUiEffect.NavigateBack)

            is NavigationEvent -> onNavigationEvent(event)

            is DeleteEvent -> onDeleteEvent(event)
        }
    }

    private fun onDeleteEvent(event: DeleteEvent) {
        when (event) {
            is DeleteEvent.DeleteRequested -> requestDeletion(event.operationId)
            is DeleteEvent.UndoDeleteClicked -> pendingDeletionIds.update { it - event.operationId }
            is DeleteEvent.DeleteSnackbarDismissed -> confirmDeletion(event.operationId)
            DeleteEvent.ClearAllConfirmed -> clearAll()
        }
    }

    private fun onNavigationEvent(event: NavigationEvent) {
        when (event) {
            is NavigationEvent.ContinueClicked -> visibleOperation(event.operationId)?.let { operation ->
                _uiEffect.trySend(HistoryUiEffect.NavigateToCalculator(operation.id, event.mode))
            }

            is NavigationEvent.ViewLineageClicked -> visibleOperation(event.operationId)?.let { operation ->
                _uiEffect.trySend(HistoryUiEffect.NavigateToLineage(operation.id))
            }
        }
    }

    private fun requestDeletion(operationId: String) {
        if (visibleOperation(operationId) == null) return
        pendingDeletionIds.update { it + operationId }
        selectedId.update { if (it == operationId) null else it }
        _uiEffect.trySend(HistoryUiEffect.ShowUndoDelete(operationId))
    }

    /** Apaga no banco; o id passa de pendente a apagado. Se o banco falhar, o item reaparece com aviso. */
    private fun confirmDeletion(operationId: String) {
        if (operationId !in pendingDeletionIds.value) return
        viewModelScope.launch {
            val failure = runCatching { operationRepository.delete(operationId) }.exceptionOrNull()
            if (failure == null) deletedIds.update { it + operationId }
            pendingDeletionIds.update { it - operationId }
            if (failure != null) _uiEffect.send(HistoryUiEffect.ShowMessage(R.string.history_delete_error))
        }
    }

    /** R3.3: banco e fita pelo repositório. Falha mantém a lista (inclusive os pendentes) e avisa. */
    private fun clearAll() {
        viewModelScope.launch {
            runCatching { operationRepository.deleteAll() }
                .onSuccess {
                    pendingDeletionIds.value = emptySet()
                    selectedId.value = null
                }
                .onFailure { _uiEffect.send(HistoryUiEffect.ShowMessage(R.string.history_clear_error)) }
        }
    }

    private fun visibleOperation(operationId: String): Operation? = operations.value
        ?.firstOrNull { it.operation.id == operationId && operationId !in pendingDeletionIds.value && operationId !in deletedIds.value }
        ?.operation

    private fun toUiState(
        operations: List<OperationWithChildCount>?,
        pending: Set<String>,
        deleted: Set<String>,
        selectedId: String?,
    ): HistoryUiState {
        val visible = operations?.let { withoutHidden(it, hidden = pending + deleted) }
        return when {
            visible == null -> HistoryUiState.Loading

            visible.isEmpty() -> HistoryUiState.Empty

            else -> HistoryUiState.Content(
                sections = sectionMapper.toSections(visible),
                selectedDetail = selectedId?.let { id -> visible.firstOrNull { it.operation.id == id } }
                    ?.let { sectionMapper.toDetail(it.operation) },
            )
        }
    }

    /** Tira as escondidas (excluídas, com ou sem desfazer pendente) e desconta-as da contagem de filhas do pai. */
    private fun withoutHidden(operations: List<OperationWithChildCount>, hidden: Set<String>): List<OperationWithChildCount> {
        if (hidden.isEmpty()) return operations
        val hiddenChildrenByParent = operations
            .filter { it.operation.id in hidden }
            .mapNotNull { it.operation.parentId }
            .groupingBy { it }
            .eachCount()
        return operations
            .filterNot { it.operation.id in hidden }
            .map { counted -> counted.copy(childCount = counted.childCount - (hiddenChildrenByParent[counted.operation.id] ?: 0)) }
    }

    /** Pendentes ao sair da tela (voltar com o Snackbar aberto) não se perdem: são apagados no escopo do processo. */
    override fun onCleared() {
        val pending = pendingDeletionIds.value
        if (pending.isEmpty()) return
        applicationScope.launch {
            // Uma falha não impede as outras. A tela já fechou, então não há onde avisar: o item continua no banco e volta
            // na próxima visita.
            pending.forEach { id -> runCatching { operationRepository.delete(id) }.getOrDefault(Unit) }
        }
    }
}
