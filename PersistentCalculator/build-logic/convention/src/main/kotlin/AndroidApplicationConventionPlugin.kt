import com.android.build.api.dsl.ApplicationExtension
import com.br.persistentcalculator.buildlogic.libs
import com.br.persistentcalculator.buildlogic.version
import org.gradle.api.JavaVersion
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

/**
 * Convention plugin do MÓDULO APP (`persistentcalculator.android.application`).
 *
 * Aplica `com.android.application` e os três plugins de qualidade (spec 00) e configura o que é comum a
 * qualquer app: SDKs do catálogo (`compileSdk`, `compileSdkMinor`, `minSdk`, `targetSdk`), Java 17,
 * runner de teste instrumentado e testes unitários com recursos Android (Robolectric).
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
            }
            testOptions.unitTests {
                isIncludeAndroidResources = true
                isReturnDefaultValues = true
            }
        }
    }
}
