package com.retrevni.app.storage

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.OutputStream

object GallerySaver {
    const val DEFAULT_ALBUM_NAME = "Retrevni"
    const val ALBUM_NAME = DEFAULT_ALBUM_NAME

    /**
     * Saves an image either into a user-chosen SAF document tree folder ([outputTreeUri])
     * or into Pictures/Retrevni/ via MediaStore when [outputTreeUri] is null.
     */
    fun saveImage(
        context: Context,
        displayName: String,
        mimeType: String,
        albumName: String = DEFAULT_ALBUM_NAME,
        outputTreeUri: Uri? = null,
        writer: (OutputStream) -> Unit,
    ): Uri {
        if (outputTreeUri != null) {
            return saveWithDocumentTree(context, outputTreeUri, displayName, mimeType, writer)
        }
        val cleanAlbum = RetrevniPrefsRepository.sanitizeFolderName(albumName)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            saveWithMediaStoreQ(context, displayName, mimeType, cleanAlbum, writer)
        } else {
            saveLegacyPicturesDir(context, displayName, mimeType, cleanAlbum, writer)
        }
    }

    private fun saveWithDocumentTree(
        context: Context,
        treeUri: Uri,
        displayName: String,
        mimeType: String,
        writer: (OutputStream) -> Unit,
    ): Uri {
        val resolver = context.contentResolver
        val parentDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, parentDocId)

        val createdUri = DocumentsContract.createDocument(resolver, parentDocUri, mimeType, displayName)
            ?: throw IOException("Could not create file in chosen output folder")

        try {
            resolver.openOutputStream(createdUri)?.use { out ->
                writer(out)
                out.flush()
            } ?: throw IOException("Could not open output stream in chosen folder")
            return createdUri
        } catch (t: Throwable) {
            runCatching { DocumentsContract.deleteDocument(resolver, createdUri) }
            throw t
        }
    }

    private fun saveWithMediaStoreQ(
        context: Context,
        displayName: String,
        mimeType: String,
        albumName: String,
        writer: (OutputStream) -> Unit,
    ): Uri {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
            put(MediaStore.Images.Media.MIME_TYPE, mimeType)
            put(
                MediaStore.Images.Media.RELATIVE_PATH,
                "${Environment.DIRECTORY_PICTURES}/$albumName"
            )
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }

        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: throw IOException("Could not create MediaStore entry for $displayName")

        try {
            resolver.openOutputStream(uri)?.use { out ->
                writer(out)
                out.flush()
            } ?: throw IOException("Could not open output stream for $uri")

            val done = ContentValues().apply {
                put(MediaStore.Images.Media.IS_PENDING, 0)
            }
            resolver.update(uri, done, null, null)
            return uri
        } catch (t: Throwable) {
            runCatching { resolver.delete(uri, null, null) }
            throw t
        }
    }

    @Suppress("DEPRECATION")
    private fun saveLegacyPicturesDir(
        context: Context,
        displayName: String,
        mimeType: String,
        albumName: String,
        writer: (OutputStream) -> Unit,
    ): Uri {
        val picturesDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
        val albumDir = File(picturesDir, albumName)
        if (!albumDir.exists() && !albumDir.mkdirs()) {
            throw IOException("Could not create album directory: ${albumDir.absolutePath}")
        }

        val targetFile = resolveUniqueFile(albumDir, displayName)
        try {
            FileOutputStream(targetFile).use { out ->
                writer(out)
                out.flush()
            }
        } catch (t: Throwable) {
            targetFile.delete()
            throw t
        }

        MediaScannerConnection.scanFile(
            context,
            arrayOf(targetFile.absolutePath),
            arrayOf(mimeType),
            null
        )
        return Uri.fromFile(targetFile)
    }

    private fun resolveUniqueFile(dir: File, fileName: String): File {
        var candidate = File(dir, fileName)
        if (!candidate.exists()) return candidate

        val dot = fileName.lastIndexOf('.')
        val base = if (dot > 0) fileName.substring(0, dot) else fileName
        val ext = if (dot > 0) fileName.substring(dot) else ""
        var counter = 1
        while (candidate.exists()) {
            candidate = File(dir, "${base}_$counter$ext")
            counter++
        }
        return candidate
    }
}
