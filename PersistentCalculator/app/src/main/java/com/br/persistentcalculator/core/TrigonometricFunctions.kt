package com.br.persistentcalculator.core

import java.math.BigDecimal
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

object TrigonometricFunctions {

    fun sine(x: Double): Double = sin(x)

    fun cosine(x: Double): Double = cos(x)

    fun tangent(x: Double): Double = tan(x)

    fun arcSine(x: Double): Double = asin(x)

    fun arcCosine(x: Double): Double = acos(x)

    fun arcTangent(x: Double): Double = atan(x)

    fun arcTangent(y: Double, x: Double): Double = atan2(y, x)

}