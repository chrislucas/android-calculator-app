// Arquivo de build do topo. Configuração compartilhada fica nos convention plugins de build-logic/.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.room) apply false
    // Estilo dos scripts da raiz (*.kts) e, pelas dependências abaixo, do build-logic.
    alias(libs.plugins.persistentcalculator.code.quality)
}

val buildLogic = gradle.includedBuild("build-logic")
tasks.named("ktlintCheck") { dependsOn(buildLogic.task(":convention:ktlintCheck")) }
tasks.named("ktlintFormat") { dependsOn(buildLogic.task(":convention:ktlintFormat")) }
