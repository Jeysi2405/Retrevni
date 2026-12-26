package com.retrevni.app.engine

import java.util.Locale
import kotlin.math.roundToInt

data class PhotoExifDetails(
    val displayName: String,
    val width: Int = 0,
    val height: Int = 0,
    val fileSizeBytes: Long = 0L,
    val formatLabel: String = "Image",
    val dateTakenMillis: Long = 0L,
    val cameraMake: String? = null,
    val cameraModel: String? = null,
    val lensModel: String? = null,
    val focalLength: String? = null,
    val aperture: String? = null,
    val shutterSpeed: String? = null,
    val iso: String? = null,
    val hasGps: Boolean = false,
    val orientationLabel: String? = null,
    val software: String? = null,
) {
    val cameraDisplayName: String?
        get() = PhotoInfoFormatter.formatCameraName(cameraMake, cameraModel)

    val exposureSummary: String?
        get() {
            val parts = listOfNotNull(
                aperture?.let { "f/$it" },
                shutterSpeed,
                iso?.let { "ISO $it" },
                focalLength
            )
            return if (parts.isEmpty()) null else parts.joinToString(" · ")
        }

    val hasAnyExifDetails: Boolean
        get() = cameraDisplayName != null ||
            lensModel != null ||
            exposureSummary != null ||
            hasGps ||
            software != null
}

object PhotoInfoFormatter {

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return "Unknown"
        val kb = 1024.0
        val mb = kb * 1024.0
        val gb = mb * 1024.0
        return when {
            bytes >= gb -> String.format(Locale.US, "%.2f GB", bytes / gb)
            bytes >= mb -> String.format(Locale.US, "%.2f MB", bytes / mb)
            bytes >= kb -> String.format(Locale.US, "%.1f KB", bytes / kb)
            else -> "$bytes B"
        }
    }

    fun formatCameraName(make: String?, model: String?): String? {
        val cleanMake = make?.trim().orEmpty()
        val cleanModel = model?.trim().orEmpty()
        if (cleanMake.isEmpty() && cleanModel.isEmpty()) return null
        if (cleanMake.isEmpty()) return cleanModel
        if (cleanModel.isEmpty()) return cleanMake
        return if (cleanModel.startsWith(cleanMake, ignoreCase = true)) {
            cleanModel
        } else {
            "$cleanMake $cleanModel"
        }
    }

    fun formatShutterSpeed(rawSeconds: String?): String? {
        val value = rawSeconds?.trim()?.toDoubleOrNull() ?: return null
        if (value <= 0.0) return null
        return if (value >= 1.0) {
            if (value == value.roundToInt().toDouble()) {
                "${value.roundToInt()}s"
            } else {
                String.format(Locale.US, "%.1fs", value)
            }
        } else {
            val denom = (1.0 / value).roundToInt().coerceAtLeast(1)
            "1/${denom}s"
        }
    }

    fun formatAperture(rawFNumber: String?): String? {
        val value = rawFNumber?.trim()?.toDoubleOrNull() ?: return null
        if (value <= 0.0) return null
        return if (value == value.roundToInt().toDouble()) {
            value.roundToInt().toString()
        } else {
            String.format(Locale.US, "%.1f", value)
        }
    }

    fun formatFocalLength(rawRational: String?): String? {
        val trimmed = rawRational?.trim().orEmpty()
        if (trimmed.isEmpty()) return null
        val mm = if ('/' in trimmed) {
            val parts = trimmed.split('/')
            val num = parts.getOrNull(0)?.toDoubleOrNull()
            val den = parts.getOrNull(1)?.toDoubleOrNull()
            if (num != null && den != null && den > 0.0) num / den else null
        } else {
            trimmed.toDoubleOrNull()
        } ?: return null
        if (mm <= 0.0) return null
        return if (mm == mm.roundToInt().toDouble()) {
            "${mm.roundToInt()}mm"
        } else {
            String.format(Locale.US, "%.1fmm", mm)
        }
    }
}
