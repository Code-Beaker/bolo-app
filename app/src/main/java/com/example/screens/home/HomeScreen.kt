package com.example.screens.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.components.AnimatedWaveform
import com.example.components.TranscriptionRow
import com.example.data.TranscriptionEntity
import com.example.models.DockSide
import com.example.models.OverlayPhase
import com.example.overlay.FloatingOverlayContent
import com.example.ui.theme.LocalSuperWhisperExtras
import com.example.ui.theme.MonoTimerStyle
import com.example.ui.theme.SerifItalicEmptyStyle
import com.example.utils.TimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    uiState: HomeUiState,
    onTapToSpeak: () -> Unit,
    onStartInlineDictation: () -> Unit,
    onToggleFloatingMic: () -> Unit,
    onOpenOverlayConfig: () -> Unit,
    onCopyText: (String) -> Unit,
    onDeleteHistory: (TranscriptionEntity) -> Unit,
    onClearAllHistory: () -> Unit,
    onHistoryQueryChange: (String) -> Unit,
    onSelectHistoryEntry: (TranscriptionEntity?) -> Unit,
    onTestPadChange: (String) -> Unit,
    onPasteTestPad: () -> Unit,
    onClearTestPad: () -> Unit,
    onPauseResumeDictation: () -> Unit,
    onStopDictation: () -> Unit,
    onInsertToTestPad: (String) -> Unit,
    onDismissDictation: () -> Unit,
    topContentPadding: Dp = 20.dp,
    bottomContentPadding: Dp = 20.dp,
    modifier: Modifier = Modifier,
) {
    val extras = LocalSuperWhisperExtras.current
    val hasActiveInlinePhase = uiState.dictationPhase == OverlayPhase.RECORDING ||
        uiState.dictationPhase == OverlayPhase.PAUSED ||
        uiState.dictationPhase == OverlayPhase.PREVIEW

    var showTestPad by remember { mutableStateOf(false) }
    var showSearch by remember { mutableStateOf(false) }
    var showClearAllDialog by remember { mutableStateOf(false) }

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
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = topContentPadding + 16.dp,
                bottom = bottomContentPadding,
            ),
        ) {
            // Primary desktop-matched Tap to Speak button
            item(key = "tap_to_speak") {
                val isRecording = uiState.dictationPhase == OverlayPhase.RECORDING
                val isPaused = uiState.dictationPhase == OverlayPhase.PAUSED
                val isProcessing = uiState.dictationPhase == OverlayPhase.PROCESSING

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .clip(CircleShape)
                        .clickable(
                            enabled = !isProcessing && uiState.isModelReady,
                            onClick = onTapToSpeak,
                        )
                        .testTag("home_tap_to_speak_button"),
                    shape = CircleShape,
                    color = extras.surfaceElevated,
                    border = BorderStroke(
                        width = 1.dp,
                        color = when {
                            isRecording -> extras.accentTerracotta
                            else -> extras.outlineSubtle
                        },
                    ),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        when {
                            isRecording || isPaused -> {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(if (isPaused) extras.statusWarning else extras.statusStop),
                                )
                                Spacer(Modifier.width(12.dp))
                                AnimatedWaveform(
                                    isActive = isRecording,
                                    barCount = 14,
                                    accentStart = extras.accentTerracotta,
                                    accentEnd = extras.accentTerracotta.copy(alpha = 0.68f),
                                    inactiveColor = extras.textTertiary,
                                    modifier = Modifier
                                        .width(74.dp)
                                        .height(22.dp),
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = TimeFormatter.formatDuration(uiState.elapsedSeconds),
                                    style = MonoTimerStyle.copy(
                                        fontFamily = MaterialTheme.typography.labelLarge.fontFamily,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(Modifier.width(14.dp))
                                Text(
                                    text = "Stop",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = extras.statusStop,
                                )
                            }
                            isProcessing -> {
                                Text(
                                    text = "Transcribing…",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = extras.textTertiary,
                                )
                            }
                            else -> {
                                Text(
                                    text = "Tap to Speak",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                Text(
                    text = "Tap to record or use the floating waveform pill · auto-pastes via clipboard",
                    style = MaterialTheme.typography.bodySmall,
                    color = extras.textTertiary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // Quiet secondary row: Floating mic toggle, Configure, Test pad toggle
            item(key = "secondary_actions") {
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = onToggleFloatingMic,
                        enabled = uiState.isServiceRunning || uiState.isModelReady,
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .testTag("home_toggle_floating_button"),
                        shape = CircleShape,
                        border = BorderStroke(
                            1.dp,
                            if (uiState.isServiceRunning) extras.statusReady else MaterialTheme.colorScheme.outline,
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (uiState.isServiceRunning) extras.statusReady else extras.textTertiary),
                        )
                        Spacer(Modifier.width(7.dp))
                        Text(
                            text = if (uiState.isServiceRunning) "Pill active" else "Start pill",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }

                    OutlinedButton(
                        onClick = { showTestPad = !showTestPad },
                        modifier = Modifier
                            .height(42.dp)
                            .testTag("home_test_pad_toggle"),
                        shape = CircleShape,
                        border = BorderStroke(
                            1.dp,
                            if (showTestPad) extras.accentTerracotta else MaterialTheme.colorScheme.outline,
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                    ) {
                        Text(
                            text = "Test pad",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (showTestPad) FontWeight.Bold else FontWeight.SemiBold,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }

                    OutlinedButton(
                        onClick = onOpenOverlayConfig,
                        modifier = Modifier
                            .height(42.dp)
                            .testTag("home_configure_overlay_button"),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                    ) {
                        Text(
                            text = "Overlay",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            // Expandable quick Test Pad (auto-shown when recording stops if text pasted or toggled)
            item(key = "test_pad") {
                AnimatedVisibility(visible = showTestPad || uiState.testPadText.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Test pad",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Row {
                                TextButton(
                                    onClick = onPasteTestPad,
                                    modifier = Modifier.testTag("test_pad_paste_button"),
                                ) {
                                    Text("Paste", color = extras.accentTerracotta)
                                }
                                if (uiState.testPadText.isNotEmpty()) {
                                    TextButton(
                                        onClick = onClearTestPad,
                                        modifier = Modifier.testTag("test_pad_clear_button"),
                                    ) {
                                        Text("Clear", color = extras.textTertiary)
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = uiState.testPadText,
                            onValueChange = onTestPadChange,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_test_pad_input"),
                            placeholder = {
                                Text(
                                    text = "Your transcribed text will appear here…",
                                    color = extras.textTertiary,
                                )
                            },
                            minLines = 3,
                            maxLines = 5,
                            shape = RoundedCornerShape(10.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                focusedBorderColor = MaterialTheme.colorScheme.outline,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                                cursorColor = extras.accentTerracotta,
                            ),
                        )
                    }
                }
            }

            // Editorial serif History header (matches Screenshot 2)
            item(key = "history_header") {
                Spacer(Modifier.height(28.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "History",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    if (uiState.totalHistoryCount > 0) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    showSearch = !showSearch
                                    if (!showSearch) onHistoryQueryChange("")
                                },
                                modifier = Modifier.testTag("history_search_toggle"),
                            ) {
                                Icon(
                                    imageVector = if (showSearch) Icons.Rounded.Close else Icons.Rounded.Search,
                                    contentDescription = "Search history",
                                    tint = extras.textTertiary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            IconButton(
                                onClick = { showClearAllDialog = true },
                                modifier = Modifier.testTag("history_clear_all_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteSweep,
                                    contentDescription = "Delete all history",
                                    tint = extras.textTertiary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = showSearch) {
                    OutlinedTextField(
                        value = uiState.historyQuery,
                        onValueChange = onHistoryQueryChange,
                        singleLine = true,
                        placeholder = {
                            Text("Search transcripts…", color = extras.textTertiary)
                        },
                        trailingIcon = {
                            if (uiState.historyQuery.isNotEmpty()) {
                                IconButton(onClick = { onHistoryQueryChange("") }) {
                                    Icon(Icons.Rounded.Clear, contentDescription = "Clear", modifier = Modifier.size(16.dp))
                                }
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            focusedBorderColor = MaterialTheme.colorScheme.outline,
                            unfocusedBorderColor = extras.outlineSubtle,
                            cursorColor = extras.accentTerracotta,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp, bottom = 8.dp)
                            .testTag("history_search_input"),
                    )
                }
            }

            if (uiState.historyEntries.isEmpty()) {
                item(key = "history_empty") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 56.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (uiState.historyQuery.isBlank()) {
                                "Spoken transcripts will appear here."
                            } else {
                                "No matching transcripts."
                            },
                            style = SerifItalicEmptyStyle.copy(
                                fontFamily = MaterialTheme.typography.titleLarge.fontFamily,
                            ),
                            color = extras.textTertiary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            } else {
                item(key = "history_top_divider") {
                    Spacer(Modifier.height(6.dp))
                    HorizontalDivider(color = extras.outlineSubtle)
                }
                itemsIndexed(
                    items = uiState.historyEntries,
                    key = { _, item -> item.id },
                    contentType = { _, _ -> "transcription_row" },
                ) { index, entry ->
                    val onCopyItem = remember(entry.text, onCopyText) { { onCopyText(entry.text) } }
                    val onDeleteItem = remember(entry, onDeleteHistory) { { onDeleteHistory(entry) } }
                    val onClickItem = remember(entry, onSelectHistoryEntry) { { onSelectHistoryEntry(entry) } }
                    TranscriptionRow(
                        entry = entry,
                        onCopy = onCopyItem,
                        onDelete = onDeleteItem,
                        onClick = onClickItem,
                        showDivider = index < uiState.historyEntries.lastIndex,
                    )
                }
            }

            item(key = "bottom_spacer") {
                Spacer(Modifier.height(if (hasActiveInlinePhase) 96.dp else 44.dp))
            }
        }

        // Isolated keyboard-aware dock so IME animation frames never recompose the history LazyColumn
        InlineKeyboardDockContainer(
            uiState = uiState,
            hasActiveInlinePhase = hasActiveInlinePhase,
            onStartInlineDictation = onStartInlineDictation,
            onPauseResumeDictation = onPauseResumeDictation,
            onStopDictation = onStopDictation,
            onDismissDictation = onDismissDictation,
            onCopyText = onCopyText,
            onInsertToTestPad = onInsertToTestPad,
            modifier = Modifier
                .align(
                    when {
                        uiState.dictationPhase != OverlayPhase.COLLAPSED -> Alignment.BottomCenter
                        uiState.preferences.dockSide == DockSide.LEFT -> Alignment.BottomStart
                        else -> Alignment.BottomEnd
                    },
                ),
        )
    }

    if (showClearAllDialog) {
        AlertDialog(
            onDismissRequest = { showClearAllDialog = false },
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
                    text = "This will permanently remove all ${uiState.totalHistoryCount} saved transcription${if (uiState.totalHistoryCount == 1) "" else "s"} from this device.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearAllDialog = false
                        showSearch = false
                        onHistoryQueryChange("")
                        onClearAllHistory()
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = extras.statusStop,
                        contentColor = androidx.compose.ui.graphics.Color.White,
                    ),
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .testTag("history_confirm_clear_all"),
                ) {
                    Text("Delete all")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showClearAllDialog = false },
                    modifier = Modifier.heightIn(min = 44.dp),
                ) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
        )
    }

    uiState.selectedHistoryEntry?.let { entry ->
        ModalBottomSheet(
            onDismissRequest = { onSelectHistoryEntry(null) },
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${TimeFormatter.formatTimestamp(entry.timestampMillis)}  ·  ${entry.wordCount}w",
                        style = MaterialTheme.typography.labelSmall,
                        color = extras.textTertiary,
                    )
                    IconButton(onClick = { onSelectHistoryEntry(null) }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close")
                    }
                }

                Text(
                    text = entry.text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = {
                            onCopyText(entry.text)
                            onSelectHistoryEntry(null)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Copy")
                    }
                    OutlinedButton(
                        onClick = { onDeleteHistory(entry) },
                        modifier = Modifier.height(46.dp),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    ) {
                        Icon(
                            Icons.Rounded.Delete,
                            contentDescription = "Delete",
                            tint = extras.statusStop,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InlineKeyboardDockContainer(
    uiState: HomeUiState,
    hasActiveInlinePhase: Boolean,
    onStartInlineDictation: () -> Unit,
    onPauseResumeDictation: () -> Unit,
    onStopDictation: () -> Unit,
    onDismissDictation: () -> Unit,
    onCopyText: (String) -> Unit,
    onInsertToTestPad: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val isKeyboardOpen = WindowInsets.ime.getBottom(density) > 0
    AnimatedVisibility(
        visible = isKeyboardOpen || hasActiveInlinePhase,
        enter = fadeIn() + scaleIn(initialScale = 0.86f),
        exit = fadeOut() + scaleOut(targetScale = 0.86f),
        modifier = modifier
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("home_inline_keyboard_dock"),
    ) {
        FloatingOverlayContent(
            preferences = uiState.preferences,
            phase = uiState.dictationPhase,
            elapsedSeconds = uiState.elapsedSeconds,
            draft = uiState.activeDraft,
            feedbackBanner = null,
            onStartRecording = onStartInlineDictation,
            onPauseResume = onPauseResumeDictation,
            onStopRecording = onStopDictation,
            onCollapse = onDismissDictation,
            onCopyDraft = { uiState.activeDraft?.text?.let(onCopyText) },
            onInsertDraft = { uiState.activeDraft?.text?.let(onInsertToTestPad) },
            onRetry = onStartInlineDictation,
            onDragDelta = { _, _ -> },
            onDragEnd = {},
        )
    }
}
