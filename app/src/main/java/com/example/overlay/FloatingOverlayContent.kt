package com.example.overlay

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.components.AnimatedWaveform
import com.example.models.AppPreferences
import com.example.models.DictationDraft
import com.example.models.OverlayPhase
import com.example.models.OverlayStyle
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalSuperWhisperExtras
import com.example.utils.TimeFormatter

@Composable
fun FloatingOverlayContent(
    preferences: AppPreferences,
    phase: OverlayPhase,
    elapsedSeconds: Int,
    draft: DictationDraft?,
    feedbackBanner: String?,
    onStartRecording: () -> Unit,
    onPauseResume: () -> Unit,
    onStopRecording: () -> Unit,
    onCollapse: () -> Unit,
    onCopyDraft: () -> Unit,
    onInsertDraft: () -> Unit,
    onRetry: () -> Unit,
    onDragDelta: (Float, Float) -> Unit,
    onDragEnd: () -> Unit,
    onDragStart: () -> Unit = {},
) {
    val scale = preferences.buttonSize.scale
    val dragModifier = Modifier.pointerInput(Unit) {
        detectDragGestures(
            onDragStart = { onDragStart() },
            onDragEnd = { onDragEnd() },
            onDragCancel = { onDragEnd() },
            onDrag = { change, dragAmount ->
                change.consume()
                onDragDelta(dragAmount.x, dragAmount.y)
            },
        )
    }

    AnimatedContent(
        targetState = phase,
        transitionSpec = {
            (fadeIn() + scaleIn(initialScale = 0.86f)) togetherWith (fadeOut() + scaleOut(targetScale = 0.86f))
        },
        label = "overlay_phase_transition",
    ) { currentPhase ->
        when (currentPhase) {
            OverlayPhase.COLLAPSED -> {
                CollapsedOverlay(
                    style = preferences.overlayStyle,
                    scale = scale,
                    modifier = dragModifier,
                    onTap = onStartRecording,
                )
            }

            OverlayPhase.RECORDING,
            OverlayPhase.PAUSED,
            -> {
                ActiveRecordingPill(
                    isPaused = currentPhase == OverlayPhase.PAUSED,
                    elapsedSeconds = elapsedSeconds,
                    scale = scale,
                    modifier = dragModifier,
                    onPauseResume = onPauseResume,
                    onStop = onStopRecording,
                    onClose = onCollapse,
                )
            }

            OverlayPhase.PROCESSING -> {
                val extras = LocalSuperWhisperExtras.current
                Surface(
                    modifier = dragModifier.shadow(10.dp, RoundedCornerShape(999.dp)),
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(15.dp),
                            strokeWidth = 2.dp,
                            color = extras.accentTerracotta,
                        )
                        Text(
                            text = "Transcribing…",
                            color = MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }

            OverlayPhase.PREVIEW -> {
                OverlayPreviewCard(
                    draft = draft,
                    feedbackBanner = feedbackBanner,
                    modifier = dragModifier,
                    onCopy = onCopyDraft,
                    onInsert = onInsertDraft,
                    onRetry = onRetry,
                    onClose = onCollapse,
                )
            }
        }
    }
}

@Composable
private fun CollapsedOverlay(
    style: OverlayStyle,
    scale: Float,
    modifier: Modifier = Modifier,
    onTap: () -> Unit,
) {
    val extras = LocalSuperWhisperExtras.current
    val bg = MaterialTheme.colorScheme.surface
    val fg = MaterialTheme.colorScheme.onSurface
    val border = MaterialTheme.colorScheme.outline

    when (style) {
        OverlayStyle.PILL -> {
            // Compact waveform icon button that expands into the pill island on tap
            Surface(
                modifier = modifier
                    .size((52 * scale).coerceAtLeast(48f).dp)
                    .shadow(10.dp, CircleShape)
                    .clip(CircleShape)
                    .clickable(onClick = onTap)
                    .testTag("overlay_collapsed_pill"),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.onBackground,
                border = BorderStroke(1.dp, border),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = "Open dictation pill",
                        tint = MaterialTheme.colorScheme.background,
                        modifier = Modifier.size((24 * scale).coerceAtLeast(20f).dp),
                    )
                }
            }
        }

        OverlayStyle.CIRCULAR -> {
            Surface(
                modifier = modifier
                    .size((52 * scale).coerceAtLeast(48f).dp)
                    .shadow(10.dp, CircleShape)
                    .clip(CircleShape)
                    .clickable(onClick = onTap)
                    .testTag("overlay_collapsed_orb"),
                shape = CircleShape,
                color = bg,
                border = BorderStroke(1.dp, border),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = "Start voice dictation",
                        tint = fg,
                        modifier = Modifier.size((22 * scale).coerceAtLeast(18f).dp),
                    )
                }
            }
        }

        OverlayStyle.EDGE_HANDLE -> {
            Surface(
                modifier = modifier
                    .shadow(8.dp, RoundedCornerShape(12.dp))
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onTap)
                    .testTag("overlay_collapsed_handle"),
                shape = RoundedCornerShape(12.dp),
                color = bg,
                border = BorderStroke(1.dp, border),
            ) {
                Column(
                    modifier = Modifier
                        .width((24 * scale).coerceAtLeast(22f).dp)
                        .height((60 * scale).coerceAtLeast(52f).dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(24.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(extras.accentTerracotta),
                    )
                    Spacer(Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(extras.statusReady),
                    )
                }
            }
        }
    }
}

