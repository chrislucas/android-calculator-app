package com.br.persistentcalculator.core.common

/**
 * Nomes dos dispatchers no Koin (`named(DispatcherNames.IO)`). Ficam aqui, sem importar Koin, para que
 * qualquer camada possa referenciá-los; as definições estão em `core.di`.
 */
object DispatcherNames {
    const val MAIN = "dispatcher.main"
    const val IO = "dispatcher.io"
    const val DEFAULT = "dispatcher.default"
}
