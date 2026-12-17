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
import androidx.compose.animation.slideOutHorizontally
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import java.net.URLEncoder
import android.app.Activity
import android.os.Build
import android.provider.MediaStore
import androidx.activity.result.IntentSenderRequest
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

// Palette taken from the mockup.
private val accent = Color(0xFFFF375F)
private val dim = Color.White.copy(alpha = 0.62f)

private val LocalAppSettings = compositionLocalOf { AppSettings() }

/** The recorded screen content that the liquid glass samples (null when glass is not used). */
private val LocalGlassBackdrop = compositionLocalOf<Backdrop?> { null }

/** What the dock glass samples: the background and the screen content together. */
private val LocalDockBackdrop = compositionLocalOf<Backdrop?> { null }

/** Primary text colour: white, or the accent pink, chosen in the settings. */
private val inkColor: Color
    @Composable get() = if (LocalAppSettings.current.inkPink) accent else Color.White

private val bgTop: Color
    @Composable get() = Color(LocalAppSettings.current.top)
private val bgBottom: Color
    @Composable get() = Color(LocalAppSettings.current.bottom)
private val bgMid: Color
    @Composable get() = lerp(bgTop, bgBottom, 0.5f)
private val bgDark: Color
    @Composable get() = bgBottom
private val dockColor: Color
    @Composable get() = bgBottom

/** Colour presets for the background gradient (top, bottom). */
private val presets = listOf(
    0xFF1D1F30L to 0xFF0B0C12L,
    0xFF6A3B82L to 0xFF1E1230L,
    0xFF0F2027L to 0xFF2C5364L,
    0xFF0F3D2EL to 0xFF08160FL,
    0xFF1A1A2EL to 0xFF0F3460L,
    0xFF5C2A4FL to 0xFF2A1028L
)

/** Single colours that can be used for the top or bottom of the background. */
private val swatches = listOf(
    0xFF1D1F30L, 0xFF6A3B82L, 0xFF2C5364L, 0xFF0F3D2EL,
    0xFF7A1F3DL, 0xFF8A5A00L, 0xFF1E3A8AL, 0xFF3A3A3AL
)

@Composable
private fun listCoverDp(): Dp = when (LocalAppSettings.current.listCover) {
    0 -> 40.dp
    2 -> 64.dp
    else -> 50.dp
}

@Composable
private fun playerCoverFraction(): Float = when (LocalAppSettings.current.playerCover) {
    0 -> 0.7f
    2 -> 1f
    else -> 0.9f
}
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
/**
 * A panel. Its style comes from the settings: solid, transparent, or liquid glass.
 * The glass samples only the background, so a panel never blurs itself or its neighbours.
 */
@Composable
private fun Modifier.glass(radius: Int = 20): Modifier {
    val settings = LocalAppSettings.current
    val backdrop = LocalGlassBackdrop.current
    val shape = RoundedCornerShape((radius * 1.3f).dp)
    val base = Color(0xFF1C1E2A)
    val curve = settings.glassCurve
    return if (settings.panelStyle == 2 && backdrop != null) {
        this.drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                vibrancy()
                blur(2.dp.toPx())
                lens(curve.dp.toPx(), (curve * 1.5f).dp.toPx())
            },
            shadow = null,
            onDrawSurface = { drawRect(base.copy(alpha = 0.18f)) }
        ).border(1.dp, Color.White.copy(alpha = 0.16f), shape)
    } else {
        val fill = if (settings.panelStyle == 0) base else base.copy(alpha = 1f - settings.transparency)
        val edge = Color.White.copy(alpha = if (settings.panelStyle == 0) 0.08f else 0.16f)
        this.clip(shape).background(fill).border(1.dp, edge, shape)
    }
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

private val MaxContentWidth = 680.dp

@Composable
fun OfflinePlayerApp(vm: PlayerViewModel) {
    val rtl = I18n.lang == "ar" || I18n.lang == "ur"
    CompositionLocalProvider(
        LocalAppSettings provides vm.settings,
        LocalLayoutDirection provides (if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr)
    ) {
        AppContent(vm)
    }
}

