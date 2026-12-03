package com.br.persistentcalculator.app

import android.app.Application
import android.content.Context
import org.junit.Test
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.dsl.module
import org.koin.test.verify.verify

/**
 * Verifica, sem Android, que toda definição de [appModules] tem as dependências declaradas.
 * Tipos que só o framework fornece entram em `extraTypes` (a spec 03 acrescenta `SavedStateHandle`).
 */
class KoinModulesVerificationTest {
    @OptIn(KoinExperimentalAPI::class)
    @Test
    fun `given app modules when verified then every definition resolves`() {
        module { includes(appModules) }.verify(
            extraTypes = listOf(Context::class, Application::class),
        )
    }
}
