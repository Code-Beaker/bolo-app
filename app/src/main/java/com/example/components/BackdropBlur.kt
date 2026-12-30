package com.example.components

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.node.requireGraphicsContext
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * Lightweight, zero-dependency real-time Gaussian backdrop blur state.
 *
 * Records the scrolling content once into a [GraphicsLayer], then draws a separate
 * RenderThread-safe blurred [GraphicsLayer] (`RenderEffect.createBlurEffect` on API 31+)
 * inside sibling overlays (top bar with progressive alpha mask, bottom pill navbar).
 * Falls back cleanly to tinted translucent surfaces on API < 31.
 */
@Stable
class BackdropBlurState(
    internal val contentLayer: GraphicsLayer?,
    val enabled: Boolean,
) {
    val isSupported: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && contentLayer != null
    internal var sourcePositionInRoot: Offset = Offset.Zero
    private val listeners = LinkedHashSet<DrawModifierNode>()

    internal fun register(node: DrawModifierNode) {
        listeners.add(node)
    }

    internal fun unregister(node: DrawModifierNode) {
        listeners.remove(node)
    }

    internal fun notifySourceDrawn() {
        if (listeners.isEmpty()) return
        for (node in listeners) {
            node.invalidateDraw()
        }
    }
}

@Composable
fun rememberBackdropBlurState(enabled: Boolean): BackdropBlurState {
    val supported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val layer = if (enabled && supported) rememberGraphicsLayer() else null
    return remember(layer, enabled) {
        BackdropBlurState(contentLayer = layer, enabled = enabled)
    }
}

fun Modifier.backdropBlurSource(state: BackdropBlurState): Modifier =
    this.then(BackdropBlurSourceElement(state))

enum class BlurFadeDirection {
    NONE,
    TOP,
    BOTTOM,
}

fun Modifier.backdropBlurEffect(
    state: BackdropBlurState,
    tint: Color,
    blurRadius: Dp = 20.dp,
    shape: Shape? = null,
    progressiveFadeFraction: Float = 0f,
    progressiveFadeDirection: BlurFadeDirection = BlurFadeDirection.TOP,
): Modifier = this.then(
    BackdropBlurEffectElement(
        state = state,
        tint = tint,
        blurRadius = blurRadius,
        shape = shape,
        progressiveFadeFraction = progressiveFadeFraction,
        progressiveFadeDirection = if (progressiveFadeFraction > 0f) progressiveFadeDirection else BlurFadeDirection.NONE,
    ),
)

private data class BackdropBlurSourceElement(
    val state: BackdropBlurState,
) : ModifierNodeElement<BackdropBlurSourceNode>() {
    override fun create() = BackdropBlurSourceNode(state)
    override fun update(node: BackdropBlurSourceNode) {
        node.state = state
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "backdropBlurSource"
    }
}

private class BackdropBlurSourceNode(
    var state: BackdropBlurState,
) : Modifier.Node(), DrawModifierNode, GlobalPositionAwareModifierNode {
    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        state.sourcePositionInRoot = coordinates.positionInRoot()
    }

    override fun ContentDrawScope.draw() {
        val layer = state.contentLayer
        if (state.enabled && state.isSupported && layer != null) {
            layer.record {
                this@draw.drawContent()
            }
            drawLayer(layer)
            state.notifySourceDrawn()
        } else {
            drawContent()
        }
    }
}

private data class BackdropBlurEffectElement(
    val state: BackdropBlurState,
    val tint: Color,
    val blurRadius: Dp,
    val shape: Shape?,
    val progressiveFadeFraction: Float,
    val progressiveFadeDirection: BlurFadeDirection,
) : ModifierNodeElement<BackdropBlurEffectNode>() {
    override fun create() = BackdropBlurEffectNode(
        state,
        tint,
        blurRadius,
        shape,
        progressiveFadeFraction,
        progressiveFadeDirection,
    )
    override fun update(node: BackdropBlurEffectNode) {
        node.updateParams(state, tint, blurRadius, shape, progressiveFadeFraction, progressiveFadeDirection)
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "backdropBlurEffect"
        properties["blurRadius"] = blurRadius
        properties["tint"] = tint
    }
}

