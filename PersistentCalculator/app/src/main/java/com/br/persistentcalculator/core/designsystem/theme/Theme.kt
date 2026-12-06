package com.br.persistentcalculator.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

/**
 * Tema do app (spec 13): fornece [CalculatorTheme.colors] e um `MaterialTheme.colorScheme` derivado dos mesmos papéis,
 * para os componentes do Material 3 seguirem o tema sem cor manual (R1.4). Sem cor dinâmica: a identidade
 * preto/roxo/bege é a marca do app (R1.5). Sem argumento segue o sistema, o que as previews resolvem pelo `uiMode`.
 */
@Composable
fun PersistentCalculatorTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val colors = if (darkTheme) CalculatorPalettes.Dark else CalculatorPalettes.Light
    CompositionLocalProvider(LocalCalculatorColors provides colors) {
        MaterialTheme(colorScheme = colors.toColorScheme(), typography = Typography, content = content)
    }
}

private fun CalculatorColors.toColorScheme(): ColorScheme {
    val base = if (isDark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = accentContainer,
        onPrimaryContainer = content,
        secondary = accentSecondary,
        onSecondary = background,
        background = background,
        onBackground = content,
        surface = background,
        onSurface = content,
        surfaceVariant = keySurface,
        onSurfaceVariant = contentMuted,
        surfaceContainerLowest = keySurface,
        surfaceContainerLow = keySurface,
        surfaceContainer = keySurface,
        surfaceContainerHigh = keySurface,
        surfaceContainerHighest = keySurface,
        inverseSurface = content,
        inverseOnSurface = background,
        outline = outline,
        outlineVariant = divider,
        error = error,
        onError = onError,
    )
}
