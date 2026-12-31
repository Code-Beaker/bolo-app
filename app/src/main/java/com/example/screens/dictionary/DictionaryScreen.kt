package com.example.screens.dictionary

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.components.NewYearGreetingChip
import com.example.components.NewYearSeason
import com.example.components.NewYearSparkleBackdrop
import com.example.components.NewYearTwinkleStar
import com.example.data.DictionaryWordEntity
import com.example.ui.theme.LocalSuperWhisperExtras
import com.example.ui.theme.SerifItalicEmptyStyle

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DictionaryScreen(
    uiState: DictionaryUiState,
    onHotwordsChange: (String) -> Unit,
    onContextPromptChange: (String) -> Unit,
    onSaveContextChanges: () -> Unit,
    onSelectRow: (Long) -> Unit,
    onAddClick: () -> Unit,
    onEditRow: (DictionaryWordEntity) -> Unit,
    onRemoveSelected: () -> Unit,
    onSaveReplacement: (heard: String, replaceWith: String) -> Unit,
    onDismissDialog: () -> Unit,
    topContentPadding: Dp = 18.dp,
    bottomContentPadding: Dp = 0.dp,
    animateDecorations: Boolean = true,
    showNewYearDecorations: Boolean = NewYearSeason.isActive(),
    modifier: Modifier = Modifier,
) {
    val extras = LocalSuperWhisperExtras.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        if (showNewYearDecorations) {
            NewYearSparkleBackdrop(
                animate = animateDecorations,
                accentColor = MaterialTheme.colorScheme.primary,
                isDark = extras.isDark,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = topContentPadding + 14.dp,
                bottom = 18.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            // Hotwords section
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (showNewYearDecorations) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            NewYearGreetingChip(
                                label = "New Year ${NewYearSeason.displayYear()} Vocabulary",
                                animate = animateDecorations,
                            )
                            NewYearTwinkleStar(animate = animateDecorations)
                        }
                    }
                    Text(
                        text = "Hotwords",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Comma-separated names, places, or jargon to bias Whisper recognition.",
                        style = MaterialTheme.typography.bodySmall,
                        color = extras.textTertiary,
                    )
                    Spacer(Modifier.height(4.dp))
                    OutlinedTextField(
                        value = uiState.hotwords,
                        onValueChange = onHotwordsChange,
                        minLines = 3,
                        maxLines = 5,
                        placeholder = {
                            Text(
                                text = "daylog, Antigravity IDE, TailwindCSS…",
                                color = extras.textTertiary,
                            )
                        },
                        shape = RoundedCornerShape(8.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            focusedBorderColor = extras.accentTerracotta,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            cursorColor = extras.accentTerracotta,
                        ),
                        textStyle = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dictionary_hotwords_input"),
                    )
                }
            }

            // Context prompt section
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Context prompt",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "A short sentence describing your typical vocabulary or domain.",
                        style = MaterialTheme.typography.bodySmall,
                        color = extras.textTertiary,
                    )
                    Spacer(Modifier.height(4.dp))
                    OutlinedTextField(
                        value = uiState.contextPrompt,
                        onValueChange = onContextPromptChange,
                        minLines = 3,
                        maxLines = 5,
                        placeholder = {
                            Text(
                                text = "This is a technical discussion about building Android apps…",
                                color = extras.textTertiary,
                            )
                        },
                        shape = RoundedCornerShape(8.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            focusedBorderColor = extras.accentTerracotta,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            cursorColor = extras.accentTerracotta,
                        ),
                        textStyle = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dictionary_context_input"),
                    )
                }
            }

            // Replacements table section
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = "Replacements",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = "Case-insensitive whole-word replacements applied after transcription.",
                                style = MaterialTheme.typography.bodySmall,
                                color = extras.textTertiary,
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = onAddClick,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("dictionary_add_button"),
                            ) {
                                Text("Add", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                            }
                            OutlinedButton(
                                onClick = onRemoveSelected,
                                enabled = uiState.selectedReplacementId != null,
                                shape = CircleShape,
                                border = BorderStroke(
                                    1.dp,
                                    if (uiState.selectedReplacementId != null) {
                                        MaterialTheme.colorScheme.outline
                                    } else {
                                        extras.outlineSubtle
                                    },
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                    disabledContentColor = extras.textTertiary,
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("dictionary_remove_button"),
                            ) {
                                Text("Remove", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                            }
                        }
                    }

                    // Crisp 2-column HEARD | REPLACE WITH table
                    val tableShape = RoundedCornerShape(8.dp)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(tableShape)
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.dp, MaterialTheme.colorScheme.outline, tableShape),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(extras.tableHeader)
                                .height(38.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "HEARD",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.8.sp,
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 10.dp),
                            )
                            VerticalDivider(color = MaterialTheme.colorScheme.outline)
                            Text(
                                text = "REPLACE WITH",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.8.sp,
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 10.dp),
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                        if (uiState.replacements.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 28.dp, horizontal = 16.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "No replacement rules yet. Tap Add to create one.",
                                    style = SerifItalicEmptyStyle.copy(
                                        fontFamily = MaterialTheme.typography.titleLarge.fontFamily,
                                    ),
                                    color = extras.textTertiary,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        } else {
                            uiState.replacements.forEachIndexed { index, item ->
                                val isSelected = item.id == uiState.selectedReplacementId
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .background(
                                            if (isSelected) {
                                                extras.accentTerracottaContainer
                                            } else {
                                                Color.Transparent
                                            },
                                        )
                                        .combinedClickable(
                                            onClick = { onSelectRow(item.id) },
                                            onDoubleClick = { onEditRow(item) },
                                            onLongClick = { onEditRow(item) },
                                        )
                                        .testTag("dictionary_row_${item.id}"),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = item.spokenAs.ifBlank { "—" },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                    )
                                    VerticalDivider(color = extras.outlineSubtle)
                                    Text(
                                        text = item.term,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                    )
                                }
                                if (index < uiState.replacements.lastIndex) {
                                    HorizontalDivider(color = extras.outlineSubtle)
                                }
                            }
                        }
                    }

                    Text(
                        text = "Tap a row to select for Remove · double-tap or hold to edit.",
                        style = MaterialTheme.typography.bodySmall,
                        color = extras.textTertiary,
                    )
                }
            }
        }

        // Sticky bottom save bar seated cleanly above floating bottom nav
        HorizontalDivider(color = extras.outlineSubtle)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
                .padding(bottom = bottomContentPadding),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = when {
                        uiState.hasUnsavedChanges -> "Unsaved changes"
                        else -> "Saved · applies on next transcription"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (uiState.hasUnsavedChanges) {
                        extras.accentTerracotta
                    } else {
                        extras.textTertiary
                    },
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp),
                )
                Button(
                    onClick = onSaveContextChanges,
                    enabled = uiState.hasUnsavedChanges,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        disabledContainerColor = extras.tableHeader,
                        disabledContentColor = extras.textTertiary,
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("dictionary_save_changes_button"),
                ) {
                    Text("Save changes", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                }
            }
        }
    }
    }

    if (uiState.showAddDialog) {
        val editing = uiState.editingReplacement
        var heard by remember(editing?.id) { mutableStateOf(editing?.spokenAs.orEmpty()) }
        var replaceWith by remember(editing?.id) { mutableStateOf(editing?.term.orEmpty()) }

        AlertDialog(
            onDismissRequest = onDismissDialog,
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = if (editing == null) "Add replacement" else "Edit replacement",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = heard,
                        onValueChange = { heard = it },
                        singleLine = true,
                        label = { Text("Heard") },
                        placeholder = { Text("e.g. day log") },
                        shape = RoundedCornerShape(8.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = extras.accentTerracotta,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            cursorColor = extras.accentTerracotta,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dictionary_heard_input"),
                    )
                    OutlinedTextField(
                        value = replaceWith,
                        onValueChange = { replaceWith = it },
                        singleLine = true,
                        label = { Text("Replace with") },
                        placeholder = { Text("e.g. daylog") },
                        shape = RoundedCornerShape(8.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = extras.accentTerracotta,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            cursorColor = extras.accentTerracotta,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dictionary_replace_input"),
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = onDismissDialog,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = {
                Button(
                    onClick = { onSaveReplacement(heard, replaceWith) },
                    enabled = replaceWith.isNotBlank(),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("dictionary_dialog_save_button"),
                ) {
                    Text(if (editing == null) "Add" else "Save")
                }
            },
        )
    }
}
