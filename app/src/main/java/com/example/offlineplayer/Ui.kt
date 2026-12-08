package com.example.offlineplayer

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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val accent = Color(0xFFFF2D55)
private val bgTop = Color(0xFF6A3B82)
private val bgMid = Color(0xFF3F2456)
private val bgBottom = Color(0xFF1E1230)
private val dim = Color.White.copy(alpha = 0.65f)
private val artPalettes = listOf(
    listOf(Color(0xFFFF2D55), Color(0xFF7B2CBF)),
    listOf(Color(0xFF4CC9F0), Color(0xFF4361EE)),
    listOf(Color(0xFF80ED99), Color(0xFF38A3A5)),
    listOf(Color(0xFFFFB703), Color(0xFFFB5607)),
    listOf(Color(0xFFF72585), Color(0xFF3A0CA3))
)
private val playlistIcons: List<ImageVector> = listOf(
    Icons.Filled.QueueMusic, Icons.Filled.Favorite, Icons.Filled.Star,
    Icons.Filled.Headphones, Icons.Filled.Bolt, Icons.Filled.LocalFireDepartment
)

private fun artColors(seed: Long): List<Color> {
    val n = artPalettes.size.toLong()
    return artPalettes[(((seed % n) + n) % n).toInt()]
}

private fun Modifier.glass(radius: Int = 20): Modifier {
    val shape = RoundedCornerShape(radius.dp)
    return this.clip(shape).background(Color.White.copy(alpha = 0.12f))
        .border(1.dp, Color.White.copy(alpha = 0.18f), shape)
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

private fun formatTime(ms: Long): String {
    val s = ms / 1000
    return "%d:%02d".format(s / 60, s % 60)
}

private fun entrance(index: Int) = tween<Float>(durationMillis = 380, delayMillis = minOf(index, 12) * 45)

@Composable
fun OfflinePlayerApp(vm: PlayerViewModel) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = accent, background = bgBottom, surface = bgBottom,
            onBackground = Color.White, onSurface = Color.White
        )
    ) {
        var route by rememberSaveable { mutableStateOf("library") }
        var showPlayer by rememberSaveable { mutableStateOf(false) }
        val track = vm.currentTrack

        BackHandler(enabled = showPlayer) { showPlayer = false }
        BackHandler(enabled = !showPlayer && route != "library" && route != "playlists") {
            route = if (route.startsWith("pick:")) "playlist:" + route.removePrefix("pick:") else "playlists"
        }

        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(bgTop, bgMid, bgBottom)))) {
            Column(Modifier.fillMaxSize()) {
                AnimatedContent(
                    targetState = route,
                    modifier = Modifier.weight(1f),
                    transitionSpec = {
                        (fadeIn(tween(300)) + slideInHorizontally(tween(300)) { it / 5 }) togetherWith
                            fadeOut(tween(200))
                    },
                    label = "route"
                ) { r ->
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

                Column(Modifier.navigationBarsPadding()) {
                    AnimatedVisibility(
                        visible = track != null,
                        enter = slideInVertically(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) { it } + fadeIn(),
                        exit = slideOutVertically(tween(250)) { it } + fadeOut()
                    ) {
                        track?.let { MiniPlayer(vm, it) { showPlayer = true } }
                    }
                    BottomBar(selected = if (route == "library") 0 else 1) { index ->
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

@Composable
private fun AlbumArt(seed: Long, modifier: Modifier = Modifier, radius: Int = 14) {
    Box(
        modifier.clip(RoundedCornerShape(radius.dp)).background(Brush.linearGradient(artColors(seed))),
        contentAlignment = Alignment.Center
    ) {
        Icon(Icons.Filled.MusicNote, null, tint = Color.White.copy(alpha = 0.75f),
            modifier = Modifier.fillMaxSize(0.4f))
    }
}

private fun loadBitmap(context: android.content.Context, uri: String): ImageBitmap? = try {
    context.contentResolver.openInputStream(Uri.parse(uri))?.use { stream ->
        BitmapFactory.decodeStream(stream, null, BitmapFactory.Options().apply { inSampleSize = 4 })?.asImageBitmap()
    }
} catch (e: Exception) {
    null
}

/** Shows the user's own photo when set, otherwise the gradient with an icon. */
@Composable
private fun PlaylistCover(cover: String?, seed: Long, icon: ImageVector, modifier: Modifier = Modifier, radius: Int = 16) {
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
            Icon(icon, null, tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.fillMaxSize(0.4f))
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
private fun ScreenTitle(text: String, trailing: (@Composable () -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text, color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold)
        trailing?.invoke()
    }
}

@Composable
private fun EmptyText(text: String) {
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Text(text, color = dim)
    }
}

@Composable
private fun BottomBar(selected: Int, onSelect: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).glass(26),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        listOf(
            Triple("Все треки", Icons.Filled.LibraryMusic, 0),
            Triple("Плейлисты", Icons.Filled.QueueMusic, 1)
        ).forEach { (label, icon, index) ->
            val active = index == selected
            val color by animateColorAsState(
                targetValue = if (active) accent else dim,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "tabColor"
            )
            val iconScale by animateFloatAsState(
                targetValue = if (active) 1.2f else 1f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy),
                label = "tabIcon"
            )
            val dot by animateFloatAsState(
                targetValue = if (active) 1f else 0f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                label = "tabDot"
            )
            Column(
                Modifier.weight(1f).pressable { onSelect(index) }.padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(icon, contentDescription = label, tint = color,
                    modifier = Modifier.graphicsLayer { scaleX = iconScale; scaleY = iconScale })
                Text(label, color = color, fontSize = 11.sp)
                Box(
                    Modifier.padding(top = 4.dp).size(6.dp)
                        .graphicsLayer { scaleX = dot; scaleY = dot; alpha = dot }
                        .clip(CircleShape).background(accent)
                )
            }
        }
    }
}

@Composable
private fun MiniPlayer(vm: PlayerViewModel, track: Track, onOpen: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
            .glass(20).pressable(onOpen).padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AnimatedContent(
            targetState = track.id, label = "miniArt",
            transitionSpec = { (fadeIn(tween(250)) + scaleIn(initialScale = 0.8f)) togetherWith fadeOut(tween(200)) }
        ) { id -> AlbumArt(id, Modifier.size(44.dp), radius = 12) }
        Spacer(Modifier.width(10.dp))
        AnimatedContent(
            targetState = track, label = "miniText", modifier = Modifier.weight(1f),
            transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(150)) }
        ) { t ->
            Column {
                Text(t.title, color = Color.White, fontWeight = FontWeight.SemiBold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(t.artist, color = dim, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        IconButton(onClick = vm::previous) {
            Icon(Icons.Filled.SkipPrevious, "Назад", tint = Color.White)
        }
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
        IconButton(onClick = vm::next) {
            Icon(Icons.Filled.SkipNext, "Далее", tint = Color.White)
        }
    }
}

@Composable
private fun TrackRow(
    vm: PlayerViewModel, track: Track, active: Boolean, playing: Boolean,
    modifier: Modifier = Modifier, onClick: () -> Unit
) {
    val fav = track.id.toString() in vm.favorites
    Row(
        modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 5.dp)
            .glass(18).pressable(onClick).padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AlbumArt(track.id, Modifier.size(50.dp), radius = 14)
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
private fun LibraryScreen(vm: PlayerViewModel) {
    var query by rememberSaveable { mutableStateOf("") }
    val shown = remember(vm.library, query) {
        if (query.isBlank()) vm.library
        else vm.library.filter { it.title.contains(query, true) || it.artist.contains(query, true) }
    }
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        ScreenTitle("Медиатека") {
            Text("${vm.library.size} треков", color = dim, fontSize = 13.sp)
        }
        TextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            placeholder = { Text("Поиск по скачанным трекам", color = dim) },
            leadingIcon = { Icon(Icons.Filled.Search, null, tint = dim) },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).glass(20),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
                focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
                cursorColor = accent, focusedTextColor = Color.White, unfocusedTextColor = Color.White
            )
        )
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ActionPill("Слушать", Icons.Filled.PlayArrow, Modifier.weight(1f)) { vm.playAll(shown, shuffled = false) }
            ActionPill("Перемешать", Icons.Filled.Shuffle, Modifier.weight(1f)) { vm.playAll(shown, shuffled = true) }
        }
        if (vm.library.isEmpty()) {
            EmptyText("Треков не найдено. Разреши доступ к музыке в настройках приложения.")
        } else {
            LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 8.dp)) {
                itemsIndexed(shown, key = { _, t -> t.id }) { index, track ->
                    TrackRow(
                        vm, track,
                        active = track.id.toString() == vm.currentId,
                        playing = vm.isPlaying,
                        modifier = Modifier.animateItem(fadeInSpec = entrance(index))
                    ) { vm.play(shown, index) }
                }
            }
        }
    }
}

