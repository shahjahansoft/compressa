package com.shahjahansoft.compressa.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.shahjahansoft.compressa.data.CompressionSettings
import com.shahjahansoft.compressa.data.CompressionStatus
import com.shahjahansoft.compressa.data.MediaFileItem
import com.shahjahansoft.compressa.data.MediaType
import com.shahjahansoft.compressa.data.SaveDestination
import com.shahjahansoft.compressa.service.ImageCompressorService
import com.shahjahansoft.compressa.service.VideoCompressorService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream

data class CompressorUiState(
    val selectedFolderUri: Uri? = null,
    val selectedFolderName: String? = null,
    val mediaFiles: List<MediaFileItem> = emptyList(),
    val isScanning: Boolean = false,
    val isCompressing: Boolean = false,
    val currentCompressingIndex: Int = -1,
    val settings: CompressionSettings = CompressionSettings(),
    val showSettingsDialog: Boolean = false
) {
    val totalOriginalBytes: Long
        get() = mediaFiles.sumOf { it.originalSize }

    val totalCompressedBytes: Long
        get() = mediaFiles.sumOf { it.compressedSize ?: 0L }

    val completedCount: Int
        get() = mediaFiles.count { it.status == CompressionStatus.COMPLETED }

    val overallProgress: Float
        get() {
            if (mediaFiles.isEmpty()) return 0f
            val totalProgress = mediaFiles.sumOf { item ->
                when (item.status) {
                    CompressionStatus.COMPLETED -> 1.0
                    CompressionStatus.FAILED -> 1.0
                    CompressionStatus.COMPRESSING -> item.progress.toDouble()
                    CompressionStatus.PENDING -> 0.0
                }
            }
            return (totalProgress / mediaFiles.size).toFloat().coerceIn(0f, 1f)
        }

    val totalSpaceSavedBytes: Long
        get() {
            val completedItems = mediaFiles.filter { it.status == CompressionStatus.COMPLETED && it.compressedSize != null }
            val orig = completedItems.sumOf { it.originalSize }
            val comp = completedItems.sumOf { it.compressedSize ?: 0L }
            return (orig - comp).coerceAtLeast(0L)
        }
}

class CompressorViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(CompressorUiState())
    val uiState: StateFlow<CompressorUiState> = _uiState.asStateFlow()

    private val imageCompressorService = ImageCompressorService(application)
    private val videoCompressorService = VideoCompressorService(application)

    private var compressionJob: Job? = null

    fun onFolderSelected(folderUri: Uri) {
        val context = getApplication<Application>()

        try {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            context.contentResolver.takePersistableUriPermission(folderUri, flags)
        } catch (e: Exception) {
            // Permission might already be granted or not persistable
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isScanning = true, selectedFolderUri = folderUri) }

            val (folderName, items) = scanFolder(folderUri)

            _uiState.update {
                it.copy(
                    selectedFolderName = folderName,
                    mediaFiles = items,
                    isScanning = false,
                    isCompressing = false,
                    currentCompressingIndex = -1
                )
            }
        }
    }

    private suspend fun scanFolder(treeUri: Uri): Pair<String, List<MediaFileItem>> = withContext(Dispatchers.IO) {
        val context = getApplication<Application>()
        val rootDoc = DocumentFile.fromTreeUri(context, treeUri)
        val folderName = rootDoc?.name ?: treeUri.lastPathSegment ?: "Selected Folder"

        val fileItems = mutableListOf<MediaFileItem>()
        if (rootDoc != null && rootDoc.isDirectory) {
            val children = rootDoc.listFiles()
            for (file in children) {
                if (file.isDirectory && file.name == "compress") {
                    // Skip the 'compress' output subfolder during scanning
                    continue
                }
                if (file.isFile) {
                    val name = file.name ?: "Unknown"
                    val mime = file.type ?: getMimeFromExtension(name)
                    val mediaType = when {
                        mime.startsWith("image/") || isImageExtension(name) -> MediaType.IMAGE
                        mime.startsWith("video/") || isVideoExtension(name) -> MediaType.VIDEO
                        else -> null
                    }

                    if (mediaType != null) {
                        fileItems.add(
                            MediaFileItem(
                                id = file.uri.toString(),
                                uri = file.uri,
                                name = name,
                                mimeType = mime,
                                mediaType = mediaType,
                                originalSize = file.length()
                            )
                        )
                    }
                }
            }
        }

        folderName to fileItems
    }

    fun toggleSettingsDialog(show: Boolean) {
        _uiState.update { it.copy(showSettingsDialog = show) }
    }

    fun updateSettings(newSettings: CompressionSettings) {
        _uiState.update { it.copy(settings = newSettings) }
    }

    fun startCompression() {
        if (_uiState.value.isCompressing) return

        val folderUri = _uiState.value.selectedFolderUri ?: return

        compressionJob = viewModelScope.launch {
            _uiState.update { it.copy(isCompressing = true) }

            val context = getApplication<Application>()
            val currentSettings = _uiState.value.settings
            val rootDoc = DocumentFile.fromTreeUri(context, folderUri)

            val items = _uiState.value.mediaFiles
            for (index in items.indices) {
                val item = _uiState.value.mediaFiles.getOrNull(index) ?: continue
                if (item.status == CompressionStatus.COMPLETED) continue

                _uiState.update { state ->
                    val updatedList = state.mediaFiles.toMutableList()
                    updatedList[index] = item.copy(status = CompressionStatus.COMPRESSING, progress = 0f)
                    state.copy(mediaFiles = updatedList, currentCompressingIndex = index)
                }

                val tempOutputFile = File(context.cacheDir, "compressed_out_${System.currentTimeMillis()}_${item.name}")

                try {
                    val resultTempFile = when (item.mediaType) {
                        MediaType.IMAGE -> {
                            imageCompressorService.compressImage(
                                inputUri = item.uri,
                                outputTempFile = tempOutputFile,
                                settings = currentSettings,
                                onProgress = { progress ->
                                    updateItemProgress(index, progress)
                                }
                            )
                        }
                        MediaType.VIDEO -> {
                            videoCompressorService.compressVideo(
                                inputUri = item.uri,
                                outputTempFile = tempOutputFile,
                                settings = currentSettings,
                                onProgress = { progress ->
                                    updateItemProgress(index, progress)
                                }
                            )
                        }
                    }

                    // Save result to destination (subfolder or overwrite)
                    val (finalUri, finalSize) = saveCompressedResult(
                        context = context,
                        rootDoc = rootDoc,
                        item = item,
                        resultTempFile = resultTempFile,
                        saveDestination = currentSettings.saveDestination
                    )

                    _uiState.update { state ->
                        val updatedList = state.mediaFiles.toMutableList()
                        updatedList[index] = updatedList[index].copy(
                            status = CompressionStatus.COMPLETED,
                            progress = 1.0f,
                            compressedSize = finalSize,
                            outputUri = finalUri
                        )
                        state.copy(mediaFiles = updatedList)
                    }

                } catch (e: Exception) {
                    _uiState.update { state ->
                        val updatedList = state.mediaFiles.toMutableList()
                        updatedList[index] = updatedList[index].copy(
                            status = CompressionStatus.FAILED,
                            errorMessage = e.localizedMessage ?: "Compression failed"
                        )
                        state.copy(mediaFiles = updatedList)
                    }
                } finally {
                    if (tempOutputFile.exists()) {
                        tempOutputFile.delete()
                    }
                }
            }

            _uiState.update { it.copy(isCompressing = false, currentCompressingIndex = -1) }
        }
    }

    private suspend fun saveCompressedResult(
        context: Application,
        rootDoc: DocumentFile?,
        item: MediaFileItem,
        resultTempFile: File,
        saveDestination: SaveDestination
    ): Pair<Uri, Long> = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver

        if (saveDestination == SaveDestination.SUBFOLDER_COMPRESS && rootDoc != null) {
            val compressFolder = rootDoc.findFile("compress") ?: rootDoc.createDirectory("compress")
                ?: throw IllegalStateException("Failed to create 'compress' subfolder")

            val existingFile = compressFolder.findFile(item.name)
            val targetDoc = existingFile ?: compressFolder.createFile(item.mimeType, item.name)
                ?: throw IllegalStateException("Failed to create target file in 'compress' folder")

            resolver.openOutputStream(targetDoc.uri, "wt")?.use { out ->
                FileInputStream(resultTempFile).use { input ->
                    input.copyTo(out)
                }
            } ?: throw IllegalStateException("Could not write to destination: ${targetDoc.uri}")

            val finalSize = targetDoc.length()
            targetDoc.uri to finalSize

        } else {
            // Overwrite original file
            resolver.openOutputStream(item.uri, "wt")?.use { out ->
                FileInputStream(resultTempFile).use { input ->
                    input.copyTo(out)
                }
            } ?: throw IllegalStateException("Could not overwrite file: ${item.uri}")

            val docFile = DocumentFile.fromSingleUri(context, item.uri)
            val finalSize = docFile?.length() ?: resultTempFile.length()
            item.uri to finalSize
        }
    }

    private fun updateItemProgress(index: Int, progress: Float) {
        _uiState.update { state ->
            val updatedList = state.mediaFiles.toMutableList()
            if (index in updatedList.indices) {
                updatedList[index] = updatedList[index].copy(progress = progress)
            }
            state.copy(mediaFiles = updatedList)
        }
    }

    fun cancelCompression() {
        compressionJob?.cancel()
        _uiState.update { state ->
            val updatedList = state.mediaFiles.map { item ->
                if (item.status == CompressionStatus.COMPRESSING) {
                    item.copy(status = CompressionStatus.PENDING, progress = 0f)
                } else item
            }
            state.copy(isCompressing = false, currentCompressingIndex = -1, mediaFiles = updatedList)
        }
    }

    private fun getMimeFromExtension(filename: String): String {
        val ext = filename.substringAfterLast('.', "").lowercase()
        return when (ext) {
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "webp" -> "image/webp"
            "heic" -> "image/heic"
            "mp4" -> "video/mp4"
            "mkv" -> "video/x-matroska"
            "mov" -> "video/quicktime"
            "3gp" -> "video/3gpp"
            "avi" -> "video/x-msvideo"
            else -> "application/octet-stream"
        }
    }

    private fun isImageExtension(name: String): Boolean {
        val ext = name.substringAfterLast('.', "").lowercase()
        return ext in listOf("jpg", "jpeg", "png", "webp", "heic", "bmp")
    }

    private fun isVideoExtension(name: String): Boolean {
        val ext = name.substringAfterLast('.', "").lowercase()
        return ext in listOf("mp4", "mkv", "mov", "3gp", "webm", "avi")
    }
}
