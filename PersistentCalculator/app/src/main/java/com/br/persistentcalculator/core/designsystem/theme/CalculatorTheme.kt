package com.br.persistentcalculator.core.designsystem.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

/** Paleta em uso, fornecida pelo [PersistentCalculatorTheme]. Sem tema, a escura (aparência original). */
internal val LocalCalculatorColors = staticCompositionLocalOf { CalculatorPalettes.Dark }

/** Acesso às cores do app por papel: `CalculatorTheme.colors.background` (spec 13, R1.1). */
object CalculatorTheme {
    val colors: CalculatorColors
        @Composable
        @ReadOnlyComposable
        get() = LocalCalculatorColors.current
}
