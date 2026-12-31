package com.example.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

val ChampagneGold = Color(0xFFF2BE42)
val SoftGold = Color(0xFFFFE18A)
val FestiveCoral = Color(0xFFE8745B)
val FestiveEmerald = Color(0xFF4AA67D)

object NewYearSeason {
    /**
     * Active automatically during New Year week (Dec 28 through Jan 7).
     */
    fun isActive(calendar: Calendar = Calendar.getInstance()): Boolean {
        val month = calendar.get(Calendar.MONTH)
        val day = calendar.get(Calendar.DAY_OF_MONTH)
        return (month == Calendar.DECEMBER && day >= 28) ||
            (month == Calendar.JANUARY && day <= 7)
    }

    /**
     * Upcoming/current New Year number (e.g. 2027 on Dec 31, 2026 and Jan 1, 2027).
     */
    fun displayYear(calendar: Calendar = Calendar.getInstance()): Int {
        val year = calendar.get(Calendar.YEAR)
        return if (calendar.get(Calendar.MONTH) == Calendar.DECEMBER) year + 1 else year
    }
}

/**
 * Compact pill badge shown beside the app title during New Year week with a gently twinkling star.
 */
@Composable
fun NewYearBadge(
    year: Int = NewYearSeason.displayYear(),
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "ny_badge_twinkle")
    val twinkle = transition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "ny_badge_scale",
    )

    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = ChampagneGold.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.45f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Canvas(
                modifier = Modifier
                    .size(11.dp)
                    .graphicsLayer {
                        val s = twinkle.value
                        scaleX = s
                        scaleY = s
                        alpha = (0.65f + (s - 0.72f) * 0.85f).coerceIn(0.6f, 1f)
                    },
            ) {
                drawFourPointStar(
                    center = Offset(size.width / 2f, size.height / 2f),
                    outerRadius = size.minDimension * 0.48f,
                    color = ChampagneGold,
                )
            }
            Text(
                text = "$year",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.4.sp,
                ),
                color = ChampagneGold,
            )
        }
    }
}

private data class SparkleSpec(
    val xFraction: Float,
    val yStart: Float,
    val speed: Float,
    val swayAmp: Float,
    val phase: Float,
    val sizeDp: Float,
    val isStar: Boolean,
    val colorIndex: Int,
)

private val defaultSparkles = listOf(
    SparkleSpec(0.08f, 0.05f, 0.40f, 0.018f, 0.0f, 7f, true, 0),
    SparkleSpec(0.22f, 0.24f, 0.28f, 0.012f, 1.1f, 3.5f, false, 1),
    SparkleSpec(0.36f, 0.11f, 0.35f, 0.015f, 2.0f, 5.5f, true, 2),
    SparkleSpec(0.51f, 0.33f, 0.25f, 0.014f, 3.2f, 3f, false, 0),
    SparkleSpec(0.67f, 0.08f, 0.42f, 0.016f, 4.1f, 6.5f, true, 0),
    SparkleSpec(0.81f, 0.27f, 0.30f, 0.013f, 5.0f, 3.5f, false, 3),
    SparkleSpec(0.92f, 0.16f, 0.38f, 0.015f, 1.7f, 6f, true, 1),
    SparkleSpec(0.14f, 0.56f, 0.24f, 0.012f, 2.7f, 3f, false, 2),
    SparkleSpec(0.45f, 0.62f, 0.26f, 0.014f, 0.6f, 5f, true, 0),
    SparkleSpec(0.75f, 0.52f, 0.29f, 0.016f, 3.8f, 4f, false, 1),
    SparkleSpec(0.88f, 0.72f, 0.22f, 0.010f, 4.6f, 5.5f, true, 3),
    SparkleSpec(0.29f, 0.80f, 0.23f, 0.012f, 5.5f, 3.5f, false, 0),
)

/**
 * Airy, low-cost ambient New Year sparkles drifting gently behind content.
 * Draws purely in the Canvas phase (zero recomposition per frame) and pauses when [animate] is false.
 */
@Composable
fun NewYearSparkleBackdrop(
    animate: Boolean,
    accentColor: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    val palette = remember(accentColor, isDark) {
        val alphaScale = if (isDark) 0.55f else 0.48f
        listOf(
            ChampagneGold.copy(alpha = alphaScale),
            SoftGold.copy(alpha = alphaScale * 0.9f),
            accentColor.copy(alpha = alphaScale * 0.8f),
            FestiveEmerald.copy(alpha = alphaScale * 0.7f),
        )
    }

    val progress = if (animate) {
        val transition = rememberInfiniteTransition(label = "ny_backdrop_drift")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 12_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "ny_backdrop_progress",
        )
    } else {
        remember { Animatable(0.25f).asState() }
    }

    Canvas(modifier = modifier) {
        val t = progress.value
        val w = size.width
        val h = size.height
        defaultSparkles.forEach { sp ->
            val yFrac = (sp.yStart + t * sp.speed) % 1f
            val xFrac = (sp.xFraction + sin(t * 2f * PI + sp.phase).toFloat() * sp.swayAmp)
                .coerceIn(0.03f, 0.97f)
            val twinkle = 0.55f + 0.45f * sin(t * 4f * PI + sp.phase * 1.3f).toFloat()
            val c = palette[sp.colorIndex].copy(alpha = palette[sp.colorIndex].alpha * twinkle)
            val pos = Offset(x = w * xFrac, y = h * yFrac)
            val px = sp.sizeDp.dp.toPx()
            if (sp.isStar) {
                drawFourPointStar(center = pos, outerRadius = px * (0.8f + 0.25f * twinkle), color = c)
            } else {
                drawCircle(color = c, radius = px * 0.65f, center = pos)
            }
        }
    }
}