@Composable
private fun AppContent(vm: PlayerViewModel) {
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
        LaunchedEffect(vm.playRequest) { if (vm.playRequest > 0) showPlayer = true }
        val bgBackdrop = rememberLayerBackdrop()
        val contentBackdrop = rememberLayerBackdrop()
        val dockBackdrop = rememberCombinedBackdrop(bgBackdrop, contentBackdrop)

        BackHandler(enabled = showPlayer) { showPlayer = false }
        BackHandler(enabled = !showPlayer && route != "library" && route != "playlists") {
            route = when {
                route.startsWith("settings/") -> "settings"
                route == "settings" -> "library"
                route.startsWith("pick:") -> "playlist:" + route.removePrefix("pick:")
                else -> "playlists"
            }
        }

        CompositionLocalProvider(LocalGlassBackdrop provides bgBackdrop, LocalDockBackdrop provides dockBackdrop) {
            Box(Modifier.fillMaxSize().clipToBounds()) {
                // Everything behind the glass is recorded here, so the glass can blur and bend it.
                Box(Modifier.fillMaxSize().layerBackdrop(bgBackdrop)) {
                    AmbientBackground()
                }
                Box(Modifier.fillMaxSize().layerBackdrop(contentBackdrop)) {
                    // The app lives in a phone-width column in the middle, so it does not stretch on tablets.
                    Box(Modifier.align(Alignment.TopCenter).fillMaxSize().widthIn(max = MaxContentWidth)) {
                        AnimatedContent(
                            targetState = route,
                            modifier = Modifier.fillMaxSize(),
                            transitionSpec = {
                            // Moving forward comes from the right, moving back from the left; tabs follow the same rule.
                            val direction = moveDirection(initialState, targetState)
                            (fadeIn(tween(280)) + slideInHorizontally(tween(320)) { it * direction / 3 }) togetherWith
                                (fadeOut(tween(200)) + slideOutHorizontally(tween(320)) { -it * direction / 3 })
                        },
                            label = "route"
                        ) { r ->
                            CompositionLocalProvider(LocalBottomInset provides bottomInset) {
                                when {
                                    r == "library" -> LibraryScreen(vm) { route = "settings" }
                                    r == "settings" -> SettingsMenu(onOpen = { route = "settings/$it" }) { route = "library" }
                                    r == "settings/custom" -> CustomizationScreen(vm) { route = "settings" }
                                    r == "settings/lang" -> LanguageScreen(vm) { route = "settings" }
                                    r == "settings/privacy" -> PrivacyScreen(vm) { route = "settings" }
                                    r == "playlists" -> PlaylistsScreen(vm, onOpenSettings = { route = "settings" }) { id ->
                                        route = "playlist:$id"
                                    }
                                    r.startsWith("playlist:") -> PlaylistDetailScreen(
                                        vm, r.removePrefix("playlist:"),
                                        onBack = { route = "playlists" },
                                        onAdd = { id -> route = "pick:$id" },
                                        onOpenSettings = { route = "settings" }
                                    )
                                    else -> PickScreen(vm, r.removePrefix("pick:"), onOpenSettings = { route = "settings" }) {
                                        route = "playlist:" + r.removePrefix("pick:")
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom dock: floating mini player and tab bar, drawn on top of the recorded content.
                Box(Modifier.align(Alignment.TopCenter).fillMaxSize().widthIn(max = MaxContentWidth)) {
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
                            TabBar(selected = if (route == "library" || route.startsWith("settings")) 0 else 1) { index ->
                                route = if (index == 0) "library" else "playlists"
                            }
                        }
                    }
                }

                // The full player uses the whole screen (its layout adapts to portrait or landscape).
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
}

/** Background: the chosen gradient, an optional photo on top of it, and three drifting colour orbs. */
@Composable
private fun AmbientBackground() {
    val settings = LocalAppSettings.current
    val t = rememberInfiniteTransition(label = "ambient")
    val a by t.animateFloat(0f, 1f, infiniteRepeatable(tween(13000), RepeatMode.Reverse), label = "a")
    val b by t.animateFloat(0f, 1f, infiniteRepeatable(tween(16000), RepeatMode.Reverse), label = "b")
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(bgTop, bgMid, bgBottom)))) {
        settings.bgImage?.let { BackgroundPhoto(it) }
        if (settings.orbs) {
            Orb(Color(0xFFFF2D55), 300, Modifier.align(Alignment.TopStart), 0.7f) {
                translationX = (-60 + 55 * a) * density
                translationY = (-50 + 95 * a) * density
            }
            Orb(Color(0xFF5E5CE6), 290, Modifier.align(Alignment.BottomEnd), 0.7f) {
                translationX = (60 - 60 * b) * density
                translationY = (60 - 110 * b) * density
            }
            Orb(Color(0xFF32ADE6), 220, Modifier.align(Alignment.CenterStart), 0.45f) {
                translationX = (-20 + 35 * b) * density
                translationY = (-10 + 40 * a) * density
            }
        }
    }
}

@Composable
private fun BackgroundPhoto(uri: String) {
    val context = LocalContext.current
    val bitmap by produceState<ImageBitmap?>(null, uri) {
        value = withContext(Dispatchers.IO) { loadBitmap(context, uri) }
    }
    val bmp = bitmap
    if (bmp != null) {
        Image(bitmap = bmp, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)))
    }
}

@Composable
private fun Orb(color: Color, sizeDp: Int, modifier: Modifier, strength: Float, move: GraphicsLayerScope.() -> Unit) {
    val radiusPx = with(LocalDensity.current) { (sizeDp / 2).dp.toPx() }
    Box(
        modifier.size(sizeDp.dp).graphicsLayer(move)
            .background(
                Brush.radialGradient(listOf(color.copy(alpha = strength), Color.Transparent), radius = radiusPx),
                CircleShape
            )
    )
}

@Composable
private fun AlbumArt(seed: Long, modifier: Modifier = Modifier, radius: Int = 14) {
    val context = LocalContext.current
    val cover by produceState<ImageBitmap?>(CoverStore.cached(seed), seed) {
        value = CoverStore.cached(seed) ?: CoverStore.load(context, seed)
    }
    Box(
        modifier.clip(RoundedCornerShape((radius * 1.3f).dp)).background(Brush.linearGradient(artColors(seed))),
        contentAlignment = Alignment.Center
    ) {
        val picture = cover
        if (picture != null) {
            Image(bitmap = picture, contentDescription = null, modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop)
        } else {
            Icon(Icons.Filled.MusicNote, null, tint = Color.White.copy(alpha = 0.8f),
                modifier = Modifier.fillMaxSize(0.4f))
        }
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
        modifier.clip(RoundedCornerShape((radius * 1.3f).dp)).background(Brush.linearGradient(artColors(seed))),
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
            contentDescription = tr("В любимые"),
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
    val glassBackdrop = LocalDockBackdrop.current
    val glassOn = LocalAppSettings.current.panelStyle == 2
    val curve = LocalAppSettings.current.glassCurve
    var widthPx by remember { mutableStateOf(0) }
    val pill by animateFloatAsState(
        targetValue = selected.toFloat(),
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow),
        label = "pill"
    )
    val padPx = with(density) { 5.dp.toPx() }
    val tabPx = if (widthPx > 0) (widthPx - padPx * 2) / 2f else 0f
    LiquidPanel(Modifier.fillMaxWidth().onSizeChanged { widthPx = it.width }.padding(5.dp), 26) {
        if (tabPx > 0f) {
            val thumb = Modifier
                .offset { IntOffset((pill * tabPx).roundToInt(), 0) }
                .width(with(density) { tabPx.toDp() })
                .height(56.dp)
            if (glassOn && glassBackdrop != null) {
                Box(
                    thumb.drawBackdrop(
                        backdrop = glassBackdrop,
                        shape = { RoundedCornerShape(percent = 50) },
                        effects = {
                            vibrancy()
                            lens((curve * 0.7f).dp.toPx(), curve.dp.toPx())
                        },
                        shadow = null
                    )
                )
            } else {
                Box(
                    thumb.clip(RoundedCornerShape(21.dp))
                        .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.09f))))
                        .border(1.dp, Color.White.copy(alpha = 0.26f), RoundedCornerShape(21.dp))
                )
            }
        }
        Row(Modifier.fillMaxWidth()) {
            listOf(
                Triple(tr("Все треки"), Icons.Filled.LibraryMusic, 0),
                Triple(tr("Плейлисты"), Icons.Filled.QueueMusic, 1)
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
    LiquidPanel(Modifier.fillMaxWidth().pressable(onOpen), 22) {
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
                    Text(t.title, color = inkColor, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(t.artist, color = dim, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            IconButton(onClick = vm::previous) { Icon(Icons.Filled.SkipPrevious, tr("Назад"), tint = Color.White) }
            IconButton(onClick = vm::togglePlay) {
                AnimatedContent(
                    targetState = vm.isPlaying, label = "miniPlay",
                    transitionSpec = {
                        (fadeIn(tween(180)) + scaleIn(spring(dampingRatio = Spring.DampingRatioLowBouncy), initialScale = 0.5f)) togetherWith
                            (fadeOut(tween(120)) + scaleOut(targetScale = 0.5f))
                    }
                ) { playing ->
                    Icon(if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, tr("Пауза/Играть"), tint = Color.White)
                }
            }
            IconButton(onClick = vm::next) { Icon(Icons.Filled.SkipNext, tr("Далее"), tint = Color.White) }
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
        AlbumArt(track.id, Modifier.size(listCoverDp()), radius = 13)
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
private fun ReorderRow(track: Track, position: Int, total: Int, onUp: () -> Unit, onDown: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 5.dp)
            .glass(18).padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("${position + 1}", color = accent, fontSize = 16.sp, fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center, modifier = Modifier.width(34.dp))
        AlbumArt(track.id, Modifier.size(42.dp), radius = 11)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(track.title, color = inkColor, fontWeight = FontWeight.SemiBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(track.artist, color = dim, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        IconButton(onClick = onUp, enabled = position > 0) {
            Icon(Icons.Filled.KeyboardArrowUp, tr("Выше"), tint = if (position > 0) Color.White else dimmer)
        }
        IconButton(onClick = onDown, enabled = position < total - 1) {
            Icon(Icons.Filled.KeyboardArrowDown, tr("Ниже"),
                tint = if (position < total - 1) Color.White else dimmer)
        }
    }
}

@Composable
private fun ActionPill(text: String, icon: ImageVector, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(
        modifier.softGlow().glass(20).pressable(onClick).padding(vertical = 13.dp, horizontal = 14.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = accent, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(7.dp))
        Text(text, color = inkColor, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun SolidPill(text: String, icon: ImageVector, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(
        modifier.softGlow().clip(RoundedCornerShape(50)).background(Color.White).pressable(onClick)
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
private fun LibraryScreen(vm: PlayerViewModel, onOpenSettings: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val shown = remember(vm.library, query) {
        if (query.isBlank()) vm.library
        else vm.library.filter { it.title.contains(query, true) || it.artist.contains(query, true) }
    }
    val settings = LocalAppSettings.current
    val cols = if (settings.gridMode) settings.gridColumns else 0
    val bottomInset = LocalBottomInset.current
    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(bottom = bottomInset + 8.dp)
    ) {
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                Spacer(Modifier.height(8.dp))
                IconCircle(Icons.Filled.Settings, tr("Настройки")) { onOpenSettings() }
                Spacer(Modifier.height(6.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(tr("Все треки"), color = inkColor, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                    Text("${vm.library.size} ${tr("треков")}", color = dim, fontSize = 13.sp)
                }
                Spacer(Modifier.height(12.dp))
                TextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    placeholder = { Text(tr("Поиск по скачанным трекам..."), color = dimmer, fontSize = 14.sp) },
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
                    ActionPill(tr("Слушать"), Icons.Filled.PlayArrow, Modifier.weight(1f)) { vm.playAll(shown, shuffled = false) }
                    ActionPill(tr("Перемешать"), Icons.Filled.Shuffle, Modifier.weight(1f)) { vm.playAll(shown, shuffled = true) }
                }
                Spacer(Modifier.height(10.dp))
            }
        }
        if (vm.library.isEmpty()) {
            item { EmptyText(tr("Треков не найдено. Разреши доступ к музыке в настройках приложения.")) }
        }
        if (cols == 0) {
            itemsIndexed(shown, key = { _, t -> t.id }) { index, track ->
                TrackRow(vm, track, active = track.id.toString() == vm.currentId, playing = vm.isPlaying) {
                    vm.play(shown, index)
                }
            }
        } else {
            itemsIndexed(shown.chunked(cols), key = { _, r -> r.joinToString { it.id.toString() } }) { rowIndex, row ->
                TileRow(vm, row, cols, rowIndex * cols, shown)
            }
        }
    }
}

@Composable
private fun PlaylistTile(p: Playlist, modifier: Modifier, onClick: () -> Unit) {
    Column(modifier.glass(22).pressable(onClick).padding(10.dp)) {
        PlaylistCover(p.cover, p.id.hashCode().toLong(), p.name.take(1).uppercase(),
            Modifier.fillMaxWidth().aspectRatio(1f), radius = 15)
        Spacer(Modifier.height(9.dp))
        Text(p.name, color = inkColor, fontSize = 14.sp, fontWeight = FontWeight.Bold,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 2.dp))
        Text("${p.trackIds.size} ${tr("треков")}", color = dim, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 2.dp))
    }
}

@Composable
private fun FavoritesTile(count: Int, modifier: Modifier, onClick: () -> Unit) {
    Column(modifier.glass(22).pressable(onClick).padding(10.dp)) {
        PlaylistCover(null, 1L, "Л", Modifier.fillMaxWidth().aspectRatio(1f), radius = 15)
        Spacer(Modifier.height(9.dp))
        Text(tr("Любимые треки"), color = inkColor, fontSize = 14.sp, fontWeight = FontWeight.Bold,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 2.dp))
        Text("$count ${tr("треков")}", color = dim, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 2.dp))
    }
}

@Composable
private fun PlaylistsScreen(vm: PlayerViewModel, onOpenSettings: () -> Unit, onOpen: (String) -> Unit) {
    var creating by remember { mutableStateOf(false) }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.importPlaylist(uri)
    }
    val bottomInset = LocalBottomInset.current
    val favs = vm.favoriteTracks()
    BoxWithConstraints(Modifier.fillMaxSize()) {
        // Wider screens get more tiles in a row.
        val cols = if (maxWidth >= 520.dp) 3 else 2
        val rows = (listOf<Playlist?>(null) + vm.playlists).chunked(cols)
        LazyColumn(
            Modifier.fillMaxSize().statusBarsPadding(),
            contentPadding = PaddingValues(bottom = bottomInset + 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                    IconCircle(Icons.Filled.Settings, tr("Настройки")) { onOpenSettings() }
                    Spacer(Modifier.width(12.dp))
                    Text(tr("Плейлисты"), color = inkColor, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                }
                    Box(
                        Modifier.size(34.dp).glass(17).pressable { creating = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Add, tr("Новый плейлист"), tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
            }
            item {
                ActionPill(tr("Вставить плейлист из файла"), Icons.Filled.Download,
                    Modifier.fillMaxWidth().padding(horizontal = 18.dp)) { importLauncher.launch(arrayOf("*/*")) }
            }
            itemsIndexed(rows, key = { _, r -> r.joinToString { it?.id ?: "favorites" } }) { _, row ->
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    row.forEach { p ->
                        if (p == null) {
                            FavoritesTile(favs.size, Modifier.weight(1f)) { vm.playAll(favs, shuffled = false) }
                        } else {
                            PlaylistTile(p, Modifier.weight(1f)) { onOpen(p.id) }
                        }
                    }
                    repeat(cols - row.size) { Spacer(Modifier.weight(1f)) }
                }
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
        title = { Text(tr("Новый плейлист")) },
        text = {
            OutlinedTextField(
                value = name, onValueChange = { name = it }, singleLine = true,
                label = { Text(tr("Название")) }
            )
        },
        confirmButton = {
            TextButton(onClick = { if (name.isNotBlank()) onCreate(name) }) { Text(tr("Создать"), color = accent) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("Отмена")) } }
    )
}

@Composable
private fun PlaylistDetailScreen(
    vm: PlayerViewModel, id: String, onBack: () -> Unit, onAdd: (String) -> Unit, onOpenSettings: () -> Unit
) {
    val playlist = vm.playlists.firstOrNull { it.id == id }
    if (playlist == null) {
        LaunchedEffect(id) { onBack() }
        return
    }
    val tracks = vm.playlistTracks(id)
    val context = LocalContext.current
    val bottomInset = LocalBottomInset.current
    val settings = LocalAppSettings.current
    var confirmDelete by remember { mutableStateOf(false) }
    var reordering by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val sharePlaylist = {
        scope.launch {
            try {
                val file = withContext(Dispatchers.IO) { exportPlaylistFile(context, playlist, tracks) }
                shareFile(context, file)
            } catch (e: Exception) {
                toast(context, tr("Не удалось подготовить файл"))
            }
        }
    }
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
    val cols = if (settings.gridMode && !reordering) settings.gridColumns else 0

    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(bottom = bottomInset + 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.pressable(onBack).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.ArrowBack, null, tint = accent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(tr("Плейлисты"), color = accent, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.weight(1f))
                IconCircle(Icons.Filled.Settings, tr("Настройки")) { onOpenSettings() }
            }
        }
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                PlaylistCover(
                    playlist.cover, playlist.id.hashCode().toLong(), playlist.name.take(1).uppercase(),
                    Modifier.size(80.dp).pressable {
                        pickCover.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    radius = 20
                )
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(playlist.name, color = inkColor, fontSize = 24.sp, fontWeight = FontWeight.Bold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${tracks.size} ${tr("треков")} · ${tr("обложка по нажатию")}", color = dim, fontSize = 12.sp)
                }
                IconButton(onClick = { confirmDelete = true }) {
                    Icon(Icons.Filled.Delete, tr("Удалить"), tint = Color.White.copy(alpha = 0.6f))
                }
            }
        }
        item {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SolidPill(tr("Играть"), Icons.Filled.PlayArrow, Modifier.weight(1f)) { vm.playAll(tracks, shuffled = false) }
                    ActionPill(tr("Перемешать"), Icons.Filled.Shuffle, Modifier.weight(1f)) { vm.playAll(tracks, shuffled = true) }
                }
                ActionPill(if (reordering) tr("Готово") else tr("Настроить порядок"), Icons.Filled.SwapVert, Modifier.fillMaxWidth()) {
                    reordering = !reordering
                }
                ActionPill(tr("Поделиться плейлистом"), Icons.Filled.Share, Modifier.fillMaxWidth()) { sharePlaylist() }
            }
        }
        if (tracks.isEmpty()) {
            item { EmptyText(tr("В плейлисте пока нет треков")) }
        }
        if (cols == 0) {
            itemsIndexed(tracks, key = { _, t -> t.id }) { index, track ->
                if (reordering) {
                    ReorderRow(
                        track, index, tracks.size,
                        onUp = { vm.moveTrack(id, track.id, -1) },
                        onDown = { vm.moveTrack(id, track.id, 1) }
                    )
                } else {
                    TrackRow(vm, track, active = track.id.toString() == vm.currentId, playing = vm.isPlaying) {
                        vm.play(tracks, index)
                    }
                }
            }
        } else {
            itemsIndexed(tracks.chunked(cols), key = { _, r -> r.joinToString { it.id.toString() } }) { rowIndex, row ->
                TileRow(vm, row, cols, rowIndex * cols, tracks)
            }
        }
        item {
            ActionPill(tr("Добавить трек"), Icons.Filled.Add,
                Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp)) { onAdd(id) }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(tr("Удалить плейлист?")) },
            text = { Text(playlist.name) },
            confirmButton = {
                TextButton(onClick = { vm.deletePlaylist(id); onBack() }) { Text(tr("Удалить"), color = accent) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(tr("Отмена")) } }
        )
    }
}

