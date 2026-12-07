import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.dsl.LibraryExtension
import com.android.build.api.dsl.Lint
import com.br.persistentcalculator.buildlogic.QualityProperties
import com.br.persistentcalculator.buildlogic.booleanProperty
import java.io.File
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

/**
 * Convention plugin do ANDROID LINT (`persistentcalculator.android.lint`).
 *
 * Configura o bloco `lint` de módulos `com.android.application` e `com.android.library`:
 * reprova em erro, verifica dependências, gera HTML/XML/SARIF, lê `config/lint/lint.xml` e
 * desliga as regras que dependem da data/rede (versões novas chegam pelo Dependabot).
 * `warningsAsErrors` é controlado por `quality.lintWarningsAsErrors`.
 * Liga `lintDebug` à tarefa `qualityCheck` quando o plugin de qualidade estiver aplicado.
 */
class AndroidLintConventionPlugin : Plugin<Project> {
    override fun apply(target: Project): Unit = with(target) {
        val lintWarningsAsErrors = booleanProperty(QualityProperties.LINT_WARNINGS_AS_ERRORS, default = false)
        val lintConfigFile = rootProject.file(LINT_CONFIG).takeIf(File::exists)
        val configureLint: Lint.() -> Unit = {
            abortOnError = true
            checkDependencies = true
            warningsAsErrors = lintWarningsAsErrors
            htmlReport = true
            xmlReport = true
            sarifReport = true
            lintConfigFile?.let { lintConfig = it }
            disable += DATE_DEPENDENT_CHECKS
        }

        pluginManager.withPlugin("com.android.application") {
            extensions.configure<ApplicationExtension> { lint(configureLint) }
        }
        pluginManager.withPlugin("com.android.library") {
            extensions.configure<LibraryExtension> { lint(configureLint) }
        }
        // Não depende da ordem de aplicação dos plugins.
        tasks.matching { it.name == QualityProperties.QUALITY_CHECK_TASK }.configureEach {
            dependsOn("lintDebug")
        }
    }

    private companion object {
        const val LINT_CONFIG = "config/lint/lint.xml"

        /**
         * O resultado destas regras muda com a data e a rede, não com o código. `OldTargetApi` entra aqui
         * porque dispara sempre que sai um SDK novo: subir o `targetSdk` é decisão explícita (mudanças
         * de comportamento), não algo que deva quebrar o build.
         */
        val DATE_DEPENDENT_CHECKS = setOf(
            "NewerVersionAvailable",
            "GradleDependency",
            "AndroidGradlePluginVersion",
            "OldTargetApi",
        )
    }
}
