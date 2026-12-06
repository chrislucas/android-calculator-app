package com.br.persistentcalculator.feature.graph.di

import com.br.persistentcalculator.feature.graph.domain.parser.FunctionDefinitionParser
import com.br.persistentcalculator.feature.graph.domain.sampling.DiscontinuityDetector
import com.br.persistentcalculator.feature.graph.domain.sampling.FunctionSampler
import org.koin.dsl.module

/** Gráficos: leitura das funções e amostragem (domínio puro da spec 10). Registrado em `app.AppModules`. */
val graphModule = module {
    factory { FunctionDefinitionParser(engine = get()) }
    factory { DiscontinuityDetector() }
    factory { FunctionSampler(discontinuityDetector = get()) }
}