@Composable
private fun PickScreen(vm: PlayerViewModel, id: String, onOpenSettings: () -> Unit, onBack: () -> Unit) {
    val playlist = vm.playlists.firstOrNull { it.id == id }
    val bottomInset = LocalBottomInset.current
    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(bottom = bottomInset + 12.dp)
    ) {
        item {
            Column {
                Row(Modifier.padding(start = 12.dp, top = 4.dp, bottom = 6.dp).pressable(onBack).padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.ArrowBack, null, tint = accent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(tr("Назад"), color = accent, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(tr("Добавить треки"), color = inkColor, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    IconCircle(Icons.Filled.Settings, tr("Настройки")) { onOpenSettings() }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
        itemsIndexed(vm.library, key = { _, t -> t.id }) { _, track ->
            val checked = playlist?.trackIds?.contains(track.id) == true
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 5.dp)
                    .glass(18).pressable { vm.toggleTrackInPlaylist(id, track.id) }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AlbumArt(track.id, Modifier.size(44.dp), radius = 12)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(track.title, color = inkColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(track.artist, color = dim, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Checkbox(checked = checked, onCheckedChange = null, colors = CheckboxDefaults.colors(checkedColor = accent))
            }
        }
    }
}

@Composable
private fun FullPlayer(vm: PlayerViewModel, track: Track, onClose: () -> Unit) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val liked = track.id.toString() in vm.favorites
    val closeAt = with(density) { 120.dp.toPx() }
    var dragY by remember { mutableStateOf(0f) }
    var showMenu by remember { mutableStateOf(false) }
    var showLyrics by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val deleteLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            vm.forgetTrack(track.id)
            onClose()
        }
    }
    val deleteTrack: () -> Unit = {
        try {
            if (Build.VERSION.SDK_INT >= 30) {
                // Android asks the user to confirm the deletion itself.
                val request = MediaStore.createDeleteRequest(context.contentResolver, listOf(track.uri))
                deleteLauncher.launch(IntentSenderRequest.Builder(request.intentSender).build())
            } else {
                context.contentResolver.delete(track.uri, null, null)
                vm.forgetTrack(track.id)
                onClose()
            }
        } catch (e: Exception) {
            toast(context, tr("Не удалось удалить файл"))
        }
    }
    Box(
        Modifier.fillMaxSize()
            .background(bgDark)
            // Taps on the empty parts of the player never reach the screen behind it.
            .pointerInput(Unit) { detectTapGestures { } }
            // Swipe down to close.
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragEnd = { if (dragY > closeAt) onClose() else dragY = 0f },
                    onDragCancel = { dragY = 0f },
                    onVerticalDrag = { change, amount ->
                        change.consume()
                        dragY = (dragY + amount).coerceAtLeast(0f)
                    }
                )
            }
            .background(Brush.verticalGradient(listOf(artColors(track.id)[0].copy(alpha = 0.32f), bgDark)))
    ) {
        BoxWithConstraints(
            Modifier.fillMaxSize().graphicsLayer { translationY = dragY }.statusBarsPadding().navigationBarsPadding()
        ) {
            if (maxWidth > maxHeight) {
                // Landscape: cover (or lyrics) on the left, controls on the right.
                Row(Modifier.fillMaxSize().padding(horizontal = 32.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (showLyrics) {
                        LyricsPanel(track, vm.positionMs, Modifier.weight(1f).fillMaxHeight())
                    } else {
                        CoverStage(track.id, vm.isPlaying, Modifier.fillMaxHeight(playerCoverFraction() * 0.92f).aspectRatio(1f))
                    }
                    Spacer(Modifier.width(32.dp))
                    Column(Modifier.weight(1f).fillMaxHeight()) {
                        PlayerHandle { showMenu = true }
                        Spacer(Modifier.weight(1f))
                        PlayerControls(vm, track, liked) { confirmDelete = true }
                        Spacer(Modifier.height(12.dp))
                        ModeSwitch(showLyrics) { showLyrics = it }
                        Spacer(Modifier.weight(1f))
                    }
                }
            } else {
                Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    PlayerHandle { showMenu = true }
                    if (showLyrics) {
                        LyricsPanel(track, vm.positionMs, Modifier.fillMaxWidth().weight(1f))
                    } else {
                        Spacer(Modifier.weight(1f))
                        CoverStage(track.id, vm.isPlaying, Modifier.fillMaxWidth(playerCoverFraction()).aspectRatio(1f))
                        Spacer(Modifier.weight(1f))
                    }
                    PlayerControls(vm, track, liked) { confirmDelete = true }
                    Spacer(Modifier.height(12.dp))
                    ModeSwitch(showLyrics) { showLyrics = it }
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
        if (showMenu) EqualizerSheet(vm) { showMenu = false }
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(tr("Удалить трек с телефона?")) },
            text = { Text(track.title) },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; deleteTrack() }) { Text(tr("Удалить трек"), color = accent) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(tr("Отмена")) } }
        )
    }
}

