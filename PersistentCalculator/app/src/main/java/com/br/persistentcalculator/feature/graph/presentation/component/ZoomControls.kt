package com.br.persistentcalculator.feature.graph.presentation.component

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.br.persistentcalculator.R
import com.br.persistentcalculator.core.designsystem.theme.ButtonBackground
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
            containerColor = ButtonBackground.copy(alpha = 0.9f),
            contentColor = Color.White,
        ),
    ) {
        Icon(painterResource(icon), contentDescription = stringResource(description))
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun ZoomControlsPreview() {
    PersistentCalculatorTheme { ZoomControls(onEvent = {}) }
}
