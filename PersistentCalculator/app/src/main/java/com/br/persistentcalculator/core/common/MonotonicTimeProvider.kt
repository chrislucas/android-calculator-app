package com.br.persistentcalculator.core.common

import java.util.concurrent.atomic.AtomicLong

/**
 * Timestamps **estritamente crescentes** dentro do processo (spec 06, R1.3): a chave da fita da sessão é o timestamp, então
 * dois `=` no mesmo milissegundo recebem `t` e `t + 1`, e um relógio do sistema que volta (ajuste de hora) não repete chave.
 *
 * Decora o [TimeProvider]: segue o relógio quando ele anda e só "empurra" quando ele para ou volta. Precisa ser único no
 * processo (`single` no Koin), porque o último valor emitido é estado compartilhado. Sem trava: `updateAndGet` faz o
 * compare-and-set e repete a conta se outra thread ganhou a corrida.
 */
class MonotonicTimeProvider(private val systemTimeProvider: TimeProvider) {
    private val lastIssued = AtomicLong(Long.MIN_VALUE)

    fun nextTimestamp(): Long = lastIssued.updateAndGet { previous -> maxOf(previous + 1, systemTimeProvider.nowMillis()) }
}
