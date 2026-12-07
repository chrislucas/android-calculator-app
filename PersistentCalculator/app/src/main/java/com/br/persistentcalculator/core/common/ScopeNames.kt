package com.br.persistentcalculator.core.common

/**
 * Nomes de `CoroutineScope` no Koin (`named(ScopeNames.APPLICATION)`), sem importar Koin; a definição fica em `core.di`.
 * [APPLICATION] vive com o processo: trabalho que não pode morrer com a tela (ex.: confirmar exclusões pendentes do
 * histórico no `onCleared`, spec 07).
 */
object ScopeNames {
    const val APPLICATION = "scope.application"
}
