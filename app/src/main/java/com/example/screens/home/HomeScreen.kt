package com.example.screens.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.NumberFormat
import java.util.Locale
import com.example.components.AnimatedWaveform
import com.example.components.ChampagneGold
import com.example.components.NewYearConfettiBurst
import com.example.components.NewYearGreetingChip
import com.example.components.NewYearSeason
import com.example.components.NewYearSparkleBackdrop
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
    onOpenInsights: () -> Unit = {},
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
    animateHeroGradient: Boolean = true,
    showNewYearDecorations: Boolean = NewYearSeason.isActive(),
    modifier: Modifier = Modifier,
) {
    val extras = LocalSuperWhisperExtras.current
    val hasActiveInlinePhase = uiState.dictationPhase == OverlayPhase.RECORDING ||
        uiState.dictationPhase == OverlayPhase.PAUSED ||
        uiState.dictationPhase == OverlayPhase.PREVIEW

    var showSearch by remember { mutableStateOf(false) }
    var showClearAllDialog by remember { mutableStateOf(false) }
    val isNewYear = showNewYearDecorations
    var confettiTrigger by remember(isNewYear) { mutableStateOf(if (isNewYear) 1 else 0) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        if (isNewYear) {
            NewYearSparkleBackdrop(
                animate = animateHeroGradient,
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
                top = topContentPadding + 16.dp,
                bottom = bottomContentPadding,
            ),
        ) {
            // Soft-gradient hero stat card showing total words spoken (tap to open Insights)
            item(key = "words_spoken_hero") {
                val accent = MaterialTheme.colorScheme.primary
                val formattedWords = remember(uiState.totalWordsSpoken) {
                    NumberFormat.getIntegerInstance(Locale.getDefault()).format(uiState.totalWordsSpoken)
                }
                val wordLabel = if (uiState.totalWordsSpoken == 1) "word spoken" else "words spoken"
                val driftState = if (animateHeroGradient) {
                    val infiniteTransition = rememberInfiniteTransition(label = "hero_gradient_motion")
                    infiniteTransition.animateFloat(
                        initialValue = 0f,
                        targetValue = 1f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(durationMillis = 6500, easing = FastOutSlowInEasing),
                            repeatMode = RepeatMode.Reverse,
                        ),
                        label = "hero_gradient_drift",
                    )
                } else {
                    remember { mutableStateOf(0f) }
                }
                val colorTop = accent.copy(alpha = if (extras.isDark) 0.18f else 0.14f)
                val colorMid = accent.copy(alpha = if (extras.isDark) 0.06f else 0.05f)
                val colorBase = extras.surfaceElevated
                val cardShape = RoundedCornerShape(24.dp)

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(cardShape)
                        .clickable {
                            if (isNewYear) confettiTrigger += 1
                            onOpenInsights()
                        }
                        .testTag("home_words_spoken_card"),
                    shape = cardShape,
                    color = androidx.compose.ui.graphics.Color.Transparent,
                    border = BorderStroke(
                        1.dp,
                        if (isNewYear) ChampagneGold.copy(alpha = if (extras.isDark) 0.42f else 0.50f)
                        else accent.copy(alpha = if (extras.isDark) 0.28f else 0.20f),
                    ),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .drawBehind {
                                val d = driftState.value
                                val brush = Brush.linearGradient(
                                    colors = listOf(colorTop, colorMid, colorBase),
                                    start = Offset(x = d * size.width * 0.22f, y = d * size.height * 0.25f),
                                    end = Offset(
                                        x = size.width * (1f - d * 0.22f),
                                        y = size.height * (1f - d * 0.25f),
                                    ),
                                )
                                drawRect(brush = brush)
                            },
                    ) {
                        if (isNewYear) {
                            NewYearConfettiBurst(
                                triggerKey = confettiTrigger,
                                accentColor = accent,
                                modifier = Modifier.matchParentSize(),
                            )
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 26.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = formattedWords,
                                style = MaterialTheme.typography.displaySmall.copy(
                                    fontFamily = MaterialTheme.typography.labelLarge.fontFamily,
                                    fontSize = 48.sp,
                                    lineHeight = 52.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-1.6).sp,
                                ),
                                color = accent,
                                maxLines = 1,
                            )
                            Text(
                                text = wordLabel,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Medium,
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (isNewYear) {
                                Spacer(Modifier.height(6.dp))
                                NewYearGreetingChip(animate = animateHeroGradient)
                            }
                        }
                    }
                }
            }

            // Test Pad directly below the words-spoken hero card
            item(key = "test_pad") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 18.dp),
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
