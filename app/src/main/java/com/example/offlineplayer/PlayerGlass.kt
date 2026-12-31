package com.example.offlineplayer

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

// Liquid glass controls of the player: buttons that swell under the finger,
// sliders whose thumb turns into a lens while held, and a switch with a sliding drop.

private val controlSolid = Color(0xFF1C1E2A)
private val controlRim = Brush.linearGradient(
    0f to Color.White.copy(alpha = 0.45f), 0.45f to Color.White.copy(alpha = 0.06f),
    1f to Color.White.copy(alpha = 0.28f)
)

/** 0 at rest, 1 under a finger. Even a very quick tap swells fully before it springs back. */
@Composable
private fun rememberPress(source: MutableInteractionSource): Animatable<Float, AnimationVector1D> {
    val press = remember { Animatable(0f) }
    LaunchedEffect(source) {
        var rise: Job? = null
        var fall: Job? = null
        source.interactions.collect { interaction ->
            when (interaction) {
                is PressInteraction.Press -> {
                    fall?.cancel()
                    rise = launch { press.animateTo(1f, spring(stiffness = 1800f)) }
                }
                is PressInteraction.Release, is PressInteraction.Cancel -> {
                    val rising = rise
                    fall = launch {
                        rising?.join()
                        press.animateTo(0f, spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMediumLow))
                    }
                }
            }
        }
    }
    return press
}

