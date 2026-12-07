package com.br.persistentcalculator.core.common

/** Fonte de tempo injetável (epoch em milissegundos). Em teste: `FakeTimeProvider`. */
fun interface TimeProvider {
    fun nowMillis(): Long
}
