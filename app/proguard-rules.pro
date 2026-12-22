# Keep JNI native methods intact under R8 minification
-keep class com.retrevni.app.engine.NativeJpegTransformer {
    native <methods>;
}
