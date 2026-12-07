package com.br.persistentcalculator.buildlogic

import org.gradle.api.provider.MapProperty

/**
 * Extensão `coverageRules { … }` do `persistentcalculator.android.coverage`: regras extras do
 * `jacocoDebugCoverageVerification`, além do mínimo global `quality.minLineCoverage`.
 */
abstract class CoverageExtension {
    /**
     * Cobertura mínima de linhas (0.0 a 1.0) por pacote. A chave é um padrão JaCoCo de nome de pacote
     * (`com.br.persistentcalculator.core.expression*` cobre o pacote e os subpacotes); cada pacote que casar
     * precisa atingir o mínimo sozinho.
     */
    abstract val packageLineCoverage: MapProperty<String, Double>
}
