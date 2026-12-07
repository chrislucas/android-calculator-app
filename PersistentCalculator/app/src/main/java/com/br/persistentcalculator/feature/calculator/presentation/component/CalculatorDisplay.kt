package com.br.persistentcalculator.feature.calculator.presentation.component

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.br.persistentcalculator.R
import com.br.persistentcalculator.core.designsystem.theme.CalculatorTheme
import com.br.persistentcalculator.core.designsystem.theme.PersistentCalculatorTheme
import com.br.persistentcalculator.core.expression.model.AngleMode
import com.br.persistentcalculator.core.expression.model.MathError
import com.br.persistentcalculator.core.expression.model.MathFunction
import com.br.persistentcalculator.core.expression.model.SyntaxError
import com.br.persistentcalculator.core.ui.SemanticsTags
import com.br.persistentcalculator.core.ui.error.ExpressionErrorMessages
import com.br.persistentcalculator.core.ui.error.errorMessageText
import com.br.persistentcalculator.core.ui.format.NumberFormatter
import com.br.persistentcalculator.core.ui.format.rememberExpressionFormatter
import com.br.persistentcalculator.feature.calculator.presentation.mapper.ScientificKeyLabels
import com.br.persistentcalculator.feature.calculator.presentation.state.CalculatorUiState
import com.br.persistentcalculator.feature.calculator.presentation.state.ResultPreview
import java.math.BigDecimal

private object DisplaySizes {
    const val LARGE_EXPRESSION_SP = 48
    const val SMALL_EXPRESSION_SP = 24
    const val FULL_SIZE_LENGTH = 10
    const val PREVIEW_SP = 32
    const val SHOWN_RESULT_SP = 48
    const val SECONDARY_ALPHA = 0.6f
    const val EMPTY_EXPRESSION = "0"
    const val ANGLE_MODE_SP = 14

    /** Fantasmas: o texto do visor atenuado (spec 09, R2.1). */
    const val GHOST_ALPHA = 0.38f
    const val HIGHLIGHT_ALPHA = 0.5f
}

/**
 * Tamanho da fonte da expressão (R7.2): 48 sp até [DisplaySizes.FULL_SIZE_LENGTH] caracteres e 2 sp a menos por caractere extra,
 * até 24 sp. Depois disso o texto rola até o fim.
 */
internal fun expressionFontSize(length: Int): TextUnit {
    val shrink = (length - DisplaySizes.FULL_SIZE_LENGTH).coerceAtLeast(0) * 2
    return (DisplaySizes.LARGE_EXPRESSION_SP - shrink).coerceAtLeast(DisplaySizes.SMALL_EXPRESSION_SP).sp
}

/**
 * Expressão com o par de agrupadores realçado (spec 09, R3.2): fundo nos dois caracteres de [range], já em índices do
 * texto exibido (os nomes de função mudam de tamanho com o idioma: `tan` → `tg`). O realce aparece e some sem animação.
 */
internal fun highlightedExpression(text: String, range: IntRange?, highlight: Color): AnnotatedString = buildAnnotatedString {
    append(text)
    if (range != null && range.last < text.length) {
        val style = SpanStyle(background = highlight)
        addStyle(style, range.first, range.first + 1)
        addStyle(style, range.last, range.last + 1)
    }
}

/**
 * Visor: expressão (no locale) e, abaixo, a prévia ao vivo, o resultado do `=` ou o erro.
 * Com o resultado exibido, a expressão sobe menor e o resultado vira o valor principal (R3.1). Os fechamentos que faltam
 * vêm atenuados depois da expressão (spec 09).
 */
@Composable
fun CalculatorDisplay(state: CalculatorUiState.Ready, modifier: Modifier = Modifier) {
    val locale = LocalConfiguration.current.locales[0]
    val formatter = remember(locale) { NumberFormatter(locale) }
    val formatted = rememberExpressionFormatter().formatWithPositions(state.expression)
    val expression = formatted.text.ifEmpty { DisplaySizes.EMPTY_EXPRESSION }
    val highlighted = state.highlightedGroupingRange?.let { formatted.displayIndexOf(it.first)..formatted.displayIndexOf(it.last) }
    val shownLength = expression.length + state.ghostClosings.length
    val expressionSize = if (state.isResultShown) DisplaySizes.SMALL_EXPRESSION_SP.sp else expressionFontSize(shownLength)

    Column(
        modifier = modifier.padding(bottom = 24.dp),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.Bottom,
    ) {
        AngleModeIndicator(angleMode = state.angleMode, modifier = Modifier.align(Alignment.Start))
        ExpressionText(
            text = highlightedExpression(
                expression,
                highlighted,
                highlight = CalculatorTheme.colors.accent.copy(alpha = DisplaySizes.HIGHLIGHT_ALPHA),
            ),
            ghostClosings = state.ghostClosings,
            fontSize = expressionSize,
            modifier = Modifier
                .fillMaxWidth()
                .alpha(if (state.isResultShown) DisplaySizes.SECONDARY_ALPHA else 1f),
        )
        ResultText(preview = state.preview, isResultShown = state.isResultShown, formatter = formatter)
    }
}