@Composable
private fun ActionPill(text: String, icon: ImageVector, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(
        modifier.glass(24).pressable(onClick).padding(vertical = 12.dp, horizontal = 16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = accent)
        Spacer(Modifier.width(8.dp))
        Text(text, color = Color.White, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun PlaylistTile(p: Playlist, index: Int, modifier: Modifier, onClick: () -> Unit) {
    Column(modifier.glass(22).pressable(onClick).padding(10.dp)) {
        PlaylistCover(p.cover, p.id.hashCode().toLong(), playlistIcons.getOrElse(p.icon) { playlistIcons[0] },
            Modifier.fillMaxWidth().aspectRatio(1f), radius = 16)
        Spacer(Modifier.height(8.dp))
        Text(p.name, color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text("${p.trackIds.size} треков", color = dim, fontSize = 12.sp)
    }
}

@Composable
private fun PlaylistsScreen(vm: PlayerViewModel, onOpen: (String) -> Unit) {
    var creating by remember { mutableStateOf(false) }
    val rows = vm.playlists.chunked(2)
    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ScreenTitle("Плейлисты") {
                IconButton(onClick = { creating = true }) { Icon(Icons.Filled.Add, "Новый плейлист", tint = accent) }
            }
        }
        item {
            val favs = vm.favoriteTracks()
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp).animateItem(fadeInSpec = entrance(0))
                    .glass(22).pressable { vm.playAll(favs, shuffled = false) }.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PlaylistCover(null, 1L, Icons.Filled.Favorite, Modifier.size(64.dp), radius = 16)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("Любимые треки", color = Color.White, fontWeight = FontWeight.SemiBold)
                    Text("${favs.size} треков", color = dim, fontSize = 12.sp)
                }
                Icon(Icons.Filled.PlayArrow, null, tint = accent, modifier = Modifier.size(32.dp))
            }
        }
        itemsIndexed(rows, key = { _, r -> r.joinToString { it.id } }) { rowIndex, pair ->
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                    .animateItem(fadeInSpec = entrance(rowIndex + 1)),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                pair.forEachIndexed { i, p ->
                    PlaylistTile(p, i, Modifier.weight(1f)) { onOpen(p.id) }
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
    var showIcons by remember { mutableStateOf(false) }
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

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "Назад", tint = Color.White) }
            Text(playlist.name, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            IconButton(onClick = { confirmDelete = true }) {
                Icon(Icons.Filled.Delete, "Удалить", tint = Color.White.copy(alpha = 0.7f))
            }
        }

        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            PlaylistCover(
                playlist.cover, playlist.id.hashCode().toLong(),
                playlistIcons.getOrElse(playlist.icon) { playlistIcons[0] },
                Modifier.size(170.dp).pressable {
                    pickCover.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                radius = 28
            )
            Spacer(Modifier.height(10.dp))
            Text("${tracks.size} треков", color = dim, fontSize = 13.sp)
            Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Нажми на обложку, чтобы выбрать фото", color = dim, fontSize = 11.sp)
            }
            Row(Modifier.padding(top = 6.dp).glass(16).pressable { showIcons = !showIcons }
                .padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Star, null, tint = accent, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Иконка", color = Color.White, fontSize = 12.sp)
            }
            AnimatedVisibility(visible = showIcons, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    playlistIcons.forEachIndexed { i, ic ->
                        IconButton(onClick = { vm.setPlaylistIcon(id, i); showIcons = false }) {
                            Icon(ic, null, tint = if (i == playlist.icon) accent else dim)
                        }
                    }
                }
            }
        }

        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ActionPill("Слушать", Icons.Filled.PlayArrow, Modifier.weight(1f)) { vm.playAll(tracks, shuffled = false) }
            ActionPill("Перемешать", Icons.Filled.Shuffle, Modifier.weight(1f)) { vm.playAll(tracks, shuffled = true) }
        }

        if (tracks.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("В плейлисте пока нет треков", color = dim)
            }
        } else {
            LazyColumn(Modifier.weight(1f)) {
                itemsIndexed(tracks, key = { _, t -> t.id }) { index, track ->
                    TrackRow(
                        vm, track,
                        active = track.id.toString() == vm.currentId,
                        playing = vm.isPlaying,
                        modifier = Modifier.animateItem(fadeInSpec = entrance(index))
                    ) { vm.play(tracks, index) }
                }
            }
        }

        Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp)) {
            ActionPill("Добавить трек", Icons.Filled.Add, Modifier.fillMaxWidth()) { onAdd(id) }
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
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "Назад", tint = Color.White) }
            Text("Добавить треки", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 8.dp)) {
            itemsIndexed(vm.library, key = { _, t -> t.id }) { index, track ->
                val checked = playlist?.trackIds?.contains(track.id) == true
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 5.dp)
                        .animateItem(fadeInSpec = entrance(index))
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
}

