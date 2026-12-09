package com.example.offlineplayer

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

// Palette taken from the mockup.
private val accent = Color(0xFFFF375F)
private val bgDark = Color(0xFF0B0C12)
private val dockColor = Color(0xFF090A10)
private val dim = Color.White.copy(alpha = 0.62f)
private val dimmer = Color.White.copy(alpha = 0.42f)
private val artPalettes = listOf(
    listOf(Color(0xFFFF2D55), Color(0xFF7B2CBF)),
    listOf(Color(0xFF4CC9F0), Color(0xFF4361EE)),
    listOf(Color(0xFF80ED99), Color(0xFF38A3A5)),
    listOf(Color(0xFFFFB703), Color(0xFFFB5607)),
    listOf(Color(0xFFF72585), Color(0xFF3A0CA3))
)

/** Height of the bottom dock (mini player + tab bar), so lists can scroll above it. */
private val LocalBottomInset = compositionLocalOf { 0.dp }

private fun artColors(seed: Long): List<Color> {
    val n = artPalettes.size.toLong()
    return artPalettes[(((seed % n) + n) % n).toInt()]
}

/** Frosted glass card: translucent fill, soft border, like the mockup's ios-glass. */
private fun Modifier.glass(radius: Int = 20): Modifier {
    val shape = RoundedCornerShape(radius.dp)
    return this.clip(shape)
        .background(Color(0xFF1C1E2A).copy(alpha = 0.58f))
        .border(1.dp, Color.White.copy(alpha = 0.16f), shape)
}

/** Press feedback: every clickable element squishes with a bouncy spring. */
private fun Modifier.pressable(onClick: () -> Unit): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "press"
    )
    this.graphicsLayer { scaleX = scale; scaleY = scale }
        .clickable(interactionSource = source, indication = LocalIndication.current, onClick = onClick)
}

/** Each row fades and rises in, one after another. */
private fun Modifier.staggered(index: Int): Modifier = composed {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val p by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(460, delayMillis = minOf(index, 10) * 40),
        label = "stagger"
    )
    this.graphicsLayer { alpha = p; translationY = (1f - p) * 36f }
}

private fun formatTime(ms: Long): String {
    val s = ms / 1000
    return "%d:%02d".format(s / 60, s % 60)
}

@Composable
fun OfflinePlayerApp(vm: PlayerViewModel) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = accent, background = bgDark, surface = bgDark,
            onBackground = Color.White, onSurface = Color.White
        )
    ) {
        var route by rememberSaveable { mutableStateOf("library") }
        var showPlayer by rememberSaveable { mutableStateOf(false) }
        var dockPx by remember { mutableStateOf(0) }
        val bottomInset = with(LocalDensity.current) { dockPx.toDp() }
        val track = vm.currentTrack

        BackHandler(enabled = showPlayer) { showPlayer = false }
        BackHandler(enabled = !showPlayer && route != "library" && route != "playlists") {
            route = if (route.startsWith("pick:")) "playlist:" + route.removePrefix("pick:") else "playlists"
        }

        Box(Modifier.fillMaxSize().clipToBounds()) {
            AmbientBackground()

            AnimatedContent(
                targetState = route,
                modifier = Modifier.fillMaxSize(),
                transitionSpec = {
                    (fadeIn(tween(300)) + slideInHorizontally(tween(300)) { it / 5 }) togetherWith
                        fadeOut(tween(200))
                },
                label = "route"
            ) { r ->
                CompositionLocalProvider(LocalBottomInset provides bottomInset) {
                    when {
                        r == "library" -> LibraryScreen(vm)
                        r == "playlists" -> PlaylistsScreen(vm) { id -> route = "playlist:$id" }
                        r.startsWith("playlist:") -> PlaylistDetailScreen(
                            vm, r.removePrefix("playlist:"),
                            onBack = { route = "playlists" },
                            onAdd = { id -> route = "pick:$id" }
                        )
                        else -> PickScreen(vm, r.removePrefix("pick:")) {
                            route = "playlist:" + r.removePrefix("pick:")
                        }
                    }
                }
            }

            // Bottom dock: floating mini player and tab bar over a soft fade.
            Column(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                    .navigationBarsPadding()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.45f to dockColor.copy(alpha = 0.85f),
                            1f to dockColor.copy(alpha = 0.92f)
                        )
                    )
                    .onSizeChanged { dockPx = it.height }
                    .padding(top = 24.dp, bottom = 12.dp)
            ) {
                AnimatedVisibility(
                    visible = track != null,
                    enter = slideInVertically(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) { it } + fadeIn(),
                    exit = slideOutVertically(tween(250)) { it } + fadeOut()
                ) {
                    track?.let {
                        Box(Modifier.padding(horizontal = 14.dp, vertical = 4.dp)) {
                            MiniPlayer(vm, it) { showPlayer = true }
                        }
                    }
                }
                Box(Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                    TabBar(selected = if (route == "library") 0 else 1) { index ->
                        route = if (index == 0) "library" else "playlists"
                    }
                }
            }

            AnimatedVisibility(
                visible = showPlayer && track != null,
                modifier = Modifier.fillMaxSize(),
                enter = slideInVertically(spring(dampingRatio = Spring.DampingRatioLowBouncy)) { it } + fadeIn(),
                exit = slideOutVertically(tween(300)) { it } + fadeOut()
            ) {
                track?.let { FullPlayer(vm, it) { showPlayer = false } }
            }
        }
    }
}

