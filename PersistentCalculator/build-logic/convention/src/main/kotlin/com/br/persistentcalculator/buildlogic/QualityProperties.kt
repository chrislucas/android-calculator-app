package com.br.persistentcalculator.buildlogic

/**
 * Propriedades Gradle (`gradle.properties` ou `-P<nome>=<valor>`) lidas pelos convention plugins de qualidade.
 */
object QualityProperties {
    /** `true` = ktlint e detekt relatam, mas não reprovam o build. Só para adoção gradual. Padrão: `false`. */
    const val IGNORE_FAILURES = "quality.ignoreFailures"

    /** `true` = qualquer aviso do compilador Kotlin reprova o build (`allWarningsAsErrors`). */
    const val WARNINGS_AS_ERRORS = "quality.warningsAsErrors"

    /** `true` = qualquer aviso do Android Lint reprova o build (`lint.warningsAsErrors`). */
    const val LINT_WARNINGS_AS_ERRORS = "quality.lintWarningsAsErrors"

    /** Cobertura mínima de linhas (0.0 a 1.0) exigida por `jacocoDebugCoverageVerification`. Padrão: `0.0`. */
    const val MIN_LINE_COVERAGE = "quality.minLineCoverage"

    /** Variável de ambiente (usada pelo pre-commit): arquivo com caminhos absolutos que restringem o ktlint. */
    const val KTLINT_STAGED_FILES_ENV = "KTLINT_STAGED_FILES"

    /** Nome da tarefa agregadora de verificação. */
    const val QUALITY_CHECK_TASK = "qualityCheck"
}
