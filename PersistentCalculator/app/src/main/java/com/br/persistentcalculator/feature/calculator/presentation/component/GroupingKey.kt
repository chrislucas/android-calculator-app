package com.br.persistentcalculator.feature.calculator.presentation.component

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.br.persistentcalculator.R
import com.br.persistentcalculator.core.designsystem.component.CalculatorButton
import com.br.persistentcalculator.core.designsystem.theme.ButtonBackground
import com.br.persistentcalculator.core.designsystem.theme.CalculatorBackground
import com.br.persistentcalculator.core.designsystem.theme.CalculatorPurple
import com.br.persistentcalculator.core.designsystem.theme.PersistentCalculatorTheme
import com.br.persistentcalculator.core.expression.model.GroupingKind
import com.br.persistentcalculator.core.ui.SemanticsTags
import com.br.persistentcalculator.feature.calculator.presentation.event.CalculatorUiEvent
import com.br.persistentcalculator.feature.calculator.presentation.event.CalculatorUiEvent.InputEvent

private object GroupingKeySizes {
    const val KEY_FONT_SP = 28
    const val SYMBOL_FONT_SP = 24
}

/** Rótulo falado de cada opção do menu. */
@StringRes
private fun GroupingKind.openLabel(): Int = when (this) {
    GroupingKind.PARENTHESIS -> R.string.grouping_open_parenthesis
    GroupingKind.BRACKET -> R.string.grouping_open_bracket
    GroupingKind.BRACE -> R.string.grouping_open_brace
}

/**
 * Tecla `( )` (spec 03, R1.4; spec 09, R3.1): o toque simples abre ou fecha pelo contexto (fecha com o tipo do último
 * aberto); o toque longo abre um menu com `(`, `[` e `{`, que sempre abrem. Pelo TalkBack, o menu é a ação de toque longo.
 */
@Composable
internal fun RowScope.GroupingKey(onEvent: (CalculatorUiEvent) -> Unit, modifier: Modifier = Modifier) {
    var isMenuOpen by rememberSaveable { mutableStateOf(false) }
    Box(modifier = modifier.weight(1f)) {
        CalculatorButton(
            text = stringResource(R.string.parentheses),
            onClick = { onEvent(InputEvent.ParenthesisPressed) },
            contentDescription = stringResource(R.string.cd_parentheses),
            onLongClick = { isMenuOpen = true },
            onLongClickLabel = stringResource(R.string.cd_grouping_options),
            style = TextStyle(
                background = ButtonBackground,
                color = CalculatorPurple,
                fontSize = GroupingKeySizes.KEY_FONT_SP.sp,
                fontWeight = FontWeight.Medium,
            ),
            modifier = Modifier
                .fillMaxSize()
                .testTag(SemanticsTags.KEY_PARENTHESIS),
        )
        DropdownMenu(expanded = isMenuOpen, onDismissRequest = { isMenuOpen = false }) {
            GroupingKind.entries.forEach { kind ->
                DropdownMenuItem(
                    text = { Text(stringResource(kind.openLabel())) },
                    leadingIcon = {
                        // O rótulo já diz o símbolo; o leitor de tela não lê "abre colchete" duas vezes.
                        Text(
                            text = kind.open.toString(),
                            style = TextStyle(color = CalculatorPurple, fontSize = GroupingKeySizes.SYMBOL_FONT_SP.sp),
                            modifier = Modifier.clearAndSetSemantics { },
                        )
                    },
                    onClick = {
                        isMenuOpen = false
                        onEvent(InputEvent.OpenGroupPressed(kind))
                    },
                    modifier = Modifier.testTag(SemanticsTags.KEY_OPEN_GROUP_PREFIX + kind.name),
                )
            }
        }
    }
}

@Preview
@Composable
private fun GroupingKeyPreview() {
    PersistentCalculatorTheme {
        Row(
            modifier = Modifier
                .background(CalculatorBackground)
                .padding(16.dp),
        ) {
            GroupingKey(onEvent = {}, modifier = Modifier.width(88.dp).height(88.dp))
        }
    }
}
