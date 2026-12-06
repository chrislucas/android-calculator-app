package com.br.persistentcalculator.core.expression.model

/** Funções de um argumento. [symbol] é o nome canônico; [synonyms], as outras grafias aceitas na entrada. */
enum class MathFunction(val symbol: String, val synonyms: List<String> = emptyList()) {
    SIN("sin"),
    COS("cos"),
    TAN("tan"),
    ASIN("asin", listOf("sin⁻¹")),
    ACOS("acos", listOf("cos⁻¹")),
    ATAN("atan", listOf("tan⁻¹")),
    LN("ln"),
    LOG("log"),
    SQRT("sqrt", listOf("√")),
    ABS("abs"),
    EXP("exp"),
    ;

    val spellings: List<String> get() = listOf(symbol) + synonyms

    /** Grafia para mostrar ao usuário: a de tecla quando houver (`√`, `sin⁻¹`); senão o nome canônico (`ln`). */
    val preferredSpelling: String get() = synonyms.firstOrNull() ?: symbol
}
