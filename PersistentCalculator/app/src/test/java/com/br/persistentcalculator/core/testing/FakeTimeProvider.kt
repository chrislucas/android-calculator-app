package com.br.persistentcalculator.core.testing

import com.br.persistentcalculator.core.common.TimeProvider

/** Relógio controlado pelo teste: começa em [startMillis] e só anda com [advanceBy]. */
class FakeTimeProvider(startMillis: Long = 0L) : TimeProvider {
    var currentMillis: Long = startMillis
        private set

    override fun nowMillis(): Long = currentMillis

    fun advanceBy(millis: Long) {
        require(millis >= 0) { "o relógio não volta no tempo: $millis" }
        currentMillis += millis
    }
}
