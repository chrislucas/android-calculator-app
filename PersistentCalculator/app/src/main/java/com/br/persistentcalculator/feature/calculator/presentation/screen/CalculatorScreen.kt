package com.br.persistentcalculator.feature.calculator.presentation.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.br.persistentcalculator.core.designsystem.theme.CalculatorTheme
import com.br.persistentcalculator.core.designsystem.theme.PersistentCalculatorTheme
import com.br.persistentcalculator.core.expression.model.AngleMode
import com.br.persistentcalculator.core.expression.model.MathError
import com.br.persistentcalculator.core.ui.CollectEffects
import com.br.persistentcalculator.core.ui.SemanticsTags
import com.br.persistentcalculator.feature.calculator.presentation.component.BasicCalculatorKeyboard
import com.br.persistentcalculator.feature.calculator.presentation.component.CalculatorDisplay
import com.br.persistentcalculator.feature.calculator.presentation.component.CalculatorToolbar
import com.br.persistentcalculator.feature.calculator.presentation.component.ContinuationBanner
import com.br.persistentcalculator.feature.calculator.presentation.component.ScientificKeyboard
import com.br.persistentcalculator.feature.calculator.presentation.component.SessionTape
import com.br.persistentcalculator.feature.calculator.presentation.component.SessionTapeMaxHeight
import com.br.persistentcalculator.feature.calculator.presentation.effect.CalculatorUiEffect
import com.br.persistentcalculator.feature.calculator.presentation.event.CalculatorUiEvent
import com.br.persistentcalculator.feature.calculator.presentation.event.CalculatorUiEvent.EditEvent
import com.br.persistentcalculator.feature.calculator.presentation.event.CalculatorUiEvent.NavigationEvent
import com.br.persistentcalculator.feature.calculator.presentation.event.CalculatorUiEvent.ScientificEvent
import com.br.persistentcalculator.feature.calculator.presentation.event.CalculatorUiEvent.TapeEvent
import com.br.persistentcalculator.feature.calculator.presentation.state.CalculatorUiState
import com.br.persistentcalculator.feature.calculator.presentation.state.ResultPreview
import com.br.persistentcalculator.feature.calculator.presentation.state.TapeEntryUi
import com.br.persistentcalculator.feature.calculator.presentation.viewmodel.CalculatorViewModel
import java.math.BigDecimal
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

private object ScreenLayout {
    /** Teclado com o dobro do peso do visor no retrato: o visor fica com um terço da altura. */
    const val PORTRAIT_KEYBOARD_WEIGHT = 2f

    /** A partir desta largura o painel científico fica sempre ao lado do básico (R4.2). */
    val WIDE_MIN_WIDTH = 600.dp

    /** Margem da tela no retrato. */
    val PORTRAIT_PADDING = 16.dp

    /**
     * Abaixo desta altura, com o painel científico aberto no retrato, a fita começa recolhida (spec 06, R2.3): é a altura
     * em que a fita expandida, o visor mínimo e as linhas de 48 dp dos dois teclados cabem juntos (888,5 dp). Era 600 dp, o
     * que deixava a fita aberta em qualquer celular e as teclas com uns 36 dp.
     */
    val TAPE_COLLAPSE_BELOW_HEIGHT = PORTRAIT_PADDING * 2 + SessionTapeMaxHeight + PortraitKeyLayout.MIN_HEIGHT_WITH_PANEL
}

@Composable
fun CalculatorScreen(
    onNavigateToHistory: () -> Unit,
    onNavigateToGraph: () -> Unit,
    onToggleTheme: (centerInRoot: Offset) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CalculatorViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    CollectEffects(viewModel.uiEffect) { effect ->
        when (effect) {
            CalculatorUiEffect.NavigateToHistory -> onNavigateToHistory()

            CalculatorUiEffect.NavigateToGraph -> onNavigateToGraph()

            // Em outra corrotina: o Snackbar espera sumir e não pode segurar os próximos efeitos.
            is CalculatorUiEffect.ShowMessage -> scope.launch {
                snackbarHostState.showSnackbar(resources.getString(effect.messageRes))
            }
        }
    }
    Box(modifier = modifier) {
        CalculatorContent(uiState = uiState, onEvent = viewModel::onEvent, onToggleTheme = onToggleTheme)
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .testTag(SemanticsTags.CALCULATOR_SNACKBAR),
        )
    }
}

/**
 * Conteúdo stateless da calculadora.
 * - Retrato estreito: fita, visor, barra e teclado básico; o painel científico abre acima do básico com animação (R4.1).
 * - Paisagem: fita e visor | painel científico | básico, lado a lado. Retrato com ≥ 600 dp: painel ao lado do básico (R4.2).
 *
 * [onToggleTheme] não passa pelo ViewModel: o tema é do app (spec 13), e a calculadora só repassa o toque do botão.
 */