/** Seek bar that works with taps and with dragging. The position moves while the finger is down. */
@Composable
private fun SeekBar(progress: Float, onScrubEnd: (Float) -> Unit) {
    var widthPx by remember { mutableStateOf(1f) }
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableStateOf(0f) }
    val shown = if (dragging) dragFraction else progress
    val thumbDp = 16.dp
    Box(
        Modifier.fillMaxWidth().height(32.dp)
            .onSizeChanged { widthPx = it.width.toFloat() }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    onScrubEnd((offset.x / widthPx).coerceIn(0f, 1f))
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        dragging = true
                        dragFraction = (offset.x / widthPx).coerceIn(0f, 1f)
                    },
                    onDragEnd = {
                        dragging = false
                        onScrubEnd(dragFraction)
                    },
                    onDragCancel = { dragging = false },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        dragFraction = (change.position.x / widthPx).coerceIn(0f, 1f)
                    }
                )
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp))
            .background(Color.White.copy(alpha = 0.2f)))
        Box(Modifier.fillMaxWidth(shown).height(5.dp).clip(RoundedCornerShape(3.dp)).background(Color.White))
        Box(
            Modifier
                .size(thumbDp)
                .offset { IntOffset((shown * widthPx).roundToInt() - (thumbDp.toPx() / 2).roundToInt(), 0) }
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}