@Composable
private fun ActiveRecordingPill(
    isPaused: Boolean,
    elapsedSeconds: Int,
    scale: Float,
    modifier: Modifier = Modifier,
    onPauseResume: () -> Unit,
    onStop: () -> Unit,
    onClose: () -> Unit,
) {
    val extras = LocalSuperWhisperExtras.current
    Surface(
        modifier = modifier
            .shadow(14.dp, RoundedCornerShape(999.dp))
            .testTag("overlay_recording_pill"),
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Row(
            modifier = Modifier
                .height((56 * scale).coerceAtLeast(52f).dp)
                .padding(start = 10.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.DragIndicator,
                contentDescription = "Drag floating pill",
                tint = extras.textTertiary,
                modifier = Modifier.size(16.dp),
            )

            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(if (isPaused) extras.statusWarning else extras.statusStop),
            )

            AnimatedWaveform(
                isActive = !isPaused,
                barCount = 12,
                accentStart = extras.accentTerracotta,
                accentEnd = MaterialTheme.colorScheme.onSurface,
                inactiveColor = extras.textTertiary,
                modifier = Modifier
                    .width((68 * scale).coerceAtLeast(58f).dp)
                    .height(22.dp),
            )

            Text(
                text = TimeFormatter.formatDuration(elapsedSeconds),
                color = MaterialTheme.colorScheme.onSurface,
                fontFamily = JetBrainsMono,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
            )

            IconButton(
                onClick = onPauseResume,
                modifier = Modifier.testTag("overlay_pause_resume_button"),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(extras.surfaceElevated)
                        .border(1.dp, extras.outlineSubtle, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                        contentDescription = if (isPaused) "Resume recording" else "Pause recording",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(extras.statusStop)
                    .clickable(onClick = onStop)
                    .testTag("overlay_stop_button"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Stop,
                    contentDescription = "Stop recording",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
            }

            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("overlay_close_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Collapse overlay",
                    tint = extras.textTertiary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun OverlayPreviewCard(
    draft: DictationDraft?,
    feedbackBanner: String?,
    modifier: Modifier = Modifier,
    onCopy: () -> Unit,
    onInsert: () -> Unit,
    onRetry: () -> Unit,
    onClose: () -> Unit,
) {
    val extras = LocalSuperWhisperExtras.current
    Surface(
        modifier = modifier
            .widthIn(min = 276.dp, max = 330.dp)
            .shadow(16.dp, RoundedCornerShape(14.dp))
            .testTag("overlay_preview_card"),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(extras.statusReady),
                    )
                    Text(
                        text = "Ready",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }

                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("overlay_preview_close"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close preview",
                        tint = extras.textTertiary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.background,
                border = BorderStroke(1.dp, extras.outlineSubtle),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = draft?.text ?: "No transcription generated.",
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 5,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(12.dp),
                )
            }

            if (feedbackBanner != null) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = feedbackBanner,
                    color = extras.statusReady,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                )
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onInsert)
                        .testTag("overlay_insert_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Insert",
                            color = MaterialTheme.colorScheme.background,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onCopy)
                        .testTag("overlay_copy_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Copy text",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = "Copy",
                            color = MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }

                IconButton(
                    onClick = onRetry,
                    modifier = Modifier.testTag("overlay_retry_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Retry dictation",
                        tint = extras.textTertiary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun DragToCloseTarget(
    visible: Boolean,
    isTargeted: Boolean,
    modifier: Modifier = Modifier,
) {
    val extras = LocalSuperWhisperExtras.current
    val targetScale = animateFloatAsState(
        targetValue = if (isTargeted) 1.18f else 1.0f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 500f),
        label = "close_target_scale",
    ).value

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { it / 2 } + scaleIn(initialScale = 0.85f),
        exit = fadeOut() + slideOutVertically { it / 2 } + scaleOut(targetScale = 0.85f),
        modifier = modifier,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (isTargeted) extras.statusStop else MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isTargeted) extras.statusStop else MaterialTheme.colorScheme.outline,
                ),
                shadowElevation = 6.dp,
            ) {
                Text(
                    text = if (isTargeted) "Release to close" else "Drag here to close",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isTargeted) Color.White else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                )
            }

            Box(
                modifier = Modifier
                    .scale(targetScale)
                    .size(58.dp)
                    .shadow(if (isTargeted) 14.dp else 8.dp, CircleShape)
                    .clip(CircleShape)
                    .background(
                        if (isTargeted) {
                            extras.statusStop
                        } else {
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
                        },
                    )
                    .border(
                        width = if (isTargeted) 0.dp else 1.5.dp,
                        color = if (isTargeted) Color.Transparent else MaterialTheme.colorScheme.outline,
                        shape = CircleShape,
                    )
                    .testTag("overlay_drag_close_target"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Drop here to close floating pill",
                    tint = if (isTargeted) Color.White else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(26.dp),
                )
            }
        }
    }
}