@Composable
private fun FullPlayer(vm: PlayerViewModel, track: Track, onClose: () -> Unit) {
    val liked = track.id.toString() in vm.favorites
    val shuffleTint by animateColorAsState(if (vm.shuffle) accent else dim, tween(200), label = "shuffleTint")
    val repeatTint by animateColorAsState(
        if (vm.repeatMode != Player.REPEAT_MODE_OFF) accent else dim, tween(200), label = "repeatTint"
    )
    Box(
        Modifier.fillMaxSize().background(bgBottom)
            // Block touches from reaching the list behind the player.
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) { awaitPointerEvent().changes.forEach { it.consume() } }
                }
            }
    ) {
        Column(
            Modifier.fillMaxSize()
                .background(Brush.verticalGradient(listOf(bgTop, bgMid, bgBottom)))
                .statusBarsPadding().navigationBarsPadding().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween) {
                IconButton(onClick = onClose) {
                    Icon(Icons.Filled.KeyboardArrowDown, "Свернуть", tint = Color.White)
                }
                Text("Сейчас играет", color = Color.White.copy(alpha = 0.7f), fontSize = 14.sp)
                Spacer(Modifier.size(48.dp))
            }

            Spacer(Modifier.height(24.dp))

            AnimatedContent(
                targetState = track.id, label = "bigArt",
                transitionSpec = {
                    (fadeIn(tween(300)) + scaleIn(spring(dampingRatio = Spring.DampingRatioLowBouncy), initialScale = 0.85f)) togetherWith
                        fadeOut(tween(200))
                }
            ) { id -> AlbumArt(id, Modifier.fillMaxWidth(0.85f).aspectRatio(1f), radius = 30) }

            Spacer(Modifier.height(28.dp))

            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                AnimatedContent(
                    targetState = track, label = "bigMeta", modifier = Modifier.weight(1f),
                    transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(150)) }
                ) { t ->
                    Column {
                        Text(t.title, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(t.artist, color = dim, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                IconButton(onClick = { vm.toggleFavorite(track.id) }) { Heart(liked) }
            }

            Spacer(Modifier.height(12.dp))

            val progress = if (vm.durationMs > 0) vm.positionMs.toFloat() / vm.durationMs else 0f
            Slider(
                value = progress.coerceIn(0f, 1f),
                onValueChange = { vm.seekTo((it * vm.durationMs).toLong()) },
                colors = SliderDefaults.colors(
                    thumbColor = Color.White, activeTrackColor = accent,
                    inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                )
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatTime(vm.positionMs), color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp)
                Text(formatTime(vm.durationMs), color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp)
            }

            Spacer(Modifier.weight(1f))

            Row(
                Modifier.fillMaxWidth().glass(30).padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = vm::toggleShuffle) {
                    Icon(Icons.Filled.Shuffle, "Перемешать", tint = shuffleTint)
                }
                IconButton(onClick = vm::previous) {
                    Icon(Icons.Filled.SkipPrevious, "Назад", tint = Color.White, modifier = Modifier.size(40.dp))
                }
                Box(
                    Modifier.size(74.dp).clip(CircleShape).background(accent).pressable(vm::togglePlay),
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
                            tint = Color.White, modifier = Modifier.size(36.dp))
                    }
                }
                IconButton(onClick = vm::next) {
                    Icon(Icons.Filled.SkipNext, "Далее", tint = Color.White, modifier = Modifier.size(40.dp))
                }
                IconButton(onClick = vm::cycleRepeat) {
                    AnimatedContent(
                        targetState = vm.repeatMode == Player.REPEAT_MODE_ONE, label = "repeatIcon"
                    ) { one ->
                        Icon(if (one) Icons.Filled.RepeatOne else Icons.Filled.Repeat, "Повтор", tint = repeatTint)
                    }
                }
            }
        }
    }
}
