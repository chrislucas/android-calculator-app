package com.br.persistentcalculator.feature.calculator.domain.editor

import com.br.persistentcalculator.core.navigation.ContinueMode
import com.br.persistentcalculator.core.operation.domain.model.Operation

/**
 * Operação salva → estado inicial do editor (spec 08, R1.1, R3.3). Helper puro da calculadora, não UseCase.
 * - [ContinueMode.FROM_RESULT]: o resultado completo fica exibido como resultado, ligado à operação por `lastOperationId`.
 *   O vínculo de pai nasce pela regra da spec 05: um operador continua (filha); dígito ou **C** começam uma raiz nova.
 * - [ContinueMode.EDIT_EXPRESSION]: a expressão volta ao visor já com `parentOperationId`, então o `=` grava uma filha.
 */
object ContinuationStateFactory {
    fun create(operation: Operation, mode: ContinueMode): EditorState = when (mode) {
        ContinueMode.FROM_RESULT -> EditorState(
            expression = ResultSerializer.toCanonical(operation.result),
            isResultShown = true,
            lastResult = operation.result,
            lastOperationId = operation.id,
        )

        ContinueMode.EDIT_EXPRESSION -> EditorState(expression = operation.expression, parentOperationId = operation.id)
    }
}
