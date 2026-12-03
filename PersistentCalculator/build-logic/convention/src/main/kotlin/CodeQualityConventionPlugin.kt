import com.br.persistentcalculator.buildlogic.QualityProperties
import com.br.persistentcalculator.buildlogic.booleanProperty
import com.br.persistentcalculator.buildlogic.libs
import com.br.persistentcalculator.buildlogic.version
import dev.detekt.gradle.Detekt
import dev.detekt.gradle.extensions.DetektExtension
import java.io.File
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.tasks.KotlinCompilationTask
import org.jlleitschuh.gradle.ktlint.KtlintExtension

/**
 * Convention plugin de QUALIDADE DE CÓDIGO (`persistentcalculator.code.quality`).
 *
 * Aplica de forma padronizada a qualquer módulo:
 *  - **detekt** (`dev.detekt`): análise estática (code smells, complexidade, potenciais bugs);
 *  - **ktlint** (`org.jlleitschuh.gradle.ktlint`): estilo e formatação, com as regras de Compose
 *    (`io.nlopez.compose.rules:ktlint`) e `ktlintFormat` para corrigir;
 *  - **avisos do compilador Kotlin como erro**, controlado por `quality.warningsAsErrors`;
 *  - a tarefa agregadora `qualityCheck` (o plugin de Lint acrescenta o `lintDebug` a ela).
 *
 * Tarefas:
 *   ./gradlew qualityCheck   # ktlint + detekt (+ lintDebug em módulos Android)
 *   ./gradlew ktlintFormat   # corrige o estilo
 *   ./gradlew detektBaseline # regrava config/detekt/baseline.xml (só para achados legados)
 *
 * Propriedades: ver [QualityProperties]. Documentação: docs/build-logic.md.
 */
class CodeQualityConventionPlugin : Plugin<Project> {
    override fun apply(target: Project): Unit = with(target) {
        val ignoreFailures = booleanProperty(QualityProperties.IGNORE_FAILURES, default = false)
        val warningsAsErrors = booleanProperty(QualityProperties.WARNINGS_AS_ERRORS, default = false)

        configureDetekt(ignoreFailures)
        configureKtlint(ignoreFailures)

        tasks.withType<KotlinCompilationTask<*>>().configureEach {
            compilerOptions.allWarningsAsErrors.set(warningsAsErrors)
        }

        tasks.register(QualityProperties.QUALITY_CHECK_TASK) {
            group = "verification"
            description = "Roda ktlint e detekt (e, em módulos Android, o Android Lint)."
            dependsOn("ktlintCheck", "detekt")
        }
    }

    private fun Project.configureDetekt(ignoreFailures: Boolean) {
        pluginManager.apply("dev.detekt")
        extensions.configure<DetektExtension> {
            buildUponDefaultConfig.set(true)
            rootProject.file(DETEKT_CONFIG).takeIf(File::exists)?.let { config.setFrom(it) }
            // Destino de `detektBaseline`; a análise só o lê se o arquivo existir.
            baseline.set(rootProject.file(DETEKT_BASELINE))
            // 'src' cobre main, test e androidTest.
            source.setFrom(files("src"))
            this.ignoreFailures.set(ignoreFailures)
            autoCorrect.set(false)
            parallel.set(true)
        }
        tasks.withType<Detekt>().configureEach {
            include("**/*.kt", "**/*.kts")
            exclude("**/build/**", "**/generated/**")
            reports {
                html.required.set(true)
                sarif.required.set(true)
                checkstyle.required.set(true)
                markdown.required.set(false)
            }
        }
    }

    private fun Project.configureKtlint(ignoreFailures: Boolean) {
        pluginManager.apply("org.jlleitschuh.gradle.ktlint")
        val stagedFiles = System.getenv(QualityProperties.KTLINT_STAGED_FILES_ENV)
            ?.let(::File)
            ?.takeIf(File::isFile)
            ?.readLines(Charsets.UTF_8)
            ?.filter(String::isNotBlank)
            ?.map { File(it).canonicalPath }
            ?.toSet()
        extensions.configure<KtlintExtension> {
            version.set(libs.version("ktlint"))
            android.set(true)
            this.ignoreFailures.set(ignoreFailures)
            filter {
                exclude { element -> element.file.path.contains("${File.separator}build${File.separator}") }
                if (stagedFiles != null) {
                    include { element -> element.file.canonicalPath in stagedFiles }
                }
            }
        }
        dependencies.add("ktlintRuleset", libs.findLibrary("compose-rules-ktlint").get())
    }

    private companion object {
        const val DETEKT_CONFIG = "config/detekt/detekt.yml"
        const val DETEKT_BASELINE = "config/detekt/baseline.xml"
    }
}