@Composable
private fun PlayerTopBar(onClose: () -> Unit, onSettings: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Box(Modifier.glass(14).padding(horizontal = 11.dp, vertical = 5.dp)) {
            Text(tr("Офлайн"), color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconCircle(Icons.Filled.Settings, tr("Настройки")) { onSettings() }
            Spacer(Modifier.width(8.dp))
            IconButton(onClick = onClose) {
                Icon(Icons.Filled.KeyboardArrowDown, tr("Свернуть"), tint = Color.White)
            }
        }
    }
}

/** Title, favourite, seek bar, time and transport buttons. Shared by portrait and landscape. */
/** Title, favourite, delete, seek bar, time and transport buttons. Shared by portrait and landscape. */
@Composable
private fun PlayerControls(vm: PlayerViewModel, track: Track, liked: Boolean, onDelete: () -> Unit) {
    val shuffleTint by animateColorAsState(if (vm.shuffle) accent else dim, tween(200), label = "shuffleTint")
    val repeatTint by animateColorAsState(
        if (vm.repeatMode != Player.REPEAT_MODE_OFF) accent else dim, tween(200), label = "repeatTint"
    )
    val repeatIcon = if (vm.repeatMode == Player.REPEAT_MODE_ONE) Icons.Filled.RepeatOne else Icons.Filled.Repeat
    val progress = if (vm.durationMs > 0) (vm.positionMs.toFloat() / vm.durationMs).coerceIn(0f, 1f) else 0f
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            AnimatedContent(
                targetState = track, label = "bigMeta", modifier = Modifier.weight(1f),
                transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(150)) }
            ) { t ->
                Column {
                    Text(t.title, color = inkColor, fontSize = 22.sp, fontWeight = FontWeight.Bold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(t.artist, color = dim, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Box(Modifier.size(42.dp).glass(21).pressable { vm.toggleFavorite(track.id) }, contentAlignment = Alignment.Center) {
                Heart(liked)
            }
            Spacer(Modifier.width(8.dp))
            Box(Modifier.size(42.dp).glass(21).pressable(onDelete), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Delete, tr("Удалить трек"), tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(20.dp))
            }
        }

        Spacer(Modifier.height(16.dp))

        SeekBar(progress = progress) { f -> vm.seekTo((f * vm.durationMs).toLong()) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatTime(vm.positionMs), color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp)
            Text(formatTime(vm.durationMs), color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp)
        }

        Spacer(Modifier.height(18.dp))

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SquareButton(Icons.Filled.Shuffle, tr("Перемешать"), 52, shuffleTint, vm::toggleShuffle)
            SquareButton(Icons.Filled.SkipPrevious, tr("Назад"), 60, Color.White, vm::previous)
            // The big play button: a rounded square with a glow.
            Box(
                Modifier.size(96.dp).softGlow().clip(RoundedCornerShape(30.dp)).background(Color.White).pressable(vm::togglePlay),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = vm.isPlaying, label = "bigPlay",
                    transitionSpec = {
                        (fadeIn(tween(180)) + scaleIn(spring(dampingRatio = Spring.DampingRatioLowBouncy), initialScale = 0.5f)) togetherWith
                            (fadeOut(tween(120)) + scaleOut(targetScale = 0.5f))
                    }
                ) { playing ->
                    Icon(if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, tr("Пауза/Играть"),
                        tint = Color.Black, modifier = Modifier.size(46.dp))
                }
            }
            SquareButton(Icons.Filled.SkipNext, tr("Далее"), 60, Color.White, vm::next)
            SquareButton(repeatIcon, tr("Повтор"), 52, repeatTint, vm::cycleRepeat)
        }
    }
}

/** A rounded square button with a glow, used for the transport controls. */
@Composable
private fun SquareButton(icon: ImageVector, description: String, size: Int, tint: Color, onClick: () -> Unit) {
    Box(
        Modifier.size(size.dp).softGlow().glass((size * 0.32f).toInt()).pressable(onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, description, tint = tint, modifier = Modifier.size((size * 0.42f).dp))
    }
}

/** The handle for the swipe-down gesture, with the equalizer button on the right. */
@Composable
private fun PlayerHandle(onEqualizer: () -> Unit) {
    Box(Modifier.fillMaxWidth()) {
        Box(
            Modifier.align(Alignment.Center).width(44.dp).height(5.dp)
                .clip(RoundedCornerShape(3.dp)).background(Color.White.copy(alpha = 0.35f))
        )
        Box(Modifier.align(Alignment.CenterEnd)) {
            IconCircle(Icons.Filled.Settings, tr("Меню плеера")) { onEqualizer() }
        }
    }
}