/** A round glass button. [tint] colours the glass, for example when shuffle is on. */
@Composable
fun GlassButton(
    backdrop: Backdrop?,
    panelStyle: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = Color.Transparent,
    content: @Composable BoxScope.() -> Unit
) {
    val source = remember { MutableInteractionSource() }
    val press = rememberPress(source)
    val colour by rememberUpdatedState(tint)
    val swell: GraphicsLayerScope.() -> Unit = {
        val s = 1f + 0.16f * press.value
        scaleX = s
        scaleY = s
    }
    val surface: DrawScope.() -> Unit = {
        drawRect(Color.White.copy(alpha = 0.08f))
        drawRect(colour)
        drawRect(Color.White.copy(alpha = (0.24f * press.value).coerceIn(0f, 1f)))
    }
    val body = if (panelStyle == 2 && backdrop != null) {
        Modifier.drawBackdrop(
            backdrop = backdrop,
            shape = { CircleShape },
            effects = {
                vibrancy()
                lens(size.minDimension * 0.5f, size.minDimension * 0.8f)
            },
            shadow = null,
            layerBlock = swell,
            onDrawSurface = surface
        )
    } else {
        Modifier.graphicsLayer(swell).clip(CircleShape)
            .drawBehind {
                if (panelStyle != 2) drawRect(controlSolid.copy(alpha = if (panelStyle == 0) 1f else 0.58f))
                surface()
            }
            .border(1.dp, controlRim, CircleShape)
    }
    Box(
        modifier.then(body).clickable(interactionSource = source, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
        content = content
    )
}

/** A button without its own glass: a drop of light appears under the finger. For the mini player. */
@Composable
fun LiquidIconButton(onClick: () -> Unit, content: @Composable BoxScope.() -> Unit) {
    val source = remember { MutableInteractionSource() }
    val press = rememberPress(source)
    Box(
        Modifier.size(42.dp)
            .graphicsLayer {
                val s = 1f + 0.18f * press.value
                scaleX = s
                scaleY = s
            }
            .drawBehind { drawCircle(Color.White.copy(alpha = (0.2f * press.value).coerceIn(0f, 1f))) }
            .clickable(interactionSource = source, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
        content = content
    )
}

/**
 * Two triangles. Each time [taps] grows they run one step: the front one melts away,
 * the back one takes its place and a new one grows behind.
 */
@Composable
fun SkipGlyph(taps: Int, forward: Boolean, color: Color, modifier: Modifier = Modifier) {
    val step = remember { Animatable(1f) }
    var seen by remember { mutableStateOf(taps) }
    LaunchedEffect(taps) {
        if (taps != seen) {
            seen = taps
            step.snapTo(0f)
            step.animateTo(1f, spring(dampingRatio = 0.7f, stiffness = 350f))
        }
    }
    Canvas(modifier) {
        val t = step.value
        val width = size.width / 2f
        fun triangle(x: Float, grown: Float) {
            if (grown <= 0.02f) return
            val half = size.height * 0.42f * grown
            val path = Path().apply {
                moveTo(x, center.y - half)
                lineTo(x + width * grown, center.y)
                lineTo(x, center.y + half)
                close()
            }
            drawPath(path, color)
            drawPath(path, color, style = Stroke(width = 2.dp.toPx() * grown, join = StrokeJoin.Round))
        }
        scale(scaleX = if (forward) 1f else -1f, scaleY = 1f) {
            triangle(0f, t)
            triangle(width * t, 1f)
            triangle(width + width * t * 0.6f, 1f - t)
        }
    }
}

private val thumbWidth = 34.dp
private val thumbHeight = 22.dp

/**
 * A slider that works with taps and with dragging. While held, the track gets thicker and the white
 * thumb swells into a clear lens. [live] reports every movement, otherwise only the final place.
 */
@Composable
fun GlassSlider(
    backdrop: Backdrop?,
    panelStyle: Int,
    value: Float,
    onChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    live: Boolean = false
) {
    val latest by rememberUpdatedState(onChange)
    val isLive by rememberUpdatedState(live)
    val scope = rememberCoroutineScope()
    var held by remember { mutableStateOf(false) }
    var dragging by remember { mutableStateOf(false) }
    var finger by remember { mutableStateOf(0f) }
    var widthPx by remember { mutableStateOf(0) }
    val shown = remember { Animatable(value) }
    // Jumps glide; the small steps of a playing track are just set, so nothing redraws in between.
    LaunchedEffect(value, dragging) {
        if (!dragging) {
            if (abs(value - shown.value) > 0.012f) {
                shown.animateTo(value, spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow))
            } else {
                shown.snapTo(value)
            }
        }
    }
    val at: () -> Float = { (if (dragging) finger else shown.value).coerceIn(0f, 1f) }
    val grow = animateFloatAsState(
        targetValue = if (held || dragging) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
        label = "lift"
    )
    val lifted by remember { derivedStateOf { grow.value > 0.02f } }
    val lines = rememberLayerBackdrop()
    val seenThroughThumb = rememberCombinedBackdrop(backdrop ?: lines, lines)
    val swell: GraphicsLayerScope.() -> Unit = {
        val s = 1f + 0.5f * grow.value
        scaleX = s
        scaleY = s
    }

    Box(
        modifier.height(34.dp)
            .onSizeChanged { widthPx = it.width }
            .pointerInput(Unit) {
                val thumb = thumbWidth.toPx()
                detectTapGestures(
                    onPress = {
                        held = true
                        tryAwaitRelease()
                        held = false
                    },
                    onTap = { latest(((it.x - thumb / 2f) / (size.width - thumb)).coerceIn(0f, 1f)) }
                )
            }
            .pointerInput(Unit) {
                val thumb = thumbWidth.toPx()
                fun place(x: Float) = ((x - thumb / 2f) / (size.width - thumb)).coerceIn(0f, 1f)
                detectHorizontalDragGestures(
                    onDragStart = {
                        finger = place(it.x)
                        dragging = true
                    },
                    onDragEnd = {
                        latest(finger)
                        scope.launch {
                            shown.snapTo(finger)
                            dragging = false
                        }
                    },
                    onDragCancel = { dragging = false },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        finger = place(change.position.x)
                        if (isLive) latest(finger)
                    }
                )
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(Modifier.fillMaxSize().layerBackdrop(lines)) {
            Canvas(Modifier.fillMaxSize()) {
                val thumb = thumbWidth.toPx()
                val bar = (6f + 3f * grow.value).dp.toPx()
                val top = Offset(0f, center.y - bar / 2f)
                val round = CornerRadius(bar / 2f)
                drawRoundRect(Color.White.copy(alpha = 0.22f), top, Size(size.width, bar), round)
                drawRoundRect(Color.White, top, Size(thumb / 2f + at() * (size.width - thumb), bar), round)
            }
        }
        val look = if (lifted && panelStyle == 2) {
            Modifier.drawBackdrop(
                backdrop = seenThroughThumb,
                shape = { CircleShape },
                effects = {
                    lens(size.minDimension * 0.35f, size.minDimension * 0.6f, chromaticAberration = true)
                },
                shadow = null,
                layerBlock = swell,
                onDrawSurface = { drawRect(Color.White.copy(alpha = (1f - grow.value).coerceIn(0f, 1f))) }
            )
        } else {
            Modifier.graphicsLayer(swell).clip(CircleShape).background(Color.White)
        }
        Box(
            Modifier
                .offset { IntOffset((at() * (widthPx - thumbWidth.toPx()).coerceAtLeast(0f)).roundToInt(), 0) }
                .size(thumbWidth, thumbHeight)
                .then(look)
        )
    }
}

/** A switch between a few options. The chosen one is a drop that stretches while it slides across. */
@Composable
fun GlassSegmented(
    backdrop: Backdrop?,
    panelStyle: Int,
    labels: List<String>,
    selected: Int,
    accent: Color,
    ink: Color,
    faded: Color,
    modifier: Modifier = Modifier,
    onSelect: (Int) -> Unit
) {
    val density = LocalDensity.current
    var widthPx by remember { mutableStateOf(0) }
    val position = animateFloatAsState(
        targetValue = selected.toFloat(),
        animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow),
        label = "drop"
    )
    val body = if (panelStyle == 2 && backdrop != null) {
        Modifier.drawBackdrop(
            backdrop = backdrop,
            shape = { CircleShape },
            effects = {
                vibrancy()
                lens(size.minDimension * 0.5f, size.minDimension * 0.9f)
            },
            shadow = null,
            onDrawSurface = { drawRect(controlSolid.copy(alpha = 0.18f)) }
        )
    } else {
        Modifier.clip(CircleShape)
            .background(controlSolid.copy(alpha = if (panelStyle == 0) 1f else 0.5f))
            .border(1.dp, controlRim, CircleShape)
    }
    Box(modifier.height(48.dp).then(body).padding(4.dp).onSizeChanged { widthPx = it.width }) {
        val each = widthPx / labels.size.toFloat()
        if (each > 0f) {
            Box(
                Modifier
                    .offset { IntOffset((position.value * each).roundToInt(), 0) }
                    .width(with(density) { each.toDp() })
                    .fillMaxHeight()
                    .graphicsLayer {
                        val away = abs(position.value - selected).coerceAtMost(1f)
                        val stretch = away * (1f - away) * 4f
                        scaleX = 1f + 0.22f * stretch
                        scaleY = 1f - 0.14f * stretch
                    }
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.38f))
                    .border(1.dp, controlRim, CircleShape)
            )
        }
        Row(Modifier.fillMaxSize()) {
            labels.forEachIndexed { index, label ->
                Box(
                    Modifier.weight(1f).fillMaxHeight().clickable(
                        interactionSource = remember { MutableInteractionSource() }, indication = null,
                        role = Role.Tab
                    ) { onSelect(index) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(label, color = if (index == selected) ink else faded,
                        fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                }
            }
        }
    }
}