@Composable
fun CalculatorContent(
    uiState: CalculatorUiState,
    onEvent: (CalculatorUiEvent) -> Unit,
    modifier: Modifier = Modifier,
    onToggleTheme: (centerInRoot: Offset) -> Unit = {},
) {
    BoxWithConstraints(
        modifier = modifier
            .testTag(SemanticsTags.CALCULATOR_SCREEN)
            .fillMaxSize()
            .background(CalculatorTheme.colors.background),
    ) {
        val state = when (uiState) {
            // R3.3: só o fundo até ler as preferências, para o painel e o modo não aparecerem e mudarem na frente do usuário.
            CalculatorUiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize().testTag(SemanticsTags.CALCULATOR_LOADING))
                return@BoxWithConstraints
            }

            is CalculatorUiState.Ready -> uiState
        }
        val isLandscape = maxWidth > maxHeight
        when {
            isLandscape -> LandscapeLayout(state, onEvent, onToggleTheme)

            maxWidth >= ScreenLayout.WIDE_MIN_WIDTH -> WidePortraitLayout(state, onEvent, onToggleTheme)

            else -> PortraitLayout(
                state,
                onEvent,
                onToggleTheme,
                isTapeCollapsible = state.isScientificPanelVisible && maxHeight < ScreenLayout.TAPE_COLLAPSE_BELOW_HEIGHT,
            )
        }
    }
}

@Composable
private fun LandscapeLayout(state: CalculatorUiState.Ready, onEvent: (CalculatorUiEvent) -> Unit, onToggleTheme: (Offset) -> Unit) {
    Row(modifier = Modifier.padding(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
            Tape(state, onEvent, isCollapsible = false)
            CalculatorDisplay(state = state, modifier = Modifier.weight(1f).fillMaxWidth())
            Toolbar(state, onEvent, onToggleTheme, isPanelToggleable = false)
        }
        ScientificPanel(state, onEvent, modifier = Modifier.weight(1f).fillMaxHeight())
        BasicCalculatorKeyboard(onEvent = onEvent, buttonSpacing = 8.dp, modifier = Modifier.weight(1f).fillMaxHeight())
    }
}

@Composable
private fun WidePortraitLayout(state: CalculatorUiState.Ready, onEvent: (CalculatorUiEvent) -> Unit, onToggleTheme: (Offset) -> Unit) {
    Column(modifier = Modifier.padding(16.dp)) {
        Tape(state, onEvent, isCollapsible = false)
        CalculatorDisplay(state = state, modifier = Modifier.weight(1f).fillMaxWidth())
        Toolbar(state, onEvent, onToggleTheme, isPanelToggleable = false)
        Divider()
        Row(
            modifier = Modifier.weight(ScreenLayout.PORTRAIT_KEYBOARD_WEIGHT).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            ScientificPanel(state, onEvent, buttonSpacing = 16.dp, modifier = Modifier.weight(1f).fillMaxHeight())
            BasicCalculatorKeyboard(onEvent = onEvent, modifier = Modifier.weight(1f).fillMaxHeight())
        }
    }
}

@Composable
private fun PortraitLayout(
    state: CalculatorUiState.Ready,
    onEvent: (CalculatorUiEvent) -> Unit,
    onToggleTheme: (Offset) -> Unit,
    isTapeCollapsible: Boolean,
) {
    Column(modifier = Modifier.padding(ScreenLayout.PORTRAIT_PADDING)) {
        Tape(state, onEvent, isCollapsible = isTapeCollapsible)
        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val sizes = PortraitKeyLayout.sizes(maxHeight, state.isScientificPanelVisible)
            val keyboardHeight by animateDpAsState(sizes.keyboard, label = "keyboardHeight")
            Column(modifier = Modifier.fillMaxSize()) {
                CalculatorDisplay(state = state, modifier = Modifier.weight(1f).fillMaxWidth())
                Toolbar(state, onEvent, onToggleTheme, isPanelToggleable = true)
                Divider()
                AnimatedVisibility(visible = state.isScientificPanelVisible, enter = expandVertically(), exit = shrinkVertically()) {
                    ScientificPanel(
                        state,
                        onEvent,
                        modifier = Modifier
                            .padding(bottom = PortraitKeyLayout.PANEL_BOTTOM_MARGIN)
                            .fillMaxWidth()
                            .height(sizes.panel),
                    )
                }
                BasicCalculatorKeyboard(onEvent = onEvent, modifier = Modifier.height(keyboardHeight).fillMaxWidth())
            }
        }
    }
}

@Composable
private fun ScientificPanel(
    state: CalculatorUiState.Ready,
    onEvent: (CalculatorUiEvent) -> Unit,
    modifier: Modifier = Modifier,
    buttonSpacing: Dp = 8.dp,
) {
    ScientificKeyboard(
        angleMode = state.angleMode,
        isSecondFunctionActive = state.isSecondFunctionActive,
        onEvent = onEvent,
        buttonSpacing = buttonSpacing,
        modifier = modifier,
    )
}

