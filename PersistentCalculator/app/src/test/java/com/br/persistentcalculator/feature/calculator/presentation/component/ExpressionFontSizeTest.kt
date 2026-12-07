package com.br.persistentcalculator.feature.calculator.presentation.component

import androidx.compose.ui.unit.sp
import org.junit.Assert.assertEquals
import org.junit.Test

class ExpressionFontSizeTest {
    @Test
    fun `given short expression when sized then the large font is used`() {
        assertEquals(48.sp, expressionFontSize(0))
        assertEquals(48.sp, expressionFontSize(10))
    }

    @Test
    fun `given growing expression when sized then the font shrinks 2 sp per extra character`() {
        assertEquals(46.sp, expressionFontSize(11))
        assertEquals(36.sp, expressionFontSize(16))
    }

    @Test
    fun `given long expression when sized then the font stops at 24 sp`() {
        assertEquals(24.sp, expressionFontSize(22))
        assertEquals(24.sp, expressionFontSize(200))
    }
}
