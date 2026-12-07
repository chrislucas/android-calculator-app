package com.br.persistentcalculator.feature.graph.domain.repository

import com.br.persistentcalculator.core.expression.model.AngleMode
import com.br.persistentcalculator.feature.graph.domain.model.GraphPreferences
import com.br.persistentcalculator.feature.graph.domain.model.Viewport

/** Fake em memória: [preferences] é o que está "no DataStore"; [savedViewports] guarda cada gravação do viewport. */
class FakeGraphPreferencesRepository(initial: GraphPreferences = GraphPreferences.DEFAULT) : GraphPreferencesRepository {
    var preferences: GraphPreferences = initial
        private set
    val savedViewports = mutableListOf<Viewport>()

    override suspend fun read(): GraphPreferences = preferences

    override suspend fun saveViewport(viewport: Viewport) {
        savedViewports += viewport
        preferences = preferences.copy(viewport = viewport)
    }

    override suspend fun saveAngleMode(angleMode: AngleMode) {
        preferences = preferences.copy(angleMode = angleMode)
    }

    override suspend fun saveAnalysisEnabled(isEnabled: Boolean) {
        preferences = preferences.copy(isAnalysisEnabled = isEnabled)
    }
}
