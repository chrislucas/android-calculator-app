package com.br.persistentcalculator.core.operation.domain.model

/**
 * Cadeia de uma operação (spec 08): o caminho da raiz até [current], as filhas dela (ramos que saem daqui) e as irmãs
 * (filhas do mesmo pai, incluindo [current], ramos que convivem com ela).
 *
 * @property ancestors raiz primeiro, sem [current]; vazia se [current] é raiz.
 * @property children filhas diretas de [current], da mais antiga para a mais nova.
 * @property siblings filhas do pai de [current] (incluindo ela), da mais antiga para a mais nova; vazia se é raiz.
 * @property siblingIndex posição de [current] em [siblings]; `-1` quando não há irmãs (raiz).
 */
data class OperationLineage(
    val ancestors: List<Operation>,
    val current: Operation,
    val children: List<Operation>,
    val siblings: List<Operation>,
    val siblingIndex: Int,
) {
    companion object {
        /**
         * Monta a cadeia a partir do caminho raiz → atual ([path]), das filhas da atual e das filhas do pai dela.
         * Caminho vazio (operação inexistente) dá `null`.
         */
        fun of(path: List<Operation>, children: List<Operation>, siblings: List<Operation>): OperationLineage? {
            val current = path.lastOrNull() ?: return null
            val parentSiblings = if (current.parentId == null) emptyList() else siblings
            return OperationLineage(
                ancestors = path.dropLast(1),
                current = current,
                children = children,
                siblings = parentSiblings,
                siblingIndex = parentSiblings.indexOfFirst { it.id == current.id },
            )
        }
    }
}
