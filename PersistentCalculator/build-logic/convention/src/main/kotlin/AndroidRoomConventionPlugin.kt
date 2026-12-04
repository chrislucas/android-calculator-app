import androidx.room.gradle.RoomExtension
import com.br.persistentcalculator.buildlogic.libs
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

/**
 * Convention plugin de ROOM (`persistentcalculator.room`).
 *
 * Aplica KSP e o plugin Gradle do Room, exporta o schema em `schemas/` do módulo (versionado; migração testável) e
 * adiciona runtime, ktx, compilador (KSP) e `room-testing`. Aplicar depois de `persistentcalculator.android.application`.
 */
class AndroidRoomConventionPlugin : Plugin<Project> {
    override fun apply(target: Project): Unit = with(target) {
        pluginManager.apply("com.google.devtools.ksp")
        pluginManager.apply("androidx.room")

        extensions.configure<RoomExtension> {
            schemaDirectory("$projectDir/schemas")
        }

        dependencies {
            add("implementation", libs.findLibrary("androidx-room-runtime").get())
            add("implementation", libs.findLibrary("androidx-room-ktx").get())
            add("ksp", libs.findLibrary("androidx-room-compiler").get())
            add("testImplementation", libs.findLibrary("androidx-room-testing").get())
        }
    }
}
