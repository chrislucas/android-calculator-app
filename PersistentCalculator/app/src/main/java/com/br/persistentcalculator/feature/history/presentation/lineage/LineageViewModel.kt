package com.br.persistentcalculator.feature.history.presentation.lineage

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.br.persistentcalculator.core.navigation.OperationLineageRoute
import com.br.persistentcalculator.core.operation.domain.model.Operation
import com.br.persistentcalculator.core.operation.domain.model.OperationLineage
import com.br.persistentcalculator.core.operation.domain.repository.OperationRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn

/**
 * Cadeia de uma operação (spec 08, R2), com o [OperationRepository] direto (sem UseCase).
 *
 * Observa a operação: a cada emissão (o Room reemite a cada mudança na tabela, então filhas novas também chegam) relê a
 * cadeia com `getLineage`; operação apagada vira [LineageUiState.NotFound] (R2.4).
 */
class LineageViewModel(
    savedStateHandle: SavedStateHandle,
    private val operationRepository: OperationRepository,
    defaultDispatcher: CoroutineDispatcher,
) : ViewModel() {
    private val operationId: String = savedStateHandle.toRoute<OperationLineageRoute>().operationId

    @OptIn(ExperimentalCoroutinesApi::class) // mapLatest: leitura antiga é cancelada se a operação mudar de novo
    val uiState: StateFlow<LineageUiState> = operationRepository.observeById(operationId)
        .mapLatest { operation -> if (operation == null) LineageUiState.NotFound else load() }
        .flowOn(defaultDispatcher)
        .stateIn(viewModelScope, SharingStarted.Eagerly, LineageUiState.Loading)

    private val _uiEffect = Channel<LineageUiEffect>(Channel.BUFFERED)
    val uiEffect: Flow<LineageUiEffect> = _uiEffect.receiveAsFlow()

    fun onEvent(event: LineageUiEvent) {
        val lineage = (uiState.value as? LineageUiState.Content)?.lineage
        when (event) {
            is LineageUiEvent.OperationClicked -> if (event.operationId != operationId) {
                _uiEffect.trySend(LineageUiEffect.NavigateToLineage(event.operationId))
            }

            LineageUiEvent.PreviousBranchClicked -> lineage?.branch?.previousId?.let { _uiEffect.trySend(LineageUiEffect.SwitchBranch(it)) }

            LineageUiEvent.NextBranchClicked -> lineage?.branch?.nextId?.let { _uiEffect.trySend(LineageUiEffect.SwitchBranch(it)) }

            is LineageUiEvent.ContinueClicked -> lineage?.let {
                _uiEffect.trySend(LineageUiEffect.NavigateToCalculator(operationId, event.mode))
            }

            LineageUiEvent.BackClicked -> _uiEffect.trySend(LineageUiEffect.NavigateBack)
        }
    }

    /** Falha de leitura conta como não encontrada: a tela oferece voltar em vez de travar em `Loading`. */
    private suspend fun load(): LineageUiState = runCatching { operationRepository.getLineage(operationId) }.getOrNull()
        ?.let { LineageUiState.Content(it.toUi()) }
        ?: LineageUiState.NotFound
}

internal fun OperationLineage.toUi(): OperationLineageUi = OperationLineageUi(
    ancestors = ancestors.map(Operation::toNode),
    current = current.toNode(),
    children = children.map(Operation::toNode),
    branch = siblings.takeIf { it.size > 1 }?.let { all ->
        BranchUi(
            position = siblingIndex + 1,
            total = all.size,
            previousId = all.getOrNull(siblingIndex - 1)?.id,
            nextId = all.getOrNull(siblingIndex + 1)?.id,
        )
    },
)

private fun Operation.toNode() = LineageNodeUi(id = id, expression = expression, result = result)
