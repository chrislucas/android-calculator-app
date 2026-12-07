package com.br.persistentcalculator.feature.calculator.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.navigation.toRoute
import com.br.persistentcalculator.core.navigation.CalculatorRoute
import com.br.persistentcalculator.core.operation.domain.repository.OperationRepository
import com.br.persistentcalculator.feature.calculator.domain.editor.ContinuationStateFactory
import com.br.persistentcalculator.feature.calculator.domain.editor.EditorState
import com.br.persistentcalculator.feature.calculator.presentation.state.ContinuationUi
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/**
 * Continuação da calculadora a partir de uma operação salva (spec 08), fora do `CalculatorViewModel` para ele ficar no
 * limite do detekt.
 * - Lê `CalculatorRoute(continueFromOperationId, continueMode)` do [savedStateHandle] e aplica **uma vez**: a marca
 *   [KEY_CONSUMED] fica no próprio `SavedStateHandle`, então rotação e recriação depois da morte do processo não
 *   recarregam por cima da edição (R1.3).
 * - [isLoading] segura a tela em `Loading` até a operação ser lida.
 * - [parent] observa a operação de onde a conta atual continua, para o aviso do visor (R1.6).
 */
internal class CalculatorContinuation(
    private val savedStateHandle: SavedStateHandle,
    private val operationRepository: OperationRepository,
    parentOperationId: Flow<String?>,
) {
    private val request: CalculatorRoute? = savedStateHandle.toRoute<CalculatorRoute>()
        .takeIf { it.continueFromOperationId != null && savedStateHandle.get<Boolean>(KEY_CONSUMED) != true }

    private val mutableIsLoading = MutableStateFlow(request != null)
    val isLoading: StateFlow<Boolean> = mutableIsLoading.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class) // flatMapLatest: troca de pai cancela a observação anterior
    val parent: Flow<ContinuationUi?> = parentOperationId.distinctUntilChanged().flatMapLatest { id ->
        if (id == null) {
            flowOf(null)
        } else {
            operationRepository.observeById(id).map { operation -> operation?.let { ContinuationUi(it.expression, it.result) } }
        }
    }

    /**
     * Sem pedido pendente, não faz nada. Com pedido, busca a operação e chama [onLoaded] com o estado inicial do editor
     * (ou [onNotFound] se ela foi apagada, ou se a leitura falhou) **antes** de sair do `Loading`, para a tela não piscar.
     */
    suspend fun consume(onLoaded: (EditorState) -> Unit, onNotFound: () -> Unit) {
        val route = request ?: return
        val operationId = checkNotNull(route.continueFromOperationId)
        val operation = runCatching { operationRepository.getById(operationId) }.getOrNull()
        if (operation != null) onLoaded(ContinuationStateFactory.create(operation, route.continueMode)) else onNotFound()
        savedStateHandle[KEY_CONSUMED] = true
        mutableIsLoading.value = false
    }

    companion object {
        const val KEY_CONSUMED = "calculator.continuation_consumed"
    }
}
