package com.br.persistentcalculator.core.designsystem.reveal

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import com.br.persistentcalculator.core.designsystem.theme.CalculatorTheme
import com.br.persistentcalculator.core.designsystem.theme.PersistentCalculatorTheme
import com.br.persistentcalculator.core.ui.SemanticsTags
import kotlinx.coroutines.launch

internal object RevealHarness {
    const val TOGGLE = "harness_toggle"
}

/** O Robolectric não tem superfície de hardware: a foto é um bitmap pequeno. */
internal val fakePhoto: suspend (GraphicsLayer) -> ImageBitmap = { ImageBitmap(4, 4) }

/** Tela mínima com o host e um botão que troca o tema, contando as trocas em [onSwitch]. */
@Composable
internal fun RevealHarnessContent(capture: suspend (GraphicsLayer) -> ImageBitmap, onSwitch: () -> Unit = {}) {
    var isDark by remember { mutableStateOf(false) }
    val reveal = rememberCircularThemeReveal(capture)
    val scope = rememberCoroutineScope()
    PersistentCalculatorTheme(darkTheme = isDark) {
        CircularThemeRevealHost(reveal) {
            Box(Modifier.fillMaxSize().background(CalculatorTheme.colors.background)) {
                Button(
                    onClick = {
                        scope.launch {
                            reveal.run(Offset(100f, 100f)) {
                                onSwitch()
                                isDark = !isDark
                            }
                        }
                    },
                    modifier = Modifier.size(48.dp).testTag(RevealHarness.TOGGLE),
                ) { Text("T") }
            }
        }
    }
}

internal fun <T> ComposeContentTestRule.hostValue(key: SemanticsPropertyKey<T>): T =
    onNodeWithTag(SemanticsTags.THEME_REVEAL_HOST).fetchSemanticsNode().config[key]