/** Modo de ângulo atual no canto do visor (R2.1); falado por extenso ("graus"), não como sigla. */
@Composable
private fun AngleModeIndicator(angleMode: AngleMode, modifier: Modifier = Modifier) {
    val label = ScientificKeyLabels.labelFor(angleMode)
    val description = stringResource(R.string.cd_angle_mode, stringResource(label.description))
    Text(
        text = stringResource(label.label),
        style = TextStyle(color = CalculatorTheme.colors.accent, fontSize = DisplaySizes.ANGLE_MODE_SP.sp, fontWeight = FontWeight.Medium),
        modifier = modifier
            .semantics { contentDescription = description }
            .testTag(SemanticsTags.DISPLAY_ANGLE_MODE),
    )
}

/**
 * Expressão e, atenuados, os fechamentos fantasmas. O leitor de tela não lê os fantasmas: lê a expressão digitada e, se
 * faltar fechar algo, quantos agrupadores faltam (spec 09).
 */
@Composable
private fun ExpressionText(text: AnnotatedString, ghostClosings: String, fontSize: TextUnit, modifier: Modifier = Modifier) {
    val scrollState = rememberScrollState()
    // Mantém o fim da expressão (o que está sendo digitado) sempre visível.
    LaunchedEffect(scrollState) {
        snapshotFlow { scrollState.maxValue }.collect { scrollState.scrollTo(it) }
    }
    val style = TextStyle(color = CalculatorTheme.colors.accentSecondary, fontSize = fontSize, fontWeight = FontWeight.Light)
    val missingDescription = pluralStringResource(R.plurals.cd_missing_closings, ghostClosings.length, ghostClosings.length)
    val spokenWithMissing = stringResource(R.string.cd_expression_with_missing_closings, text.text, missingDescription)
    Row(modifier = modifier.horizontalScroll(scrollState), horizontalArrangement = Arrangement.End) {
        Text(
            text = text,
            style = style,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier
                .semantics { if (ghostClosings.isNotEmpty()) contentDescription = spokenWithMissing }
                .testTag(SemanticsTags.DISPLAY_EXPRESSION),
        )
        if (ghostClosings.isNotEmpty()) {
            Text(
                text = ghostClosings,
                style = style.copy(color = CalculatorTheme.colors.accentSecondary.copy(alpha = DisplaySizes.GHOST_ALPHA)),
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .semantics { hideFromAccessibility() }
                    .testTag(SemanticsTags.DISPLAY_GHOST_CLOSINGS),
            )
        }
    }
}

@Composable
private fun ResultText(preview: ResultPreview, isResultShown: Boolean, formatter: NumberFormatter) {
    val text = when (preview) {
        ResultPreview.None -> ""
        is ResultPreview.Value -> formatter.formatResult(preview.value)
        is ResultPreview.Error -> errorMessageText(ExpressionErrorMessages.messageFor(preview.error))
    }
    val isFinalError = preview is ResultPreview.Error && preview.isFinal
    val isMain = isResultShown || isFinalError
    // Distingue para o leitor de tela (e para os testes) o resultado do `=` da prévia ao vivo, que mostra o mesmo número.
    val finalDescription = stringResource(R.string.cd_result_final)
    Text(
        text = text,
        style = TextStyle(
            // Erro do `=` em vermelho; prévia (valor ou erro matemático) discreta.
            color = if (isFinalError) CalculatorTheme.colors.error else CalculatorTheme.colors.accentSecondary,
            fontSize = if (isMain) DisplaySizes.SHOWN_RESULT_SP.sp else DisplaySizes.PREVIEW_SP.sp,
            fontWeight = FontWeight.Light,
            textAlign = TextAlign.End,
        ),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (isMain) 1f else DisplaySizes.SECONDARY_ALPHA)
            .semantics {
                liveRegion = LiveRegionMode.Polite
                if (isResultShown) stateDescription = finalDescription
            }
            .testTag(SemanticsTags.DISPLAY_RESULT),
    )
}

