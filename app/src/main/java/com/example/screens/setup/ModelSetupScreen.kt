package com.example.screens.setup

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.ModelDownloadState
import com.example.engine.ModelDownloader
import com.example.engine.SpeechModelBackend
import com.example.ui.theme.LocalSuperWhisperExtras

@Composable
fun ModelSetupScreen(
    selectedBackend: SpeechModelBackend,
    onSelectBackend: (SpeechModelBackend) -> Unit,
    downloadState: ModelDownloadState,
    availableStorageBytes: Long,
    hasEnoughStorage: Boolean,
    isMeteredNetwork: Boolean,
    onStartDownload: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extras = LocalSuperWhisperExtras.current
    val isDownloading = downloadState is ModelDownloadState.Downloading
    val isVerifying = downloadState is ModelDownloadState.Verifying
    val isBusy = isDownloading || isVerifying
    val totalBytes = selectedBackend.totalDownloadBytes

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 32.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Bolo!",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "One-time offline model setup",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "Choose a speech model to download once to your device. Audio recording and transcription remain completely offline.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Select model",
                    style = MaterialTheme.typography.labelMedium,
                    color = extras.textTertiary,
                )
                SpeechModelBackend.entries.forEach { backend ->
                    val selected = backend == selectedBackend
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) extras.accentTerracottaContainer else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) extras.accentTerracotta else MaterialTheme.colorScheme.outline,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = !isBusy) { onSelectBackend(backend) }
                            .testTag("setup_backend_${backend.id}"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = backend.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = backend.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                text = ModelDownloader.formatMb(backend.totalDownloadBytes),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = if (selected) extras.accentTerracotta else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    InfoRow(
                        label = "Download size",
                        value = ModelDownloader.formatMb(totalBytes),
                    )
                    InfoRow(
                        label = "Available space",
                        value = ModelDownloader.formatMb(availableStorageBytes),
                        valueColor = if (hasEnoughStorage) extras.statusReady else extras.statusStop,
                    )
                    HorizontalDivider(color = extras.outlineSubtle)
                    Text(
                        text = "Model files",
                        style = MaterialTheme.typography.labelMedium,
                        color = extras.textTertiary,
                    )
                    selectedBackend.files.forEach { file ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = file.fileName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = ModelDownloader.formatMb(file.sizeBytes),
                                style = MaterialTheme.typography.bodySmall,
                                color = extras.textTertiary,
                            )
                        }
                    }
                }
            }

            if (!hasEnoughStorage) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = extras.statusStopContainer,
                    border = BorderStroke(1.dp, extras.statusStop.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Not enough free storage. Free up at least ${ModelDownloader.formatMb(selectedBackend.requiredFreeBytes)} to download and verify the model.",
                        style = MaterialTheme.typography.bodySmall,
                        color = extras.statusStop,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            } else if (isMeteredNetwork && !isBusy) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = extras.statusWarningContainer,
                    border = BorderStroke(1.dp, extras.statusWarning.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "You appear to be on mobile data or a metered network. Downloading requires ${ModelDownloader.formatMb(totalBytes)}. Connect to Wi-Fi to avoid data charges.",
                        style = MaterialTheme.typography.bodySmall,
                        color = extras.statusWarning,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }

            when (downloadState) {
                is ModelDownloadState.Downloading -> {
                    val progress = (downloadState.bytesDownloaded.toFloat() /
                        downloadState.totalBytes.coerceAtLeast(1L)).coerceIn(0f, 1f)
                    val percent = (progress * 100).toInt()
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "Downloading ${downloadState.fileIndex}/${downloadState.totalFiles}: ${downloadState.currentFileName}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = "$percent%",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = extras.accentTerracotta,
                                )
                            }
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(99.dp)),
                                color = extras.accentTerracotta,
                                trackColor = extras.surfaceHigh,
                            )
                            Text(
                                text = "${ModelDownloader.formatMb(downloadState.bytesDownloaded)} of ${ModelDownloader.formatMb(downloadState.totalBytes)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = extras.textTertiary,
                            )
                        }
                    }
                }

                is ModelDownloadState.Verifying -> {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "Verifying integrity (${downloadState.fileIndex}/${downloadState.totalFiles}): ${downloadState.currentFileName}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(99.dp)),
                                color = extras.accentTerracotta,
                                trackColor = extras.surfaceHigh,
                            )
                        }
                    }
                }

                is ModelDownloadState.Error -> {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = extras.statusStopContainer,
                        border = BorderStroke(1.dp, extras.statusStop.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "Download interrupted",
                                style = MaterialTheme.typography.labelLarge,
                                color = extras.statusStop,
                            )
                            Text(
                                text = downloadState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = extras.statusStop,
                            )
                            if (downloadState.bytesDownloaded > 0L) {
                                Text(
                                    text = "${ModelDownloader.formatMb(downloadState.bytesDownloaded)} saved — retrying will resume where it left off.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                else -> Unit
            }

            Spacer(Modifier.height(4.dp))

            val buttonLabel = when {
                isDownloading -> "Downloading…"
                isVerifying -> "Verifying…"
                downloadState is ModelDownloadState.Error -> "Retry Download"
                else -> "Download Model (${ModelDownloader.formatMb(totalBytes)})"
            }

            Button(
                onClick = onStartDownload,
                enabled = !isBusy && hasEnoughStorage,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("setup_download_button"),
            ) {
                Text(
                    text = buttonLabel,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                )
            }
        }
    }
}

@Composable
private fun InfoRow(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = valueColor,
        )
    }
}
