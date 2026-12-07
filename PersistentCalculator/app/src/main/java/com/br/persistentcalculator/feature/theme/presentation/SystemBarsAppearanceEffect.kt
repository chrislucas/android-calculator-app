package com.br.persistentcalculator.feature.theme.presentation

import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.LocalActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect

/**
 * Ícones das barras de status e de navegação pelo tema do **app**, não do sistema (spec 13, R5.1): claros no escuro,
 * escuros no claro. Chaveado no tema novo, então viram no começo da revelação (D8). Sem Activity (preview), não faz nada.
 */
// Sem preview: efeito sem UI.
@Composable
internal fun SystemBarsAppearanceEffect(isDarkTheme: Boolean) {
    val activity = LocalActivity.current as? ComponentActivity ?: return
    LaunchedEffect(activity, isDarkTheme) {
        val barStyle = SystemBarStyle.auto(
            lightScrim = Color.TRANSPARENT,
            darkScrim = Color.TRANSPARENT,
            detectDarkMode = { isDarkTheme },
        )
        activity.enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
    }
}
