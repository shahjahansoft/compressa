package com.shahjahansoft.compressa.service

import android.content.Context
import android.net.Uri
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import com.shahjahansoft.compressa.data.CompressionSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class VideoCompressorService(private val context: Context) {

    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    suspend fun compressVideo(
        inputUri: Uri,
        outputTempFile: File,
        settings: CompressionSettings,
        onProgress: (Float) -> Unit
    ): File = withContext(Dispatchers.Main) {
        if (outputTempFile.exists()) {
            outputTempFile.delete()
        }
        outputTempFile.parentFile?.mkdirs()

        // Copy input SAF URI to temporary cache file to ensure MediaExtractor / MediaCodec reliability
        val tempInputFile = withContext(Dispatchers.IO) {
            val file = File(context.cacheDir, "temp_vid_in_${System.currentTimeMillis()}.mp4")
            context.contentResolver.openInputStream(inputUri)?.use { input ->
                FileOutputStream(file).use { output ->
                    input.copyTo(output)
                }
            } ?: throw IllegalStateException("Could not read video from URI: $inputUri")
            file
        }

        try {
            val mediaItem = MediaItem.fromUri(Uri.fromFile(tempInputFile))

            val videoEffects = ArrayList<Effect>()
            val targetHeight = settings.videoResolution.height
            if (targetHeight > 0) {
                videoEffects.add(Presentation.createForHeight(targetHeight))
            }

            val editedMediaItem = EditedMediaItem.Builder(mediaItem)
                .setEffects(Effects(/* audioProcessors = */ emptyList(), /* videoEffects = */ videoEffects))
                .build()

            suspendCancellableCoroutine<File> { continuation ->
                val progressHolder = ProgressHolder()
                var progressJob: Job? = null

                val listener = object : Transformer.Listener {
                    override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                        progressJob?.cancel()
                        onProgress(1.0f)
                        if (continuation.isActive) {
                            continuation.resume(outputTempFile)
                        }
                    }

                    override fun onError(
                        composition: Composition,
                        exportResult: ExportResult,
                        exportException: ExportException
                    ) {
                        progressJob?.cancel()
                        if (continuation.isActive) {
                            continuation.resumeWithException(exportException)
                        }
                    }
                }

                val transformer = Transformer.Builder(context)
                    .setVideoMimeType(MimeTypes.VIDEO_H264)
                    .addListener(listener)
                    .build()

                continuation.invokeOnCancellation {
                    progressJob?.cancel()
                    transformer.cancel()
                }

                transformer.start(editedMediaItem, outputTempFile.absolutePath)

                progressJob = CoroutineScope(Dispatchers.Main).launch {
                    while (continuation.isActive) {
                        val progressState = transformer.getProgress(progressHolder)
                        if (progressState == Transformer.PROGRESS_STATE_AVAILABLE) {
                            val progressFraction = progressHolder.progress / 100f
                            onProgress(progressFraction.coerceIn(0f, 1f))
                        }
                        delay(200)
                    }
                }
            }
        } finally {
            withContext(Dispatchers.IO) {
                if (tempInputFile.exists()) {
                    tempInputFile.delete()
                }
            }
        }
    }
}