/** Dark ambient background with three slowly drifting colour orbs, as in the mockup. */
@Composable
private fun AmbientBackground() {
    val t = rememberInfiniteTransition(label = "ambient")
    val a by t.animateFloat(0f, 1f, infiniteRepeatable(tween(13000), RepeatMode.Reverse), label = "a")
    val b by t.animateFloat(0f, 1f, infiniteRepeatable(tween(16000), RepeatMode.Reverse), label = "b")
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF1D1F30), bgDark)))) {
        Orb(Color(0xFFFF2D55), 300, (-60 + 55 * a).dp, (-50 + 95 * a).dp, Modifier.align(Alignment.TopStart))
        Orb(Color(0xFF5E5CE6), 290, (60 - 60 * b).dp, (60 - 110 * b).dp, Modifier.align(Alignment.BottomEnd))
        Orb(Color(0xFF32ADE6), 220, (-20 + 35 * b).dp, (-10 + 40 * a).dp, Modifier.align(Alignment.CenterStart), 0.45f)
    }
}

@Composable
private fun Orb(color: Color, sizeDp: Int, x: androidx.compose.ui.unit.Dp, y: androidx.compose.ui.unit.Dp,
                modifier: Modifier, strength: Float = 0.7f) {
    val radiusPx = with(LocalDensity.current) { (sizeDp / 2).dp.toPx() }
    Box(
        modifier.offset(x = x, y = y).size(sizeDp.dp)
            .background(
                Brush.radialGradient(listOf(color.copy(alpha = strength), Color.Transparent), radius = radiusPx),
                CircleShape
            )
    )
}

@Composable
private fun AlbumArt(seed: Long, modifier: Modifier = Modifier, radius: Int = 14) {
    Box(
        modifier.clip(RoundedCornerShape(radius.dp)).background(Brush.linearGradient(artColors(seed))),
        contentAlignment = Alignment.Center
    ) {
        Icon(Icons.Filled.MusicNote, null, tint = Color.White.copy(alpha = 0.8f),
            modifier = Modifier.fillMaxSize(0.4f))
    }
}

private fun loadBitmap(context: Context, uri: String): ImageBitmap? = try {
    context.contentResolver.openInputStream(Uri.parse(uri))?.use { stream ->
        BitmapFactory.decodeStream(stream, null, BitmapFactory.Options().apply { inSampleSize = 4 })?.asImageBitmap()
    }
} catch (e: Exception) {
    null
}

