package com.shahjahansoft.compressa.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shahjahansoft.compressa.data.CompressionSettings
import com.shahjahansoft.compressa.data.CompressionStatus
import com.shahjahansoft.compressa.data.ImageMaxDimension
import com.shahjahansoft.compressa.data.MediaFileItem
import com.shahjahansoft.compressa.data.MediaType
import com.shahjahansoft.compressa.data.SaveDestination
import com.shahjahansoft.compressa.data.VideoResolution
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompressorScreen(
    viewModel: CompressorViewModel,
    onSelectFolderClick: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Compressa",
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp
                    )
                },
                actions = {
                    IconButton(onClick = { viewModel.toggleSettingsDialog(true) }) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        },
        bottomBar = {
            if (uiState.mediaFiles.isNotEmpty()) {
                Surface(
                    shadowElevation = 8.dp,
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (uiState.isCompressing) {
                            Button(
                                onClick = { viewModel.cancelCompression() },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Stop, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Cancel Compression")
                            }
                        } else {
                            Button(
                                onClick = { viewModel.startCompression() },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Start Compression (${uiState.mediaFiles.size} files)")
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            // Branding Header Card (Compressa - Compress Videos and Images in Folder (Bulk) - Made By Shahjahan Soft)
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Compressa",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Compress Videos and Images in Folder (Bulk)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Made By Shahjahan Soft",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Folder Selector Header Card
            FolderSelectionCard(
                folderName = uiState.selectedFolderName,
                isScanning = uiState.isScanning,
                imageCount = uiState.mediaFiles.count { it.mediaType == MediaType.IMAGE },
                videoCount = uiState.mediaFiles.count { it.mediaType == MediaType.VIDEO },
                onSelectFolderClick = onSelectFolderClick
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Overall Summary Dashboard Card
            if (uiState.mediaFiles.isNotEmpty()) {
                SummaryCard(uiState = uiState)
                Spacer(modifier = Modifier.height(12.dp))
            }

            // File List
            if (uiState.isScanning) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Scanning folder for media files...")
                    }
                }
            } else if (uiState.mediaFiles.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (uiState.selectedFolderUri == null)
                            "Tap 'Select Folder' above to get started"
                        else
                            "No image or video files found in selected folder",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(uiState.mediaFiles, key = { it.id }) { item ->
                        MediaFileRow(item = item)
                    }
                }
            }
        }
    }

    if (uiState.showSettingsDialog) {
        CompressionSettingsDialog(
            settings = uiState.settings,
            onDismiss = { viewModel.toggleSettingsDialog(false) },
            onSave = { newSettings ->
                viewModel.updateSettings(newSettings)
                viewModel.toggleSettingsDialog(false)
            }
        )
    }
}

@Composable
fun FolderSelectionCard(
    folderName: String?,
    isScanning: Boolean,
    imageCount: Int,
    videoCount: Int,
    onSelectFolderClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Default.FolderOpen,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = folderName ?: "No Folder Selected",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 16.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (folderName != null && !isScanning) {
                            Text(
                                text = "$imageCount Images • $videoCount Videos",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                OutlinedButton(onClick = onSelectFolderClick) {
                    Text("Select Folder")
                }
            }
        }
    }
}

