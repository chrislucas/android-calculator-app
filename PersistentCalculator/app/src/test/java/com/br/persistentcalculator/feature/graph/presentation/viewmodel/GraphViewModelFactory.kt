package com.br.persistentcalculator.feature.graph.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import com.br.persistentcalculator.core.expression.ExpressionEngine
import com.br.persistentcalculator.core.testing.FakeIdProvider
import com.br.persistentcalculator.feature.graph.domain.analysis.ExtremaFinder
import com.br.persistentcalculator.feature.graph.domain.analysis.FunctionAnalyzer
import com.br.persistentcalculator.feature.graph.domain.analysis.IntersectionFinder
import com.br.persistentcalculator.feature.graph.domain.analysis.RootFinder
import com.br.persistentcalculator.feature.graph.domain.analysis.ValueTableBuilder
import com.br.persistentcalculator.feature.graph.domain.parser.FunctionDefinitionParser
import com.br.persistentcalculator.feature.graph.domain.repository.FakeGraphFunctionRepository
import com.br.persistentcalculator.feature.graph.domain.repository.FakeGraphPreferencesRepository
import com.br.persistentcalculator.feature.graph.domain.repository.GraphFunctionRepository
import com.br.persistentcalculator.feature.graph.domain.repository.GraphPreferencesRepository
import com.br.persistentcalculator.feature.graph.domain.sampling.DiscontinuityDetector
import com.br.persistentcalculator.feature.graph.domain.sampling.FunctionSampler
import kotlinx.coroutines.CoroutineDispatcher

/** Analisador com os buscadores reais da spec 10. */
internal fun functionAnalyzer() = FunctionAnalyzer(RootFinder(), ExtremaFinder(), IntersectionFinder(RootFinder()))

/** [GraphViewModel] dos testes: domínio real, repositórios fake (vazios por padrão) e tudo no [mainDispatcher]. */
internal fun graphViewModel(
    mainDispatcher: CoroutineDispatcher,
    savedStateHandle: SavedStateHandle = SavedStateHandle(),
    sampler: FunctionSampler = FunctionSampler(DiscontinuityDetector()),
    analyzer: FunctionAnalyzer = functionAnalyzer(),
    functionRepository: GraphFunctionRepository = FakeGraphFunctionRepository(),
    preferencesRepository: GraphPreferencesRepository = FakeGraphPreferencesRepository(),
    defaultDispatcher: CoroutineDispatcher = mainDispatcher,
) = GraphViewModel(
    savedStateHandle = savedStateHandle,
    parser = FunctionDefinitionParser(ExpressionEngine()),
    sampler = sampler,
    analyzer = analyzer,
    tableBuilder = ValueTableBuilder(),
    functionRepository = functionRepository,
    preferencesRepository = preferencesRepository,
    idProvider = FakeIdProvider(),
    defaultDispatcher = defaultDispatcher,
    mainDispatcher = mainDispatcher,
)
