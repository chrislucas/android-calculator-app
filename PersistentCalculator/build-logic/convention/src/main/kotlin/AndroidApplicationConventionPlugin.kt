import com.android.build.api.dsl.ApplicationExtension
import com.br.persistentcalculator.buildlogic.libs
import com.br.persistentcalculator.buildlogic.version
import org.gradle.api.JavaVersion
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

/**
 * Convention plugin do MÓDULO APP (`persistentcalculator.android.application`).
 *
 * Aplica `com.android.application` e os três plugins de qualidade (spec 00) e configura o que é comum a
 * qualquer app: SDKs do catálogo (`compileSdk`, `compileSdkMinor`, `minSdk`, `targetSdk`), Java 17,
 * runner de teste instrumentado e testes unitários com recursos Android (Robolectric).
 *
 * *Core library desugaring* (spec 07): `java.time` só existe a partir da API 26 e o `minSdk` é 24; o D8 embute a
 * implementação do `desugar_jdk_libs` para os aparelhos antigos, e o Lint deixa de acusar `NewApi`.
 */
class AndroidApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project): Unit = with(target) {
        pluginManager.apply("com.android.application")
        pluginManager.apply("persistentcalculator.code.quality")
        pluginManager.apply("persistentcalculator.android.lint")
        pluginManager.apply("persistentcalculator.android.coverage")

        extensions.configure<ApplicationExtension> {
            compileSdk {
                version = release(libs.version("compileSdk").toInt()) {
                    minorApiLevel = libs.version("compileSdkMinor").toInt()
                }
            }
            defaultConfig {
                minSdk = libs.version("minSdk").toInt()
                targetSdk = libs.version("targetSdk").toInt()
                testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
            }
            compileOptions {
                sourceCompatibility = JavaVersion.VERSION_17
                targetCompatibility = JavaVersion.VERSION_17
                isCoreLibraryDesugaringEnabled = true
            }
            testOptions.unitTests {
                isIncludeAndroidResources = true
                isReturnDefaultValues = true
            }
        }
        dependencies {
            add("coreLibraryDesugaring", libs.findLibrary("desugar-jdk-libs").get())
        }
    }
}
