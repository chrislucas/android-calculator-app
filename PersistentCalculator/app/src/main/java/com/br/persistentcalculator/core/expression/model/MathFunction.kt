package com.br.persistentcalculator.core.expression.model

/**
 * Funções de um argumento. [symbol] é o nome canônico; [synonyms], as grafias de tecla aceitas na entrada; [localSpellings],
 * as grafias de outros idiomas (`sen`, `tg`), aceitas na entrada em qualquer idioma, mas nunca preferidas na exibição.
 */
enum class MathFunction(val symbol: String, val synonyms: List<String> = emptyList(), val localSpellings: List<String> = emptyList()) {
    SIN("sin", localSpellings = listOf("sen")),
    COS("cos"),
    TAN("tan", localSpellings = listOf("tg")),
    ASIN("asin", listOf("sin⁻¹"), listOf("sen⁻¹")),
    ACOS("acos", listOf("cos⁻¹")),
    ATAN("atan", listOf("tan⁻¹"), listOf("tg⁻¹")),
    LN("ln"),
    LOG("log"),
    SQRT("sqrt", listOf("√")),
    ABS("abs"),
    EXP("exp"),
    ;

    val spellings: List<String> get() = listOf(symbol) + synonyms + localSpellings

    /** Grafia para mostrar ao usuário: a de tecla quando houver (`√`, `sin⁻¹`); senão o nome canônico (`ln`). */
    val preferredSpelling: String get() = synonyms.firstOrNull() ?: symbol
}
