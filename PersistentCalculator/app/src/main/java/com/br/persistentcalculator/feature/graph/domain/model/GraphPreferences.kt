package com.br.persistentcalculator.feature.graph.domain.model

import com.br.persistentcalculator.core.expression.model.AngleMode

/** Preferências do gráfico (spec 12, R3.2). [viewport] é `null` até o primeiro gravado: a tela usa o padrão. */
data class GraphPreferences(val viewport: Viewport?, val angleMode: AngleMode, val isAnalysisEnabled: Boolean) {
    companion object {
        val DEFAULT = GraphPreferences(viewport = null, angleMode = AngleMode.RAD, isAnalysisEnabled = false)
    }
}