private data class ConfettiParticle(
    val angleRad: Float,
    val speed: Float,
    val sizeDp: Float,
    val spinDeg: Float,
    val isRibbon: Boolean,
    val colorIndex: Int,
)

private val burstParticles = List(22) { idx ->
    val angle = (idx * (360f / 22f) + (idx % 3) * 7f) * (PI.toFloat() / 180f)
    ConfettiParticle(
        angleRad = angle,
        speed = 0.55f + (idx % 4) * 0.16f,
        sizeDp = 3.5f + (idx % 3) * 1.4f,
        spinDeg = (if (idx % 2 == 0) 1f else -1f) * (140f + (idx % 5) * 40f),
        isRibbon = idx % 2 == 0,
        colorIndex = idx % 4,
    )
}

/**
 * Playful one-shot confetti burst played whenever [triggerKey] increments.
 */
@Composable
fun NewYearConfettiBurst(
    triggerKey: Int,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val burst = remember { Animatable(1f) }
    LaunchedEffect(triggerKey) {
        if (triggerKey > 0) {
            burst.snapTo(0f)
            burst.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            )
        }
    }
    val colors = remember(accentColor) {
        listOf(ChampagneGold, accentColor, FestiveCoral, FestiveEmerald)
    }

    Canvas(modifier = modifier) {
        val p = burst.value
        if (p >= 0.999f) return@Canvas
        val fade = (1f - p).coerceIn(0f, 1f)
        val origin = Offset(size.width / 2f, size.height / 2f)
        val maxDist = size.width * 0.52f
        val gravity = size.height * 0.24f * p * p

        burstParticles.forEach { pt ->
            val startOffset = size.width * 0.20f
            val dist = startOffset + maxDist * 0.72f * pt.speed * p
            val x = origin.x + cos(pt.angleRad) * dist
            val y = origin.y + sin(pt.angleRad) * (dist * 0.58f) + gravity
            val sz = pt.sizeDp.dp.toPx()
            val c = colors[pt.colorIndex].copy(alpha = fade)
            rotate(degrees = pt.spinDeg * p, pivot = Offset(x, y)) {
                if (pt.isRibbon) {
                    drawRoundRect(
                        color = c,
                        topLeft = Offset(x - sz * 1.1f, y - sz * 0.4f),
                        size = Size(sz * 2.2f, sz * 0.8f),
                        cornerRadius = CornerRadius(sz * 0.35f, sz * 0.35f),
                    )
                } else {
                    drawCircle(color = c, radius = sz * 0.65f, center = Offset(x, y))
                }
            }
        }
    }
}

/**
 * Subtle animated greeting pill placed inside cards during New Year week.
 * Features a twinkling 4-point star drawn in Canvas + gentle border shimmer.
 */
@Composable
fun NewYearGreetingChip(
    label: String = "Happy New Year ${NewYearSeason.displayYear()}",
    animate: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val twinkle = if (animate) {
        val transition = rememberInfiniteTransition(label = "ny_chip_twinkle")
        transition.animateFloat(
            initialValue = 0.65f,
            targetValue = 1.15f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "ny_chip_star_scale",
        )
    } else {
        remember { Animatable(1f).asState() }
    }

    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = ChampagneGold.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.42f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Canvas(
                modifier = Modifier
                    .size(10.dp)
                    .graphicsLayer {
                        val s = twinkle.value
                        scaleX = s
                        scaleY = s
                        alpha = (0.6f + (s - 0.65f) * 0.8f).coerceIn(0.6f, 1f)
                    },
            ) {
                drawFourPointStar(
                    center = Offset(size.width / 2f, size.height / 2f),
                    outerRadius = size.minDimension * 0.48f,
                    color = ChampagneGold,
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.3.sp,
                ),
                color = ChampagneGold,
            )
        }
    }
}

/**
 * Compact twinkling 4-point gold star accent for card headers or section titles.
 */
@Composable
fun NewYearTwinkleStar(
    animate: Boolean = true,
    sizeDp: Float = 13f,
    modifier: Modifier = Modifier,
) {
    val scaleState = if (animate) {
        val transition = rememberInfiniteTransition(label = "ny_inline_star")
        transition.animateFloat(
            initialValue = 0.72f,
            targetValue = 1.18f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1750, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "ny_inline_star_scale",
        )
    } else {
        remember { Animatable(1f).asState() }
    }

    Canvas(
        modifier = modifier
            .size(sizeDp.dp)
            .graphicsLayer {
                val s = scaleState.value
                scaleX = s
                scaleY = s
                alpha = (0.55f + (s - 0.72f) * 0.9f).coerceIn(0.55f, 1f)
                rotationZ = (s - 0.95f) * 28f
            },
    ) {
        drawFourPointStar(
            center = Offset(size.width / 2f, size.height / 2f),
            outerRadius = size.minDimension * 0.48f,
            color = ChampagneGold,
        )
    }
}

private fun DrawScope.drawFourPointStar(
    center: Offset,
    outerRadius: Float,
    color: Color,
) {
    val inner = outerRadius * 0.28f
    val path = Path().apply {
        moveTo(center.x, center.y - outerRadius)
        quadraticTo(center.x + inner * 0.4f, center.y - inner * 0.4f, center.x + outerRadius, center.y)
        quadraticTo(center.x + inner * 0.4f, center.y + inner * 0.4f, center.x, center.y + outerRadius)
        quadraticTo(center.x - inner * 0.4f, center.y + inner * 0.4f, center.x - outerRadius, center.y)
        quadraticTo(center.x - inner * 0.4f, center.y - inner * 0.4f, center.x, center.y - outerRadius)
        close()
    }
    drawPath(path = path, color = color)
}
