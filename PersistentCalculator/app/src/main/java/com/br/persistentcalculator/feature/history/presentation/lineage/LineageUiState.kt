package com.br.persistentcalculator.feature.history.presentation.lineage

import java.math.BigDecimal

/** Estado da tela da cadeia (spec 08, R2). */
sealed class LineageUiState {
    data object Loading : LineageUiState()

    /** A operação não existe (ou foi excluída com a tela aberta, R2.4). */
    data object NotFound : LineageUiState()

    data class Content(val lineage: OperationLineageUi) : LineageUiState()
}

/**
 * @property ancestors da raiz até o pai da atual.
 * @property children filhas da atual, da mais antiga para a mais nova (ramos que saem daqui).
 * @property branch posição entre as irmãs; `null` quando a atual não tem irmãs.
 */
data class OperationLineageUi(
    val ancestors: List<LineageNodeUi>,
    val current: LineageNodeUi,
    val children: List<LineageNodeUi>,
    val branch: BranchUi?,
)

data class LineageNodeUi(val id: String, val expression: String, val result: BigDecimal)

/** "Ramo [position] de [total]" (1 = mais antigo); [previousId]/[nextId] nulos nas pontas. */
data class BranchUi(val position: Int, val total: Int, val previousId: String?, val nextId: String?)
