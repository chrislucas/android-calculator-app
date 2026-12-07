package com.br.persistentcalculator.core.testing

import android.content.Context
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.test.core.app.ApplicationProvider
import com.br.persistentcalculator.R
import com.br.persistentcalculator.core.ui.SemanticsTags

/**
 * Espera o `=` terminar na calculadora: o visor mostra [value] como **resultado final**, não só como prévia ao vivo.
 *
 * Esperar só a operação no banco (ou na fita da sessão) não basta. O `CalculatorViewModel` grava primeiro e mostra o
 * resultado numa volta seguinte da main; uma tecla apertada nesse meio faz o resultado ser descartado (a expressão mudou),
 * e o teste segue digitando sobre a expressão antiga.
 */
fun ComposeTestRule.waitForShownResult(value: String, timeoutMillis: Long = 5_000) {
    val finalState = ApplicationProvider.getApplicationContext<Context>().getString(R.string.cd_result_final)
    val shownResult = hasTestTag(SemanticsTags.DISPLAY_RESULT) and
        hasText(value) and
        SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, finalState)
    waitUntil(timeoutMillis) {
        waitForIdle()
        onAllNodes(shownResult).fetchSemanticsNodes().isNotEmpty()
    }
}
