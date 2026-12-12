package com.shahjahansoft.compressa.service

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import com.shahjahansoft.compressa.data.CompressionSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

class ImageCompressorService(private val context: Context) {

    suspend fun compressImage(
        inputUri: Uri,
        outputTempFile: File,
        settings: CompressionSettings,
        onProgress: (Float) -> Unit
    ): File = withContext(Dispatchers.IO) {
        onProgress(0.1f)

        // Step 1: Copy SAF URI to a temporary cache file to ensure stream stability & EXIF access
        val tempInputFile = File(context.cacheDir, "temp_img_in_${System.currentTimeMillis()}.tmp")
        try {
            context.contentResolver.openInputStream(inputUri)?.use { input ->
                FileOutputStream(tempInputFile).use { output ->
                    input.copyTo(output)
                }
            } ?: throw IllegalStateException("Could not read image from URI: $inputUri")

            onProgress(0.2f)

            // Step 2: Decode bounds
            val boundsOptions = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            BitmapFactory.decodeFile(tempInputFile.absolutePath, boundsOptions)

            val rawWidth = boundsOptions.outWidth
            val rawHeight = boundsOptions.outHeight

            if (rawWidth <= 0 || rawHeight <= 0) {
                throw IllegalArgumentException("Invalid image file or unsupported format ($rawWidth x $rawHeight)")
            }

            onProgress(0.3f)

            // Step 3: Compute target width and height based on scale percent & max dimension settings
            val scaleFactor = (settings.imageScalePercent.coerceIn(10, 100) / 100.0f)
            var targetWidth = (rawWidth * scaleFactor).roundToInt().coerceAtLeast(1)
            var targetHeight = (rawHeight * scaleFactor).roundToInt().coerceAtLeast(1)

            val maxPx = settings.imageMaxDimension.maxPx
            if (maxPx > 0) {
                val currentMax = max(targetWidth, targetHeight)
                if (currentMax > maxPx) {
                    val fitScale = maxPx.toFloat() / currentMax.toFloat()
                    targetWidth = (targetWidth * fitScale).roundToInt().coerceAtLeast(1)
                    targetHeight = (targetHeight * fitScale).roundToInt().coerceAtLeast(1)
                }
            }

            // Step 4: Compute sample size to avoid OOM
            var sampleSize = 1
            while ((rawWidth / (sampleSize * 2)) >= targetWidth && (rawHeight / (sampleSize * 2)) >= targetHeight) {
                sampleSize *= 2
            }

            val decodeOptions = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }

            var decodedBitmap = BitmapFactory.decodeFile(tempInputFile.absolutePath, decodeOptions)
                ?: throw IllegalStateException("Failed to decode image file")

            onProgress(0.5f)

            // Step 5: Handle EXIF orientation rotation
            val degrees = getExifRotationDegrees(tempInputFile)
            if (degrees != 0) {
                val matrix = Matrix().apply { postRotate(degrees.toFloat()) }
                val rotated = Bitmap.createBitmap(
                    decodedBitmap, 0, 0,
                    decodedBitmap.width, decodedBitmap.height,
                    matrix, true
                )
                if (rotated != decodedBitmap) {
                    decodedBitmap.recycle()
                    decodedBitmap = rotated
                }
            }

            onProgress(0.7f)

            // Step 6: Scale bitmap if needed to exact target dimensions
            if (decodedBitmap.width != targetWidth || decodedBitmap.height != targetHeight) {
                val scaled = Bitmap.createScaledBitmap(decodedBitmap, targetWidth, targetHeight, true)
                if (scaled != decodedBitmap) {
                    decodedBitmap.recycle()
                    decodedBitmap = scaled
                }
            }

            onProgress(0.85f)

            // Step 7: Compress to output file
            if (outputTempFile.exists()) {
                outputTempFile.delete()
            }
            outputTempFile.parentFile?.mkdirs()

            FileOutputStream(outputTempFile).use { out ->
                val quality = settings.imageQuality.coerceIn(10, 100)
                val isPng = tempInputFile.name.lowercase().endsWith(".png")
                val format = if (isPng && quality == 100) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
                val success = decodedBitmap.compress(format, quality, out)
                if (!success) {
                    throw IllegalStateException("Failed to compress bitmap")
                }
            }

            decodedBitmap.recycle()
            onProgress(1.0f)

            outputTempFile

        } finally {
            if (tempInputFile.exists()) {
                tempInputFile.delete()
            }
        }
    }

    private fun getExifRotationDegrees(file: File): Int {
        return try {
            val exif = ExifInterface(file.absolutePath)
            when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90
                ExifInterface.ORIENTATION_ROTATE_180 -> 180
                ExifInterface.ORIENTATION_ROTATE_270 -> 270
                else -> 0
            }
        } catch (e: Exception) {
            0
        }
    }
}
