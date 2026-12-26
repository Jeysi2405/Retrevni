package com.retrevni.app.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.exifinterface.media.ExifInterface
import com.retrevni.app.storage.FilenameFormat
import com.retrevni.app.storage.GallerySaver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Locale

data class PhotoMetadata(
    val displayName: String,
    val width: Int,
    val height: Int,
    val format: DetectedImageFormat,
    val dateTakenMillis: Long = 0L,
)

data class FlipSaveResult(
    val savedUri: Uri,
    val outputFileName: String,
    val formatLabel: String,
    val elapsedMs: Long,
)

data class SaveOptions(
    val userTransform: JpegTransformOp = JpegTransformOp.HFLIP,
    val stripExifMetadata: Boolean = false,
    val outputTreeUri: Uri? = null,
    val filenameFormat: FilenameFormat = FilenameFormat.PREFIX_RETREVNI,
)

class LosslessFlipEngine(private val context: Context) {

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

        var exifOrientation = ExifInterface.ORIENTATION_NORMAL
        var exifDateMillis = 0L
        runCatching {
            resolver.openInputStream(uri)?.use { input ->
                val exif = ExifInterface(input)
                exifOrientation = exif.getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
                val rawDate = exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)
                    ?: exif.getAttribute(ExifInterface.TAG_DATETIME_DIGITIZED)
                    ?: exif.getAttribute(ExifInterface.TAG_DATETIME)
                if (!rawDate.isNullOrBlank()) {
                    exifDateMillis = parseExifDateMillis(rawDate)
                }
            }
        }

        val dateTakenMillis = if (exifDateMillis > 0L) exifDateMillis else queryDateTakenMillis(uri)

        val (width, height) = OrientationMath.displayDimensions(
            rawWidth = options.outWidth.coerceAtLeast(0),
            rawHeight = options.outHeight.coerceAtLeast(0),
            exifOrientation = exifOrientation
        )

        PhotoMetadata(
            displayName = displayName,
            width = width,
            height = height,
            format = format,
            dateTakenMillis = dateTakenMillis
        )
    }

    private fun parseExifDateMillis(raw: String): Long {
        return runCatching {
            val fmt = SimpleDateFormat("yyyy:MM:dd HH:mm:ss", Locale.US)
            fmt.parse(raw.trim())?.time ?: 0L
        }.getOrDefault(0L)
    }

    private fun queryDateTakenMillis(uri: Uri): Long {
        return runCatching {
            val cols = arrayOf(
                MediaStore.Images.Media.DATE_TAKEN,
                MediaStore.Images.Media.DATE_MODIFIED,
                MediaStore.Images.Media.DATE_ADDED,
                DocumentsContract.Document.COLUMN_LAST_MODIFIED
            )
            context.contentResolver.query(uri, cols, null, null, null)?.use { cursor ->
                if (!cursor.moveToFirst()) return@use 0L
                val takenCol = cursor.getColumnIndex(MediaStore.Images.Media.DATE_TAKEN)
                if (takenCol >= 0) {
                    val taken = cursor.getLong(takenCol)
                    if (taken > 0L) return@use taken
                }
                val docModCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
                if (docModCol >= 0) {
                    val mod = cursor.getLong(docModCol)
                    if (mod > 0L) return@use mod
                }
                val modCol = cursor.getColumnIndex(MediaStore.Images.Media.DATE_MODIFIED)
                if (modCol >= 0) {
                    val modSec = cursor.getLong(modCol)
                    if (modSec > 0L) return@use modSec * 1000L
                }
                val addCol = cursor.getColumnIndex(MediaStore.Images.Media.DATE_ADDED)
                if (addCol >= 0) {
                    val addSec = cursor.getLong(addCol)
                    if (addSec > 0L) return@use addSec * 1000L
                }
                0L
            } ?: 0L
        }.getOrDefault(0L)
    }

    /**
     * Performs a true lossless D4 transform (horizontal/vertical mirror, 90°/180°/270° rotate)
     * with optional EXIF metadata stripping and custom folder/filename formatting.
     */
    suspend fun transformAndSave(
        uri: Uri,
        displayNameHint: String? = null,
        saveOptions: SaveOptions = SaveOptions(),
    ): FlipSaveResult = withContext(Dispatchers.IO) {
        exportSemaphore.withPermit {
            val startMs = SystemClock.elapsedRealtime()
            val resolver = context.contentResolver
            val displayName = displayNameHint ?: queryDisplayName(uri) ?: "photo.jpg"
            val mimeType = resolver.getType(uri)

            val sourceBytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                ?: throw IOException("Unable to read selected photo")

            val detected = ImageFormatDetector.detect(sourceBytes, mimeType)

            if (detected == DetectedImageFormat.JPEG) {
                val jpegResult = tryLosslessJpegTransform(sourceBytes, displayName, saveOptions, startMs)
                if (jpegResult != null) {
                    return@withPermit jpegResult
                }
                return@withPermit transformAndSavePixelLossless(
                    uri = uri,
                    sourceBytes = sourceBytes,
                    displayName = displayName,
                    targetFormat = DetectedImageFormat.PNG,
                    saveOptions = saveOptions,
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

            transformAndSavePixelLossless(
                uri = uri,
                sourceBytes = sourceBytes,
                displayName = displayName,
                targetFormat = targetFormat,
                saveOptions = saveOptions,
                startMs = startMs
            )
        }
    }

    private fun tryLosslessJpegTransform(
        sourceBytes: ByteArray,
        displayName: String,
        saveOptions: SaveOptions,
        startMs: Long,
    ): FlipSaveResult? {
        if (!NativeJpegTransformer.isAvailable()) return null

        val exifOrientation = runCatching {
            ExifInterface(ByteArrayInputStream(sourceBytes)).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        val op = OrientationMath.jpegOpForUserTransform(exifOrientation, saveOptions.userTransform)
        val transformedBytes = NativeJpegTransformer.transformLossless(
            jpegBytes = sourceBytes,
            op = op,
            stripMetadata = saveOptions.stripExifMetadata
        ) ?: return null

        val tempFile = File.createTempFile("retrevni_jpeg_", ".jpg", context.cacheDir)
        try {
            tempFile.writeBytes(transformedBytes)

            // Only update EXIF orientation when metadata is preserved.
            // When stripExifMetadata is enabled, TJXOPT_COPYNONE already stripped all APP/EXIF segments.
            if (!saveOptions.stripExifMetadata) {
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
            }

            val outputName = OutputNaming.buildOutputFileName(
                sourceDisplayName = displayName,
                targetExtension = "jpg",
                format = saveOptions.filenameFormat
            )
            val savedUri = GallerySaver.saveImage(
                context = context,
                displayName = outputName,
                mimeType = "image/jpeg",
                outputTreeUri = saveOptions.outputTreeUri
            ) { out ->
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

    private fun transformAndSavePixelLossless(
        uri: Uri,
        sourceBytes: ByteArray,
        displayName: String,
        targetFormat: DetectedImageFormat,
        saveOptions: SaveOptions,
        startMs: Long,
    ): FlipSaveResult {
        var decoded: Bitmap? = null
        var transformed: Bitmap? = null
        try {
            decoded = decodeFullResolutionUpright(uri, sourceBytes)
            val matrix = opToMatrix(saveOptions.userTransform)
            transformed = if (matrix != null) {
                Bitmap.createBitmap(
                    decoded,
                    0,
                    0,
                    decoded.width,
                    decoded.height,
                    matrix,
                    false
                )
            } else {
                decoded
            }

            val outputName = OutputNaming.buildOutputFileName(
                sourceDisplayName = displayName,
                targetExtension = targetFormat.extension,
                format = saveOptions.filenameFormat
            )
            val compressFormat = if (
                targetFormat == DetectedImageFormat.WEBP &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
            ) {
                Bitmap.CompressFormat.WEBP_LOSSLESS
            } else {
                Bitmap.CompressFormat.PNG
            }

            val savedUri = GallerySaver.saveImage(
                context = context,
                displayName = outputName,
                mimeType = targetFormat.mimeType,
                outputTreeUri = saveOptions.outputTreeUri
            ) { out ->
                val ok = transformed.compress(compressFormat, 100, out)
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
            if (transformed != null && transformed !== decoded) {
                transformed.recycle()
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

        val matrix = opToMatrix(OrientationMath.exifToOp(exifOrientation)) ?: return raw
        val upright = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, false)
        if (upright !== raw) {
            raw.recycle()
        }
        return upright
    }

    private fun opToMatrix(op: JpegTransformOp): Matrix? {
        if (op == JpegTransformOp.NONE) return null
        val layer = OrientationMath.toLayerTransform(op)
        return Matrix().apply {
            if (layer.scaleX != 1f || layer.scaleY != 1f) {
                postScale(layer.scaleX, layer.scaleY)
            }
            if (layer.rotationZ != 0f) {
                postRotate(layer.rotationZ)
            }
        }
    }

    suspend fun inspectPhotoExif(uri: Uri): PhotoExifDetails = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val displayName = queryDisplayName(uri) ?: "photo.jpg"
        val fileSizeBytes = queryFileSize(uri)
        val mimeType = resolver.getType(uri)

        val header = ByteArray(16)
        val headerRead = resolver.openInputStream(uri)?.use { it.read(header) } ?: 0
        val format = ImageFormatDetector.detect(
            headerBytes = if (headerRead > 0) header.copyOf(headerRead) else ByteArray(0),
            mimeType = mimeType
        )

        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }

        var exifOrientation = ExifInterface.ORIENTATION_NORMAL
        var exifDateMillis = 0L
        var make: String? = null
        var model: String? = null
        var lens: String? = null
        var focalLength: String? = null
        var aperture: String? = null
        var shutter: String? = null
        var iso: String? = null
        var hasGps = false
        var software: String? = null

        runCatching {
            resolver.openInputStream(uri)?.use { input ->
                val exif = ExifInterface(input)
                exifOrientation = exif.getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
                val rawDate = exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)
                    ?: exif.getAttribute(ExifInterface.TAG_DATETIME_DIGITIZED)
                    ?: exif.getAttribute(ExifInterface.TAG_DATETIME)
                if (!rawDate.isNullOrBlank()) {
                    exifDateMillis = parseExifDateMillis(rawDate)
                }
                make = exif.getAttribute(ExifInterface.TAG_MAKE)?.trim()?.takeIf { it.isNotEmpty() }
                model = exif.getAttribute(ExifInterface.TAG_MODEL)?.trim()?.takeIf { it.isNotEmpty() }
                lens = exif.getAttribute(ExifInterface.TAG_LENS_MODEL)?.trim()?.takeIf { it.isNotEmpty() }
                focalLength = PhotoInfoFormatter.formatFocalLength(
                    exif.getAttribute(ExifInterface.TAG_FOCAL_LENGTH)
                )
                aperture = PhotoInfoFormatter.formatAperture(
                    exif.getAttribute(ExifInterface.TAG_F_NUMBER)
                        ?: exif.getAttribute(ExifInterface.TAG_APERTURE_VALUE)
                )
                shutter = PhotoInfoFormatter.formatShutterSpeed(
                    exif.getAttribute(ExifInterface.TAG_EXPOSURE_TIME)
                )
                iso = (exif.getAttribute(ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY)
                    ?: exif.getAttribute(ExifInterface.TAG_ISO_SPEED))
                    ?.trim()
                    ?.takeIf { it.isNotEmpty() }
                hasGps = exif.latLong != null ||
                    !exif.getAttribute(ExifInterface.TAG_GPS_LATITUDE).isNullOrBlank()
                software = exif.getAttribute(ExifInterface.TAG_SOFTWARE)?.trim()?.takeIf { it.isNotEmpty() }
            }
        }

        val dateTakenMillis = if (exifDateMillis > 0L) exifDateMillis else queryDateTakenMillis(uri)
        val (width, height) = OrientationMath.displayDimensions(
            rawWidth = options.outWidth.coerceAtLeast(0),
            rawHeight = options.outHeight.coerceAtLeast(0),
            exifOrientation = exifOrientation
        )

        PhotoExifDetails(
            displayName = displayName,
            width = width,
            height = height,
            fileSizeBytes = fileSizeBytes,
            formatLabel = format.extension.uppercase(),
            dateTakenMillis = dateTakenMillis,
            cameraMake = make,
            cameraModel = model,
            lensModel = lens,
            focalLength = focalLength,
            aperture = aperture,
            shutterSpeed = shutter,
            iso = iso,
            hasGps = hasGps,
            software = software
        )
    }

    private fun queryFileSize(uri: Uri): Long {
        val queried = runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.SIZE),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst() && !cursor.isNull(0)) cursor.getLong(0) else 0L
            } ?: 0L
        }.getOrDefault(0L)
        if (queried > 0L) return queried
        return runCatching {
            context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: 0L
        }.getOrDefault(0L).coerceAtLeast(0L)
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
