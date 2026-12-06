package com.br.persistentcalculator.feature.graph.domain.repository

import com.br.persistentcalculator.core.expression.model.AngleMode
import com.br.persistentcalculator.feature.graph.domain.model.GraphPreferences
import com.br.persistentcalculator.feature.graph.domain.model.Viewport

/** Viewport, modo de ângulo e **Analisar** do gráfico (spec 12, R3.2), no DataStore único do app. */
interface GraphPreferencesRepository {
    /** Falha de leitura devolve [GraphPreferences.DEFAULT]: a tela abre como na primeira vez. */
    suspend fun read(): GraphPreferences

    suspend fun saveViewport(viewport: Viewport)

    suspend fun saveAngleMode(angleMode: AngleMode)

    suspend fun saveAnalysisEnabled(isEnabled: Boolean)
}