/** The player menu over the full player: the player's own volume and the equalizer. A tap outside closes it. */
@Composable
private fun EqualizerSheet(vm: PlayerViewModel, onClose: () -> Unit) {
    val bands = AudioTuner.bands
    val range = AudioTuner.levelRange
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)).pointerInput(Unit) { detectTapGestures { onClose() } },
        contentAlignment = Alignment.Center
    ) {
        Column(
            Modifier.fillMaxWidth(0.92f).heightIn(max = 560.dp).glass(26).padding(20.dp)
                .verticalScroll(rememberScrollState())
                .pointerInput(Unit) { detectTapGestures { } },
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(tr("Меню плеера"), color = inkColor, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                IconButton(onClick = onClose) { Icon(Icons.Filled.Close, tr("Свернуть"), tint = Color.White) }
            }
            // 100% is the phone's volume; lower values make only this player quieter.
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(tr("Громкость плеера"), color = Color.White, fontSize = 15.sp)
                Text("${(PlayerVolume.volume * 100).roundToInt()}%", color = dim, fontSize = 14.sp)
            }
            Slider(
                value = PlayerVolume.volume,
                onValueChange = { vm.setPlayerVolume(it) },
                valueRange = 0f..1f,
                colors = SliderDefaults.colors(
                    thumbColor = Color.White, activeTrackColor = accent,
                    inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                )
            )
            if (bands.isEmpty()) {
                Text(tr("Эквалайзер недоступен на этом телефоне"), color = dim, fontSize = 14.sp)
            } else {
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AudioTuner.presets.forEachIndexed { i, name ->
                        Box(Modifier.glass(14).pressable { AudioTuner.usePreset(i) }.padding(horizontal = 12.dp, vertical = 8.dp)) {
                            Text(name, color = Color.White, fontSize = 13.sp)
                        }
                    }
                }
                bands.forEach { band ->
                    Column {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${band.centerHz} Гц", color = dim, fontSize = 12.sp)
                            Text("${band.level / 100} дБ", color = dim, fontSize = 12.sp)
                        }
                        Slider(
                            value = band.level.toFloat(),
                            onValueChange = { AudioTuner.setLevel(band.index, it.roundToInt()) },
                            valueRange = range.first.toFloat()..range.second.toFloat(),
                            colors = SliderDefaults.colors(
                                thumbColor = Color.White, activeTrackColor = accent,
                                inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                            )
                        )
                    }
                }
            }
        }
    }
}

/** A soft accent glow behind an element. */
private fun Modifier.softGlow(): Modifier = drawBehind {
    val radius = maxOf(size.width, size.height) * 0.7f
    drawCircle(
        brush = Brush.radialGradient(listOf(accent.copy(alpha = 0.22f), Color.Transparent), center = center, radius = radius),
        radius = radius,
        center = center
    )
}

/** Big cover with a soft colour glow behind it that pulses while the track plays. */
@Composable
private fun CoverStage(trackId: Long, playing: Boolean, modifier: Modifier) {
    val density = LocalDensity.current
    val glow = rememberInfiniteTransition(label = "glow")
    val pulse by glow.animateFloat(0.55f, 0.85f, infiniteRepeatable(tween(3000), RepeatMode.Reverse), label = "pulse")
    val coverScale by animateFloatAsState(
        targetValue = if (playing) 1f else 0.84f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy),
        label = "coverScale"
    )
    val glowRadius = with(density) { 190.dp.toPx() }
    Box(modifier, contentAlignment = Alignment.Center) {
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

@Composable
private fun IconCircle(icon: ImageVector, description: String, onClick: () -> Unit) {
    Box(
        Modifier.size(38.dp).softGlow().glass(19).background(accent.copy(alpha = 0.14f), CircleShape).pressable(onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, description, tint = Color.White, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, color = inkColor, fontSize = 18.sp, fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp))
}

@Composable
private fun PresetRow(top: Long, bottom: Long, onPick: (Long, Long) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        presets.forEach { (t, b) ->
            val selected = t == top && b == bottom
            Box(
                Modifier.size(44.dp).clip(RoundedCornerShape(12.dp))
                    .background(Brush.verticalGradient(listOf(Color(t), Color(b))))
                    .border(2.dp, if (selected) accent else Color.White.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                    .pressable { onPick(t, b) }
            )
        }
    }
}

@Composable
private fun SwatchRow(title: String, current: Long, onPick: (Long) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, color = dim, fontSize = 12.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            swatches.forEach { c ->
                Box(
                    Modifier.size(32.dp).clip(CircleShape).background(Color(c))
                        .border(2.dp, if (c == current) accent else Color.White.copy(alpha = 0.2f), CircleShape)
                        .pressable { onPick(c) }
                )
            }
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().glass(16).padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = inkColor, fontSize = 15.sp, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange, colors = SwitchDefaults.colors(checkedTrackColor = accent))
    }
}

@Composable
private fun SegmentRow(title: String, options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, color = dim, fontSize = 12.sp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEachIndexed { i, label ->
                val on = i == selected
                Box(
                    Modifier.weight(1f).glass(14)
                        .then(if (on) Modifier.background(accent.copy(alpha = 0.35f), RoundedCornerShape(14.dp)) else Modifier)
                        .pressable { onSelect(i) }.padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(label, color = if (on) Color.White else dim, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun SubPageHeader(title: String, onBack: () -> Unit) {
    Column {
        Row(
            Modifier.padding(start = 12.dp, top = 4.dp).pressable(onBack).padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.ArrowBack, null, tint = accent, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text(tr("Назад"), color = accent, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }
        Text(title, color = inkColor, fontSize = 28.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp))
    }
}

@Composable
private fun MenuRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 18.dp).glass(18).pressable(onClick).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(44.dp).clip(RoundedCornerShape(13.dp)).background(accent.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = accent, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = inkColor, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = dim, fontSize = 12.sp)
        }
        Icon(Icons.Filled.KeyboardArrowRight, null, tint = dim)
    }
}

/** Settings start page: the list of sections, left-aligned. */
@Composable
private fun SettingsMenu(onOpen: (String) -> Unit, onBack: () -> Unit) {
    val bottomInset = LocalBottomInset.current
    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(bottom = bottomInset + 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { SubPageHeader(tr("Настройки"), onBack) }
        item { MenuRow(Icons.Filled.Palette, tr("Кастомизация"), tr("Фон, размер, стекло")) { onOpen("custom") } }
        item { MenuRow(Icons.Filled.Language, tr("Язык"), tr("Выбери язык интерфейса")) { onOpen("lang") } }
        item { MenuRow(Icons.Filled.Lock, tr("Конфиденциальность и автор"), tr("Данные и автор")) { onOpen("privacy") } }
    }
}

@Composable
private fun SliderRow(label: String, value: Float, onChange: (Float) -> Unit) {
    Column(Modifier.fillMaxWidth().glass(16).padding(horizontal = 14.dp, vertical = 8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = inkColor, fontSize = 15.sp)
            Text("${(value * 100).roundToInt()}%", color = dim, fontSize = 14.sp)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = 0f..0.8f,
            colors = SliderDefaults.colors(
                thumbColor = Color.White, activeTrackColor = accent,
                inactiveTrackColor = Color.White.copy(alpha = 0.2f)
            )
        )
    }
}

