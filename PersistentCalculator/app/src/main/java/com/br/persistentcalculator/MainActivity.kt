package com.br.persistentcalculator

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import com.br.persistentcalculator.app.AppNavHost
import com.br.persistentcalculator.feature.theme.presentation.AppTheme

/**
 * Activity única do app: calculadora persistente com histórico, cadeias de operações e gráficos.
 *
 * Os requisitos que estavam neste comentário estão em `.kiro/steering/produto.md` §2, cada um ligado à
 * spec que o implementa (`.kiro/specs/`).
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            // O tema e a revelação circular envolvem o Scaffold: o círculo cobre também a área atrás das barras.
            AppTheme { onToggleTheme ->
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    AppNavHost(modifier = Modifier.padding(innerPadding), onToggleTheme = onToggleTheme)
                }
            }
        }
    }
}
