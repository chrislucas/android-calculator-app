package com.br.persistentcalculator.feature.history.presentation.lineage

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.br.persistentcalculator.R
import com.br.persistentcalculator.core.designsystem.theme.CalculatorTheme
import com.br.persistentcalculator.core.designsystem.theme.PersistentCalculatorTheme
import com.br.persistentcalculator.core.ui.SemanticsTags

/** Alvos de 48 dp (o `IconButton` do Material 3 mede 40 dp). */
private object BranchLayout {
    val BUTTON_SIZE = 48.dp
}

/**
 * "Ramo anterior | Ramo 2 de 3 | Próximo ramo" (spec 08, R2.3): percorre as irmãs da operação atual em ordem de
 * timestamp. Nas pontas o botão fica desabilitado.
 */
@Composable
internal fun BranchSwitcher(branch: BranchUi, onPrevious: () -> Unit, onNext: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = onPrevious,
            enabled = branch.previousId != null,
            modifier = Modifier.size(BranchLayout.BUTTON_SIZE).testTag(SemanticsTags.LINEAGE_PREVIOUS_BRANCH),
        ) {
            Icon(
                painterResource(R.drawable.ic_chevron_left),
                stringResource(R.string.lineage_previous_branch),
                tint = CalculatorTheme.colors.accentSecondary,
            )
        }
        Text(
            text = stringResource(R.string.lineage_branch_position, branch.position, branch.total),
            style = MaterialTheme.typography.labelLarge,
            color = CalculatorTheme.colors.accentSecondary,
            // Lido de novo ao trocar de ramo.
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }.testTag(SemanticsTags.LINEAGE_BRANCH_POSITION),
        )
        IconButton(
            onClick = onNext,
            enabled = branch.nextId != null,
            modifier = Modifier.size(BranchLayout.BUTTON_SIZE).testTag(SemanticsTags.LINEAGE_NEXT_BRANCH),
        ) {
            Icon(
                painterResource(R.drawable.ic_chevron_right),
                stringResource(R.string.lineage_next_branch),
                tint = CalculatorTheme.colors.accentSecondary,
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun BranchSwitcherPreview() {
    PersistentCalculatorTheme {
        BranchSwitcher(
            BranchUi(2, 3, previousId = "a", nextId = "c"),
            onPrevious = {},
            onNext = {},
            modifier = Modifier.background(CalculatorTheme.colors.background),
        )
    }
}
