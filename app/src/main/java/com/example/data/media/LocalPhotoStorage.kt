package com.example.data.media

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

data class ImportedPhotoResult(
    val fileName: String,
    val localPath: String,
    val thumbnailPath: String,
    val mimeType: String,
    val fileSizeBytes: Long
)

/**
 * Manages app-private photo copies and downsampled thumbnails for fast large-gallery grids.
 * Works purely with Android Photo Picker content URIs (zero storage permissions required).
 */
class LocalPhotoStorage(private val context: Context) {

    suspend fun importPickedPhoto(
        sourceUri: Uri,
        eventId: String,
        folderSegment: String
    ): ImportedPhotoResult = withContext(Dispatchers.IO) {
        val safeEventId = eventId.filter { it.isLetterOrDigit() || it == '-' || it == '_' }
        val safeFolder = folderSegment.filter { it.isLetterOrDigit() || it == '-' || it == '_' }
        val baseDir = File(context.filesDir, "galleries/$safeEventId/$safeFolder").apply { mkdirs() }
        val thumbDir = File(context.filesDir, "galleries/$safeEventId/thumbs").apply { mkdirs() }

        val originalName = queryDisplayName(sourceUri) ?: "IMG_${System.currentTimeMillis()}.jpg"
        val mimeType = context.contentResolver.getType(sourceUri) ?: "image/jpeg"
        val ext = when {
            mimeType.contains("png", ignoreCase = true) -> "png"
            mimeType.contains("webp", ignoreCase = true) -> "webp"
            else -> "jpg"
        }
        val uniqueId = UUID.randomUUID().toString().take(8)
        val destFile = File(baseDir, "${uniqueId}_${sanitizeFileName(originalName, ext)}")

        context.contentResolver.openInputStream(sourceUri)?.use { input ->
            FileOutputStream(destFile).use { output ->
                input.copyTo(output, bufferSize = 64 * 1024)
            }
        } ?: throw IllegalStateException("Unable to read selected image from Photo Picker.")

        val thumbFile = File(thumbDir, "thumb_${uniqueId}.jpg")
        createDownsampledThumbnail(destFile, thumbFile, maxDimPx = 480)

        ImportedPhotoResult(
            fileName = originalName,
            localPath = destFile.absolutePath,
            thumbnailPath = if (thumbFile.exists()) thumbFile.absolutePath else destFile.absolutePath,
            mimeType = mimeType,
            fileSizeBytes = destFile.length()
        )
    }

    suspend fun importStudioLogo(sourceUri: Uri, photographerId: String): String =
        withContext(Dispatchers.IO) {
            val safeId = photographerId.filter { it.isLetterOrDigit() || it == '-' || it == '_' }
            val logoDir = File(context.filesDir, "galleries/studio_logos").apply { mkdirs() }
            val destFile = File(logoDir, "logo_${safeId}.jpg")
            val tempFile = File(logoDir, "tmp_${safeId}.img")
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(tempFile).use { output -> input.copyTo(output) }
            } ?: throw IllegalStateException("Unable to read selected logo.")
            createDownsampledThumbnail(tempFile, destFile, maxDimPx = 512)
            tempFile.delete()
            destFile.absolutePath
        }

    fun getShareableUri(localPath: String): Uri? {
        val file = File(localPath)
        if (!file.exists()) return null
        return try {
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun createDownsampledThumbnail(sourceFile: File, destFile: File, maxDimPx: Int) {
        try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(sourceFile.absolutePath, bounds)
            val width = bounds.outWidth
            val height = bounds.outHeight
            if (width <= 0 || height <= 0) return

            var sampleSize = 1
            while ((width / sampleSize) > maxDimPx * 2 || (height / sampleSize) > maxDimPx * 2) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            val decoded = BitmapFactory.decodeFile(sourceFile.absolutePath, decodeOpts) ?: return
            val scale = minOf(1f, maxDimPx.toFloat() / maxOf(decoded.width, decoded.height))
            val scaled = if (scale < 1f) {
                Bitmap.createScaledBitmap(
                    decoded,
                    (decoded.width * scale).toInt().coerceAtLeast(1),
                    (decoded.height * scale).toInt().coerceAtLeast(1),
                    true
                )
            } else {
                decoded
            }
            FileOutputStream(destFile).use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
            }
            if (scaled !== decoded) scaled.recycle()
            decoded.recycle()
        } catch (_: Exception) {
            // Fallback to original file if thumbnail generation fails
        }
    }

    private fun queryDisplayName(uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) cursor.getString(idx) else null
                    } else null
                }
        } catch (_: Exception) {
            null
        }
    }

    private fun sanitizeFileName(raw: String, fallbackExt: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(80)
        return if (cleaned.contains(".")) cleaned else "$cleaned.$fallbackExt"
    }
}

/**
 * Posts optional local Android status-bar notifications when the user enables device alerts.
 */
class StudioNotificationDispatcher(private val context: Context) {
    companion object {
        private const val CHANNEL_ID = "photo_select_pro_alerts"
    }

    fun postLocalAlert(title: String, body: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Photo Select Pro Updates",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Gallery creation, uploads, client selections, and album status alerts"
            }
            manager.createNotificationChannel(channel)
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        try {
            NotificationManagerCompat.from(context)
                .notify((System.currentTimeMillis() % Int.MAX_VALUE).toInt(), notification)
        } catch (_: SecurityException) {
            // Ignored when runtime permission is not granted
        }
    }
}
