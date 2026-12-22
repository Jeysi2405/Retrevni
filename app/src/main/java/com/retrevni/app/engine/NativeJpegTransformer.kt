package com.retrevni.app.engine

object NativeJpegTransformer {
    private val loaded: Boolean = try {
        System.loadLibrary("retrevni_jpeg")
        true
    } catch (_: UnsatisfiedLinkError) {
        false
    }

    fun isAvailable(): Boolean = loaded

    fun transformLossless(jpegBytes: ByteArray, op: JpegTransformOp): ByteArray? {
        if (!loaded) return null
        if (op == JpegTransformOp.NONE) return jpegBytes
        return nativeTransform(jpegBytes, op.nativeCode)
    }

    private external fun nativeTransform(inputBytes: ByteArray, opCode: Int): ByteArray?
}
