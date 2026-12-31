package com.example.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.components.ChampagneGold
import com.example.components.EditorialCard
import com.example.components.NewYearSeason
import com.example.components.NewYearSparkleBackdrop
import com.example.components.NewYearTwinkleStar
import com.example.engine.ModelDownloader
import com.example.engine.SpeechModelBackend
import com.example.models.AccentColorOption
import com.example.models.DictationLanguage
import com.example.models.FontMode
import com.example.models.MicPermissionMode
import com.example.models.ThemeMode
import com.example.ui.theme.LocalSuperWhisperExtras
import com.example.utils.UpdateCheckResult

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    onOpenOverlayConfig: () -> Unit,
    onSelectBackend: (SpeechModelBackend) -> Unit,
    onThemeSelected: (ThemeMode) -> Unit,
    onFontModeSelected: (FontMode) -> Unit,
    onAccentColorSelected: (AccentColorOption) -> Unit,
    onBlurEffectsChanged: (Boolean) -> Unit = {},
    onNewYearDecorationsChanged: (Boolean) -> Unit = {},
    onLanguageSelected: (DictationLanguage) -> Unit,
    onMicModeSelected: (MicPermissionMode) -> Unit,
    onAutoPasteOnStopChanged: (Boolean) -> Unit,
    onMinimalRecordingPillChanged: (Boolean) -> Unit,
    onHapticsChanged: (Boolean) -> Unit,
    onAutoSaveChanged: (Boolean) -> Unit,
    onCheckForUpdates: () -> Unit,
    onOpenUpdateUrl: (String) -> Unit,
    historyCount: Int = 0,
    onClearAllHistory: () -> Unit = {},
    onPauseAutoPasteForPayments: () -> Unit = {},
    onOpenAccessibilitySettings: () -> Unit = {},
    topContentPadding: Dp = 18.dp,
    bottomContentPadding: Dp = 18.dp,
    animateDecorations: Boolean = true,
    showNewYearDecorations: Boolean = NewYearSeason.isActive() && uiState.preferences.newYearDecorationsEnabled,
    modifier: Modifier = Modifier,
) {
    val extras = LocalSuperWhisperExtras.current
    val prefs = uiState.preferences

    var pendingBackend by remember(uiState.activeBackend) {
        mutableStateOf(uiState.activeBackend)
    }
    var modelMenuExpanded by remember { mutableStateOf(false) }
    var themeMenuExpanded by remember { mutableStateOf(false) }
    var fontMenuExpanded by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showMicModeDialog by remember { mutableStateOf(false) }
    var showClearHistoryDialog by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        if (showNewYearDecorations) {
            NewYearSparkleBackdrop(
                animate = animateDecorations,
                accentColor = MaterialTheme.colorScheme.primary,
                isDark = extras.isDark,
                modifier = Modifier.fillMaxSize(),
            )
        }
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = topContentPadding + 14.dp,
                bottom = bottomContentPadding,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Card 1: Real offline speech model selector
            item {
                val pendingDownloaded = pendingBackend in uiState.downloadedBackends
                val isSameAsActive = pendingBackend == uiState.activeBackend

                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "Speech model",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Choose which on-device offline speech recognition model to use.",
                            style = MaterialTheme.typography.bodySmall,
                            color = extras.textTertiary,
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                val shape = CircleShape
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clip(shape)
                                        .background(MaterialTheme.colorScheme.surface)
                                        .border(1.dp, MaterialTheme.colorScheme.outline, shape)
                                        .clickable { modelMenuExpanded = true }
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                        .testTag("settings_model_dropdown"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "${pendingBackend.displayName} (${ModelDownloader.formatMb(pendingBackend.totalDownloadBytes)})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = "Choose model",
                                        tint = extras.textTertiary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }

                                DropdownMenu(
                                    expanded = modelMenuExpanded,
                                    onDismissRequest = { modelMenuExpanded = false },
                                    containerColor = MaterialTheme.colorScheme.surface,
                                ) {
                                    SpeechModelBackend.entries.forEach { backend ->
                                        val isDownloaded = backend in uiState.downloadedBackends
                                        val statusTag = if (isDownloaded) "Downloaded" else ModelDownloader.formatMb(backend.totalDownloadBytes)
                                        DropdownMenuItem(
                                            text = {
                                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Text(
                                                        text = backend.displayName,
                                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                    )
                                                    Text(
                                                        text = "${backend.subtitle} · $statusTag",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = extras.textTertiary,
                                                    )
                                                }
                                            },
                                            onClick = {
                                                pendingBackend = backend
                                                modelMenuExpanded = false
                                            },
                                            trailingIcon = if (backend == pendingBackend) {
                                                {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Check,
                                                        contentDescription = null,
                                                        tint = extras.accentTerracotta,
                                                        modifier = Modifier.size(16.dp),
                                                    )
                                                }
                                            } else {
                                                null
                                            },
                                        )
                                    }
                                }
                            }

                            OutlinedButton(
                                onClick = { onSelectBackend(pendingBackend) },
                                enabled = !isSameAsActive || !pendingDownloaded,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("settings_load_model_button"),
                            ) {
                                Text(
                                    text = when {
                                        isSameAsActive && pendingDownloaded -> "Active"
                                        pendingDownloaded -> "Switch"
                                        else -> "Download"
                                    },
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                )
                            }
                        }

                        Text(
                            text = "Active model: ${uiState.activeModelLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = extras.textTertiary,
                        )
                    }
                }
            }

            // Card 2: Appearance (matches Screenshot 3)
            item {
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "Appearance",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Choose light, dark, pure-black AMOLED, or follow your Android system preference.",
                            style = MaterialTheme.typography.bodySmall,
                            color = extras.textTertiary,
                        )

                        Box(modifier = Modifier.fillMaxWidth()) {
                            val shape = CircleShape
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(shape)
                                    .background(MaterialTheme.colorScheme.surface)
                                    .border(1.dp, MaterialTheme.colorScheme.outline, shape)
                                    .clickable { themeMenuExpanded = true }
                                    .padding(horizontal = 16.dp, vertical = 10.dp)
                                    .testTag("settings_theme_dropdown"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = prefs.themeMode.displayName,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = "Choose theme",
                                    tint = extras.textTertiary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }

                            DropdownMenu(
                                expanded = themeMenuExpanded,
                                onDismissRequest = { themeMenuExpanded = false },
                                containerColor = MaterialTheme.colorScheme.surface,
                            ) {
                                ThemeMode.entries.forEach { mode ->
                                    val selected = prefs.themeMode == mode
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = mode.displayName,
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                ),
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                        },
                                        onClick = {
                                            onThemeSelected(mode)
                                            themeMenuExpanded = false
                                        },
                                        trailingIcon = if (selected) {
                                            {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = extras.accentTerracotta,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                        } else {
                                            null
                                        },
                                        modifier = Modifier.testTag("settings_theme_${mode.name.lowercase()}"),
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(4.dp))
                        HorizontalDivider(color = extras.outlineSubtle)
                        Spacer(Modifier.height(2.dp))

                        Text(
                            text = "Font",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Use Google Sans Flex & Noto Serif, or switch to your Android system font.",
                            style = MaterialTheme.typography.bodySmall,
                            color = extras.textTertiary,
                        )
                        Box(modifier = Modifier.fillMaxWidth()) {
                            val shape = CircleShape
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(shape)
                                    .background(MaterialTheme.colorScheme.surface)
                                    .border(1.dp, MaterialTheme.colorScheme.outline, shape)
                                    .clickable { fontMenuExpanded = true }
                                    .padding(horizontal = 16.dp, vertical = 10.dp)
                                    .testTag("settings_font_dropdown"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = prefs.fontMode.displayName,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = "Choose font",
                                    tint = extras.textTertiary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }

                            DropdownMenu(
                                expanded = fontMenuExpanded,
                                onDismissRequest = { fontMenuExpanded = false },
                                containerColor = MaterialTheme.colorScheme.surface,
                            ) {
                                FontMode.entries.forEach { fontMode ->
                                    val selected = prefs.fontMode == fontMode
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = fontMode.displayName,
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                ),
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                        },
                                        onClick = {
                                            onFontModeSelected(fontMode)
                                            fontMenuExpanded = false
                                        },
                                        trailingIcon = if (selected) {
                                            {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = null,
                                                    tint = extras.accentTerracotta,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                        } else {
                                            null
                                        },
                                        modifier = Modifier.testTag("settings_font_${fontMode.name.lowercase()}"),
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(4.dp))
                        HorizontalDivider(color = extras.outlineSubtle)
                        Spacer(Modifier.height(2.dp))

                        Text(
                            text = "Accent color",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AccentColorOption.entries.forEach { option ->
                                val selected = prefs.accentColor == option
                                val swatchColor = Color(
                                    if (extras.isDark) option.darkPrimary else option.lightPrimary,
                                )
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(swatchColor)
                                        .border(
                                            width = if (selected) 2.5.dp else 1.dp,
                                            color = if (selected) {
                                                MaterialTheme.colorScheme.onBackground
                                            } else {
                                                MaterialTheme.colorScheme.outline
                                            },
                                            shape = CircleShape,
                                        )
                                        .clickable { onAccentColorSelected(option) }
                                        .testTag("settings_accent_${option.name.lowercase()}"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = option.displayName,
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            text = "Selected: ${prefs.accentColor.displayName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = extras.textTertiary,
                        )

                        Spacer(Modifier.height(4.dp))
                        HorizontalDivider(color = extras.outlineSubtle)
                        Spacer(Modifier.height(2.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onBlurEffectsChanged(!prefs.blurEffectsEnabled) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = "Glass & blur effects",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "Gaussian blur behind the top bar and floating navbar (Android 12+).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = extras.textTertiary,
                                )
                            }
                            Switch(
                                checked = prefs.blurEffectsEnabled,
                                onCheckedChange = onBlurEffectsChanged,
                                modifier = Modifier.testTag("settings_blur_switch"),
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                                    uncheckedThumbColor = extras.textTertiary,
                                    uncheckedTrackColor = extras.surfaceElevated,
                                    uncheckedBorderColor = MaterialTheme.colorScheme.outline,
                                ),
                            )
                        }

                        if (remember { NewYearSeason.isActive() }) {
                            Spacer(Modifier.height(4.dp))
                            HorizontalDivider(color = extras.outlineSubtle)
                            Spacer(Modifier.height(2.dp))

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onNewYearDecorationsChanged(!prefs.newYearDecorationsEnabled) }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = "New Year decorations",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        if (showNewYearDecorations) {
                                            NewYearTwinkleStar(animate = animateDecorations, sizeDp = 12f)
                                        }
                                    }
                                    Text(
                                        text = "Festive ${NewYearSeason.displayYear()} sparkles, confetti, and animated accents.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = extras.textTertiary,
                                    )
                                }
                                Switch(
                                    checked = prefs.newYearDecorationsEnabled,
                                    onCheckedChange = onNewYearDecorationsChanged,
                                    modifier = Modifier.testTag("settings_new_year_switch"),
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                        checkedTrackColor = MaterialTheme.colorScheme.primary,
                                        uncheckedThumbColor = extras.textTertiary,
                                        uncheckedTrackColor = extras.surfaceElevated,
                                        uncheckedBorderColor = MaterialTheme.colorScheme.outline,
                                    ),
                                )
                            }
                        }
                    }
                }
            }

            // Card 3: Floating mic & dictation behavior
            item {
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 6.dp),
                        ) {
                            Text(
                                text = "Floating mic",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }

                        SettingsActionRow(
                            title = "Overlay configuration",
                            value = if (uiState.isServiceRunning) "Live" else prefs.overlayStyle.shortLabel,
                            valueColor = if (uiState.isServiceRunning) extras.statusReady else extras.textTertiary,
                            onClick = onOpenOverlayConfig,
                            testTag = "settings_floating_prefs_row",
                        )
                        HorizontalDivider(color = extras.outlineSubtle)
                        SettingsToggleRow(
                            title = "Auto-paste after stopping",
                            checked = prefs.autoPasteOnStop,
                            onCheckedChange = onAutoPasteOnStopChanged,
                            testTag = "settings_autopaste_switch",
                        )
                        HorizontalDivider(color = extras.outlineSubtle)
                        SettingsToggleRow(
                            title = "Minimal recording indicator",
                            checked = prefs.minimalRecordingPill,
                            onCheckedChange = onMinimalRecordingPillChanged,
                            testTag = "settings_minimal_pill_switch",
                        )
                        HorizontalDivider(color = extras.outlineSubtle)
                        SettingsActionRow(
                            title = "Language",
                            value = prefs.defaultLanguage.displayName,
                            onClick = { showLanguageDialog = true },
                            testTag = "settings_language_row",
                        )
                        HorizontalDivider(color = extras.outlineSubtle)
                        SettingsActionRow(
                            title = "Microphone",
                            value = prefs.micPermissionMode.displayName,
                            onClick = { showMicModeDialog = true },
                            testTag = "settings_mic_mode_row",
                        )
                        HorizontalDivider(color = extras.outlineSubtle)
                        SettingsToggleRow(
                            title = "Haptic feedback",
                            checked = prefs.hapticFeedbackEnabled,
                            onCheckedChange = onHapticsChanged,
                            testTag = "settings_haptics_switch",
                        )
                        HorizontalDivider(color = extras.outlineSubtle)
                        SettingsToggleRow(
                            title = "Auto-save history",
                            checked = prefs.autoSaveHistory,
                            onCheckedChange = onAutoSaveChanged,
                            testTag = "settings_autosave_switch",
                        )
                    }
                }
            }

            // Card 4: Environment key-value card (matches Screenshot 3)
            item {
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "Environment",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        EnvironmentRow(
                            label = "Engine",
                            value = uiState.activeBackend.displayName,
                        )
                        EnvironmentRow(
                            label = "Floating pill",
                            value = if (uiState.isServiceRunning) "running (keyboard-aware)" else "stopped",
                        )
                        EnvironmentRow(
                            label = "Auto-paste",
                            value = if (uiState.permissions.autoPasteEnabled) {
                                "AccessibilityService (enabled)"
                            } else {
                                "clipboard fallback"
                            },
                        )
                        EnvironmentRow(
                            label = "Dictionary",
                            value = "${uiState.hotwordCount} hotwords · ${uiState.replacementRuleCount} rules",
                        )
                        EnvironmentRow(
                            label = "Local DB",
                            value = "Room v2 (on-device)",
                        )
                        EnvironmentRow(
                            label = "Version",
                            value = BuildConfig.VERSION_NAME,
                        )
                    }
                }
            }

            // Card 5: Local data & history management
            item {
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "History & data",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (historyCount == 0) {
                                "No saved transcriptions on this device yet."
                            } else {
                                "$historyCount saved transcription${if (historyCount == 1) "" else "s"} stored locally on this device."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = extras.textTertiary,
                        )
                        OutlinedButton(
                            onClick = { showClearHistoryDialog = true },
                            enabled = historyCount > 0,
                            shape = CircleShape,
                            border = BorderStroke(
                                1.dp,
                                if (historyCount > 0) extras.statusStop.copy(alpha = 0.6f) else extras.outlineSubtle,
                            ),
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .testTag("settings_clear_history_button"),
                        ) {
                            Text(
                                text = "Delete all history",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (historyCount > 0) extras.statusStop else extras.textTertiary,
                            )
                        }
                    }
                }
            }

            // Card 5.5: Payment app compatibility
            item {
                val a11yEnabled = uiState.permissions.autoPasteEnabled
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "Payment app compatibility",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Bolo! automatically hides the floating pill in common banking & UPI apps. If a payment app still refuses to open because Auto-Paste (Accessibility) is enabled, pause it here and re-enable it afterward.",
                            style = MaterialTheme.typography.bodySmall,
                            color = extras.textTertiary,
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedButton(
                                onClick = {
                                    if (a11yEnabled) {
                                        onPauseAutoPasteForPayments()
                                    } else {
                                        onOpenAccessibilitySettings()
                                    }
                                },
                                shape = CircleShape,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .heightIn(min = 44.dp)
                                    .testTag("settings_payment_a11y_toggle"),
                            ) {
                                Text(
                                    text = if (a11yEnabled) "Pause Auto-Paste" else "Enable Auto-Paste",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (a11yEnabled) extras.statusWarning else MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                        Text(
                            text = "Tip: You can also pause the floating pill from its notification or the Bolo! Quick Settings tile.",
                            style = MaterialTheme.typography.bodySmall,
                            color = extras.textTertiary,
                        )
                    }
                }
            }

            // Card 6: Updates (GitHub Releases)
            item {
                val updateState = uiState.updateCheckResult
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "Updates",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = when (updateState) {
                                UpdateCheckResult.Idle -> "Current version: ${BuildConfig.VERSION_NAME}"
                                UpdateCheckResult.Checking -> "Checking GitHub Releases…"
                                is UpdateCheckResult.UpToDate -> "You're up to date (${updateState.currentVersion})"
                                is UpdateCheckResult.UpdateAvailable -> "New release available: ${updateState.release.versionTag} (installed: ${updateState.currentVersion})"
                                is UpdateCheckResult.Error -> "Could not check: ${updateState.message}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (updateState is UpdateCheckResult.UpdateAvailable) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                extras.textTertiary
                            },
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = onCheckForUpdates,
                                enabled = updateState !is UpdateCheckResult.Checking,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .heightIn(min = 44.dp)
                                    .testTag("settings_check_updates_button"),
                            ) {
                                Text(
                                    text = if (updateState is UpdateCheckResult.Checking) "Checking…" else "Check for updates",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }

                            if (updateState is UpdateCheckResult.UpdateAvailable) {
                                androidx.compose.material3.Button(
                                    onClick = { onOpenUpdateUrl(updateState.release.openUrl) },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary,
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 44.dp)
                                        .testTag("settings_download_update_button"),
                                ) {
                                    Text(
                                        text = "Download ${updateState.release.versionTag}",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Card 7: Credits & open-source notices
            item {
                EditorialCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = if (showNewYearDecorations) ChampagneGold.copy(alpha = 0.35f) else null,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Credits",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            if (showNewYearDecorations) {
                                NewYearTwinkleStar(animate = animateDecorations)
                            }
                        }
                        Text(
                            text = "Bolo! v${BuildConfig.VERSION_NAME} — built by Code-Beaker for private, offline voice dictation.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (showNewYearDecorations) {
                            Text(
                                text = "🎉 Wishing you a Happy New Year ${NewYearSeason.displayYear()}!",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = ChampagneGold,
                            )
                        }
                        HorizontalDivider(color = extras.outlineSubtle)
                        EnvironmentRow(
                            label = "License",
                            value = "GNU GPL v3.0 or later",
                        )
                        EnvironmentRow(
                            label = "TinyASR",
                            value = "Telegram / dkaraush (GPL-3.0-or-later)",
                        )
                        EnvironmentRow(
                            label = "sherpa-onnx",
                            value = "k2-fsa (Apache 2.0)",
                        )
                        EnvironmentRow(
                            label = "Whisper",
                            value = "OpenAI base.en via csukuangfj (MIT)",
                        )
                        EnvironmentRow(
                            label = "Typography",
                            value = "Google Sans Flex & Noto Serif (OFL 1.1)",
                        )
                        OutlinedButton(
                            onClick = { onOpenUpdateUrl("https://github.com/Code-Beaker/bolo-app") },
                            shape = CircleShape,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .heightIn(min = 42.dp)
                                .testTag("settings_credits_repo_button"),
                        ) {
                            Text(
                                text = "View source on GitHub",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }

    if (showClearHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showClearHistoryDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = "Delete all history?",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            },
            text = {
                Text(
                    text = "This will permanently remove all $historyCount saved transcription${if (historyCount == 1) "" else "s"} from this device.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                androidx.compose.material3.Button(
                    onClick = {
                        showClearHistoryDialog = false
                        onClearAllHistory()
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = extras.statusStop,
                        contentColor = Color.White,
                    ),
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .testTag("settings_confirm_clear_history"),
                ) {
                    Text("Delete all")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showClearHistoryDialog = false },
                    modifier = Modifier.heightIn(min = 44.dp),
                ) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
        )
    }

    if (showLanguageDialog) {
        OptionPickerDialog(
            title = "Language",
            options = DictationLanguage.entries.map { it to it.displayName },
            selected = prefs.defaultLanguage,
            onSelect = {
                onLanguageSelected(it)
                showLanguageDialog = false
            },
            onDismiss = { showLanguageDialog = false },
        )
    }

    if (showMicModeDialog) {
        OptionPickerDialog(
            title = "Microphone",
            options = MicPermissionMode.entries.map { it to it.displayName },
            selected = prefs.micPermissionMode,
            onSelect = {
                onMicModeSelected(it)
                showMicModeDialog = false
            },
            onDismiss = { showMicModeDialog = false },
        )
    }
}

@Composable
private fun EnvironmentRow(
    label: String,
    value: String,
) {
    val extras = LocalSuperWhisperExtras.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(108.dp),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = extras.textTertiary,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun SettingsActionRow(
    title: String,
    value: String,
    onClick: () -> Unit,
    testTag: String,
    valueColor: Color? = null,
) {
    val extras = LocalSuperWhisperExtras.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = valueColor ?: extras.textTertiary,
        )
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = extras.textTertiary,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    val extras = LocalSuperWhisperExtras.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 18.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary,
                uncheckedThumbColor = extras.textTertiary,
                uncheckedTrackColor = extras.surfaceElevated,
                uncheckedBorderColor = MaterialTheme.colorScheme.outline,
            ),
        )
    }
}

@Composable
private fun <T> OptionPickerDialog(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    val extras = LocalSuperWhisperExtras.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                options.forEach { (value, label) ->
                    val isSelected = value == selected
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isSelected) extras.accentTerracottaContainer else Color.Transparent,
                        border = if (isSelected) BorderStroke(1.dp, extras.accentTerracotta) else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onSelect(value) },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = extras.accentTerracotta,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text("Done", color = MaterialTheme.colorScheme.onSurface)
            }
        },
    )
}
