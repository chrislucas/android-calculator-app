package com.br.persistentcalculator.core.testing

import com.br.persistentcalculator.core.common.IdProvider

/** Ids sequenciais e previsíveis: `id-1`, `id-2`, ... */
class FakeIdProvider(private val prefix: String = "id-") : IdProvider {
    private var counter = 0

    override fun newId(): String = "$prefix${++counter}"
}