@Composable
private fun CustomizationScreen(vm: PlayerViewModel, onBack: () -> Unit) {
    val settings = LocalAppSettings.current
    val context = LocalContext.current
    val bottomInset = LocalBottomInset.current
    val bgPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (e: SecurityException) {
                // Temporary access is enough to show the picture now.
            }
            vm.updateSettings(settings.copy(bgImage = uri.toString()))
        }
    }
    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(bottom = bottomInset + 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { SubPageHeader(tr("Кастомизация"), onBack) }
        item { SectionTitle(tr("Фон")) }
        item {
            PresetRow(settings.top, settings.bottom) { t, b ->
                vm.updateSettings(settings.copy(top = t, bottom = b))
            }
        }
        item { SwatchRow(tr("Верхний цвет"), settings.top) { c -> vm.updateSettings(settings.copy(top = c)) } }
        item { SwatchRow(tr("Нижний цвет"), settings.bottom) { c -> vm.updateSettings(settings.copy(bottom = c)) } }
        item {
            Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ActionPill(tr("Фото как фон"), Icons.Filled.Photo, Modifier.fillMaxWidth()) {
                    bgPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
                if (settings.bgImage != null) {
                    ActionPill(tr("Убрать фото"), Icons.Filled.Close, Modifier.fillMaxWidth()) {
                        vm.updateSettings(settings.copy(bgImage = null))
                    }
                }
                ToggleRow(tr("Световые пятна"), settings.orbs) { on -> vm.updateSettings(settings.copy(orbs = on)) }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SegmentRow(tr("Стиль панелей"), listOf(tr("Сплошные"), tr("Прозрачность"), tr("Стекло")), settings.panelStyle) { i ->
                    vm.updateSettings(settings.copy(panelStyle = i))
                }
                Box(Modifier.padding(horizontal = 18.dp)) {
                    SliderRow(tr("Прозрачность"), settings.transparency) { v ->
                        vm.updateSettings(settings.copy(transparency = v))
                    }
                }
            }
        }
        item { IntSliderRow(tr("Радиус искривления"), settings.glassCurve, 0..40) { c -> vm.updateSettings(settings.copy(glassCurve = c)) } }
        item { SegmentRow(tr("Цвет шрифта"), listOf(tr("Белый"), tr("Розовый")), if (settings.inkPink) 1 else 0) { i -> vm.updateSettings(settings.copy(inkPink = i == 1)) } }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SegmentRow(tr("Вид треков"), listOf(tr("Список"), tr("Плитки")), if (settings.gridMode) 1 else 0) { i ->
                    vm.updateSettings(settings.copy(gridMode = i == 1))
                }
                if (settings.gridMode) {
                    CountSliderRow(tr("Плиток в ряд"), settings.gridColumns) { n ->
                        vm.updateSettings(settings.copy(gridColumns = n))
                    }
                }
            }
        }
        item { SectionTitle(tr("Размер")) }
        item {
            SegmentRow(tr("Обложки треков в списках"),
                listOf(tr("Маленькие"), tr("Средние"), tr("Большие")), settings.listCover) { i ->
                vm.updateSettings(settings.copy(listCover = i))
            }
        }
        item {
            SegmentRow(tr("Обложка в плеере"),
                listOf(tr("Маленькая"), tr("Средняя"), tr("Большая")), settings.playerCover) { i ->
                vm.updateSettings(settings.copy(playerCover = i))
            }
        }
        item {
            ActionPill(tr("Сбросить всё"), Icons.Filled.Refresh, Modifier.fillMaxWidth().padding(horizontal = 18.dp)) {
                // Reset the look, but keep the chosen language.
                vm.updateSettings(AppSettings(language = settings.language))
            }
        }
    }
}

@Composable
private fun LangRow(name: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 18.dp).glass(16).pressable(onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(name, color = inkColor, fontSize = 16.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal, modifier = Modifier.weight(1f))
        if (selected) Icon(Icons.Filled.Check, null, tint = accent)
    }
}

@Composable
private fun LanguageScreen(vm: PlayerViewModel, onBack: () -> Unit) {
    val settings = LocalAppSettings.current
    val bottomInset = LocalBottomInset.current
    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(bottom = bottomInset + 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Column {
                SubPageHeader(tr("Язык"), onBack)
                Text(tr("Выбери язык интерфейса"), color = dim, fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 20.dp))
            }
        }
        itemsIndexed(LANGUAGES) { _, lang ->
            LangRow(lang.second, selected = lang.first == settings.language) {
                vm.updateSettings(settings.copy(language = lang.first))
            }
        }
    }
}

@Composable
private fun PrivacyScreen(vm: PlayerViewModel, onBack: () -> Unit) {
    val bottomInset = LocalBottomInset.current
    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(bottom = bottomInset + 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { SubPageHeader(tr("Конфиденциальность"), onBack) }
        item {
            Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp).glass(18).padding(16.dp)) {
                Text(tr("Приложение работает полностью офлайн. Оно не отправляет данные в интернет и не собирает статистику. Музыка, плейлисты и настройки хранятся только на этом телефоне."),
                    color = inkColor, fontSize = 15.sp)
            }
        }
        item {
            Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp).glass(18).padding(16.dp)) {
                Text(tr("Автор"), color = dim, fontSize = 12.sp)
                Text("dimonchuk", color = inkColor, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        }
        item {
            Text(tr("Версия") + " 1.0", color = dimmer, fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 20.dp))
        }
    }
}

/** Dock panel: liquid glass (Backdrop library) when the style is "Стекло"; otherwise a flat panel. */
@Composable
private fun LiquidPanel(modifier: Modifier, radius: Int, content: @Composable BoxScope.() -> Unit) {
    val settings = LocalAppSettings.current
    val backdrop = LocalDockBackdrop.current
    val shape = RoundedCornerShape((radius * 1.3f).dp)
    if (settings.panelStyle == 2 && backdrop != null) {
        Box(
            modifier.drawBackdrop(
                backdrop = backdrop,
                shape = { shape },
                effects = {
                    vibrancy()
                    blur(4.dp.toPx())
                    lens(settings.glassCurve.dp.toPx(), (settings.glassCurve * 1.5f).dp.toPx())
                },
                onDrawSurface = { drawRect(Color(0xFF1C1E2A).copy(alpha = 0.2f)) }
            ),
            content = content
        )
    } else {
        val base = Color(0xFF1C1E2A)
        Box(
            modifier.clip(shape)
                .background(if (settings.panelStyle == 0) base else base.copy(alpha = 1f - settings.transparency))
                .border(1.dp, Color.White.copy(alpha = 0.16f), shape),
            content = content
        )
    }
}

