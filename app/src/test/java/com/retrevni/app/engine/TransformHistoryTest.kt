package com.retrevni.app.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TransformHistoryTest {

    @Test
    fun pushUndoAndRedoWalkThroughMultiStepTransforms() {
        val s0 = TransformHistoryState()
        assertFalse(s0.canUndo)
        assertFalse(s0.canRedo)

        val s1 = s0.push(JpegTransformOp.HFLIP)
        val s2 = s1.push(JpegTransformOp.ROT90)
        val s3 = s2.push(JpegTransformOp.VFLIP)

        assertEquals(JpegTransformOp.VFLIP, s3.current)
        assertTrue(s3.canUndo)
        assertFalse(s3.canRedo)

        val u1 = s3.undo()
        assertEquals(JpegTransformOp.ROT90, u1.current)
        assertTrue(u1.canUndo)
        assertTrue(u1.canRedo)

        val u2 = u1.undo()
        assertEquals(JpegTransformOp.HFLIP, u2.current)

        val u3 = u2.undo()
        assertEquals(JpegTransformOp.NONE, u3.current)
        assertFalse(u3.canUndo)
        assertTrue(u3.canRedo)

        val r1 = u3.redo()
        assertEquals(JpegTransformOp.HFLIP, r1.current)

        val r2 = r1.redo()
        assertEquals(JpegTransformOp.ROT90, r2.current)
    }

    @Test
    fun pushingAfterUndoClearsRedoStackAndIgnoresDuplicateState() {
        val s = TransformHistoryState()
            .push(JpegTransformOp.HFLIP)
            .push(JpegTransformOp.ROT180)
            .undo()

        assertTrue(s.canRedo)

        val same = s.push(JpegTransformOp.HFLIP)
        assertEquals(s, same)

        val branched = s.push(JpegTransformOp.VFLIP)
        assertEquals(JpegTransformOp.VFLIP, branched.current)
        assertFalse(branched.canRedo)
        assertEquals(listOf(JpegTransformOp.NONE, JpegTransformOp.HFLIP), branched.undoStack)
    }
}