private class BackdropBlurEffectNode(
    private var state: BackdropBlurState,
    private var tint: Color,
    private var blurRadius: Dp,
    private var shape: Shape?,
    private var progressiveFadeFraction: Float,
    private var progressiveFadeDirection: BlurFadeDirection,
) : Modifier.Node(), DrawModifierNode, GlobalPositionAwareModifierNode {

    private var positionInRoot: Offset = Offset.Zero
    private var cachedRadiusPx: Float = -1f
    private var cachedEffect: androidx.compose.ui.graphics.RenderEffect? = null
    private var blurLayer: GraphicsLayer? = null

    override fun onAttach() {
        state.register(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            blurLayer = requireGraphicsContext().createGraphicsLayer()
        }
    }

    override fun onDetach() {
        state.unregister(this)
        blurLayer?.let { layer ->
            requireGraphicsContext().releaseGraphicsLayer(layer)
        }
        blurLayer = null
    }

    fun updateParams(
        newState: BackdropBlurState,
        newTint: Color,
        newRadius: Dp,
        newShape: Shape?,
        newFade: Float,
        newDirection: BlurFadeDirection,
    ) {
        if (newState != state) {
            state.unregister(this)
            state = newState
            if (isAttached) state.register(this)
        }
        tint = newTint
        blurRadius = newRadius
        shape = newShape
        progressiveFadeFraction = newFade
        progressiveFadeDirection = newDirection
        invalidateDraw()
    }

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        val next = coordinates.positionInRoot()
        if (next != positionInRoot) {
            positionInRoot = next
            invalidateDraw()
        }
    }

    override fun ContentDrawScope.draw() {
        val sourceLayer = state.contentLayer
        val bLayer = blurLayer
        if (!state.enabled || !state.isSupported || sourceLayer == null || bLayer == null ||
            Build.VERSION.SDK_INT < Build.VERSION_CODES.S
        ) {
            drawTintedShape(size)
            drawContent()
            return
        }

        val widthPx = size.width.roundToInt()
        val heightPx = size.height.roundToInt()
        if (widthPx <= 0 || heightPx <= 0) {
            drawContent()
            return
        }

        val radiusPx = blurRadius.toPx().coerceAtLeast(1f)
        if (cachedRadiusPx != radiusPx || cachedEffect == null) {
            cachedRadiusPx = radiusPx
            cachedEffect = RenderEffect.createBlurEffect(
                radiusPx,
                radiusPx,
                Shader.TileMode.CLAMP,
            ).asComposeRenderEffect()
        }

        val offsetX = state.sourcePositionInRoot.x - positionInRoot.x
        val offsetY = state.sourcePositionInRoot.y - positionInRoot.y

        bLayer.renderEffect = cachedEffect
        bLayer.record(size = IntSize(widthPx, heightPx)) {
            translate(left = offsetX, top = offsetY) {
                drawLayer(sourceLayer)
            }
        }

        val targetShape = shape
        if (progressiveFadeFraction > 0f && progressiveFadeDirection != BlurFadeDirection.NONE) {
            val maskBrush = if (progressiveFadeDirection == BlurFadeDirection.TOP) {
                val fadeStart = (1f - progressiveFadeFraction).coerceIn(0f, 1f)
                Brush.verticalGradient(
                    0f to Color.Black,
                    fadeStart to Color.Black,
                    (fadeStart + (1f - fadeStart) * 0.55f) to Color.Black.copy(alpha = 0.52f),
                    1f to Color.Transparent,
                    startY = 0f,
                    endY = size.height,
                )
            } else {
                val fadeEnd = progressiveFadeFraction.coerceIn(0f, 1f)
                Brush.verticalGradient(
                    0f to Color.Transparent,
                    (fadeEnd * 0.45f) to Color.Black.copy(alpha = 0.52f),
                    fadeEnd to Color.Black,
                    1f to Color.Black,
                    startY = 0f,
                    endY = size.height,
                )
            }
            val canvas = drawContext.canvas
            canvas.saveLayer(Rect(0f, 0f, size.width, size.height), Paint())
            drawLayer(bLayer)
            drawRect(color = tint, size = size)
            drawRect(brush = maskBrush, size = size, blendMode = BlendMode.DstIn)
            canvas.restore()
            drawContent()
        } else if (targetShape != null) {
            val outline = targetShape.createOutline(size, layoutDirection, this)
            val path = Path().apply {
                when (outline) {
                    is Outline.Rectangle -> addRect(outline.rect)
                    is Outline.Rounded -> addRoundRect(outline.roundRect)
                    is Outline.Generic -> addPath(outline.path)
                }
            }
            clipPath(path) {
                drawLayer(bLayer)
                drawRect(color = tint, size = size)
            }
            drawContent()
        } else {
            clipRect {
                drawLayer(bLayer)
                drawRect(color = tint, size = size)
            }
            drawContent()
        }
    }

    private fun ContentDrawScope.drawTintedShape(sz: Size) {
        val targetShape = shape
        if (targetShape == null) {
            drawRect(color = tint, size = sz)
        } else {
            val outline = targetShape.createOutline(sz, layoutDirection, this)
            val path = Path().apply {
                when (outline) {
                    is Outline.Rectangle -> addRect(outline.rect)
                    is Outline.Rounded -> addRoundRect(outline.roundRect)
                    is Outline.Generic -> addPath(outline.path)
                }
            }
            clipPath(path) {
                drawRect(color = tint, size = sz)
            }
        }
    }
}