@Composable
fun SummaryCard(uiState: CompressorUiState) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Total Space Saved",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                    )
                    Text(
                        text = formatFileSize(uiState.totalSpaceSavedBytes),
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Progress",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                    )
                    Text(
                        text = "${uiState.completedCount}/${uiState.mediaFiles.size} files",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            if (uiState.isCompressing || uiState.completedCount > 0) {
                Spacer(modifier = Modifier.height(12.dp))
                LinearProgressIndicator(
                    progress = { uiState.overallProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
            }
        }
    }
}

@Composable
fun MediaFileRow(item: MediaFileItem) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Type Icon
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            if (item.mediaType == MediaType.IMAGE)
                                MaterialTheme.colorScheme.primaryContainer
                            else
                                MaterialTheme.colorScheme.tertiaryContainer
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (item.mediaType == MediaType.IMAGE) Icons.Default.Image else Icons.Default.Movie,
                        contentDescription = null,
                        tint = if (item.mediaType == MediaType.IMAGE)
                            MaterialTheme.colorScheme.onPrimaryContainer
                        else
                            MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                // File Details
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.name,
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row {
                        Text(
                            text = formatFileSize(item.originalSize),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (item.compressedSize != null) {
                            Text(
                                text = " → ${formatFileSize(item.compressedSize)}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // Status Indicator
                when (item.status) {
                    CompressionStatus.PENDING -> {
                        Text(
                            text = "Pending",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                    CompressionStatus.COMPRESSING -> {
                        CircularProgressIndicator(
                            progress = { item.progress },
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.dp
                        )
                    }
                    CompressionStatus.COMPLETED -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "-${item.reductionPercentage}%",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF2E7D32)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = Color(0xFF2E7D32),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    CompressionStatus.FAILED -> {
                        Icon(
                            imageVector = Icons.Default.Error,
                            contentDescription = item.errorMessage,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            AnimatedVisibility(visible = item.status == CompressionStatus.COMPRESSING) {
                Column {
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { item.progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun CompressionSettingsDialog(
    settings: CompressionSettings,
    onDismiss: () -> Unit,
    onSave: (CompressionSettings) -> Unit
) {
    // Image State
    var imageQuality by remember { mutableFloatStateOf(settings.imageQuality.toFloat()) }
    var imageScalePercent by remember { mutableFloatStateOf(settings.imageScalePercent.toFloat()) }
    var imageMaxDimension by remember { mutableStateOf(settings.imageMaxDimension) }

    // Video State
    var videoResolution by remember { mutableStateOf(settings.videoResolution) }
    var videoBitrateKbps by remember { mutableFloatStateOf(settings.videoBitrateKbps.toFloat()) }

    // Destination State
    var saveDestination by remember { mutableStateOf(settings.saveDestination) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Compression Settings", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                // Section 1: Save Destination
                Text(
                    text = "Save Destination",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    RadioButton(
                        selected = saveDestination == SaveDestination.SUBFOLDER_COMPRESS,
                        onClick = { saveDestination = SaveDestination.SUBFOLDER_COMPRESS }
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Save in 'compress' subfolder", fontSize = 14.sp)
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    RadioButton(
                        selected = saveDestination == SaveDestination.OVERWRITE_ORIGINAL,
                        onClick = { saveDestination = SaveDestination.OVERWRITE_ORIGINAL }
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Overwrite original files", fontSize = 14.sp)
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                // Section 2: Photos Settings
                Text(
                    text = "Photos Compression Settings",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Image Quality: ${imageQuality.toInt()}%",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
                Slider(
                    value = imageQuality,
                    onValueChange = { imageQuality = it },
                    valueRange = 10f..100f,
                    steps = 8
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Resolution Size Scale: ${imageScalePercent.toInt()}%",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
                Slider(
                    value = imageScalePercent,
                    onValueChange = { imageScalePercent = it },
                    valueRange = 10f..100f,
                    steps = 8
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Max Dimension Limit:",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(4.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ImageMaxDimension.entries.forEach { dim ->
                        FilterChip(
                            selected = imageMaxDimension == dim,
                            onClick = { imageMaxDimension = dim },
                            label = { Text(dim.label, fontSize = 12.sp) }
                        )
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                // Section 3: Videos Settings
                Text(
                    text = "Videos Compression Settings",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Target Video Resolution:",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(4.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    VideoResolution.entries.forEach { res ->
                        FilterChip(
                            selected = videoResolution == res,
                            onClick = { videoResolution = res },
                            label = { Text(res.label, fontSize = 12.sp) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Target Video Bitrate: ${videoBitrateKbps.toInt()} Kbps",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
                Slider(
                    value = videoBitrateKbps,
                    onValueChange = { videoBitrateKbps = it },
                    valueRange = 500f..10000f,
                    steps = 18
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    CompressionSettings(
                        imageQuality = imageQuality.toInt(),
                        imageScalePercent = imageScalePercent.toInt(),
                        imageMaxDimension = imageMaxDimension,
                        videoResolution = videoResolution,
                        videoBitrateKbps = videoBitrateKbps.toInt(),
                        saveDestination = saveDestination
                    )
                )
            }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

fun formatFileSize(size: Long): String {
    if (size <= 0) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB")
    val digitGroups = (Math.log10(size.toDouble()) / Math.log10(1024.0)).toInt().coerceIn(0, units.size - 1)
    val formatted = size / Math.pow(1024.0, digitGroups.toDouble())
    return String.format(Locale.US, "%.1f %s", formatted, units[digitGroups])
}