/** The user's own photo when set; otherwise a gradient with a letter, no icon. */
@Composable
private fun PlaylistCover(cover: String?, seed: Long, label: String, modifier: Modifier = Modifier, radius: Int = 15) {
    val context = LocalContext.current
    val bitmap by produceState<ImageBitmap?>(null, cover) {
        value = if (cover == null) null else withContext(Dispatchers.IO) { loadBitmap(context, cover) }
    }
    Box(
        modifier.clip(RoundedCornerShape(radius.dp)).background(Brush.linearGradient(artColors(seed))),
        contentAlignment = Alignment.Center
    ) {
        val bmp = bitmap
        if (bmp != null) {
            Image(bitmap = bmp, contentDescription = null, modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop)
        } else {
            Text(label, color = Color.White.copy(alpha = 0.92f), fontSize = 26.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun Heart(liked: Boolean) {
    AnimatedContent(
        targetState = liked,
        label = "heart",
        transitionSpec = {
            (fadeIn(tween(200)) + scaleIn(spring(dampingRatio = Spring.DampingRatioLowBouncy), initialScale = 0.3f)) togetherWith
                fadeOut(tween(120))
        }
    ) { on ->
        Icon(
            if (on) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
            contentDescription = "В любимые",
            tint = if (on) accent else dim
        )
    }
}

@Composable
private fun EqualizerBars(playing: Boolean) {
    val transition = rememberInfiniteTransition(label = "eq")
    Row(
        Modifier.height(14.dp).padding(end = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        repeat(3) { i ->
            val h by transition.animateFloat(
                initialValue = 0.25f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(380 + i * 140), RepeatMode.Reverse),
                label = "bar$i"
            )
            Box(
                Modifier.width(3.dp).fillMaxHeight(if (playing) h else 0.25f)
                    .clip(RoundedCornerShape(2.dp)).background(accent)
            )
        }
    }
}

@Composable
private fun EmptyText(text: String, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
        Text(text, color = dim)
    }
}

@Composable
private fun TabBar(selected: Int, onSelect: (Int) -> Unit) {
    val density = LocalDensity.current
    var widthPx by remember { mutableStateOf(0) }
    val pill by animateFloatAsState(
        targetValue = selected.toFloat(),
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow),
        label = "pill"
    )
    val padPx = with(density) { 5.dp.toPx() }
    val tabPx = if (widthPx > 0) (widthPx - padPx * 2) / 2f else 0f
    Box(
        Modifier.fillMaxWidth().glass(26).onSizeChanged { widthPx = it.width }.padding(5.dp)
    ) {
        if (tabPx > 0f) {
            Box(
                Modifier
                    .offset { IntOffset((pill * tabPx).roundToInt(), 0) }
                    .width(with(density) { tabPx.toDp() })
                    .height(56.dp)
                    .clip(RoundedCornerShape(21.dp))
                    .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.09f))))
                    .border(1.dp, Color.White.copy(alpha = 0.26f), RoundedCornerShape(21.dp))
            )
        }
        Row(Modifier.fillMaxWidth()) {
            listOf(
                Triple("Все треки", Icons.Filled.LibraryMusic, 0),
                Triple("Плейлисты", Icons.Filled.QueueMusic, 1)
            ).forEach { (label, icon, index) ->
                val active = index == selected
                val color by animateColorAsState(
                    targetValue = if (active) accent else dim,
                    animationSpec = tween(250), label = "tabColor"
                )
                val iconScale by animateFloatAsState(
                    targetValue = if (active) 1.12f else 1f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy), label = "tabIcon"
                )
                Column(
                    Modifier.weight(1f).height(56.dp).pressable { onSelect(index) },
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(icon, contentDescription = label, tint = color,
                        modifier = Modifier.graphicsLayer { scaleX = iconScale; scaleY = iconScale }.size(22.dp))
                    Spacer(Modifier.height(3.dp))
                    Text(label, color = color, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun MiniPlayer(vm: PlayerViewModel, track: Track, onOpen: () -> Unit) {
    val progress = if (vm.durationMs > 0) (vm.positionMs.toFloat() / vm.durationMs).coerceIn(0f, 1f) else 0f
    Box(
        Modifier.fillMaxWidth().glass(22).pressable(onOpen)
    ) {
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            AnimatedContent(
                targetState = track.id, label = "miniArt",
                transitionSpec = { (fadeIn(tween(250)) + scaleIn(initialScale = 0.8f)) togetherWith fadeOut(tween(200)) }
            ) { id -> AlbumArt(id, Modifier.size(42.dp), radius = 13) }
            Spacer(Modifier.width(11.dp))
            AnimatedContent(
                targetState = track, label = "miniText", modifier = Modifier.weight(1f),
                transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(150)) }
            ) { t ->
                Column {
                    Text(t.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(t.artist, color = dim, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            IconButton(onClick = vm::previous) { Icon(Icons.Filled.SkipPrevious, "Назад", tint = Color.White) }
            IconButton(onClick = vm::togglePlay) {
                AnimatedContent(
                    targetState = vm.isPlaying, label = "miniPlay",
                    transitionSpec = {
                        (fadeIn(tween(180)) + scaleIn(spring(dampingRatio = Spring.DampingRatioLowBouncy), initialScale = 0.5f)) togetherWith
                            (fadeOut(tween(120)) + scaleOut(targetScale = 0.5f))
                    }
                ) { playing ->
                    Icon(if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, "Пауза/Играть", tint = Color.White)
                }
            }
            IconButton(onClick = vm::next) { Icon(Icons.Filled.SkipNext, "Далее", tint = Color.White) }
        }
        // Thin progress line along the bottom edge of the card.
        Box(
            Modifier.align(Alignment.BottomStart).fillMaxWidth(progress).height(2.dp).background(accent)
        )
    }
}

@Composable
private fun TrackRow(
    vm: PlayerViewModel, track: Track, active: Boolean, playing: Boolean,
    modifier: Modifier = Modifier, onClick: () -> Unit
) {
    val fav = track.id.toString() in vm.favorites
    Row(
        modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 5.dp)
            .glass(18).pressable(onClick).padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AlbumArt(track.id, Modifier.size(48.dp), radius = 13)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(track.title, color = if (active) accent else Color.White, fontWeight = FontWeight.SemiBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${track.artist} · ${formatTime(track.durationMs)}", color = dim, fontSize = 12.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (active) EqualizerBars(playing)
        IconButton(onClick = { vm.toggleFavorite(track.id) }) { Heart(fav) }
    }
}

@Composable
private fun ActionPill(text: String, icon: ImageVector, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(
        modifier.glass(20).pressable(onClick).padding(vertical = 13.dp, horizontal = 14.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = accent, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(7.dp))
        Text(text, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun SolidPill(text: String, icon: ImageVector, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(
        modifier.clip(RoundedCornerShape(50)).background(Color.White).pressable(onClick)
            .padding(vertical = 13.dp, horizontal = 14.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = Color.Black, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(7.dp))
        Text(text, color = Color.Black, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun LibraryScreen(vm: PlayerViewModel) {
    var query by rememberSaveable { mutableStateOf("") }
    val shown = remember(vm.library, query) {
        if (query.isBlank()) vm.library
        else vm.library.filter { it.title.contains(query, true) || it.artist.contains(query, true) }
    }
    val bottomInset = LocalBottomInset.current
    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(bottom = bottomInset + 8.dp)
    ) {
        item {
            Column(Modifier.padding(horizontal = 20.dp).staggered(0)) {
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Все треки", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                    Text("${vm.library.size} треков", color = dim, fontSize = 13.sp)
                }
                Spacer(Modifier.height(12.dp))
                TextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    placeholder = { Text("Поиск по скачанным трекам...", color = dimmer, fontSize = 14.sp) },
                    leadingIcon = { Icon(Icons.Filled.Search, null, tint = dim, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.fillMaxWidth().height(48.dp).glass(14),
                    shape = RoundedCornerShape(14.dp),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
                        cursorColor = accent, focusedTextColor = Color.White, unfocusedTextColor = Color.White
                    )
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ActionPill("Слушать", Icons.Filled.PlayArrow, Modifier.weight(1f)) { vm.playAll(shown, shuffled = false) }
                    ActionPill("Перемешать", Icons.Filled.Shuffle, Modifier.weight(1f)) { vm.playAll(shown, shuffled = true) }
                }
                Spacer(Modifier.height(10.dp))
            }
        }
        if (vm.library.isEmpty()) {
            item { EmptyText("Треков не найдено. Разреши доступ к музыке в настройках приложения.") }
        }
        itemsIndexed(shown, key = { _, t -> t.id }) { index, track ->
            TrackRow(
                vm, track,
                active = track.id.toString() == vm.currentId,
                playing = vm.isPlaying,
                modifier = Modifier.animateItem().staggered(index)
            ) { vm.play(shown, index) }
        }
    }
}

@Composable
private fun PlaylistTile(p: Playlist, modifier: Modifier, onClick: () -> Unit) {
    Column(modifier.glass(22).pressable(onClick).padding(10.dp)) {
        PlaylistCover(p.cover, p.id.hashCode().toLong(), p.name.take(1).uppercase(),
            Modifier.fillMaxWidth().aspectRatio(1f), radius = 15)
        Spacer(Modifier.height(9.dp))
        Text(p.name, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 2.dp))
        Text("${p.trackIds.size} треков", color = dim, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 2.dp))
    }
}

@Composable
private fun FavoritesTile(count: Int, modifier: Modifier, onClick: () -> Unit) {
    Column(modifier.glass(22).pressable(onClick).padding(10.dp)) {
        PlaylistCover(null, 1L, "Л", Modifier.fillMaxWidth().aspectRatio(1f), radius = 15)
        Spacer(Modifier.height(9.dp))
        Text("Любимые треки", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 2.dp))
        Text("$count треков", color = dim, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 2.dp))
    }
}

@Composable
private fun PlaylistsScreen(vm: PlayerViewModel, onOpen: (String) -> Unit) {
    var creating by remember { mutableStateOf(false) }
    val bottomInset = LocalBottomInset.current
    val favs = vm.favoriteTracks()
    // The favourites card is the first tile, followed by the user's playlists.
    val rows = (listOf<Playlist?>(null) + vm.playlists).chunked(2)
    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(bottom = bottomInset + 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp).staggered(0),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Spacer(Modifier.height(8.dp))
                Text("Плейлисты", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                Box(
                    Modifier.size(34.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.14f))
                        .border(1.dp, Color.White.copy(alpha = 0.2f), CircleShape)
                        .pressable { creating = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Add, "Новый плейлист", tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }
        }
        itemsIndexed(rows, key = { _, r -> r.joinToString { it?.id ?: "favorites" } }) { rowIndex, pair ->
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 18.dp).animateItem().staggered(rowIndex + 1),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                pair.forEach { p ->
                    if (p == null) {
                        FavoritesTile(favs.size, Modifier.weight(1f)) { vm.playAll(favs, shuffled = false) }
                    } else {
                        PlaylistTile(p, Modifier.weight(1f)) { onOpen(p.id) }
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
    if (creating) {
        NewPlaylistDialog(
            onDismiss = { creating = false },
            onCreate = { name -> vm.createPlaylist(name); creating = false }
        )
    }
}

@Composable
private fun NewPlaylistDialog(onDismiss: () -> Unit, onCreate: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Новый плейлист") },
        text = {
            OutlinedTextField(
                value = name, onValueChange = { name = it }, singleLine = true,
                label = { Text("Название") }
            )
        },
        confirmButton = {
            TextButton(onClick = { if (name.isNotBlank()) onCreate(name) }) { Text("Создать", color = accent) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
}

@Composable
private fun PlaylistDetailScreen(vm: PlayerViewModel, id: String, onBack: () -> Unit, onAdd: (String) -> Unit) {
    val playlist = vm.playlists.firstOrNull { it.id == id }
    if (playlist == null) {
        LaunchedEffect(id) { onBack() }
        return
    }
    val tracks = vm.playlistTracks(id)
    val context = LocalContext.current
    val bottomInset = LocalBottomInset.current
    var confirmDelete by remember { mutableStateOf(false) }
    val pickCover = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (e: SecurityException) {
                // Some pickers grant only temporary access; the cover still shows for now.
            }
            vm.setPlaylistCover(id, uri.toString())
        }
    }

    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(bottom = bottomInset + 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Row(
                Modifier.padding(start = 12.dp, top = 4.dp).pressable(onBack).padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.ArrowBack, null, tint = accent, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Плейлисты", color = accent, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        item {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PlaylistCover(
                    playlist.cover, playlist.id.hashCode().toLong(), playlist.name.take(1).uppercase(),
                    Modifier.size(80.dp).pressable {
                        pickCover.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    radius = 20
                )
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(playlist.name, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${tracks.size} треков · обложка по нажатию", color = dim, fontSize = 12.sp)
                }
                IconButton(onClick = { confirmDelete = true }) {
                    Icon(Icons.Filled.Delete, "Удалить", tint = Color.White.copy(alpha = 0.6f))
                }
            }
        }
        item {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SolidPill("Играть", Icons.Filled.PlayArrow, Modifier.weight(1f)) { vm.playAll(tracks, shuffled = false) }
                ActionPill("Перемешать", Icons.Filled.Shuffle, Modifier.weight(1f)) { vm.playAll(tracks, shuffled = true) }
            }
        }
        if (tracks.isEmpty()) {
            item { EmptyText("В плейлисте пока нет треков") }
        }
        itemsIndexed(tracks, key = { _, t -> t.id }) { index, track ->
            TrackRow(
                vm, track,
                active = track.id.toString() == vm.currentId,
                playing = vm.isPlaying,
                modifier = Modifier.animateItem().staggered(index)
            ) { vm.play(tracks, index) }
        }
        // "Add track" sits at the end of the list, so it never overlaps the mini player.
        item {
            ActionPill("Добавить трек", Icons.Filled.Add,
                Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp)) { onAdd(id) }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Удалить плейлист?") },
            text = { Text(playlist.name) },
            confirmButton = {
                TextButton(onClick = { vm.deletePlaylist(id); onBack() }) { Text("Удалить", color = accent) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Отмена") } }
        )
    }
}

@Composable
private fun PickScreen(vm: PlayerViewModel, id: String, onBack: () -> Unit) {
    val playlist = vm.playlists.firstOrNull { it.id == id }
    val bottomInset = LocalBottomInset.current
    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(bottom = bottomInset + 12.dp)
    ) {
        item {
            Row(
                Modifier.padding(start = 12.dp, top = 4.dp, bottom = 6.dp).pressable(onBack).padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.ArrowBack, null, tint = accent, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Назад", color = accent, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
            Text("Добавить треки", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp))
            Spacer(Modifier.height(8.dp))
        }
        itemsIndexed(vm.library, key = { _, t -> t.id }) { index, track ->
            val checked = playlist?.trackIds?.contains(track.id) == true
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 5.dp)
                    .animateItem().staggered(index)
                    .glass(18).pressable { vm.toggleTrackInPlaylist(id, track.id) }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AlbumArt(track.id, Modifier.size(44.dp), radius = 12)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(track.title, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(track.artist, color = dim, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Checkbox(
                    checked = checked, onCheckedChange = null,
                    colors = CheckboxDefaults.colors(checkedColor = accent)
                )
            }
        }
    }
}

@Composable
private fun FullPlayer(vm: PlayerViewModel, track: Track, onClose: () -> Unit) {
    val liked = track.id.toString() in vm.favorites
    val shuffleTint by animateColorAsState(if (vm.shuffle) accent else dim, tween(200), label = "shuffleTint")
    val repeatTint by animateColorAsState(
        if (vm.repeatMode != Player.REPEAT_MODE_OFF) accent else dim, tween(200), label = "repeatTint"
    )
    // The slider keeps its own value while the finger is on it, so it cannot get stuck.
    var dragging by remember { mutableStateOf(false) }
    var dragValue by remember { mutableStateOf(0f) }
    val progress = if (vm.durationMs > 0) (vm.positionMs.toFloat() / vm.durationMs).coerceIn(0f, 1f) else 0f

    Box(
        Modifier.fillMaxSize().background(bgDark)
            // Block touches from reaching the list behind the player.
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) { awaitPointerEvent().changes.forEach { it.consume() } }
                }
            }
            .background(Brush.verticalGradient(listOf(artColors(track.id)[0].copy(alpha = 0.32f), bgDark)))
    ) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween) {
                Box(Modifier.glass(14).padding(horizontal = 11.dp, vertical = 5.dp)) {
                    Text("Офлайн", color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Filled.KeyboardArrowDown, "Свернуть", tint = Color.White)
                }
            }

            Spacer(Modifier.weight(1f))

            CoverStage(track.id, vm.isPlaying)

            Spacer(Modifier.weight(1f))

            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                AnimatedContent(
                    targetState = track, label = "bigMeta", modifier = Modifier.weight(1f),
                    transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(150)) }
                ) { t ->
                    Column {
                        Text(t.title, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(t.artist, color = dim, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Box(
                    Modifier.size(38.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.12f))
                        .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                        .pressable { vm.toggleFavorite(track.id) },
                    contentAlignment = Alignment.Center
                ) { Heart(liked) }
            }

            Spacer(Modifier.height(16.dp))

            Slider(
                value = if (dragging) dragValue else progress,
                onValueChange = { dragging = true; dragValue = it },
                onValueChangeFinished = {
                    vm.seekTo((dragValue * vm.durationMs).toLong())
                    dragging = false
                },
                colors = SliderDefaults.colors(
                    thumbColor = Color.White, activeTrackColor = Color.White,
                    inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                )
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatTime(vm.positionMs), color = dimmer, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                Text("-" + formatTime((vm.durationMs - vm.positionMs).coerceAtLeast(0L)),
                    color = dimmer, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }

            Spacer(Modifier.height(18.dp))

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = vm::toggleShuffle) {
                    Icon(Icons.Filled.Shuffle, "Перемешать", tint = shuffleTint)
                }
                IconButton(onClick = vm::previous, modifier = Modifier.size(46.dp)) {
                    Icon(Icons.Filled.SkipPrevious, "Назад", tint = Color.White, modifier = Modifier.size(34.dp))
                }
                Box(
                    Modifier.size(70.dp).clip(CircleShape).background(Color.White)
                        .pressable(vm::togglePlay),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = vm.isPlaying, label = "bigPlay",
                        transitionSpec = {
                            (fadeIn(tween(180)) + scaleIn(spring(dampingRatio = Spring.DampingRatioLowBouncy), initialScale = 0.5f)) togetherWith
                                (fadeOut(tween(120)) + scaleOut(targetScale = 0.5f))
                        }
                    ) { playing ->
                        Icon(if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, "Пауза/Играть",
                            tint = Color.Black, modifier = Modifier.size(32.dp))
                    }
                }
                IconButton(onClick = vm::next, modifier = Modifier.size(46.dp)) {
                    Icon(Icons.Filled.SkipNext, "Далее", tint = Color.White, modifier = Modifier.size(34.dp))
                }
                IconButton(onClick = vm::cycleRepeat) {
                    AnimatedContent(
                        targetState = vm.repeatMode == Player.REPEAT_MODE_ONE, label = "repeatIcon"
                    ) { one ->
                        Icon(if (one) Icons.Filled.RepeatOne else Icons.Filled.Repeat, "Повтор", tint = repeatTint)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

/** Big cover with a soft colour glow behind it that pulses while the track plays. */
@Composable
private fun CoverStage(trackId: Long, playing: Boolean) {
    val density = LocalDensity.current
    val glow = rememberInfiniteTransition(label = "glow")
    val pulse by glow.animateFloat(0.55f, 0.85f, infiniteRepeatable(tween(3000), RepeatMode.Reverse), label = "pulse")
    val coverScale by animateFloatAsState(
        targetValue = if (playing) 1f else 0.84f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy),
        label = "coverScale"
    )
    val glowRadius = with(density) { 190.dp.toPx() }
    Box(Modifier.fillMaxWidth(0.9f).aspectRatio(1f), contentAlignment = Alignment.Center) {
        Box(
            Modifier.fillMaxSize().graphicsLayer { alpha = if (playing) pulse else 0f }
                .background(Brush.radialGradient(listOf(artColors(trackId)[0], Color.Transparent), radius = glowRadius))
        )
        AnimatedContent(
            targetState = trackId, label = "bigArt",
            transitionSpec = {
                (fadeIn(tween(300)) + scaleIn(spring(dampingRatio = Spring.DampingRatioLowBouncy), initialScale = 0.85f)) togetherWith
                    fadeOut(tween(200))
            },
            modifier = Modifier.fillMaxSize(0.8f).graphicsLayer { scaleX = coverScale; scaleY = coverScale }
        ) { id ->
            AlbumArt(id, Modifier.fillMaxSize(), radius = 28)
        }
    }
}
