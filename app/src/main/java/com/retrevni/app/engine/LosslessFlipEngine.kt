package com.retrevni.app.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.provider.OpenableColumns
import androidx.exifinterface.media.ExifInterface
import com.retrevni.app.storage.GallerySaver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException

data class PhotoMetadata(
    val displayName: String,
    val width: Int,
    val height: Int,
    val format: DetectedImageFormat,
)

data class FlipSaveResult(
    val savedUri: Uri,
    val outputFileName: String,
    val formatLabel: String,
    val elapsedMs: Long,
)

class LosslessFlipEngine(private val context: Context) {

    // Bounded concurrency keeps memory flat even on 500+ high-res photo batches.
    private val exportSemaphore = Semaphore(permits = 3)

    suspend fun inspectPhoto(uri: Uri): PhotoMetadata = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val displayName = queryDisplayName(uri) ?: "photo.jpg"
        val mimeType = resolver.getType(uri)

        val header = ByteArray(16)
        val headerRead = resolver.openInputStream(uri)?.use { it.read(header) } ?: 0
        val format = ImageFormatDetector.detect(
            headerBytes = if (headerRead > 0) header.copyOf(headerRead) else ByteArray(0),
            mimeType = mimeType
        )

        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }

        val exifOrientation = runCatching {
            resolver.openInputStream(uri)?.use { input ->
                ExifInterface(input).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            }
        }.getOrNull() ?: ExifInterface.ORIENTATION_NORMAL

        val (width, height) = OrientationMath.displayDimensions(
            rawWidth = options.outWidth.coerceAtLeast(0),
            rawHeight = options.outHeight.coerceAtLeast(0),
            exifOrientation = exifOrientation
        )

        PhotoMetadata(
            displayName = displayName,
            width = width,
            height = height,
            format = format
        )
    }

    /**
     * Performs a true lossless horizontal mirror flip on [uri] and saves a new copy
     * into Pictures/Retrevni/, leaving the original file untouched.
     */
    suspend fun flipAndSave(uri: Uri, displayNameHint: String? = null): FlipSaveResult =
        withContext(Dispatchers.IO) {
            exportSemaphore.withPermit {
                val startMs = SystemClock.elapsedRealtime()
                val resolver = context.contentResolver
                val displayName = displayNameHint ?: queryDisplayName(uri) ?: "photo.jpg"
                val mimeType = resolver.getType(uri)

                val sourceBytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: throw IOException("Unable to read selected photo")

                val detected = ImageFormatDetector.detect(sourceBytes, mimeType)

                if (detected == DetectedImageFormat.JPEG) {
                    val jpegResult = tryLosslessJpegFlip(sourceBytes, displayName, startMs)
                    if (jpegResult != null) {
                        return@withPermit jpegResult
                    }
                    // Rare odd-cropped JPEG not aligned to MCU boundary: preserve 100% quality
                    // and 100% of edge pixels by encoding as lossless PNG.
                    return@withPermit flipAndSavePixelLossless(
                        uri = uri,
                        sourceBytes = sourceBytes,
                        displayName = displayName,
                        targetFormat = DetectedImageFormat.PNG,
                        startMs = startMs
                    )
                }

                val targetFormat = when (detected) {
                    DetectedImageFormat.WEBP -> {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                            DetectedImageFormat.WEBP
                        } else {
                            DetectedImageFormat.PNG
                        }
                    }
                    else -> DetectedImageFormat.PNG
                }

                flipAndSavePixelLossless(
                    uri = uri,
                    sourceBytes = sourceBytes,
                    displayName = displayName,
                    targetFormat = targetFormat,
                    startMs = startMs
                )
            }
        }

    private fun tryLosslessJpegFlip(
        sourceBytes: ByteArray,
        displayName: String,
        startMs: Long,
    ): FlipSaveResult? {
        if (!NativeJpegTransformer.isAvailable()) return null

        val exifOrientation = runCatching {
            ExifInterface(ByteArrayInputStream(sourceBytes)).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        val op = OrientationMath.jpegOpForHorizontalFlip(exifOrientation)
        val transformedBytes = NativeJpegTransformer.transformLossless(sourceBytes, op)
            ?: return null

        val tempFile = File.createTempFile("retrevni_jpeg_", ".jpg", context.cacheDir)
        try {
            tempFile.writeBytes(transformedBytes)

            // Normalize EXIF orientation to NORMAL since the DCT coefficients are now
            // permanently upright and horizontally mirrored.
            runCatching {
                val exif = ExifInterface(tempFile)
                exif.setAttribute(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL.toString()
                )
                if (op.swapsDimensions) {
                    val oldW = exif.getAttribute(ExifInterface.TAG_PIXEL_X_DIMENSION)
                    val oldH = exif.getAttribute(ExifInterface.TAG_PIXEL_Y_DIMENSION)
                    if (oldW != null && oldH != null) {
                        exif.setAttribute(ExifInterface.TAG_PIXEL_X_DIMENSION, oldH)
                        exif.setAttribute(ExifInterface.TAG_PIXEL_Y_DIMENSION, oldW)
                    }
                    val imgW = exif.getAttribute(ExifInterface.TAG_IMAGE_WIDTH)
                    val imgH = exif.getAttribute(ExifInterface.TAG_IMAGE_LENGTH)
                    if (imgW != null && imgH != null) {
                        exif.setAttribute(ExifInterface.TAG_IMAGE_WIDTH, imgH)
                        exif.setAttribute(ExifInterface.TAG_IMAGE_LENGTH, imgW)
                    }
                }
                exif.saveAttributes()
            }

            val outputName = OutputNaming.buildInvertedFileName(displayName, "jpg")
            val savedUri = GallerySaver.saveImage(context, outputName, "image/jpeg") { out ->
                tempFile.inputStream().use { input -> input.copyTo(out) }
            }

            return FlipSaveResult(
                savedUri = savedUri,
                outputFileName = outputName,
                formatLabel = DetectedImageFormat.JPEG.losslessLabel,
                elapsedMs = (SystemClock.elapsedRealtime() - startMs).coerceAtLeast(1L)
            )
        } finally {
            tempFile.delete()
        }
    }

    private fun flipAndSavePixelLossless(
        uri: Uri,
        sourceBytes: ByteArray,
        displayName: String,
        targetFormat: DetectedImageFormat,
        startMs: Long,
    ): FlipSaveResult {
        var decoded: Bitmap? = null
        var flipped: Bitmap? = null
        try {
            decoded = decodeFullResolutionUpright(uri, sourceBytes)
            val flipMatrix = Matrix().apply { postScale(-1f, 1f) }
            // filter = false guarantees exact 1:1 pixel mirroring with zero interpolation blur
            flipped = Bitmap.createBitmap(
                decoded,
                0,
                0,
                decoded.width,
                decoded.height,
                flipMatrix,
                false
            )

            val outputName = OutputNaming.buildInvertedFileName(displayName, targetFormat.extension)
            val compressFormat = if (
                targetFormat == DetectedImageFormat.WEBP &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
            ) {
                Bitmap.CompressFormat.WEBP_LOSSLESS
            } else {
                Bitmap.CompressFormat.PNG
            }

            val savedUri = GallerySaver.saveImage(context, outputName, targetFormat.mimeType) { out ->
                val ok = flipped.compress(compressFormat, 100, out)
                if (!ok) {
                    throw IOException("Lossless bitmap encoding failed for $outputName")
                }
            }

            return FlipSaveResult(
                savedUri = savedUri,
                outputFileName = outputName,
                formatLabel = targetFormat.losslessLabel,
                elapsedMs = (SystemClock.elapsedRealtime() - startMs).coerceAtLeast(1L)
            )
        } finally {
            if (flipped != null && flipped !== decoded) {
                flipped.recycle()
            }
            decoded?.recycle()
        }
    }

    private fun decodeFullResolutionUpright(uri: Uri, sourceBytes: ByteArray): Bitmap {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            return ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                decoder.isMutableRequired = false
            }
        }

        val options = BitmapFactory.Options().apply {
            inScaled = false
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val raw = BitmapFactory.decodeByteArray(sourceBytes, 0, sourceBytes.size, options)
            ?: throw IOException("Could not decode image bytes")

        val exifOrientation = runCatching {
            ExifInterface(ByteArrayInputStream(sourceBytes)).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        val matrix = exifToMatrix(exifOrientation) ?: return raw
        val upright = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, false)
        if (upright !== raw) {
            raw.recycle()
        }
        return upright
    }

    private fun exifToMatrix(orientation: Int): Matrix? = when (orientation) {
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> Matrix().apply { postScale(-1f, 1f) }
        ExifInterface.ORIENTATION_ROTATE_180 -> Matrix().apply { postRotate(180f) }
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> Matrix().apply { postScale(1f, -1f) }
        ExifInterface.ORIENTATION_TRANSPOSE -> Matrix().apply {
            postRotate(90f)
            postScale(-1f, 1f)
        }
        ExifInterface.ORIENTATION_ROTATE_90 -> Matrix().apply { postRotate(90f) }
        ExifInterface.ORIENTATION_TRANSVERSE -> Matrix().apply {
            postRotate(270f)
            postScale(-1f, 1f)
        }
        ExifInterface.ORIENTATION_ROTATE_270 -> Matrix().apply { postRotate(270f) }
        else -> null
    }

    private fun queryDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        }.getOrNull()
    }
}
