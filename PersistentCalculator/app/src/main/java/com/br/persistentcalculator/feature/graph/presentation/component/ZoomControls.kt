package com.br.persistentcalculator.feature.graph.presentation.component

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.br.persistentcalculator.R
import com.br.persistentcalculator.core.designsystem.theme.CalculatorTheme
import com.br.persistentcalculator.core.designsystem.theme.PersistentCalculatorTheme
import com.br.persistentcalculator.core.ui.SemanticsTags
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent
import com.br.persistentcalculator.feature.graph.presentation.event.GraphUiEvent.ViewportEvent

/** Botões flutuantes **+**, **−** e **Enquadrar** (R4.4): também a alternativa acessível à pinça. */
@Composable
internal fun ZoomControls(onEvent: (GraphUiEvent) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ZoomButton(R.drawable.ic_add, R.string.cd_zoom_in, SemanticsTags.GRAPH_ZOOM_IN) { onEvent(ViewportEvent.ZoomInClicked) }
        ZoomButton(R.drawable.ic_remove, R.string.cd_zoom_out, SemanticsTags.GRAPH_ZOOM_OUT) { onEvent(ViewportEvent.ZoomOutClicked) }
        ZoomButton(R.drawable.ic_fit_screen, R.string.cd_fit, SemanticsTags.GRAPH_FIT) { onEvent(ViewportEvent.FitClicked) }
    }
}

@Composable
private fun ZoomButton(@DrawableRes icon: Int, @StringRes description: Int, tag: String, onClick: () -> Unit) {
    FilledIconButton(
        onClick = onClick,
        modifier = Modifier.size(48.dp).testTag(tag),
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = CalculatorTheme.colors.overlaySurface,
            contentColor = CalculatorTheme.colors.content,
        ),
    ) {
        Icon(painterResource(icon), contentDescription = stringResource(description))
    }
}

@PreviewLightDark
@Composable
private fun ZoomControlsPreview() {
    PersistentCalculatorTheme { Surface { ZoomControls(onEvent = {}) } }
}
