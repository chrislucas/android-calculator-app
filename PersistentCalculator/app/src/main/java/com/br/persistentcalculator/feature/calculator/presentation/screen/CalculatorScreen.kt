package com.br.persistentcalculator.feature.calculator.presentation.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.br.persistentcalculator.core.designsystem.theme.CalculatorBackground
import com.br.persistentcalculator.core.designsystem.theme.PersistentCalculatorTheme
import com.br.persistentcalculator.core.expression.model.MathError
import com.br.persistentcalculator.core.ui.CollectEffects
import com.br.persistentcalculator.core.ui.SemanticsTags
import com.br.persistentcalculator.feature.calculator.presentation.component.CalculatorDisplay
import com.br.persistentcalculator.feature.calculator.presentation.component.CalculatorKeyboard
import com.br.persistentcalculator.feature.calculator.presentation.component.CalculatorToolbar
import com.br.persistentcalculator.feature.calculator.presentation.effect.CalculatorUiEffect
import com.br.persistentcalculator.feature.calculator.presentation.event.CalculatorUiEvent
import com.br.persistentcalculator.feature.calculator.presentation.event.CalculatorUiEvent.EditEvent
import com.br.persistentcalculator.feature.calculator.presentation.event.CalculatorUiEvent.NavigationEvent
import com.br.persistentcalculator.feature.calculator.presentation.state.CalculatorUiState
import com.br.persistentcalculator.feature.calculator.presentation.state.ResultPreview
import com.br.persistentcalculator.feature.calculator.presentation.viewmodel.CalculatorViewModel
import java.math.BigDecimal
import org.koin.compose.viewmodel.koinViewModel

private object ScreenLayout {
    /** Teclado com o dobro do peso do visor no retrato: o visor fica com um terço da altura. */
    const val PORTRAIT_KEYBOARD_WEIGHT = 2f
}

@Composable
fun CalculatorScreen(
    onNavigateToHistory: () -> Unit,
    onNavigateToGraph: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CalculatorViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    CollectEffects(viewModel.uiEffect) { effect ->
        when (effect) {
            CalculatorUiEffect.NavigateToHistory -> onNavigateToHistory()
            CalculatorUiEffect.NavigateToGraph -> onNavigateToGraph()
        }
    }
    CalculatorContent(uiState = uiState, onEvent = viewModel::onEvent, modifier = modifier)
}

/** Conteúdo stateless da calculadora. Retrato: visor em cima, teclado embaixo. Paisagem: lado a lado. */
@Composable
fun CalculatorContent(uiState: CalculatorUiState, onEvent: (CalculatorUiEvent) -> Unit, modifier: Modifier = Modifier) {
    BoxWithConstraints(
        modifier = modifier
            .testTag(SemanticsTags.CALCULATOR_SCREEN)
            .fillMaxSize()
            .background(CalculatorBackground),
    ) {
        val isLandscape = maxWidth > maxHeight
        if (isLandscape) {
            Row(modifier = Modifier.padding(8.dp)) {
                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    DisplayArea(uiState = uiState, modifier = Modifier.weight(1f))
                    Toolbar(onEvent)
                }
                CalculatorKeyboard(
                    isScientific = false,
                    onEvent = onEvent,
                    buttonSpacing = 8.dp,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
            }
        } else {
            Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                DisplayArea(uiState = uiState, modifier = Modifier.weight(1f))
                Toolbar(onEvent)
                HorizontalDivider(modifier = Modifier.padding(bottom = 16.dp), thickness = 0.5.dp, color = Color.DarkGray)
                CalculatorKeyboard(
                    isScientific = false,
                    onEvent = onEvent,
                    modifier = Modifier.weight(ScreenLayout.PORTRAIT_KEYBOARD_WEIGHT).fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun DisplayArea(uiState: CalculatorUiState, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.Bottom) {
        when (uiState) {
            // Spec 08: carregando a operação de onde continuar. Visor vazio até lá.
            CalculatorUiState.Loading -> Unit

            is CalculatorUiState.Ready -> CalculatorDisplay(state = uiState, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun Toolbar(onEvent: (CalculatorUiEvent) -> Unit) {
    CalculatorToolbar(
        onHistoryClick = { onEvent(NavigationEvent.HistoryClicked) },
        onGraphClick = { onEvent(NavigationEvent.GraphClicked) },
        // Modo científico sem efeito até a spec 04.
        onScientificClick = {},
        onBackspaceClick = { onEvent(EditEvent.BackspacePressed) },
    )
}

@Preview(showSystemUi = true)
@Composable
private fun CalculatorContentEmptyPreview() {
    PersistentCalculatorTheme {
        CalculatorContent(uiState = CalculatorUiState.Ready("", ResultPreview.None, isResultShown = false), onEvent = {})
    }
}

@Preview(showSystemUi = true)
@Composable
private fun CalculatorContentTypingPreview() {
    PersistentCalculatorTheme {
        CalculatorContent(uiState = CalculatorUiState.Ready("7×6", ResultPreview.Value(BigDecimal(42)), isResultShown = false), onEvent = {
        })
    }
}

@Preview(showSystemUi = true, locale = "pt-rBR")
@Composable
private fun CalculatorContentResultShownPortuguesePreview() {
    PersistentCalculatorTheme {
        CalculatorContent(uiState = CalculatorUiState.Ready("2.5×4", ResultPreview.Value(BigDecimal(10)), isResultShown = true), onEvent = {
        })
    }
}

@Preview(showSystemUi = true)
@Composable
private fun CalculatorContentMathErrorPreview() {
    PersistentCalculatorTheme {
        CalculatorContent(
            uiState = CalculatorUiState.Ready("1÷0", ResultPreview.Error(MathError.DivisionByZero, isFinal = false), isResultShown = false),
            onEvent = {},
        )
    }
}

@Preview(showSystemUi = true, device = "spec:width=891dp,height=411dp")
@Composable
private fun CalculatorContentLandscapePreview() {
    PersistentCalculatorTheme {
        CalculatorContent(
            uiState = CalculatorUiState.Ready(
                "2(3+4)×5−8÷2",
                ResultPreview.Value(BigDecimal(66)),
                isResultShown = false,
            ),
            onEvent = {
            },
        )
    }
}

@Preview(showSystemUi = true)
@Composable
private fun CalculatorContentLoadingPreview() {
    PersistentCalculatorTheme {
        CalculatorContent(uiState = CalculatorUiState.Loading, onEvent = {})
    }
}
