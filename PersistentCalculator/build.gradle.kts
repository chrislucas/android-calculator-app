// Arquivo de build do topo. Configuração compartilhada fica nos convention plugins de build-logic/.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
}
