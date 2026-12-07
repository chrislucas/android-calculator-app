package com.br.persistentcalculator.core.designsystem.theme

import androidx.compose.ui.graphics.Color

/**
 * Paletas do app (spec 13). A escura reproduz a aparência original (R1.2); a clara mantém a identidade preto/roxo/bege
 * com roxo e bege escurecidos para o fundo claro (R1.3). O contraste das duas é fixado no `CalculatorColorsContrastTest`.
 */
internal object CalculatorPalettes {
    private val Purple = Color(0xFFBB86FC)
    private val DeepPurple = Color(0xFF6B2FD0)
    private val KeyGray = Color(0xFF262626)
    private val Ink = Color(0xFF1C1B1F)

    val Dark = CalculatorColors(
        isDark = true,
        background = Color(0xFF000000),
        keySurface = KeyGray,
        overlaySurface = KeyGray.copy(alpha = 0.9f),
        content = Color.White,
        contentMuted = Color(0xFF9E9E9E),
        contentDisabled = Color(0xFF444444),
        accent = Purple,
        onAccent = Color(0xFF000000),
        accentContainer = Purple.copy(alpha = 0.16f),
        accentSecondary = Color(0xFFD4B99D),
        error = Color(0xFFF44336),
        onError = Color.White,
        outline = Color.White.copy(alpha = 0.4f),
        divider = Color(0xFF444444),
        gridLine = Color.White.copy(alpha = 0.1f),
        axisLine = Color.White.copy(alpha = 0.5f),
    )

    val Light = CalculatorColors(
        isDark = false,
        background = Color(0xFFF7F5FA),
        keySurface = Color.White,
        overlaySurface = Color.White.copy(alpha = 0.92f),
        content = Ink,
        contentMuted = Color(0xFF5E5A66),
        contentDisabled = Color(0xFFB9B5BF),
        accent = DeepPurple,
        onAccent = Color.White,
        accentContainer = DeepPurple.copy(alpha = 0.12f),
        accentSecondary = Color(0xFF7A5230),
        error = Color(0xFFC62828),
        onError = Color.White,
        outline = Color(0xFF7A7582),
        divider = Color(0xFFDDD8E3),
        gridLine = Ink.copy(alpha = 0.1f),
        axisLine = Ink.copy(alpha = 0.55f),
    )
}
