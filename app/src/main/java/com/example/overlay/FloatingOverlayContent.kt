package com.example.overlay

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
        modifier = Modifier.animateContentSize(
            animationSpec = spring(dampingRatio = 0.80f, stiffness = 400f),
        ),
        transitionSpec = {
            (fadeIn(tween(180, easing = FastOutSlowInEasing)) +
                scaleIn(
                    animationSpec = tween(220, easing = FastOutSlowInEasing),
                    initialScale = 0.82f,
                )) togetherWith
                (fadeOut(tween(120, easing = FastOutSlowInEasing)) +
                    scaleOut(
                        animationSpec = tween(150, easing = FastOutSlowInEasing),
                        targetScale = 0.86f,
                    ))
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
                if (preferences.minimalRecordingPill) {
                    MinimalRecordingButton(
                        scale = scale,
                        modifier = dragModifier,
                        onStop = onStopRecording,
                    )
                } else {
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
            }

            OverlayPhase.PROCESSING -> {
                val extras = LocalSuperWhisperExtras.current
                Surface(
                    modifier = dragModifier,
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shadowElevation = 0.dp,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(13.dp),
                            strokeWidth = 2.dp,
                            color = extras.accentTerracotta,
                        )
                        Text(
                            text = "Transcribing…",
                            color = MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            }

            OverlayPhase.PREVIEW -> {
                CollapsedOverlay(
                    style = preferences.overlayStyle,
                    scale = scale,
                    modifier = dragModifier,
                    onTap = onStartRecording,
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
                    .size((40 * scale).coerceAtLeast(36f).dp)
                    .clip(CircleShape)
                    .clickable(onClick = onTap)
                    .testTag("overlay_collapsed_pill"),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                shadowElevation = 0.dp,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = "Open dictation pill",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size((18 * scale).coerceAtLeast(16f).dp),
                    )
                }
            }
        }

        OverlayStyle.CIRCULAR -> {
            Surface(
                modifier = modifier
                    .size((40 * scale).coerceAtLeast(36f).dp)
                    .clip(CircleShape)
                    .clickable(onClick = onTap)
                    .testTag("overlay_collapsed_orb"),
                shape = CircleShape,
                color = bg,
                border = BorderStroke(1.dp, border),
                shadowElevation = 0.dp,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = "Start voice dictation",
                        tint = fg,
                        modifier = Modifier.size((18 * scale).coerceAtLeast(15f).dp),
                    )
                }
            }
        }

        OverlayStyle.EDGE_HANDLE -> {
            Surface(
                modifier = modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onTap)
                    .testTag("overlay_collapsed_handle"),
                shape = RoundedCornerShape(10.dp),
                color = bg,
                border = BorderStroke(1.dp, border),
                shadowElevation = 0.dp,
            ) {
                Column(
                    modifier = Modifier
                        .width((18 * scale).coerceAtLeast(16f).dp)
                        .height((46 * scale).coerceAtLeast(40f).dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(18.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(extras.accentTerracotta),
                    )
                    Spacer(Modifier.height(5.dp))
                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(extras.statusReady),
                    )
                }
            }
        }
    }
}

@Composable
private fun MinimalRecordingButton(
    scale: Float,
    modifier: Modifier = Modifier,
    onStop: () -> Unit,
) {
    val extras = LocalSuperWhisperExtras.current
    Surface(
        modifier = modifier
            .size((40 * scale).coerceAtLeast(36f).dp)
            .clip(CircleShape)
            .clickable(onClick = onStop)
            .testTag("overlay_minimal_stop_button"),
        shape = CircleShape,
        color = extras.statusStop,
        shadowElevation = 0.dp,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Rounded.Stop,
                contentDescription = "Stop recording",
                tint = Color.White,
                modifier = Modifier.size((18 * scale).coerceAtLeast(16f).dp),
            )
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
            .testTag("overlay_recording_pill"),
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shadowElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier
                .height((40 * scale).coerceAtLeast(36f).dp)
                .padding(start = 8.dp, end = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.DragIndicator,
                contentDescription = "Drag floating pill",
                tint = extras.textTertiary,
                modifier = Modifier.size(13.dp),
            )

            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(if (isPaused) extras.statusWarning else extras.statusStop),
            )

            AnimatedWaveform(
                isActive = !isPaused,
                barCount = 9,
                accentStart = extras.accentTerracotta,
                accentEnd = extras.accentTerracotta.copy(alpha = 0.68f),
                inactiveColor = extras.textTertiary,
                modifier = Modifier
                    .width((44 * scale).coerceAtLeast(38f).dp)
                    .height(16.dp),
            )

            Text(
                text = TimeFormatter.formatDuration(elapsedSeconds),
                color = MaterialTheme.colorScheme.onSurface,
                fontFamily = MaterialTheme.typography.labelLarge.fontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
            )

            Box(
                modifier = Modifier
                    .size(28.dp)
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
                    modifier = Modifier.size(15.dp),
                )
            }

            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onClose)
                    .testTag("overlay_close_button"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Collapse overlay",
                    tint = extras.textTertiary,
                    modifier = Modifier.size(14.dp),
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
            .widthIn(min = 248.dp, max = 300.dp)
            .testTag("overlay_preview_card"),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shadowElevation = 0.dp,
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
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
                shadowElevation = 0.dp,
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
                    .size(50.dp)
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
