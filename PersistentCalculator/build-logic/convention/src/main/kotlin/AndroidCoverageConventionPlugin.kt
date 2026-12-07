import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.dsl.CommonExtension
import com.android.build.api.dsl.LibraryExtension
import com.br.persistentcalculator.buildlogic.CoverageExtension
import com.br.persistentcalculator.buildlogic.QualityProperties
import com.br.persistentcalculator.buildlogic.doubleProperty
import com.br.persistentcalculator.buildlogic.libs
import com.br.persistentcalculator.buildlogic.version
import java.math.BigDecimal
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.create
import org.gradle.kotlin.dsl.register
import org.gradle.testing.jacoco.plugins.JacocoPluginExtension
import org.gradle.testing.jacoco.tasks.JacocoCoverageVerification
import org.gradle.testing.jacoco.tasks.JacocoReport

/**
 * Convention plugin de COBERTURA (`persistentcalculator.android.coverage`).
 *
 * Liga a instrumentação JaCoCo dos testes unitários do build type `debug` e registra:
 *  - `jacocoDebugUnitTestReport`: relatório HTML/XML de `testDebugUnitTest`, sem classes geradas;
 *  - `jacocoDebugCoverageVerification`: reprova se a cobertura de linhas ficar abaixo de
 *    `quality.minLineCoverage` (0.0 a 1.0; padrão 0.0, ou seja, só mede) ou abaixo do mínimo de algum pacote
 *    declarado em `coverageRules { packageLineCoverage.put("pacote*", 0.90) }` ([CoverageExtension]).
 */
class AndroidCoverageConventionPlugin : Plugin<Project> {
    override fun apply(target: Project): Unit = with(target) {
        pluginManager.apply("jacoco")
        val coverageRules = extensions.create<CoverageExtension>("coverageRules")
        val jacocoVersion = libs.version("jacoco")
        extensions.configure<JacocoPluginExtension> { toolVersion = jacocoVersion }

        val enableCoverage: CommonExtension.() -> Unit = {
            buildTypes.getByName("debug").enableUnitTestCoverage = true
            testCoverage.jacocoVersion = jacocoVersion
        }
        pluginManager.withPlugin("com.android.application") {
            extensions.configure<ApplicationExtension> { enableCoverage() }
        }
        pluginManager.withPlugin("com.android.library") {
            extensions.configure<LibraryExtension> { enableCoverage() }
        }

        val buildDir = layout.buildDirectory
        val classes = files(
            CLASS_DIRS.map { dir -> buildDir.dir(dir).map { fileTree(it) { exclude(GENERATED_CLASSES) } } },
        )
        val sources = files("src/main/java", "src/main/kotlin")
        val executionData = buildDir.dir(EXEC_DIR).map { fileTree(it) { include("**/*.exec") } }

        val report = tasks.register<JacocoReport>("jacocoDebugUnitTestReport") {
            group = "verification"
            description = "Relatório de cobertura (HTML/XML) dos testes unitários debug."
            dependsOn("testDebugUnitTest")
            classDirectories.from(classes)
            sourceDirectories.from(sources)
            this.executionData.from(executionData)
            reports {
                html.required.set(true)
                xml.required.set(true)
                csv.required.set(false)
            }
        }

        val minLineCoverage = doubleProperty(QualityProperties.MIN_LINE_COVERAGE, default = 0.0)
        tasks.register<JacocoCoverageVerification>("jacocoDebugCoverageVerification") {
            group = "verification"
            description = "Reprova se a cobertura de linhas ficar abaixo de quality.minLineCoverage ou das coverageRules."
            dependsOn(report)
            classDirectories.from(classes)
            sourceDirectories.from(sources)
            this.executionData.from(executionData)
            violationRules {
                rule {
                    limit {
                        counter = "LINE"
                        value = "COVEREDRATIO"
                        minimum = BigDecimal.valueOf(minLineCoverage)
                    }
                }
                coverageRules.packageLineCoverage.get().forEach { (pattern, minimum) ->
                    rule {
                        element = "PACKAGE"
                        includes = listOf(pattern)
                        limit {
                            counter = "LINE"
                            value = "COVEREDRATIO"
                            this.minimum = BigDecimal.valueOf(minimum)
                        }
                    }
                }
            }
        }
    }

    private companion object {
        /** Saídas do compilador no AGP 9 (Kotlin embutido) e nas versões anteriores. */
        val CLASS_DIRS = listOf(
            "intermediates/built_in_kotlinc/debug/compileDebugKotlin/classes",
            "tmp/kotlin-classes/debug",
            "intermediates/javac/debug/compileDebugJavaWithJavac/classes",
        )

        const val EXEC_DIR = "outputs/unit_test_code_coverage/debugUnitTest"

        /** Classes geradas, que não têm teste a escrever. */
        val GENERATED_CLASSES = listOf(
            "**/R.class",
            "**/R$*.class",
            "**/BuildConfig.*",
            "**/Manifest*.*",
            "**/*_Impl*.*", // Room
            "**/ComposableSingletons*.*",
            "**/*Preview*.*",
            "**/*\$serializer.class", // kotlinx.serialization
            "**/*Module*Kt*.*", // módulos Koin (declaração, sem regra)
        )
    }
}
