package com.br.persistentcalculator.feature.calculator.presentation.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.center
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toOffset
import com.br.persistentcalculator.R
import com.br.persistentcalculator.core.designsystem.theme.CalculatorTheme
import com.br.persistentcalculator.core.designsystem.theme.PersistentCalculatorTheme
import com.br.persistentcalculator.core.ui.SemanticsTags

/**
 * Alternador do tema (spec 13, R3.1 e R6): lua no tema claro, sol no escuro. Para o leitor de tela é uma chave
 * ("Tema escuro, ativado"), com a ação "trocar o tema". [onToggle] recebe o centro do botão em coordenadas da raiz, de
 * onde nasce o círculo do tema novo (R4.1).
 */
@Composable
internal fun ThemeToggleButton(isDarkTheme: Boolean, onToggle: (centerInRoot: Offset) -> Unit, modifier: Modifier = Modifier) {
    // Lido só no clique: atualizar a posição não recompõe o botão.
    val center = remember { CenterHolder() }
    val description = stringResource(R.string.theme_dark)
    val state = stringResource(if (isDarkTheme) R.string.theme_on else R.string.theme_off)
    Box(
        modifier = modifier
            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            .onGloballyPositioned { center.value = it.positionInRoot() + it.size.center.toOffset() }
            .clip(CircleShape)
            .clickable(onClickLabel = stringResource(R.string.theme_toggle_action), role = Role.Switch) { onToggle(center.value) }
            .semantics {
                contentDescription = description
                stateDescription = state
                toggleableState = ToggleableState(isDarkTheme)
            }
            .testTag(SemanticsTags.THEME_TOGGLE),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(if (isDarkTheme) R.drawable.ic_light_mode else R.drawable.ic_dark_mode),
            contentDescription = null,
            tint = CalculatorTheme.colors.accentSecondary,
            modifier = Modifier.size(20.dp),
        )
    }
}

/** Posição sem estado observável: escrita no layout, lida no clique. */
private class CenterHolder {
    var value: Offset = Offset.Unspecified
}

@PreviewLightDark
@Composable
private fun ThemeToggleButtonPreview() {
    PersistentCalculatorTheme {
        Row(Modifier.background(CalculatorTheme.colors.background)) {
            ThemeToggleButton(isDarkTheme = CalculatorTheme.colors.isDark, onToggle = {})
        }
    }
}
