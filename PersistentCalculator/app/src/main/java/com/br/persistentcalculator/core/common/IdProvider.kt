package com.br.persistentcalculator.core.common

/** Fonte de ids injetável (UUID v4 em produção). Em teste: `FakeIdProvider`. */
fun interface IdProvider {
    fun newId(): String
}