/** A track as a square tile. Used when the tracks are shown as tiles. */
@Composable
private fun TrackTile(vm: PlayerViewModel, track: Track, active: Boolean, playing: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val fav = track.id.toString() in vm.favorites
    val small = LocalAppSettings.current.gridColumns >= 7
    Column(modifier.glass(16).pressable(onClick).padding(6.dp)) {
        Box(Modifier.fillMaxWidth().aspectRatio(1f)) {
            AlbumArt(track.id, Modifier.fillMaxSize(), radius = 12)
            if (active) {
                Box(Modifier.align(Alignment.TopEnd).padding(3.dp)) { EqualizerBars(playing) }
            }
            if (!small) {
                Box(
                    Modifier.align(Alignment.TopStart).padding(3.dp).size(26.dp).clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.35f)).pressable { vm.toggleFavorite(track.id) },
                    contentAlignment = Alignment.Center
                ) { Heart(fav) }
            }
        }
        if (!small) {
            Spacer(Modifier.height(5.dp))
            Text(track.title, color = if (active) accent else Color.White, fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(track.artist, color = dim, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** One row of tiles; the tracks are laid out in rows of [cols] items. */
@Composable
private fun TileRow(vm: PlayerViewModel, row: List<Track>, cols: Int, firstIndex: Int, list: List<Track>) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        row.forEachIndexed { col, track ->
            TrackTile(
                vm, track,
                active = track.id.toString() == vm.currentId,
                playing = vm.isPlaying,
                modifier = Modifier.weight(1f)
            ) { vm.play(list, firstIndex + col) }
        }
        repeat(cols - row.size) { Spacer(Modifier.weight(1f)) }
    }
}

/** Slider for a whole number of items (here: tiles per row, 3 to 10). */
@Composable
private fun CountSliderRow(label: String, value: Int, onChange: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp).glass(16).padding(horizontal = 14.dp, vertical = 8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = inkColor, fontSize = 15.sp)
            Text("$value", color = dim, fontSize = 14.sp)
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange(it.roundToInt()) },
            valueRange = 3f..10f,
            steps = 6,
            colors = SliderDefaults.colors(
                thumbColor = Color.White, activeTrackColor = accent,
                inactiveTrackColor = Color.White.copy(alpha = 0.2f)
            )
        )
    }
}

/** Where a route sits: its tab (0 = tracks, 1 = playlists) and how deep it is inside that tab. */
private fun routePosition(route: String): Pair<Int, Int> = when {
    route == "library" -> 0 to 0
    route == "settings" -> 0 to 1
    route.startsWith("settings/") -> 0 to 2
    route == "playlists" -> 1 to 0
    route.startsWith("playlist:") -> 1 to 1
    route.startsWith("pick:") -> 1 to 2
    else -> 1 to 0
}

/** +1 when the screen moves forward (it comes in from the right), -1 when it moves back (from the left). */
private fun moveDirection(from: String, to: String): Int {
    val (tabFrom, depthFrom) = routePosition(from)
    val (tabTo, depthTo) = routePosition(to)
    return if (tabFrom != tabTo) (tabTo - tabFrom).coerceIn(-1, 1) else (depthTo - depthFrom).coerceIn(-1, 1)
}

@Composable
private fun IntSliderRow(label: String, value: Int, range: IntRange, onChange: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp).glass(16).padding(horizontal = 14.dp, vertical = 8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = inkColor, fontSize = 15.sp)
            Text("$value", color = dim, fontSize = 14.sp)
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange(it.roundToInt()) },
            valueRange = range.first.toFloat()..range.last.toFloat(),
            steps = range.last - range.first - 1,
            colors = SliderDefaults.colors(
                thumbColor = Color.White, activeTrackColor = accent,
                inactiveTrackColor = Color.White.copy(alpha = 0.2f)
            )
        )
    }
}

/** The lyrics view: found in the background; if nothing is found, the user can type them in or search the web. */
@Composable
private fun LyricsPanel(track: Track, positionMs: Long, modifier: Modifier) {
    val context = LocalContext.current
    var lyrics by remember(track.id) { mutableStateOf<Lyrics?>(null) }
    var loading by remember(track.id) { mutableStateOf(true) }
    var typing by remember(track.id) { mutableStateOf(false) }
    LaunchedEffect(track.id) {
        loading = true
        lyrics = findLyrics(context, track)
        loading = false
    }
    val current = lyrics
    Box(modifier, contentAlignment = Alignment.Center) {
        when {
            loading -> Text(tr("Загрузка текста..."), color = dim, fontSize = 14.sp)
            current == null -> Column(
                Modifier.fillMaxWidth(0.9f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(tr("Текст недоступен"), color = dim, fontSize = 16.sp)
                ActionPill(tr("Вставить текст вручную"), Icons.Filled.Edit, Modifier.fillMaxWidth()) { typing = true }
                ActionPill(tr("Искать текст в интернете"), Icons.Filled.Search, Modifier.fillMaxWidth()) {
                    openLyricsSearch(context, track)
                }
            }
            current.lines.isNotEmpty() -> SyncedLyrics(current.lines, positionMs)
            else -> PlainLyrics(current.plain)
        }
        if (current != null) {
            Text(
                "${tr("Источник")}: ${sourceName(current.source)}",
                color = dim, fontSize = 11.sp,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp)
            )
        }
    }
    if (typing) {
        ManualLyricsDialog(
            onDismiss = { typing = false },
            onSave = { text ->
                lyrics = saveManualLyrics(context, track, text)
                typing = false
            }
        )
    }
}

/** Timed lyrics: the line that is playing now is highlighted and kept in the middle of the screen. */
@Composable
private fun SyncedLyrics(lines: List<LyricLine>, positionMs: Long) {
    val active = lines.indexOfLast { it.timeMs <= positionMs }.coerceAtLeast(0)
    val listState = rememberLazyListState()
    LaunchedEffect(active) { listState.animateScrollToItem((active - 2).coerceAtLeast(0)) }
    LazyColumn(Modifier.fillMaxSize(), state = listState, contentPadding = PaddingValues(vertical = 140.dp)) {
        itemsIndexed(lines) { i, line ->
            val on = i == active
            Text(
                line.text.ifBlank { "♪" },
                color = if (on) inkColor else dim,
                fontSize = if (on) 24.sp else 18.sp,
                fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp)
            )
        }
    }
}

/** Text without timing: scrolls with the finger. */
@Composable
private fun PlainLyrics(text: String) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 12.dp)) {
        Text(
            text,
            color = Color.White.copy(alpha = 0.92f),
            fontSize = 17.sp,
            lineHeight = 26.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun ManualLyricsDialog(onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var draft by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Вставить текст вручную")) },
        text = {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                minLines = 6,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(onClick = { if (draft.isNotBlank()) onSave(draft) }) { Text(tr("Сохранить"), color = accent) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("Отмена")) } }
    )
}

/** Switch between the track (cover and controls) and its lyrics. */
@Composable
private fun ModeSwitch(showLyrics: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(0.7f).glass(20).padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        listOf(tr("Трек") to false, tr("Текст") to true).forEach { (label, value) ->
            val on = showLyrics == value
            Box(
                Modifier.weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (on) accent.copy(alpha = 0.35f) else Color.Transparent)
                    .pressable { onChange(value) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(label, color = if (on) inkColor else dim, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            }
        }
    }
}

/** Source label: the text the user typed in is shown with a translated name. */
private fun sourceName(source: String): String = if (source == "manual") tr("Вручную") else source

/** Opens a web search for the lyrics. Only a link: the text itself is read on the website. */
private fun openLyricsSearch(context: Context, track: Track) {
    val query = URLEncoder.encode("${track.artist} ${track.title} lyrics", "UTF-8")
    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=$query")))
}
