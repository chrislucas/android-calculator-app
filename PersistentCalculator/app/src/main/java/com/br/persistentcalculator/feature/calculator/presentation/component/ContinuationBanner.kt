package com.br.persistentcalculator.feature.calculator.presentation.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.br.persistentcalculator.R
import com.br.persistentcalculator.core.designsystem.theme.CalculatorTheme
import com.br.persistentcalculator.core.designsystem.theme.PersistentCalculatorTheme
import com.br.persistentcalculator.core.ui.SemanticsTags
import com.br.persistentcalculator.core.ui.format.NumberFormatter
import com.br.persistentcalculator.core.ui.format.rememberExpressionFormatter
import com.br.persistentcalculator.feature.calculator.presentation.state.ContinuationUi
import java.math.BigDecimal

private object BannerLayout {
    val BUTTON_SIZE = 48.dp
}

/**
 * Aviso acima do visor enquanto a conta continua de uma operação salva (spec 08, R1.6): "Continuando de 2+3 = 5", no
 * locale, e um botão que descarta o vínculo (o próximo `=` grava uma raiz).
 */
@Composable
fun ContinuationBanner(continuation: ContinuationUi, onDiscard: () -> Unit, modifier: Modifier = Modifier) {
    val locale = LocalConfiguration.current.locales[0]
    val formatter = remember(locale) { NumberFormatter(locale) }
    val expressionFormatter = rememberExpressionFormatter()
    val text = stringResource(
        R.string.continuation_banner,
        expressionFormatter.format(continuation.expression),
        formatter.formatResult(continuation.result),
    )
    Row(
        modifier = modifier.fillMaxWidth().testTag(SemanticsTags.CONTINUATION_BANNER),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painter = painterResource(R.drawable.ic_link), contentDescription = null, tint = CalculatorTheme.colors.accentSecondary)
        Text(
            text = text,
            color = CalculatorTheme.colors.accentSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
        )
        IconButton(onClick = onDiscard, modifier = Modifier.size(BannerLayout.BUTTON_SIZE).testTag(SemanticsTags.CONTINUATION_DISCARD)) {
            Icon(
                painter = painterResource(R.drawable.ic_close),
                contentDescription = stringResource(R.string.continuation_discard),
                tint = CalculatorTheme.colors.accentSecondary,
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun ContinuationBannerPreview() {
    PersistentCalculatorTheme {
        ContinuationBanner(ContinuationUi("2+3", BigDecimal(5)), onDiscard = {
        }, modifier = Modifier.background(CalculatorTheme.colors.background))
    }
}

@Preview(locale = "pt-rBR")
@Composable
private fun ContinuationBannerPortuguesePreview() {
    PersistentCalculatorTheme {
        ContinuationBanner(
            ContinuationUi("1234.5×2", BigDecimal("2469")),
            onDiscard = {},
            modifier = Modifier.background(CalculatorTheme.colors.background),
        )
    }
}
