package com.retrevni.app.engine

/**
 * Immutable undo / redo history stack for lossless D4 photo transforms.
 */
data class TransformHistoryState(
    val current: JpegTransformOp = JpegTransformOp.NONE,
    val undoStack: List<JpegTransformOp> = emptyList(),
    val redoStack: List<JpegTransformOp> = emptyList(),
) {
    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()

    fun push(next: JpegTransformOp): TransformHistoryState {
        if (next == current) return this
        val nextUndo = (undoStack + current).takeLast(MAX_HISTORY)
        return TransformHistoryState(
            current = next,
            undoStack = nextUndo,
            redoStack = emptyList()
        )
    }

    fun undo(): TransformHistoryState {
        if (undoStack.isEmpty()) return this
        return TransformHistoryState(
            current = undoStack.last(),
            undoStack = undoStack.dropLast(1),
            redoStack = (redoStack + current).takeLast(MAX_HISTORY)
        )
    }

    fun redo(): TransformHistoryState {
        if (redoStack.isEmpty()) return this
        return TransformHistoryState(
            current = redoStack.last(),
            undoStack = (undoStack + current).takeLast(MAX_HISTORY),
            redoStack = redoStack.dropLast(1)
        )
    }

    companion object {
        const val MAX_HISTORY = 32
    }
}
