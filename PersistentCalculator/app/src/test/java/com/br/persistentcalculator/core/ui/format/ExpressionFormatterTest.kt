package com.br.persistentcalculator.core.ui.format

import com.br.persistentcalculator.core.expression.model.MathFunction
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class ExpressionFormatterTest {
    private val englishNames = mapOf(
        MathFunction.SIN to "sin",
        MathFunction.COS to "cos",
        MathFunction.TAN to "tan",
        MathFunction.ASIN to "sin⁻¹",
        MathFunction.ACOS to "cos⁻¹",
        MathFunction.ATAN to "tan⁻¹",
    )
    private val portugueseNames = mapOf(
        MathFunction.SIN to "sen",
        MathFunction.COS to "cos",
        MathFunction.TAN to "tg",
        MathFunction.ASIN to "sen⁻¹",
        MathFunction.ACOS to "cos⁻¹",
        MathFunction.ATAN to "tg⁻¹",
    )
    private val english = ExpressionFormatter(NumberFormatter(Locale.US), englishNames)
    private val portuguese = ExpressionFormatter(NumberFormatter(Locale.forLanguageTag("pt-BR")), portugueseNames)

    @Test
    fun `given english names when formatted then only the decimal separator follows the locale`() {
        assertEquals("sin(30)+tan⁻¹(1.5)×cos(0)", english.format("sin(30)+tan⁻¹(1.5)×cos(0)"))
    }

    @Test
    fun `given portuguese names when formatted then sine and tangent follow the language`() {
        assertEquals("sen(30)+tg⁻¹(1,5)×cos(0)", portuguese.format("sin(30)+tan⁻¹(1.5)×cos(0)"))
        assertEquals("sen⁻¹(1)−tg(45)", portuguese.format("sin⁻¹(1)−tan(45)"))
    }

    @Test
    fun `given canonical names and glued identifiers when formatted in portuguese then only translated names change`() {
        assertEquals("sen⁻¹(1)+tg⁻¹(1)+acos(1)", portuguese.format("asin(1)+atan(1)+acos(1)"))
        assertEquals("2esen(π)", portuguese.format("2esin(π)"))
    }

    @Test
    fun `given a shorter name when formatted then canonical positions map to the displayed text`() {
        val formatted = portuguese.formatWithPositions("2×tan(4.5)")

        assertEquals("2×tg(4,5)", formatted.text)
        assertEquals(4, formatted.displayIndexOf(5))
        assertEquals(8, formatted.displayIndexOf(9))
        assertEquals(formatted.text.length, formatted.displayIndexOf(10))
    }

    @Test
    fun `given postfix notation when formatted in portuguese then names and numbers follow the language`() {
        assertEquals("30 sen 0,5 tg⁻¹ + neg", portuguese.formatPostfix("30 sin 0.5 atan + neg"))
        assertEquals("30 sin 0.5 atan + neg", english.formatPostfix("30 sin 0.5 atan + neg"))
    }

    @Test
    fun `given an empty expression when formatted then it stays empty`() {
        assertEquals("", portuguese.formatWithPositions("").text)
    }
}
