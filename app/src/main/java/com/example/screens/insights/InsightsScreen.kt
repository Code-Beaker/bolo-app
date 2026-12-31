package com.example.screens.insights

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.components.ChampagneGold
import com.example.components.EditorialCard
import com.example.components.NewYearGreetingChip
import com.example.components.NewYearSeason
import com.example.components.NewYearSparkleBackdrop
import com.example.components.NewYearTwinkleStar
import com.example.ui.theme.LocalSuperWhisperExtras
import com.example.ui.theme.SerifItalicEmptyStyle
import com.example.utils.TimeFormatter

@Composable
fun InsightsScreen(
    stats: InsightsStats,
    topContentPadding: Dp = 18.dp,
    bottomContentPadding: Dp = 18.dp,
    animateDecorations: Boolean = true,
    showNewYearDecorations: Boolean = NewYearSeason.isActive(),
    modifier: Modifier = Modifier,
) {
    val extras = LocalSuperWhisperExtras.current
    val accent = MaterialTheme.colorScheme.primary

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        if (showNewYearDecorations) {
            NewYearSparkleBackdrop(
                animate = animateDecorations,
                accentColor = accent,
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
            // Subtle New Year banner chip
            if (showNewYearDecorations) {
                item(key = "ny_insights_chip") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        NewYearGreetingChip(
                            label = "Your ${NewYearSeason.displayYear()} starts here",
                            animate = animateDecorations,
                        )
                        NewYearTwinkleStar(animate = animateDecorations)
                    }
                }
            }

            // Top summary grid
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    StatCard(
                        label = "Total dictations",
                        value = stats.totalDictations.toString(),
                        modifier = Modifier.weight(1f),
                    )
                    StatCard(
                        label = "Total words",
                        value = stats.totalWords.toString(),
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    StatCard(
                        label = "Time spoken",
                        value = TimeFormatter.formatDuration(stats.totalDurationSeconds),
                        modifier = Modifier.weight(1f),
                    )
                    StatCard(
                        label = "Day streak",
                        value = if (stats.streakDays == 1) "1 day" else "${stats.streakDays} days",
                        accentValue = stats.streakDays > 0,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Today snapshot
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
                                text = "Today",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            if (showNewYearDecorations) {
                                NewYearTwinkleStar(animate = animateDecorations)
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Dictations recorded",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "${stats.todayDictations}",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = MaterialTheme.typography.labelLarge.fontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.4).sp,
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        HorizontalDivider(color = extras.outlineSubtle)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Words dictated",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "${stats.todayWords}",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = MaterialTheme.typography.labelLarge.fontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.4).sp,
                                ),
                                color = accent,
                            )
                        }
                        HorizontalDivider(color = extras.outlineSubtle)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Avg. words per dictation",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "${stats.averageWordsPerDictation}",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = MaterialTheme.typography.labelLarge.fontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.4).sp,
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }

            // Last 7 days daily bar chart
            item {
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Last 7 days",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Daily word count across your local history.",
                                style = MaterialTheme.typography.bodySmall,
                                color = extras.textTertiary,
                            )
                        }

                        if (stats.totalDictations == 0) {
                            Text(
                                text = "Start dictating to see your daily activity here.",
                                style = SerifItalicEmptyStyle.copy(
                                    fontFamily = MaterialTheme.typography.titleLarge.fontFamily,
                                ),
                                color = extras.textTertiary,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 18.dp),
                                textAlign = TextAlign.Center,
                            )
                        } else {
                            val maxWords = (stats.dailyPoints.maxOfOrNull { it.words } ?: 0).coerceAtLeast(1)
                            val trackColor = extras.surfaceHigh
                            val barReveal = remember { Animatable(0f) }
                            LaunchedEffect(Unit) {
                                barReveal.animateTo(
                                    targetValue = 1f,
                                    animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
                                )
                            }
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(128.dp),
                            ) {
                                val count = stats.dailyPoints.size.coerceAtLeast(1)
                                val slotW = size.width / count
                                val barW = slotW * 0.48f
                                val maxH = size.height - 6.dp.toPx()

                                stats.dailyPoints.forEachIndexed { idx, pt ->
                                    val x = idx * slotW + (slotW - barW) / 2f
                                    // Background rail
                                    drawRoundRect(
                                        color = trackColor,
                                        topLeft = Offset(x, 0f),
                                        size = Size(barW, maxH),
                                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                                    )
                                    // Animated value bar
                                    if (pt.words > 0) {
                                        val targetH = (pt.words.toFloat() / maxWords * maxH).coerceAtLeast(8.dp.toPx())
                                        val h = targetH * barReveal.value
                                        drawRoundRect(
                                            color = accent,
                                            topLeft = Offset(x, maxH - h),
                                            size = Size(barW, h),
                                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                stats.dailyPoints.forEach { pt ->
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Text(
                                            text = pt.dayLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = extras.textTertiary,
                                        )
                                        Text(
                                            text = "${pt.words}",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (pt.words > 0) FontWeight.SemiBold else FontWeight.Normal,
                                            ),
                                            color = if (pt.words > 0) {
                                                MaterialTheme.colorScheme.onSurface
                                            } else {
                                                extras.textTertiary
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Source breakdown
            item {
                val totalSource = (stats.overlayCount + stats.inAppCount).coerceAtLeast(1)
                EditorialCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "Where you dictate",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        SourceRow(
                            label = "Floating pill",
                            count = stats.overlayCount,
                            fraction = stats.overlayCount.toFloat() / totalSource,
                        )
                        SourceRow(
                            label = "In-app mic",
                            count = stats.inAppCount,
                            fraction = stats.inAppCount.toFloat() / totalSource,
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun StatCard(
    label: String,
    value: String,
    accentValue: Boolean = false,
    modifier: Modifier = Modifier,
) {
    EditorialCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.5.sp,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.displaySmall.copy(
                    fontFamily = MaterialTheme.typography.labelLarge.fontFamily,
                    fontSize = 36.sp,
                    lineHeight = 40.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-1.0).sp,
                ),
                maxLines = 1,
                color = if (accentValue) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            )
        }
    }
}

@Composable
private fun SourceRow(
    label: String,
    count: Int,
    fraction: Float,
) {
    val extras = LocalSuperWhisperExtras.current
    val animatedFraction by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing),
        label = "source_bar_progress",
    )
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "$count",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = extras.textTertiary,
            )
        }
        LinearProgressIndicator(
            progress = { animatedFraction },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(99.dp)),
            color = MaterialTheme.colorScheme.primary,
            trackColor = extras.surfaceHigh,
        )
    }
}
