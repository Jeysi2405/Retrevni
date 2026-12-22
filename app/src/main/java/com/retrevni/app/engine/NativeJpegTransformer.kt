package com.retrevni.app.engine

object NativeJpegTransformer {
    private val loaded: Boolean = try {
        System.loadLibrary("retrevni_jpeg")
        true
    } catch (_: UnsatisfiedLinkError) {
        false
    }

    fun isAvailable(): Boolean = loaded

    fun transformLossless(
        jpegBytes: ByteArray,
        op: JpegTransformOp,
        stripMetadata: Boolean = false,
    ): ByteArray? {
        if (!loaded) return null
        if (op == JpegTransformOp.NONE && !stripMetadata) return jpegBytes
        return nativeTransform(jpegBytes, op.nativeCode, stripMetadata)
    }

    private external fun nativeTransform(
        inputBytes: ByteArray,
        opCode: Int,
        stripMetadata: Boolean,
    ): ByteArray?
}
