package com.example.offlineplayer

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Cover size in lists, in dp. */
val LIST_COVER_RANGE = 36f..96f

/** Cover size in the player, as a part of the screen's width. */
val PLAYER_COVER_RANGE = 0.5f..1f

/**
 * Sizes the covers the way the clock is sized on a lock screen: a live example with a frame round the
 * cover. Drag the round handle, pinch with two fingers or move the slider. Nothing changes until "Done".
 *
 * [cover] draws the picture of one of the sample tracks.
 */
@Composable
fun CoverSizeEditor(
    forPlayer: Boolean,
    start: Float,
    tracks: List<Track>,
    ink: Color,
    faded: Color,
    accent: Color,
    cover: @Composable (Long, Modifier) -> Unit,
    buttons: @Composable (cancel: () -> Unit, done: () -> Unit) -> Unit,
    slider: @Composable (value: Float, onChange: (Float) -> Unit) -> Unit,
    onCancel: () -> Unit,
    onDone: (Float) -> Unit
) {
    val range = if (forPlayer) PLAYER_COVER_RANGE else LIST_COVER_RANGE
    var coverSize by remember { mutableStateOf(start.coerceIn(range.start, range.endInclusive)) }
    fun resize(value: Float) {
        coverSize = value.coerceIn(range.start, range.endInclusive)
    }
    val samples = remember(tracks) {
        val real = tracks.take(3).map { Triple(it.id, it.title, it.artist) }
        real + (real.size until 3).map { Triple(-1L - it, tr("Название"), tr("Исполнитель")) }
    }
    BackHandler(onBack = onCancel)
    Column(
        Modifier.fillMaxSize().background(Color(0xF00B0C12))
            // The screen behind is not reachable while sizing.
            .pointerInput(Unit) { detectTapGestures { } }
            .statusBarsPadding().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(if (forPlayer) tr("Обложка в плеере") else tr("Обложки треков в списках"),
            color = ink, fontSize = 20.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Text(tr("Потяните за кружок или двигайте ползунок"), color = faded, fontSize = 13.sp,
            textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
        BoxWithConstraints(
            Modifier.fillMaxWidth().weight(1f).pointerInput(Unit) {
                detectTransformGestures { _, _, zoom, _ -> if (zoom != 1f) resize(coverSize * zoom) }
            },
            contentAlignment = Alignment.Center
        ) {
            if (forPlayer) {
                // The widest the cover can be here: the width, unless the screen is too low for it.
                val room = minOf(maxWidth, maxHeight - 110.dp).coerceAtLeast(160.dp)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Framed(accent, onDrag = { dp -> resize(coverSize + 2f * dp / room.value) }) {
                        cover(samples[0].first, Modifier.size(room * coverSize))
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(samples[0].second, color = ink, fontSize = 20.sp, fontWeight = FontWeight.Bold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(samples[0].third, color = faded, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(28.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.SkipPrevious, null, tint = faded, modifier = Modifier.size(30.dp))
                        Icon(Icons.Filled.PlayArrow, null, tint = ink, modifier = Modifier.size(40.dp))
                        Icon(Icons.Filled.SkipNext, null, tint = faded, modifier = Modifier.size(30.dp))
                    }
                }
            } else {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    samples.forEachIndexed { index, sample ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(23.dp))
                                .background(Color.White.copy(alpha = 0.07f))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (index == 0) {
                                Framed(accent, onDrag = { dp -> resize(coverSize + dp) }) {
                                    cover(sample.first, Modifier.size(coverSize.dp))
                                }
                            } else {
                                cover(sample.first, Modifier.size(coverSize.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(sample.second, color = ink, fontWeight = FontWeight.SemiBold,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(sample.third, color = faded, fontSize = 12.sp,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
        slider((coverSize - range.start) / (range.endInclusive - range.start)) { f ->
            resize(range.start + f * (range.endInclusive - range.start))
        }
        Spacer(Modifier.height(12.dp))
        buttons(onCancel) { onDone(coverSize) }
    }
}

/** A frame round [content] with a handle in its corner. [onDrag] gets the movement along the diagonal in dp. */
@Composable
private fun Framed(accent: Color, onDrag: (Float) -> Unit, content: @Composable () -> Unit) {
    val drag by rememberUpdatedState(onDrag)
    val mirrored = LocalLayoutDirection.current == LayoutDirection.Rtl
    Box {
        Box(Modifier.padding(6.dp).border(2.dp, accent, RoundedCornerShape(18.dp)).padding(4.dp)) { content() }
        Box(
            Modifier.align(Alignment.BottomEnd).size(34.dp)
                .pointerInput(mirrored) {
                    detectDragGestures { change, amount ->
                        change.consume()
                        val across = if (mirrored) -amount.x else amount.x
                        drag((across + amount.y) / 2f / density)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Box(Modifier.size(20.dp).clip(CircleShape).background(Color.White).border(3.dp, accent, CircleShape))
        }
    }
}
