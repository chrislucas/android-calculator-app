package com.br.persistentcalculator.core.ui.format

import java.math.BigDecimal
import java.math.MathContext
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class NumberFormatterTest {
    private val english = NumberFormatter(Locale.US)
    private val portuguese = NumberFormatter(Locale.forLanguageTag("pt-BR"))

    @Test
    fun `given number with thousands when formatted then locale separators are used`() {
        assertEquals("1,234.5", english.formatResult(BigDecimal("1234.5")))
        assertEquals("1.234,5", portuguese.formatResult(BigDecimal("1234.5")))
    }

    @Test
    fun `given long fraction when formatted then at most 12 significant digits are shown`() {
        val oneThird = BigDecimal.ONE.divide(BigDecimal(3), MathContext.DECIMAL128)
        val twoThirds = BigDecimal(2).divide(BigDecimal(3), MathContext.DECIMAL128)

        assertEquals("0.333333333333", english.formatResult(oneThird))
        assertEquals("0.666666666667", english.formatResult(twoThirds))
        assertEquals("0,333333333333", portuguese.formatResult(oneThird))
    }

    @Test
    fun `given trailing zeros when formatted then they are removed`() {
        assertEquals("0.3", english.formatResult(BigDecimal("0.30000")))
        assertEquals("66", english.formatResult(BigDecimal("66.000")))
        assertEquals("100", english.formatResult(BigDecimal("1E+2")))
    }

    @Test
    fun `given zero and negative numbers when formatted then display minus is used`() {
        assertEquals("0", english.formatResult(BigDecimal.ZERO))
        assertEquals("0", english.formatResult(BigDecimal("0.000")))
        assertEquals("−42.5", english.formatResult(BigDecimal("-42.5")))
        assertEquals("−1.234,5", portuguese.formatResult(BigDecimal("-1234.5")))
    }

    @Test
    fun `given values inside the plain range limits when formatted then plain notation is used`() {
        assertEquals("999,999,999,999", english.formatResult(BigDecimal("999999999999")))
        assertEquals("0.000000001", english.formatResult(BigDecimal("1E-9")))
        assertEquals("123,456,789,013", english.formatResult(BigDecimal("123456789012.5")))
    }

    @Test
    fun `given values outside the plain range when formatted then scientific notation is used`() {
        assertEquals("1E12", english.formatResult(BigDecimal("1E12")))
        assertEquals("1.234567E15", english.formatResult(BigDecimal("1234567000000000")))
        assertEquals("1,234567E15", portuguese.formatResult(BigDecimal("1234567000000000")))
        assertEquals("1.5E−10", english.formatResult(BigDecimal("1.5E-10")))
        assertEquals("−2E20", english.formatResult(BigDecimal("-2E20")))
    }

    @Test
    fun `given value that rounds up to the limit when formatted then scientific notation is used`() {
        assertEquals("1E12", english.formatResult(BigDecimal("999999999999.9")))
    }

    @Test
    fun `given huge mantissa when formatted then it is rounded to 12 significant digits`() {
        assertEquals("1.23456789012E20", english.formatResult(BigDecimal("123456789012345678901")))
    }

    @Test
    fun `given canonical expression when formatted then only the decimal separator changes`() {
        assertEquals("1234.5+2×3", english.formatExpression("1234.5+2×3"))
        assertEquals("1234,5+2×(−0,5)", portuguese.formatExpression("1234.5+2×(−0.5)"))
    }

    @Test
    fun `given locale when asked then decimal separator is the locale one`() {
        assertEquals('.', english.decimalSeparator)
        assertEquals(',', portuguese.decimalSeparator)
    }

    @Test
    fun `given full result when formatted then every digit is kept with locale separators`() {
        assertEquals("0.3333333333333333333333333333333333", english.formatFullResult(BigDecimal("0.3333333333333333333333333333333333")))
        assertEquals("12.345.678.901,234567891", portuguese.formatFullResult(BigDecimal("12345678901.2345678910")))
        assertEquals("−3,5", portuguese.formatFullResult(BigDecimal("-3.50")))
        assertEquals("0", english.formatFullResult(BigDecimal("0.000")))
    }

    @Test
    fun `given full result outside the plain range when formatted then scientific notation keeps every digit`() {
        assertEquals("1.23456789012345678E25", english.formatFullResult(BigDecimal("1.23456789012345678E25")))
        assertEquals("1,5E−10", portuguese.formatFullResult(BigDecimal("1.5E-10")))
    }
}
