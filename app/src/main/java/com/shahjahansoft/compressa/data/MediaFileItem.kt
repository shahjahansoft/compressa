package com.shahjahansoft.compressa.data

import android.net.Uri

enum class MediaType {
    IMAGE,
    VIDEO
}

enum class CompressionStatus {
    PENDING,
    COMPRESSING,
    COMPLETED,
    FAILED
}

enum class SaveDestination {
    SUBFOLDER_COMPRESS,
    OVERWRITE_ORIGINAL
}

enum class VideoResolution(val label: String, val height: Int) {
    ORIGINAL("Original", 0),
    RES_1080P("1080p", 1080),
    RES_720P("720p", 720),
    RES_480P("480p", 480),
    RES_360P("360p", 360),
    RES_240P("240p", 240)
}

enum class ImageMaxDimension(val label: String, val maxPx: Int) {
    ORIGINAL("Original", 0),
    PX_3840("4K (3840px)", 3840),
    PX_1920("1080p (1920px)", 1920),
    PX_1280("720p (1280px)", 1280),
    PX_854("480p (854px)", 854)
}

data class MediaFileItem(
    val id: String,
    val uri: Uri,
    val name: String,
    val mimeType: String,
    val mediaType: MediaType,
    val originalSize: Long,
    val compressedSize: Long? = null,
    val status: CompressionStatus = CompressionStatus.PENDING,
    val progress: Float = 0f,
    val outputUri: Uri? = null,
    val errorMessage: String? = null
) {
    val reductionPercentage: Int
        get() {
            if (compressedSize == null || originalSize <= 0) return 0
            val saved = originalSize - compressedSize
            return if (saved > 0) ((saved.toDouble() / originalSize.toDouble()) * 100).toInt() else 0
        }
}

data class CompressionSettings(
    // Image Settings
    val imageQuality: Int = 80,                         // 10..100 %
    val imageScalePercent: Int = 100,                   // 10..100 % resolution scale
    val imageMaxDimension: ImageMaxDimension = ImageMaxDimension.ORIGINAL,

    // Video Settings
    val videoResolution: VideoResolution = VideoResolution.RES_720P,
    val videoBitrateKbps: Int = 2500,                    // 500..10000 Kbps

    // Destination
    val saveDestination: SaveDestination = SaveDestination.SUBFOLDER_COMPRESS
)
