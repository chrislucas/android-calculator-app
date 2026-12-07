package com.br.persistentcalculator.feature.graph.presentation.viewmodel

import android.util.Log
import com.br.persistentcalculator.core.expression.model.AngleMode
import com.br.persistentcalculator.feature.graph.domain.model.GraphPreferences
import com.br.persistentcalculator.feature.graph.domain.model.StoredGraphFunction
import com.br.persistentcalculator.feature.graph.domain.model.Viewport
import com.br.persistentcalculator.feature.graph.domain.repository.GraphFunctionRepository
import com.br.persistentcalculator.feature.graph.domain.repository.GraphPreferencesRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map

/** O que foi gravado: funções do `graph.db` e preferências do DataStore. */
internal data class StoredGraph(val functions: List<StoredGraphFunction>, val preferences: GraphPreferences)

/**
 * Gravação e leitura do gráfico entre aberturas do app (spec 12, R3), dona do [GraphViewModel]. Usa os repositórios
 * direto (sem UseCase). Falha de leitura abre a tela vazia; falha de gravação fica no log e a tela segue.
 *
 * Funções e viewport são gravados [SAVE_DELAY_MILLIS] depois da última mudança (`collectLatest` com espera: digitar ou
 * arrastar não grava a cada tecla ou quadro). O primeiro valor não é gravado: é o que acabou de ser lido. Uma lista só com
 * campos vazios é gravada vazia: é a tela nova, e **Limpar gráficos** não volta a gravar a função vazia que deixa.
 */
internal class GraphStorage(
    private val functionRepository: GraphFunctionRepository,
    private val preferencesRepository: GraphPreferencesRepository,
) {
    suspend fun load(): StoredGraph = StoredGraph(
        functions = attempt("ler as funções") { functionRepository.getAll() }.orEmpty(),
        preferences = preferencesRepository.read(),
    )

    suspend fun saveFunctions(entries: Flow<List<FunctionEntry>>) {
        entries.map { list ->
            if (list.all {
                    it.text.isBlank()
                }
            ) {
                emptyList()
            } else {
                list.map { StoredGraphFunction(it.id, it.text, it.colorIndex, it.isVisible) }
            }
        }
            .distinctUntilChanged()
            .drop(1)
            .collectLatest { functions ->
                delay(SAVE_DELAY_MILLIS)
                attempt("gravar as funções") { functionRepository.replaceAll(functions) }
            }
    }

    suspend fun saveViewports(viewports: Flow<Viewport>) {
        viewports.distinctUntilChanged().drop(1).collectLatest { viewport ->
            delay(SAVE_DELAY_MILLIS)
            attempt("gravar o viewport") { preferencesRepository.saveViewport(viewport) }
        }
    }

    suspend fun saveAngleMode(angleMode: AngleMode) {
        attempt("gravar o modo de ângulo") { preferencesRepository.saveAngleMode(angleMode) }
    }

    suspend fun saveAnalysisEnabled(isEnabled: Boolean) {
        attempt("gravar Analisar") { preferencesRepository.saveAnalysisEnabled(isEnabled) }
    }

    suspend fun clearFunctions() {
        attempt("apagar as funções") { functionRepository.clear() }
    }

    private suspend fun <T> attempt(action: String, block: suspend () -> T): T? = runCatching { block() }
        .onFailure { Log.w(TAG, "Falha ao $action do gráfico", it) }
        .getOrNull()

    companion object {
        const val SAVE_DELAY_MILLIS = 500L
        private const val TAG = "GraphStorage"
    }
}
