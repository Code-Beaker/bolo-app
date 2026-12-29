package com.example.screens.overlayconfig

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.components.EditorialCard
import com.example.models.AppPreferences
import com.example.models.DockSide
import com.example.models.OverlayPhase
import com.example.models.OverlaySize
import com.example.models.OverlayStyle
import com.example.models.PermissionStatus
import com.example.overlay.FloatingOverlayContent
import com.example.ui.theme.LocalSuperWhisperExtras

@Composable
fun OverlayConfigScreen(
    preferences: AppPreferences,
    permissions: PermissionStatus,
    isServiceRunning: Boolean,
    onBack: () -> Unit,
    onToggleOverlay: (Boolean) -> Unit,
    onStartService: () -> Unit,
    onStopService: () -> Unit,
    onRequestOverlayPermission: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onRequestMicPermission: () -> Unit,
    onRequestAutoPastePermission: () -> Unit,
    onAutoPasteOnStopChanged: (Boolean) -> Unit,
    onStyleSelected: (OverlayStyle) -> Unit,
    onDockSideSelected: (DockSide) -> Unit,
    onSizeSelected: (OverlaySize) -> Unit,
    modifier: Modifier = Modifier,
) {
    val extras = LocalSuperWhisperExtras.current
    var previewRecording by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // Editorial back header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("config_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Floating mic",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }

            // Service toggles
            item {
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Overlay service",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = if (isServiceRunning) "Running" else "Stopped",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isServiceRunning) extras.statusReady else extras.textTertiary,
                                )
                            }
                            Switch(
                                checked = isServiceRunning,
                                onCheckedChange = onToggleOverlay,
                                modifier = Modifier.testTag("config_enable_switch"),
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                                    uncheckedThumbColor = extras.textTertiary,
                                    uncheckedTrackColor = extras.surfaceElevated,
                                    uncheckedBorderColor = MaterialTheme.colorScheme.outline,
                                ),
                            )
                        }

                        HorizontalDivider(color = extras.outlineSubtle)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Auto-paste after stopping",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            Switch(
                                checked = preferences.autoPasteOnStop,
                                onCheckedChange = onAutoPasteOnStopChanged,
                                modifier = Modifier.testTag("config_autopaste_switch"),
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                                    uncheckedThumbColor = extras.textTertiary,
                                    uncheckedTrackColor = extras.surfaceElevated,
                                    uncheckedBorderColor = MaterialTheme.colorScheme.outline,
                                ),
                            )
                        }

                        HorizontalDivider(color = extras.outlineSubtle)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = onStartService,
                                enabled = !isServiceRunning,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("config_start_service"),
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                    disabledContainerColor = extras.tableHeader,
                                    disabledContentColor = extras.textTertiary,
                                ),
                            ) {
                                Text("Start", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = onStopService,
                                enabled = isServiceRunning,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("config_stop_service"),
                                shape = CircleShape,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                ),
                            ) {
                                Text("Stop", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Quiet preview stage
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Preview",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = if (previewRecording) "Tap stop · drag down to close" else "Tap to expand · drag down to close",
                            style = MaterialTheme.typography.bodySmall,
                            color = extras.textTertiary,
                        )
                    }

                    EditorialCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .height(28.dp)
                                    .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                    .background(extras.tableHeader),
                            )

                            Box(
                                modifier = Modifier
                                    .align(
                                        when {
                                            previewRecording -> Alignment.Center
                                            preferences.dockSide == DockSide.LEFT -> Alignment.CenterStart
                                            else -> Alignment.CenterEnd
                                        },
                                    )
                                    .padding(bottom = 22.dp),
                            ) {
                                FloatingOverlayContent(
                                    preferences = preferences,
                                    phase = if (previewRecording) OverlayPhase.RECORDING else OverlayPhase.COLLAPSED,
                                    elapsedSeconds = if (previewRecording) 7 else 0,
                                    draft = null,
                                    feedbackBanner = null,
                                    onStartRecording = { previewRecording = true },
                                    onPauseResume = { previewRecording = !previewRecording },
                                    onStopRecording = { previewRecording = false },
                                    onCollapse = { previewRecording = false },
                                    onCopyDraft = {},
                                    onInsertDraft = {},
                                    onRetry = {},
                                    onDragDelta = { _, _ -> },
                                    onDragEnd = {},
                                )
                            }
                        }
                    }
                }
            }

            // Permissions
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Permissions",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    EditorialCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            PermissionRow(
                                title = "Display over other apps",
                                granted = permissions.overlayGranted,
                                testTag = "perm_overlay_action",
                                onClick = onRequestOverlayPermission,
                            )
                            HorizontalDivider(color = extras.outlineSubtle)
                            PermissionRow(
                                title = "Auto-paste helper",
                                granted = permissions.autoPasteEnabled,
                                testTag = "perm_autopaste_action",
                                onClick = onRequestAutoPastePermission,
                            )
                            HorizontalDivider(color = extras.outlineSubtle)
                            PermissionRow(
                                title = "Notifications",
                                granted = permissions.notificationGranted,
                                testTag = "perm_notification_action",
                                onClick = onRequestNotificationPermission,
                            )
                            HorizontalDivider(color = extras.outlineSubtle)
                            PermissionRow(
                                title = "Microphone (optional)",
                                granted = permissions.microphoneGranted,
                                testTag = "perm_mic_action",
                                onClick = onRequestMicPermission,
                            )
                        }
                    }
                }
            }

            // Style / Edge / Size segmented controls
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Style",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OverlayStyle.entries.forEach { style ->
                            SegmentedOption(
                                label = style.shortLabel,
                                selected = preferences.overlayStyle == style,
                                onClick = { onStyleSelected(style) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("config_style_${style.name.lowercase()}"),
                            )
                        }
                    }

                    Text(
                        text = "Edge",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        DockSide.entries.forEach { side ->
                            SegmentedOption(
                                label = side.displayName,
                                selected = preferences.dockSide == side,
                                onClick = { onDockSideSelected(side) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("config_side_${side.name.lowercase()}"),
                            )
                        }
                    }

                    Text(
                        text = "Size",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OverlaySize.entries.forEach { size ->
                            SegmentedOption(
                                label = size.displayName,
                                selected = preferences.buttonSize == size,
                                onClick = { onSizeSelected(size) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("config_size_${size.name.lowercase()}"),
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun PermissionRow(
    title: String,
    granted: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    val extras = LocalSuperWhisperExtras.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(enabled = !granted, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = if (granted) "Enabled" else "Enable",
            style = MaterialTheme.typography.labelLarge,
            color = if (granted) extras.statusReady else extras.accentTerracotta,
        )
    }
}

@Composable
private fun SegmentedOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = CircleShape
    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            )
        }
    }
}
