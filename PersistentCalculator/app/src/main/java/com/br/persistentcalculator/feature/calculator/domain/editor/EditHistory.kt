package com.br.persistentcalculator.feature.calculator.domain.editor

/**
 * Desfazer/refazer da edição pelo padrão **Memento** (spec 06, R3). O [EditorState] imutável é o próprio memento; o
 * [ExpressionEditor] é o *originator* (cria estados novos) e o ViewModel é o *caretaker*: antes de aplicar uma mudança,
 * guarda o estado anterior com [record].
 *
 * - [undo] devolve o estado anterior e empilha o `current` em refazer; [redo] faz o inverso.
 * - Editar depois de desfazer ([record]) apaga o refazer: o "futuro" desfeito deixou de existir.
 * - No máximo [capacity] passos de desfazer; acima disso sai o mais antigo.
 *
 * Mutável e sem sincronização: vive no ViewModel e só é usado na main thread.
 */
class EditHistory(private val capacity: Int = MAX_UNDO_STEPS) {
    private val undoStack = ArrayDeque<EditorState>()
    private val redoStack = ArrayDeque<EditorState>()

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()

    fun record(previous: EditorState) {
        undoStack.addLast(previous)
        if (undoStack.size > capacity) undoStack.removeFirst()
        redoStack.clear()
    }

    fun undo(current: EditorState): EditorState? = undoStack.removeLastOrNull()?.also { redoStack.addLast(current) }

    fun redo(current: EditorState): EditorState? = redoStack.removeLastOrNull()?.also { undoStack.addLast(current) }

    private companion object {
        const val MAX_UNDO_STEPS = 100
    }
}
