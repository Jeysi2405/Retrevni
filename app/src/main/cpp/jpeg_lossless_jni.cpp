#include <jni.h>
#include <android/log.h>
#include <turbojpeg.h>
#include <cstring>
#include <cstdint>

#define LOG_TAG "RetrevniJpeg"
#define LOGW(...) __android_log_print(ANDROID_LOG_WARN, LOG_TAG, __VA_ARGS__)

namespace {

int mapOperation(jint opCode) {
    switch (opCode) {
        case 0: return TJXOP_NONE;
        case 1: return TJXOP_HFLIP;
        case 2: return TJXOP_VFLIP;
        case 3: return TJXOP_TRANSPOSE;
        case 4: return TJXOP_TRANSVERSE;
        case 5: return TJXOP_ROT90;
        case 6: return TJXOP_ROT180;
        case 7: return TJXOP_ROT270;
        default: return -1;
    }
}

} // namespace

extern "C"
JNIEXPORT jbyteArray JNICALL
Java_com_retrevni_app_engine_NativeJpegTransformer_nativeTransform(
        JNIEnv* env,
        jobject /* thiz */,
        jbyteArray inputBytes,
        jint opCode,
        jboolean stripMetadata) {
    if (inputBytes == nullptr) {
        return nullptr;
    }

    const int tjOp = mapOperation(opCode);
    if (tjOp < 0) {
        LOGW("Invalid JPEG transform opCode: %d", static_cast<int>(opCode));
        return nullptr;
    }

    const jsize srcSize = env->GetArrayLength(inputBytes);
    if (srcSize <= 0) {
        return nullptr;
    }

    jbyte* rawInput = env->GetByteArrayElements(inputBytes, nullptr);
    if (rawInput == nullptr) {
        return nullptr;
    }

    tjhandle handle = tj3Init(TJINIT_TRANSFORM);
    if (handle == nullptr) {
        env->ReleaseByteArrayElements(inputBytes, rawInput, JNI_ABORT);
        LOGW("tj3Init(TJINIT_TRANSFORM) failed");
        return nullptr;
    }

    tjtransform xform;
    std::memset(&xform, 0, sizeof(tjtransform));
    xform.op = tjOp;
    // TJXOPT_PERFECT guarantees 0% quality loss and 0 cropped pixels.
    // TJXOPT_COPYNONE strips all EXIF, GPS, and camera APP markers when requested.
    xform.options = TJXOPT_PERFECT | (stripMetadata == JNI_TRUE ? TJXOPT_COPYNONE : 0);

    unsigned char* dstBufs[1] = { nullptr };
    size_t dstSizes[1] = { 0 };

    const int rc = tj3Transform(
            handle,
            reinterpret_cast<const unsigned char*>(rawInput),
            static_cast<size_t>(srcSize),
            1,
            dstBufs,
            dstSizes,
            &xform
    );

    env->ReleaseByteArrayElements(inputBytes, rawInput, JNI_ABORT);

    jbyteArray result = nullptr;
    if (rc == 0 && dstBufs[0] != nullptr && dstSizes[0] > 0) {
        const jsize outLen = static_cast<jsize>(dstSizes[0]);
        result = env->NewByteArray(outLen);
        if (result != nullptr) {
            env->SetByteArrayRegion(
                    result,
                    0,
                    outLen,
                    reinterpret_cast<const jbyte*>(dstBufs[0])
            );
        }
    } else {
        LOGW("Perfect lossless JPEG transform skipped (%s); falling back to lossless PNG",
             tj3GetErrorStr(handle));
    }

    if (dstBufs[0] != nullptr) {
        tj3Free(dstBufs[0]);
    }
    tj3Destroy(handle);
    return result;
}
