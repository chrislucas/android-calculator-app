import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    `kotlin-dsl`
    // ktlint nos próprios convention plugins (ligado ao ktlintCheck/ktlintFormat da raiz).
    alias(libs.plugins.ktlint)
}

group = "com.br.persistentcalculator.buildlogic"

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    // 'implementation': o convention plugin os aplica com pluginManager.apply(...), então precisam
    // estar no classpath em tempo de execução.
    implementation(libs.detekt.gradlePlugin)
    implementation(libs.ktlint.gradlePlugin)
    // Só para compilar: o AGP e o Kotlin reais vêm do projeto que aplica o plugin.
    compileOnly(libs.android.gradlePlugin)
    compileOnly(libs.kotlin.gradlePluginApi)
    // Room/KSP: aplicados pelo id; a versão vem do `apply false` da raiz (mesmo padrão do AGP acima).
    compileOnly(libs.ksp.gradlePlugin)
    compileOnly(libs.room.gradlePlugin)
}

ktlint {
    version.set(libs.versions.ktlint)
}

gradlePlugin {
    plugins {
        register("androidApplication") {
            id = "persistentcalculator.android.application"
            implementationClass = "AndroidApplicationConventionPlugin"
        }
        register("androidCompose") {
            id = "persistentcalculator.android.compose"
            implementationClass = "AndroidComposeConventionPlugin"
        }
        register("codeQuality") {
            id = "persistentcalculator.code.quality"
            implementationClass = "CodeQualityConventionPlugin"
        }
        register("androidLint") {
            id = "persistentcalculator.android.lint"
            implementationClass = "AndroidLintConventionPlugin"
        }
        register("androidCoverage") {
            id = "persistentcalculator.android.coverage"
            implementationClass = "AndroidCoverageConventionPlugin"
        }
        register("androidRoom") {
            id = "persistentcalculator.room"
            implementationClass = "AndroidRoomConventionPlugin"
        }
    }
}
