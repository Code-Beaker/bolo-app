package com.example.screens.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.models.PermissionStatus
import com.example.ui.theme.LocalSuperWhisperExtras

private const val TOTAL_STEPS = 5

@Composable
fun OnboardingScreen(
    permissions: PermissionStatus,
    onRequestMicPermission: () -> Unit,
    onRequestOverlayPermission: () -> Unit,
    onRequestAutoPastePermission: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extras = LocalSuperWhisperExtras.current
    var step by remember { mutableIntStateOf(0) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .padding(horizontal = 24.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top bar: brand + Skip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Bolo!",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                if (step < TOTAL_STEPS - 1) {
                    TextButton(
                        onClick = onFinish,
                        modifier = Modifier.testTag("onboarding_skip_button"),
                    ) {
                        Text(
                            text = "Skip",
                            style = MaterialTheme.typography.labelLarge,
                            color = extras.textTertiary,
                        )
                    }
                } else {
                    Spacer(Modifier.height(48.dp))
                }
            }

            // Animated page content
            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    val forward = targetState > initialState
                    val slideIn = slideInHorizontally(tween(260)) { width ->
                        if (forward) width / 3 else -width / 3
                    } + fadeIn(tween(220))
                    val slideOut = slideOutHorizontally(tween(260)) { width ->
                        if (forward) -width / 3 else width / 3
                    } + fadeOut(tween(180))
                    slideIn togetherWith slideOut
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                label = "onboarding_step_transition",
            ) { currentStep ->
                when (currentStep) {
                    0 -> OnboardingStepCard(
                        icon = Icons.Rounded.GraphicEq,
                        eyebrow = "Welcome",
                        heading = "Offline voice typing, everywhere",
                        description = "Bolo! transcribes your speech directly on your phone using local models like Telegram TinyASR and Whisper base.en. No cloud servers, no accounts, and your audio never leaves your device.",
                        highlights = listOf(
                            "Floating pill appears automatically when your keyboard opens",
                            "Tap the pill, speak naturally, and tap Stop to auto-paste",
                            "Customize theme, fonts, and accent color in Settings",
                        ),
                    )

                    1 -> PermissionOnboardingCard(
                        icon = Icons.Rounded.Mic,
                        eyebrow = "Permission 1 of 3",
                        heading = "Microphone access",
                        description = "Bolo! needs microphone permission to record 16 kHz audio locally while you dictate. Audio is only captured between tapping the mic and tapping Stop.",
                        isGranted = permissions.microphoneGranted,
                        grantedLabel = "Microphone granted",
                        pendingLabel = "Not granted yet",
                        actionLabel = "Allow Microphone",
                        onAction = onRequestMicPermission,
                        actionTestTag = "onboarding_mic_button",
                    )

                    2 -> PermissionOnboardingCard(
                        icon = Icons.Rounded.Layers,
                        eyebrow = "Permission 2 of 3",
                        heading = "Display over other apps",
                        description = "Allows Bolo! to show the compact floating mic pill on top of messaging, notes, browser, and email apps while you type.",
                        isGranted = permissions.overlayGranted,
                        grantedLabel = "Overlay permission allowed",
                        pendingLabel = "Not allowed yet",
                        actionLabel = "Open Overlay Settings",
                        onAction = onRequestOverlayPermission,
                        actionTestTag = "onboarding_overlay_button",
                    )

                    3 -> PermissionOnboardingCard(
                        icon = Icons.Rounded.AccessibilityNew,
                        eyebrow = "Permission 3 of 3",
                        heading = "Auto-Paste & keyboard detection",
                        description = "Bolo! uses Android's Accessibility Service to know when your keyboard opens (so the pill stays hidden otherwise) and to paste your transcription into the focused field. It never reads or stores screen text or keystrokes.",
                        isGranted = permissions.autoPasteEnabled,
                        grantedLabel = "Auto-Paste enabled",
                        pendingLabel = "Not enabled yet",
                        actionLabel = "Open Accessibility Settings",
                        onAction = onRequestAutoPastePermission,
                        actionTestTag = "onboarding_accessibility_button",
                    )

                    else -> OnboardingStepCard(
                        icon = Icons.Rounded.RocketLaunch,
                        eyebrow = "Ready",
                        heading = "You're all set!",
                        description = "Next, download your preferred offline speech model once (Telegram TinyASR at ~32 MB or Whisper base.en at ~153 MB). After that, Bolo! works 100% offline.",
                        highlights = listOf(
                            "Start the floating pill from the home screen or Settings",
                            "Open any text field — the pill slides in above your keyboard",
                            "Skip any permission now and enable it later anytime",
                        ),
                    )
                }
            }

            // Bottom progress dots + navigation buttons
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(TOTAL_STEPS) { idx ->
                        val active = idx == step
                        Box(
                            modifier = Modifier
                                .width(if (active) 22.dp else 7.dp)
                                .height(7.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .background(
                                    if (active) extras.accentTerracotta else MaterialTheme.colorScheme.outline,
                                ),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (step > 0) {
                        OutlinedButton(
                            onClick = { step -= 1 },
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 50.dp)
                                .testTag("onboarding_back_button"),
                        ) {
                            Text(
                                text = "Back",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }

                    Button(
                        onClick = {
                            if (step < TOTAL_STEPS - 1) {
                                step += 1
                            } else {
                                onFinish()
                            }
                        },
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.onBackground,
                            contentColor = MaterialTheme.colorScheme.background,
                        ),
                        modifier = Modifier
                            .weight(if (step > 0) 1.4f else 1f)
                            .heightIn(min = 50.dp)
                            .testTag("onboarding_next_button"),
                    ) {
                        Text(
                            text = if (step < TOTAL_STEPS - 1) "Next" else "Get Started",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardingStepCard(
    icon: ImageVector,
    eyebrow: String,
    heading: String,
    description: String,
    highlights: List<String>,
) {
    val extras = LocalSuperWhisperExtras.current
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(extras.accentTerracottaContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = extras.accentTerracotta,
                modifier = Modifier.size(28.dp),
            )
        }

        Spacer(Modifier.height(20.dp))

        Text(
            text = eyebrow.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = extras.accentTerracotta,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = heading,
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = description,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(Modifier.height(22.dp))

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                highlights.forEach { point ->
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 6.dp)
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(extras.accentTerracotta),
                        )
                        Text(
                            text = point,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionOnboardingCard(
    icon: ImageVector,
    eyebrow: String,
    heading: String,
    description: String,
    isGranted: Boolean,
    grantedLabel: String,
    pendingLabel: String,
    actionLabel: String,
    onAction: () -> Unit,
    actionTestTag: String,
) {
    val extras = LocalSuperWhisperExtras.current
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    if (isGranted) extras.statusReadyContainer else extras.accentTerracottaContainer,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (isGranted) Icons.Rounded.CheckCircle else icon,
                contentDescription = null,
                tint = if (isGranted) extras.statusReady else extras.accentTerracotta,
                modifier = Modifier.size(28.dp),
            )
        }

        Spacer(Modifier.height(20.dp))

        Text(
            text = eyebrow.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = extras.accentTerracotta,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = heading,
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = description,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(Modifier.height(22.dp))

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                width = 1.dp,
                color = if (isGranted) extras.statusReady else MaterialTheme.colorScheme.outline,
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (isGranted) extras.statusReady else extras.statusWarning),
                    )
                    Text(
                        text = if (isGranted) grantedLabel else pendingLabel,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (isGranted) extras.statusReady else MaterialTheme.colorScheme.onSurface,
                    )
                }

                if (!isGranted) {
                    OutlinedButton(
                        onClick = onAction,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .testTag(actionTestTag),
                    ) {
                        Text(
                            text = actionLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}