/** Fita da sessão e, logo abaixo, o aviso de continuação (spec 08, R1.6), os dois acima do visor. */
@Composable
private fun Tape(state: CalculatorUiState.Ready, onEvent: (CalculatorUiEvent) -> Unit, isCollapsible: Boolean) {
    SessionTape(entries = state.tape, onEntryClick = { onEvent(TapeEvent.EntryClicked(it)) }, isCollapsible = isCollapsible)
    state.continuation?.let { continuation ->
        ContinuationBanner(continuation = continuation, onDiscard = { onEvent(EditEvent.DiscardContinuationPressed) })
    }
}

@Composable
private fun Divider() {
    HorizontalDivider(modifier = Modifier.padding(bottom = 16.dp), thickness = 0.5.dp, color = CalculatorTheme.colors.divider)
}

/** [isPanelToggleable] falso quando o painel está sempre visível (tela larga): o botão do painel some. */
@Composable
private fun Toolbar(
    state: CalculatorUiState.Ready,
    onEvent: (CalculatorUiEvent) -> Unit,
    onToggleTheme: (Offset) -> Unit,
    isPanelToggleable: Boolean,
) {
    CalculatorToolbar(
        onHistoryClick = { onEvent(NavigationEvent.HistoryClicked) },
        onGraphClick = { onEvent(NavigationEvent.GraphClicked) },
        onThemeClick = onToggleTheme,
        onScientificClick = if (isPanelToggleable) ({ onEvent(ScientificEvent.ScientificPanelToggled) }) else null,
        onUndoClick = { onEvent(EditEvent.HistoryEditEvent.UndoPressed) },
        onRedoClick = { onEvent(EditEvent.HistoryEditEvent.RedoPressed) },
        onBackspaceClick = { onEvent(EditEvent.BackspacePressed) },
        isScientificPanelVisible = state.isScientificPanelVisible,
        canUndo = state.canUndo,
        canRedo = state.canRedo,
    )
}

@PreviewLightDark
@Composable
private fun CalculatorContentEmptyPreview() {
    PersistentCalculatorTheme {
        CalculatorContent(uiState = CalculatorUiState.Ready("", ResultPreview.None, isResultShown = false), onEvent = {})
    }
}

@PreviewLightDark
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

@PreviewLightDark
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

@PreviewLightDark
@Composable
private fun CalculatorContentScientificPanelPreview() {
    PersistentCalculatorTheme {
        CalculatorContent(
            uiState = CalculatorUiState.Ready(
                "sin(30)",
                ResultPreview.Value(BigDecimal("0.5")),
                isResultShown = false,
                isScientificPanelVisible = true,
            ),
            onEvent = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun CalculatorContentSecondActiveRadiansPreview() {
    PersistentCalculatorTheme {
        CalculatorContent(
            uiState = CalculatorUiState.Ready(
                "2sin⁻¹(",
                ResultPreview.None,
                isResultShown = false,
                angleMode = AngleMode.RAD,
                isSecondFunctionActive = true,
                isScientificPanelVisible = true,
            ),
            onEvent = {},
        )
    }
}

@Preview(showSystemUi = true, device = "spec:width=800dp,height=1280dp,dpi=240")
@Composable
private fun CalculatorContentTabletPortraitPreview() {
    PersistentCalculatorTheme {
        CalculatorContent(uiState = CalculatorUiState.Ready("π×2", ResultPreview.Value(BigDecimal("6.28318530718")), false), onEvent = {})
    }
}

@PreviewLightDark
@Composable
private fun CalculatorContentWithTapePreview() {
    PersistentCalculatorTheme {
        CalculatorContent(
            uiState = CalculatorUiState.Ready(
                "20+1",
                ResultPreview.Value(BigDecimal(21)),
                isResultShown = false,
                canUndo = true,
                tape = listOf(TapeEntryUi(1L, "2+3", BigDecimal(5)), TapeEntryUi(2L, "5×4", BigDecimal(20))),
            ),
            onEvent = {},
        )
    }
}

@Preview(showSystemUi = true, device = "spec:width=360dp,height=560dp")
@Composable
private fun CalculatorContentShortScreenCollapsedTapePreview() {
    PersistentCalculatorTheme {
        CalculatorContent(
            uiState = CalculatorUiState.Ready(
                "5×4",
                ResultPreview.Value(BigDecimal(20)),
                isResultShown = true,
                isScientificPanelVisible = true,
                canUndo = true,
                canRedo = true,
                tape = listOf(TapeEntryUi(1L, "2+3", BigDecimal(5)), TapeEntryUi(2L, "5×4", BigDecimal(20))),
            ),
            onEvent = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun CalculatorContentLoadingPreview() {
    PersistentCalculatorTheme {
        CalculatorContent(uiState = CalculatorUiState.Loading, onEvent = {})
    }
}