@Composable
private fun DisplayPreviewFrame(state: CalculatorUiState.Ready) {
    PersistentCalculatorTheme {
        CalculatorDisplay(
            state = state,
            modifier = Modifier
                .width(360.dp)
                .background(CalculatorTheme.colors.background)
                .padding(16.dp),
        )
    }
}

@PreviewLightDark
@Composable
private fun CalculatorDisplayEmptyPreview() {
    DisplayPreviewFrame(CalculatorUiState.Ready(expression = "", preview = ResultPreview.None, isResultShown = false))
}

@PreviewLightDark
@Composable
private fun CalculatorDisplayTypingPreview() {
    DisplayPreviewFrame(
        CalculatorUiState.Ready(expression = "1234.5+2(3+4)", preview = ResultPreview.Value(BigDecimal("1248.5")), isResultShown = false),
    )
}

@Preview(locale = "pt-rBR")
@Composable
private fun CalculatorDisplayTypingPortuguesePreview() {
    DisplayPreviewFrame(
        CalculatorUiState.Ready(expression = "1234.5+2(3+4)", preview = ResultPreview.Value(BigDecimal("1248.5")), isResultShown = false),
    )
}

@PreviewLightDark
@Composable
private fun CalculatorDisplayResultShownPreview() {
    DisplayPreviewFrame(
        CalculatorUiState.Ready(expression = "1÷3", preview = ResultPreview.Value(BigDecimal("0.3333333333333")), isResultShown = true),
    )
}

@PreviewLightDark
@Composable
private fun CalculatorDisplayMathErrorPreview() {
    DisplayPreviewFrame(
        CalculatorUiState.Ready(
            expression = "1÷0",
            preview = ResultPreview.Error(MathError.DivisionByZero, isFinal = false),
            isResultShown = false,
        ),
    )
}

@Preview(locale = "pt-rBR")
@Composable
private fun CalculatorDisplayFinalErrorPortuguesePreview() {
    DisplayPreviewFrame(
        CalculatorUiState.Ready(
            expression = "2+",
            preview = ResultPreview.Error(SyntaxError.MissingOperand(position = 2, isIncomplete = true), isFinal = true),
            isResultShown = false,
        ),
    )
}

@PreviewLightDark
@Composable
private fun CalculatorDisplayDomainErrorPreview() {
    DisplayPreviewFrame(
        CalculatorUiState.Ready(
            expression = "√(−4)",
            preview = ResultPreview.Error(MathError.DomainError(MathFunction.SQRT), isFinal = true),
            isResultShown = false,
        ),
    )
}

@PreviewLightDark
@Composable
private fun CalculatorDisplayRadiansPreview() {
    DisplayPreviewFrame(
        CalculatorUiState.Ready(
            expression = "sin(30)",
            preview = ResultPreview.Value(BigDecimal("-0.988031624092862")),
            isResultShown = false,
            angleMode = AngleMode.RAD,
        ),
    )
}

@PreviewLightDark
@Composable
private fun CalculatorDisplayGhostClosingsPreview() {
    DisplayPreviewFrame(
        CalculatorUiState.Ready(
            expression = "2×(3+[4−1",
            preview = ResultPreview.Value(BigDecimal("12")),
            isResultShown = false,
            ghostClosings = "])",
        ),
    )
}

@PreviewLightDark
@Composable
private fun CalculatorDisplayHighlightedPairPreview() {
    DisplayPreviewFrame(
        CalculatorUiState.Ready(
            expression = "2×(3+[4−1]",
            preview = ResultPreview.Value(BigDecimal("12")),
            isResultShown = false,
            ghostClosings = ")",
            highlightedGroupingRange = 5..9,
        ),
    )
}

@PreviewLightDark
@Composable
private fun CalculatorDisplayLongExpressionPreview() {
    DisplayPreviewFrame(
        CalculatorUiState.Ready(
            expression = "123456789+987654321×(12.5−3.75)÷7+1000000",
            preview = ResultPreview.Value(BigDecimal("1358478385.42857142857")),
            isResultShown = false,
        ),
    )
}
