package com.shivar.krishimitra.ui.scan

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

data class ProcessedScanImage(
    val base64: String,
    val localPath: String,
    val file: File,
    val sizeBytes: Int,
)

object ScanImageProcessor {
    private const val MAX_DIMENSION_PX = 960
    private const val WEBP_QUALITY = 78
    private const val SCANS_DIR_NAME = "scans"

    private fun webpCompressFormat(): Bitmap.CompressFormat =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            @Suppress("DEPRECATION")
            Bitmap.CompressFormat.WEBP
        }

    suspend fun processUri(context: Context, uri: Uri): ProcessedScanImage =
        withContext(Dispatchers.IO) {
            val orientation = runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    ExifInterface(stream).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL,
                    )
                } ?: ExifInterface.ORIENTATION_NORMAL
            }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

            // First pass: decode bounds only to keep memory footprint low on budget phones
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            val sampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, MAX_DIMENSION_PX)

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: error("Could not decode image from URI")

            try {
                val oriented = applyExifOrientation(decoded, orientation)
                try {
                    compressAndPersist(context, oriented)
                } finally {
                    if (oriented !== decoded && !oriented.isRecycled) {
                        oriented.recycle()
                    }
                }
            } finally {
                if (!decoded.isRecycled) {
                    decoded.recycle()
                }
            }
        }

    suspend fun processFile(context: Context, file: File): ProcessedScanImage =
        withContext(Dispatchers.IO) {
            val orientation = runCatching {
                ExifInterface(file.absolutePath).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )
            }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            val sampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, MAX_DIMENSION_PX)

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = BitmapFactory.decodeFile(file.absolutePath, decodeOpts)
                ?: error("Could not decode captured photo")

            try {
                val oriented = applyExifOrientation(decoded, orientation)
                try {
                    compressAndPersist(context, oriented)
                } finally {
                    if (oriented !== decoded && !oriented.isRecycled) {
                        oriented.recycle()
                    }
                }
            } finally {
                if (!decoded.isRecycled) {
                    decoded.recycle()
                }
                // Remove temporary full-resolution capture file after saving compressed copy
                runCatching { file.delete() }
            }
        }

    suspend fun processBitmap(context: Context, bitmap: Bitmap): ProcessedScanImage =
        withContext(Dispatchers.IO) {
            compressAndPersist(context, bitmap)
        }

    fun createTempCaptureFile(context: Context): File {
        val dir = ensureScansDir(context)
        return File(dir, "tmp_capture_${System.currentTimeMillis()}.jpg")
    }

    private fun compressAndPersist(context: Context, source: Bitmap): ProcessedScanImage {
        val scaled = scaleDownIfNeeded(source, MAX_DIMENSION_PX)
        val webpBytes = try {
            ByteArrayOutputStream().use { out ->
                scaled.compress(webpCompressFormat(), WEBP_QUALITY, out)
                out.toByteArray()
            }
        } finally {
            if (scaled !== source && !scaled.isRecycled) {
                scaled.recycle()
            }
        }

        val dir = ensureScansDir(context)
        val savedFile = File(dir, "scan_${System.currentTimeMillis()}.webp")
        FileOutputStream(savedFile).use { fos ->
            fos.write(webpBytes)
            fos.flush()
        }

        val base64 = Base64.encodeToString(webpBytes, Base64.NO_WRAP)
        return ProcessedScanImage(
            base64 = base64,
            localPath = savedFile.absolutePath,
            file = savedFile,
            sizeBytes = webpBytes.size,
        )
    }

    private fun ensureScansDir(context: Context): File {
        val dir = File(context.filesDir, SCANS_DIR_NAME)
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxSide: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        val longest = max(w, h)
        if (longest <= maxSide || w <= 0 || h <= 0) return bitmap

        val ratio = maxSide.toFloat() / longest.toFloat()
        val targetW = (w * ratio).roundToInt().coerceAtLeast(1)
        val targetH = (h * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }

    private fun computeInSampleSize(width: Int, height: Int, reqMax: Int): Int {
        var inSampleSize = 1
        val longest = max(width, height)
        if (longest > reqMax) {
            val half = longest / 2
            while (half / inSampleSize >= reqMax) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.preScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.preScale(-1f, 1f)
            }
            else -> return bitmap
        }
        return runCatching {
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        }.getOrDefault(bitmap)
    }
}
