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
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.interaction.collectIsDraggedAsState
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
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.draw.drawBehind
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.BackdropEffectScope
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

// Palette taken from the mockup.
/** The main colour of the app (highlights, sliders, icons), chosen in the settings. */
private val accent: Color
    @Composable get() = Color(LocalAppSettings.current.accent)

/** Secondary text: the font colour, a little faded. */
private val dim: Color
    @Composable get() = inkColor.copy(alpha = 0.62f)

private val LocalAppSettings = compositionLocalOf { AppSettings() }

/** The recorded screen content that the liquid glass samples (null when glass is not used). */
private val LocalGlassBackdrop = compositionLocalOf<Backdrop?> { null }

/** What the dock glass samples: the background and the screen content together. */
private val LocalDockBackdrop = compositionLocalOf<Backdrop?> { null }

/** Primary text colour, chosen in the settings (any colour). */
private val inkColor: Color
    @Composable get() = Color(LocalAppSettings.current.ink)

private val bgTop: Color
    @Composable get() = Color(LocalAppSettings.current.top)
private val bgBottom: Color
    @Composable get() = Color(LocalAppSettings.current.bottom)
private val bgMid: Color
    @Composable get() = lerp(bgTop, bgBottom, 0.5f)
private val bgDark: Color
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

/** Ready-made main colours. */
private val accentSwatches = listOf(
    0xFFFF375FL, 0xFF0A84FFL, 0xFF30D158L, 0xFFFF9F0AL, 0xFFBF5AF2L, 0xFF64D2FFL, 0xFFFF453AL
)

/** Single colours for the top and the bottom: exactly the ones the presets are made of. */
private val topSwatches = presets.map { it.first }
private val bottomSwatches = presets.map { it.second }

@Composable
private fun listCoverDp(): Dp = LocalAppSettings.current.listCover.dp

@Composable
private fun playerCoverFraction(): Float = LocalAppSettings.current.playerCover
private val dimmer: Color
    @Composable get() = inkColor.copy(alpha = 0.42f)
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

/** How far the rim of the glass bends. */
private const val GLASS_CURVE = 40f

private val panelColor = Color(0xFF1C1E2A)
private val paintedShine = Brush.verticalGradient(
    listOf(Color.White.copy(alpha = 0.05f), Color.Transparent, Color.White.copy(alpha = 0.025f))
)
private val paintedRim = Brush.linearGradient(
    0f to Color.White.copy(alpha = 0.42f), 0.4f to Color.White.copy(alpha = 0.08f),
    0.7f to Color.White.copy(alpha = 0.06f), 1f to Color.White.copy(alpha = 0.26f)
)

/**
 * The bending rim at full strength. It may reach exactly to the middle of a panel: any further,
 * and the two sides would cross and leave a seam there.
 */
private fun BackdropEffectScope.rimLens(strength: Float = 1f) {
    val side = size.minDimension
    lens(
        minOf((GLASS_CURVE * strength).dp.toPx(), side * 0.5f),
        minOf((GLASS_CURVE * 1.5f * strength).dp.toPx(), side)
    )
}

/**
 * A panel. Its style comes from the settings: solid, transparent, or glass.
 * There are many rows and cards, so their glass only bends: no blur and no live highlight, which
 * cost the phone the most. The bright rim is painted.
 */
@Composable
private fun Modifier.glass(radius: Int = 20): Modifier {
    val settings = LocalAppSettings.current
    val backdrop = LocalGlassBackdrop.current
    val shape = RoundedCornerShape((radius * 1.3f).dp)
    return when {
        settings.panelStyle == 0 ->
            this.clip(shape).background(panelColor).border(1.dp, Color.White.copy(alpha = 0.08f), shape)
        settings.panelStyle == 1 ->
            this.clip(shape).background(panelColor.copy(alpha = 0.58f)).border(1.dp, Color.White.copy(alpha = 0.16f), shape)
        backdrop != null -> this.drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                vibrancy()
                rimLens()
            },
            highlight = null,
            shadow = null,
            onDrawSurface = { drawRect(panelColor.copy(alpha = 0.18f)) }
        ).border(1.dp, paintedRim, shape)
        else -> this.clip(shape)
            // A photo behind the panels needs a denser tint, so the words stay readable.
            .background(panelColor.copy(alpha = if (settings.bgImage != null) 0.55f else 0.22f))
            .background(paintedShine)
            .border(1.dp, paintedRim, shape)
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
    // "As in the system" follows the phone, also when its language is changed while the app is open.
    val configuration = LocalConfiguration.current
    LaunchedEffect(configuration, vm.settings.language) { I18n.lang = resolveLanguage(vm.settings.language) }
    val rtl = I18n.lang == "ar" || I18n.lang == "ur"
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalAppSettings provides vm.settings,
        LocalDensity provides Density(density.density, density.fontScale * vm.settings.textScale),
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
            onBackground = inkColor, onSurface = inkColor, onSurfaceVariant = dim
        )
    ) {
        var route by rememberSaveable { mutableStateOf("library") }
        var showPlayer by rememberSaveable { mutableStateOf(false) }
        var dockPx by remember { mutableStateOf(0) }
        var picking by rememberSaveable { mutableStateOf<String?>(null) } // "ink", "accent", "top" or "bottom"
        var creatingPlaylist by rememberSaveable { mutableStateOf(false) }
        var starting by rememberSaveable { mutableStateOf(true) }
        var sizing by rememberSaveable { mutableStateOf<String?>(null) } // "list" or "player"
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

        // Declared after the navigation handler, so "back" closes the picker first.
        BackHandler(enabled = (picking != null || creatingPlaylist) && !showPlayer) { picking = null; creatingPlaylist = false }

        CompositionLocalProvider(LocalGlassBackdrop provides bgBackdrop, LocalDockBackdrop provides dockBackdrop) {
            Box(Modifier.fillMaxSize().clipToBounds()) {
                // Everything behind the glass is recorded here, so the glass can blur and bend it.
                Box(Modifier.fillMaxSize().layerBackdrop(bgBackdrop)) {
                    AmbientBackground()
                }
                Box(Modifier.fillMaxSize().layerBackdrop(contentBackdrop)) {
                    // The app lives in a phone-width column in the middle, so it does not stretch on tablets.
                    // widthIn must come before fillMaxSize, otherwise the limit is ignored.
                    Box(Modifier.align(Alignment.TopCenter).widthIn(max = MaxContentWidth).fillMaxSize()) {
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
                                    r == "settings/custom" -> CustomizationScreen(vm, onPickColor = { picking = it }, onResize = { sizing = it }) { route = "settings" }
                                    r == "settings/lang" -> LanguageScreen(vm) { route = "settings" }
                                    r == "settings/privacy" -> PrivacyScreen(vm) { route = "settings" }
                                    r == "settings/dev" -> DeveloperScreen(vm) { route = "settings" }
                                    r == "playlists" -> PlaylistsScreen(
                                        vm, onOpenSettings = { route = "settings" },
                                        onNew = { creatingPlaylist = true }
                                    ) { id ->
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
                // The panels stay in the narrow column; nothing is painted behind them.
                Column(
                    Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                        .navigationBarsPadding()
                        .onSizeChanged { dockPx = it.height }
                        .padding(top = 8.dp, bottom = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Column(Modifier.widthIn(max = MaxContentWidth).fillMaxWidth()) {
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

                // Outside the recorded layers, so its glass can sample the screen under it.
                picking?.let { target ->
                    val s = vm.settings
                    ColorPickerSheet(
                        current = when (target) { "top" -> s.top; "bottom" -> s.bottom; "accent" -> s.accent; else -> s.ink },
                        sample = target == "ink",
                        onPick = { c ->
                            val now = vm.settings
                            vm.updateSettings(
                                when (target) {
                                    "top" -> now.copy(top = c)
                                    "bottom" -> now.copy(bottom = c)
                                    "accent" -> now.copy(accent = c)
                                    else -> now.copy(ink = c)
                                }
                            )
                        },
                        onClose = { picking = null }
                    )
                }
                sizing?.let { target ->
                    val forPlayer = target == "player"
                    CoverSizeEditor(
                        forPlayer = forPlayer,
                        start = if (forPlayer) vm.settings.playerCover else vm.settings.listCover,
                        tracks = vm.library, ink = inkColor, faded = dim, accent = accent,
                        cover = { id, m -> AlbumArt(id, m, radius = 13, big = forPlayer) },
                        buttons = { cancel, done ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                ActionPill(tr("Отмена"), Icons.Filled.Close, Modifier.weight(1f), cancel)
                                SolidPill(tr("Готово"), Icons.Filled.Check, Modifier.weight(1f), done)
                            }
                        },
                        slider = { value, onChange ->
                            GlassSlider(LocalGlassBackdrop.current, vm.settings.panelStyle, value, onChange,
                                Modifier.fillMaxWidth(), live = true)
                        },
                        onCancel = { sizing = null },
                        onDone = { chosen ->
                            val now = vm.settings
                            vm.updateSettings(if (forPlayer) now.copy(playerCover = chosen) else now.copy(listCover = chosen))
                            sizing = null
                        }
                    )
                }
                if (creatingPlaylist) {
                    NewPlaylistSheet(
                        onDismiss = { creatingPlaylist = false },
                        onCreate = { name -> vm.createPlaylist(name); creatingPlaylist = false }
                    )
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

                if (starting) Splash(inkColor, accent) { starting = false }
            }
        }
    }
}

/** Background: the chosen gradient and an optional photo on top of it. */
@Composable
private fun AmbientBackground() {
    val settings = LocalAppSettings.current
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(bgTop, bgMid, bgBottom)))) {
        settings.bgImage?.let { BackgroundPhoto(it) }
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
private fun AlbumArt(seed: Long, modifier: Modifier = Modifier, radius: Int = 14, big: Boolean = false) {
    val context = LocalContext.current
    val cover by produceState<ImageBitmap?>(CoverStore.cached(seed, big) ?: CoverStore.cached(seed), seed) {
        value = CoverStore.cached(seed, big) ?: CoverStore.load(context, seed, big)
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
    val heights = (0..2).map { i ->
        transition.animateFloat(
            initialValue = 0.25f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(380 + i * 140), RepeatMode.Reverse),
            label = "bar$i"
        )
    }
    val color = accent
    Canvas(Modifier.padding(end = 6.dp).size(width = 13.dp, height = 14.dp).graphicsLayer { }) {
        val width = 3.dp.toPx()
        heights.forEachIndexed { i, height ->
            val bar = size.height * if (playing) height.value else 0.25f
            drawRoundRect(
                color, topLeft = Offset(i * (width + 2.dp.toPx()), size.height - bar),
                size = Size(width, bar), cornerRadius = CornerRadius(2.dp.toPx())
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
                            rimLens(0.7f)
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
                val labelColor by animateColorAsState(
                    targetValue = if (active) inkColor else dim,
                    animationSpec = tween(250), label = "tabLabel"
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
                    Text(label, color = labelColor, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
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
            var back by remember { mutableStateOf(0) }
            var forth by remember { mutableStateOf(0) }
            LiquidIconButton(onClick = { back++; vm.previous() }) {
                SkipGlyph(back, forward = false, color = inkColor,
                    modifier = Modifier.size(20.dp, 17.dp).semantics { contentDescription = tr("Назад") })
            }
            LiquidIconButton(onClick = vm::togglePlay) { PlayPauseIcon(vm.isPlaying, inkColor, 26) }
            LiquidIconButton(onClick = { forth++; vm.next() }) {
                SkipGlyph(forth, forward = true, color = inkColor,
                    modifier = Modifier.size(20.dp, 17.dp).semantics { contentDescription = tr("Далее") })
            }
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
            Text(track.title, color = if (active) accent else inkColor, fontWeight = FontWeight.SemiBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${track.artist} · ${formatTime(track.durationMs)}", color = dim, fontSize = 12.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (active && playing) EqualizerBars(true)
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
            Icon(Icons.Filled.KeyboardArrowUp, tr("Выше"), tint = if (position > 0) inkColor else dimmer)
        }
        IconButton(onClick = onDown, enabled = position < total - 1) {
            Icon(Icons.Filled.KeyboardArrowDown, tr("Ниже"),
                tint = if (position < total - 1) inkColor else dimmer)
        }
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
        Text(text, color = inkColor, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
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
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).glass(14),
                    shape = RoundedCornerShape(14.dp),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
                        cursorColor = accent, focusedTextColor = inkColor, unfocusedTextColor = inkColor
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

/** Play and shuffle on a playlist tile, so there is no need to open the list. */
@Composable
private fun TileButtons(onPlay: () -> Unit, onShuffle: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            Modifier.weight(1f).height(38.dp).clip(RoundedCornerShape(50)).background(accent.copy(alpha = 0.35f))
                .pressable(onPlay),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.PlayArrow, tr("Слушать"), tint = inkColor, modifier = Modifier.size(22.dp))
        }
        Box(
            Modifier.weight(1f).height(38.dp).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.12f))
                .pressable(onShuffle),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.Shuffle, tr("Перемешать"), tint = inkColor, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun PlaylistTile(p: Playlist, modifier: Modifier, onPlay: () -> Unit, onShuffle: () -> Unit, onClick: () -> Unit) {
    Column(modifier.glass(22).pressable(onClick).padding(10.dp)) {
        PlaylistCover(p.cover, p.id.hashCode().toLong(), p.name.take(1).uppercase(),
            Modifier.fillMaxWidth().aspectRatio(1f), radius = 15)
        Spacer(Modifier.height(9.dp))
        Text(p.name, color = inkColor, fontSize = 14.sp, fontWeight = FontWeight.Bold,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 2.dp))
        Text("${p.trackIds.size} ${tr("треков")}", color = dim, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 2.dp))
        TileButtons(onPlay, onShuffle)
    }
}

@Composable
private fun FavoritesTile(count: Int, modifier: Modifier, onPlay: () -> Unit, onShuffle: () -> Unit) {
    Column(modifier.glass(22).pressable(onPlay).padding(10.dp)) {
        PlaylistCover(null, 1L, "Л", Modifier.fillMaxWidth().aspectRatio(1f), radius = 15)
        Spacer(Modifier.height(9.dp))
        Text(tr("Любимые треки"), color = inkColor, fontSize = 14.sp, fontWeight = FontWeight.Bold,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 2.dp))
        Text("$count ${tr("треков")}", color = dim, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 2.dp))
        TileButtons(onPlay, onShuffle)
    }
}

@Composable
private fun PlaylistsScreen(vm: PlayerViewModel, onOpenSettings: () -> Unit, onNew: () -> Unit, onOpen: (String) -> Unit) {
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
                        Modifier.size(34.dp).glass(17).pressable(onNew),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Add, tr("Новый плейлист"), tint = inkColor, modifier = Modifier.size(18.dp))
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
                            FavoritesTile(
                                favs.size, Modifier.weight(1f),
                                onPlay = { vm.playAll(favs, shuffled = false) },
                                onShuffle = { vm.playAll(favs, shuffled = true) }
                            )
                        } else {
                            PlaylistTile(
                                p, Modifier.weight(1f),
                                onPlay = { vm.playAll(vm.playlistTracks(p.id), shuffled = false) },
                                onShuffle = { vm.playAll(vm.playlistTracks(p.id), shuffled = true) }
                            ) { onOpen(p.id) }
                        }
                    }
                    repeat(cols - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

/** The "new playlist" window in the app's own glass. */
@Composable
private fun NewPlaylistSheet(onDismiss: () -> Unit, onCreate: (String) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    val create = { if (name.isNotBlank()) onCreate(name.trim()) }
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f))
            .pointerInput(Unit) { detectTapGestures { onDismiss() } }
            .statusBarsPadding().navigationBarsPadding().imePadding().padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        LiquidPanel(Modifier.widthIn(max = 420.dp).fillMaxWidth().pointerInput(Unit) { detectTapGestures { } }, 26) {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                PlaylistCover(null, name.hashCode().toLong(), name.trim().take(1).uppercase().ifEmpty { "♪" },
                    Modifier.size(96.dp), radius = 20)
                Text(tr("Новый плейлист"), color = inkColor, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                GlassField(name, tr("Название")) { name = it }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ActionPill(tr("Отмена"), Icons.Filled.Close, Modifier.weight(1f), onDismiss)
                    SolidPill(tr("Создать"), Icons.Filled.Check, Modifier.weight(1f)) { create() }
                }
            }
        }
    }
}

/** A one-line text field that matches the panels. */
@Composable
private fun GlassField(value: String, hint: String, onChange: (String) -> Unit) {
    TextField(
        value = value,
        onValueChange = onChange,
        singleLine = true,
        placeholder = { Text(hint, color = dimmer, fontSize = 14.sp) },
        modifier = Modifier.fillMaxWidth().glass(14),
        shape = RoundedCornerShape(18.dp),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
            focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
            cursorColor = accent, focusedTextColor = inkColor, unfocusedTextColor = inkColor
        )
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
                    Icon(Icons.Filled.Delete, tr("Удалить"), tint = dim)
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
    val settings = LocalAppSettings.current
    val cover by produceState<ImageBitmap?>(CoverStore.cached(track.id, big = true), track.id) {
        value = CoverStore.cached(track.id, big = true) ?: CoverStore.load(context, track.id, big = true)
    }
    // Behind the player: the cover, strongly blurred. Tracks without a picture keep the plain colour.
    val soft by produceState<ImageBitmap?>(null, cover) {
        value = cover?.let { picture -> withContext(Dispatchers.Default) { blurred(picture) } }
    }
    val phone = LocalConfiguration.current.smallestScreenWidthDp < 600
    var root by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var titleTop by remember { mutableStateOf(0f) }
    val onTitlePlaced: (LayoutCoordinates) -> Unit = { title ->
        val base = root
        if (base != null && base.isAttached && title.isAttached) {
            titleTop = base.localPositionOf(title, Offset.Zero).y - dragY
        }
    }
    val playerBackdrop = rememberLayerBackdrop()
    Box(
        Modifier.fillMaxSize()
            .onGloballyPositioned { root = it }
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
    ) {
        // The player's own background, which its glass buttons bend.
        Box(Modifier.fillMaxSize().layerBackdrop(playerBackdrop).background(bgDark)) {
            Crossfade(targetState = soft, animationSpec = tween(500), label = "softCover") { picture ->
                if (picture != null) {
                    Image(bitmap = picture, contentDescription = null, modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop)
                    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.28f)))
                }
            }
            if (phone) {
                // On phones the bottom is darkened, up to the name of the song.
                Box(
                    Modifier.fillMaxSize().drawBehind {
                        if (titleTop <= 0f) return@drawBehind
                        val from = (titleTop - 90.dp.toPx()).coerceIn(0f, size.height)
                        drawRect(
                            Brush.verticalGradient(
                                0f to Color.Transparent, 0.4f to Color.Black.copy(alpha = 0.55f),
                                1f to Color.Black.copy(alpha = 0.88f), startY = from, endY = size.height
                            ),
                            topLeft = Offset(0f, from), size = Size(size.width, size.height - from)
                        )
                    }
                )
            }
        }
        CompositionLocalProvider(LocalGlassBackdrop provides playerBackdrop) {
        BoxWithConstraints(
            Modifier.fillMaxSize().graphicsLayer { translationY = dragY }.statusBarsPadding().navigationBarsPadding()
        ) {
            if (maxWidth > maxHeight) {
                // Landscape: cover (or lyrics) on the left, controls on the right.
                Row(Modifier.fillMaxSize().padding(horizontal = 32.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (showLyrics) {
                        LyricsPanel(vm, track, vm.positionMs, Modifier.weight(1f).fillMaxHeight(), vm::seekTo)
                    } else {
                        val stage = Modifier.fillMaxHeight(playerCoverFraction() * 0.92f).aspectRatio(1f)
                        if (settings.playerStyle == 1) VinylStage(track.id, vm.isPlaying, stage)
                        else CoverStage(track.id, vm.isPlaying, stage)
                    }
                    Spacer(Modifier.width(32.dp))
                    Column(Modifier.weight(1f).fillMaxHeight()) {
                        PlayerHandle { showMenu = true }
                        Spacer(Modifier.weight(1f))
                        PlayerControls(vm, track, liked, onTitlePlaced) { confirmDelete = true }
                        Spacer(Modifier.height(12.dp))
                        ModeSwitch(showLyrics) { showLyrics = it }
                        Spacer(Modifier.weight(1f))
                    }
                }
            } else {
                Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    PlayerHandle { showMenu = true }
                    if (showLyrics) {
                        LyricsPanel(vm, track, vm.positionMs, Modifier.fillMaxWidth().weight(1f), vm::seekTo)
                    } else {
                        Spacer(Modifier.weight(1f))
                        val stage = Modifier.fillMaxWidth(playerCoverFraction()).aspectRatio(1f)
                        if (settings.playerStyle == 1) VinylStage(track.id, vm.isPlaying, stage)
                        else CoverStage(track.id, vm.isPlaying, stage)
                        Spacer(Modifier.weight(1f))
                    }
                    PlayerControls(vm, track, liked, onTitlePlaced) { confirmDelete = true }
                    Spacer(Modifier.height(12.dp))
                    ModeSwitch(showLyrics) { showLyrics = it }
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
        if (showMenu) EqualizerSheet(vm) { showMenu = false }
        }
        if (confirmDelete) {
            BackHandler { confirmDelete = false }
            CompositionLocalProvider(LocalGlassBackdrop provides playerBackdrop, LocalDockBackdrop provides playerBackdrop) {
                DeleteTrackSheet(track, onDismiss = { confirmDelete = false }) { confirmDelete = false; deleteTrack() }
            }
        }
    }
}

/** Asks before a track is erased, in the same glass window as "new playlist". */
@Composable
private fun DeleteTrackSheet(track: Track, onDismiss: () -> Unit, onDelete: () -> Unit) {
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f))
            .pointerInput(Unit) { detectTapGestures { onDismiss() } }
            .statusBarsPadding().navigationBarsPadding().padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        LiquidPanel(Modifier.widthIn(max = 420.dp).fillMaxWidth().pointerInput(Unit) { detectTapGestures { } }, 26) {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                AlbumArt(track.id, Modifier.size(96.dp), radius = 20)
                Text(tr("Удалить трек с телефона?"), color = inkColor, fontSize = 20.sp,
                    fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                Text(track.title, color = dim, fontSize = 14.sp, textAlign = TextAlign.Center,
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ActionPill(tr("Отмена"), Icons.Filled.Close, Modifier.weight(1f), onDismiss)
                    SolidPill(tr("Удалить"), Icons.Filled.Delete, Modifier.weight(1f), onDelete)
                }
            }
        }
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
private fun PlayerControls(
    vm: PlayerViewModel, track: Track, liked: Boolean, onTitlePlaced: (LayoutCoordinates) -> Unit, onDelete: () -> Unit
) {
    val glassBackdrop = LocalGlassBackdrop.current
    val style = LocalAppSettings.current.panelStyle
    val repeatIcon = if (vm.repeatMode == Player.REPEAT_MODE_ONE) Icons.Filled.RepeatOne else Icons.Filled.Repeat
    val progress = if (vm.durationMs > 0) (vm.positionMs.toFloat() / vm.durationMs).coerceIn(0f, 1f) else 0f
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().onGloballyPositioned(onTitlePlaced), verticalAlignment = Alignment.CenterVertically) {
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
            GlassButton(glassBackdrop, style, { vm.toggleFavorite(track.id) }, Modifier.size(42.dp)) {
                Heart(liked)
            }
            Spacer(Modifier.width(10.dp))
            GlassButton(glassBackdrop, style, onDelete, Modifier.size(42.dp)) {
                Icon(Icons.Filled.Delete, tr("Удалить трек"), tint = inkColor, modifier = Modifier.size(20.dp))
            }
        }

        Spacer(Modifier.height(16.dp))

        GlassSlider(glassBackdrop, style, progress, { f -> vm.seekTo((f * vm.durationMs).toLong()) }, Modifier.fillMaxWidth())
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatTime(vm.positionMs), color = dim, fontSize = 12.sp)
            Text(formatTime(vm.durationMs), color = dim, fontSize = 12.sp)
        }

        VolumeBar(PlayerVolume.volume) { vm.setPlayerVolume(it) }

        Spacer(Modifier.height(10.dp))

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ModeButton(Icons.Filled.Shuffle, tr("Перемешать"), vm.shuffle, vm::toggleShuffle)
            var back by remember { mutableStateOf(0) }
            var forth by remember { mutableStateOf(0) }
            GlassButton(glassBackdrop, style, { back++; vm.previous() }, Modifier.size(60.dp)) {
                SkipGlyph(back, forward = false, color = inkColor,
                    modifier = Modifier.size(28.dp, 23.dp).semantics { contentDescription = tr("Назад") })
            }
            GlassButton(glassBackdrop, style, vm::togglePlay, Modifier.size(84.dp), tint = Color.White.copy(alpha = 0.14f)) {
                PlayPauseIcon(vm.isPlaying, inkColor, 46)
            }
            GlassButton(glassBackdrop, style, { forth++; vm.next() }, Modifier.size(60.dp)) {
                SkipGlyph(forth, forward = true, color = inkColor,
                    modifier = Modifier.size(28.dp, 23.dp).semantics { contentDescription = tr("Далее") })
            }
            ModeButton(repeatIcon, tr("Повтор"), vm.repeatMode != Player.REPEAT_MODE_OFF, vm::cycleRepeat)
        }
    }
}

/** Shuffle and repeat: the glass takes the accent colour while the mode is on, and the icon hops. */
@Composable
private fun ModeButton(icon: ImageVector, description: String, on: Boolean, onClick: () -> Unit) {
    val tint by animateColorAsState(if (on) accent.copy(alpha = 0.45f) else Color.Transparent, tween(250), label = "modeTint")
    val iconTint by animateColorAsState(if (on) inkColor else dim, tween(250), label = "modeIcon")
    val hop = remember { Animatable(1f) }
    LaunchedEffect(on, icon) {
        hop.snapTo(0.6f)
        hop.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessMediumLow))
    }
    GlassButton(LocalGlassBackdrop.current, LocalAppSettings.current.panelStyle, onClick, Modifier.size(48.dp), tint) {
        Icon(icon, description, tint = iconTint,
            modifier = Modifier.size(21.dp).graphicsLayer { scaleX = hop.value; scaleY = hop.value })
    }
}

@Composable
private fun PlayPauseIcon(playing: Boolean, color: Color, size: Int) {
    AnimatedContent(
        targetState = playing, label = "playPause",
        transitionSpec = {
            (fadeIn(tween(180)) + scaleIn(spring(dampingRatio = Spring.DampingRatioLowBouncy), initialScale = 0.4f)) togetherWith
                (fadeOut(tween(120)) + scaleOut(targetScale = 0.4f))
        }
    ) { now ->
        Icon(if (now) Icons.Filled.Pause else Icons.Filled.PlayArrow, tr("Пауза/Играть"),
            tint = color, modifier = Modifier.size(size.dp))
    }
}

/** The player's own volume: 100% is the phone's volume, lower values make only this player quieter. */
@Composable
private fun VolumeBar(value: Float, onChange: (Float) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Icon(
            if (value <= 0f) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp,
            tr("Громкость плеера"), tint = Color.White, modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(10.dp))
        GlassSlider(
            LocalGlassBackdrop.current, LocalAppSettings.current.panelStyle,
            value.coerceIn(0f, 1f), onChange, Modifier.weight(1f), live = true
        )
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
        GlassButton(
            LocalGlassBackdrop.current, LocalAppSettings.current.panelStyle, onEqualizer,
            Modifier.align(Alignment.CenterEnd).size(40.dp)
        ) {
            Icon(Icons.Filled.Settings, tr("Меню плеера"), tint = Color.White, modifier = Modifier.size(20.dp))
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
                IconButton(onClick = onClose) { Icon(Icons.Filled.Close, tr("Свернуть"), tint = inkColor) }
            }
            val settings = LocalAppSettings.current
            SegmentRow(tr("Вид плеера"), listOf(tr("Обычный"), tr("Диск")), settings.playerStyle.coerceIn(0, 1)) { i ->
                vm.updateSettings(settings.copy(playerStyle = i))
            }
            if (bands.isEmpty()) {
                Text(tr("Эквалайзер недоступен на этом телефоне"), color = dim, fontSize = 14.sp)
            } else {
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AudioTuner.presets.forEachIndexed { i, name ->
                        Box(Modifier.glass(14).pressable { AudioTuner.usePreset(i) }.padding(horizontal = 12.dp, vertical = 8.dp)) {
                            Text(name, color = inkColor, fontSize = 13.sp)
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

/** Big cover; it shrinks a little while paused. */
@Composable
private fun CoverStage(trackId: Long, playing: Boolean, modifier: Modifier) {
    val coverScale by animateFloatAsState(
        targetValue = if (playing) 1f else 0.84f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy),
        label = "coverScale"
    )
    Box(modifier, contentAlignment = Alignment.Center) {
        AnimatedContent(
            targetState = trackId, label = "bigArt",
            transitionSpec = {
                (fadeIn(tween(300)) + scaleIn(spring(dampingRatio = Spring.DampingRatioLowBouncy), initialScale = 0.85f)) togetherWith
                    fadeOut(tween(200))
            },
            modifier = Modifier.fillMaxSize(0.8f).graphicsLayer { scaleX = coverScale; scaleY = coverScale }
        ) { id ->
            AlbumArt(id, Modifier.fillMaxSize(), radius = 28, big = true)
        }
    }
}

/** A vinyl record with the cover as its label. It turns while the track plays and stops where it is. */
@Composable
private fun VinylStage(trackId: Long, playing: Boolean, modifier: Modifier) {
    var angle by remember { mutableStateOf(0f) }
    LaunchedEffect(playing) {
        if (playing) {
            var last = withFrameNanos { it }
            while (true) {
                val now = withFrameNanos { it }
                angle = (angle + (now - last) / 1_000_000_000f * 45f) % 360f
                last = now
            }
        }
    }
    Box(modifier, contentAlignment = Alignment.Center) {
        Box(Modifier.fillMaxSize(0.94f).graphicsLayer { rotationZ = angle }, contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val r = size.minDimension / 2f
                drawCircle(Color(0xFF0E0E10), r)
                for (i in 0 until 14) {
                    drawCircle(Color.White.copy(alpha = 0.07f), r * (0.56f + i * 0.03f), style = Stroke(1.dp.toPx()))
                }
                // Two short arcs of light make the rotation visible.
                val inset = Offset(center.x - r * 0.8f, center.y - r * 0.8f)
                val arc = Size(r * 1.6f, r * 1.6f)
                listOf(20f, 200f).forEach { start ->
                    drawArc(Color.White.copy(alpha = 0.12f), start, 35f, false, inset, arc, style = Stroke(r * 0.28f))
                }
            }
            AlbumArt(trackId, Modifier.fillMaxSize(0.52f).clip(CircleShape), radius = 200, big = true)
            Box(Modifier.size(14.dp).clip(CircleShape).background(Color(0xFF0E0E10)))
        }
    }
}

@Composable
private fun IconCircle(icon: ImageVector, description: String, onClick: () -> Unit) {
    Box(
        Modifier.size(38.dp).glass(19).background(accent.copy(alpha = 0.14f), CircleShape).pressable(onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, description, tint = inkColor, modifier = Modifier.size(20.dp))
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
private fun SwatchRow(title: String, colors: List<Long>, current: Long, onCustom: () -> Unit, onPick: (Long) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, color = dim, fontSize = 12.sp)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            colors.forEach { c ->
                Box(
                    Modifier.size(32.dp).clip(CircleShape).background(Color(c))
                        .border(2.dp, if (c == current) accent else Color.White.copy(alpha = 0.2f), CircleShape)
                        .pressable { onPick(c) }
                )
            }
            // Any other colour, from the wheel.
            val custom = current !in colors
            Box(
                Modifier.size(32.dp).clip(CircleShape).background(if (custom) Color(current) else Color.Transparent)
                    .border(2.dp, if (custom) accent else Color.White.copy(alpha = 0.5f), CircleShape)
                    .pressable(onCustom),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Palette, tr("Свой цвет"), tint = Color.White, modifier = Modifier.size(18.dp))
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
                    Text(label, color = if (on) inkColor else dim, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center)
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
    val developer = LocalAppSettings.current.devMode
    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(bottom = bottomInset + 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { SubPageHeader(tr("Настройки"), onBack) }
        item { MenuRow(Icons.Filled.Palette, tr("Кастомизация"), tr("Фон, размер, стекло")) { onOpen("custom") } }
        item { MenuRow(Icons.Filled.Language, tr("Язык"), tr("Выбери язык интерфейса")) { onOpen("lang") } }
        item { MenuRow(Icons.Filled.Lock, tr("Конфиденциальность и автор"), tr("Данные и автор")) { onOpen("privacy") } }
        if (developer) {
            item { MenuRow(Icons.Filled.Code, tr("Для разработчика"), tr("Свои API для текстов")) { onOpen("dev") } }
        }
    }
}

@Composable
private fun CustomizationScreen(
    vm: PlayerViewModel, onPickColor: (String) -> Unit, onResize: (String) -> Unit, onBack: () -> Unit
) {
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
        item { SwatchRow(tr("Верхний цвет"), topSwatches, settings.top, { onPickColor("top") }) { c -> vm.updateSettings(settings.copy(top = c)) } }
        item { SwatchRow(tr("Нижний цвет"), bottomSwatches, settings.bottom, { onPickColor("bottom") }) { c -> vm.updateSettings(settings.copy(bottom = c)) } }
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
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SegmentRow(tr("Стиль панелей"), listOf(tr("Сплошные"), tr("Прозрачность"), tr("Стекло")), settings.panelStyle) { i ->
                    vm.updateSettings(settings.copy(panelStyle = i))
                }
            }
        }
        item {
            val selected = when (settings.ink) {
                0xFFFFFFFFL -> 0
                0xFFFF375FL -> 1
                else -> 2
            }
            SegmentRow(tr("Цвет шрифта"), listOf(tr("Белый"), tr("Розовый"), tr("Свой цвет")), selected) { i ->
                when (i) {
                    0 -> vm.updateSettings(settings.copy(ink = 0xFFFFFFFFL))
                    1 -> vm.updateSettings(settings.copy(ink = 0xFFFF375FL))
                    else -> onPickColor("ink")
                }
            }
        }
        item {
            SwatchRow(tr("Основной цвет"), accentSwatches, settings.accent, { onPickColor("accent") }) { c ->
                vm.updateSettings(settings.copy(accent = c))
            }
        }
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
        item { TextSizeRow(settings.textScale) { v -> vm.updateSettings(settings.copy(textScale = v)) } }
        item {
            ResizeRow(tr("Обложки треков в списках"), "${settings.listCover.roundToInt()} dp") { onResize("list") }
        }
        item {
            SegmentRow(tr("Вид плеера"), listOf(tr("Обычный"), tr("Диск")), settings.playerStyle.coerceIn(0, 1)) { i ->
                vm.updateSettings(settings.copy(playerStyle = i))
            }
        }
        item {
            ResizeRow(tr("Обложка в плеере"), "${(settings.playerCover * 100).roundToInt()}%") { onResize("player") }
        }
        item {
            ActionPill(tr("Сбросить всё"), Icons.Filled.Refresh, Modifier.fillMaxWidth().padding(horizontal = 18.dp)) {
                // Reset the look, but keep the chosen language and the developer's services.
                vm.updateSettings(AppSettings(
                    language = settings.language, customApis = settings.customApis, devMode = settings.devMode
                ))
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
        item {
            val phone = LANGUAGES.first { it.first == systemLanguage() }.second
            LangRow(tr("Как в системе") + " · " + phone, selected = settings.language == SYSTEM_LANGUAGE) {
                vm.updateSettings(settings.copy(language = SYSTEM_LANGUAGE))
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
    val settings = LocalAppSettings.current
    val context = LocalContext.current
    var taps by remember { mutableStateOf(0) }
    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(bottom = bottomInset + 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { SubPageHeader(tr("Конфиденциальность"), onBack) }
        item {
            Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp).glass(18).padding(16.dp)) {
                Text(tr("Музыка, плейлисты и настройки хранятся только на этом телефоне. Для поиска текстов название и исполнитель отправляются в LRCLIB, NetEase, Kugou, lyrics.ovh, iTunes и в добавленные вами API. Если по названию текст не найден, в Shazam отправляется звуковой отпечаток фрагмента трека, но не сам звук."),
                    color = inkColor, fontSize = 15.sp)
            }
        }
        item {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 18.dp).glass(18).pressable {
                    // Five taps on the author open the developer menu.
                    taps++
                    if (taps >= 5 && !settings.devMode) {
                        vm.updateSettings(settings.copy(devMode = true))
                        toast(context, tr("Меню разработчика открыто: смотри в настройках"))
                    }
                }.padding(16.dp)
            ) {
                Text(tr("Автор"), color = dim, fontSize = 12.sp)
                Text("dimonchuk", color = inkColor, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        }
        item {
            Text(tr("Версия") + " 2.0", color = dimmer, fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 20.dp))
        }
    }
}

/** Hidden page: the user's own lyrics services and a log of what the search did. */
@Composable
private fun DeveloperScreen(vm: PlayerViewModel, onBack: () -> Unit) {
    val settings = LocalAppSettings.current
    val bottomInset = LocalBottomInset.current
    val apis = remember(settings.customApis) { parseCustomApis(settings.customApis) }
    var name by rememberSaveable { mutableStateOf("") }
    var url by rememberSaveable { mutableStateOf("") }
    var header by rememberSaveable { mutableStateOf("") }
    var result by remember { mutableStateOf("") }
    var log by remember { mutableStateOf(LyricsLog.text()) }
    val scope = rememberCoroutineScope()
    fun save(list: List<CustomApi>) = vm.updateSettings(settings.copy(customApis = customApisJson(list)))
    fun test(api: CustomApi) {
        val track = vm.currentTrack
        val query = if (track != null) guessQuery(track) else LyricsQuery("Queen", "Bohemian Rhapsody")
        val seconds = (track?.durationMs ?: 354_000L) / 1000
        result = "..."
        scope.launch {
            val found = withContext(Dispatchers.IO) { customLyrics(api, query, seconds) }
            val head = "${query.artist} - ${query.title}: "
            result = head + when {
                found == null -> tr("Ничего не найдено")
                found.lines.isNotEmpty() -> found.lines.take(3).joinToString(" / ") { it.text }
                else -> found.plain.take(150)
            }
        }
    }
    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding().imePadding(),
        contentPadding = PaddingValues(bottom = bottomInset + 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { SubPageHeader(tr("Для разработчика"), onBack) }
        item {
            Text(tr("В адресе пиши {artist}, {title}, {duration}. Ответ: LRC, простой текст или JSON."),
                color = dim, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 20.dp))
        }
        itemsIndexed(apis) { i, api ->
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 18.dp).glass(16).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(api.name.ifBlank { "API" }, color = inkColor, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(api.url, color = dim, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ActionPill(tr("Проверить"), Icons.Filled.PlayArrow, Modifier.weight(1f)) { test(api) }
                    ActionPill(tr("Удалить"), Icons.Filled.Delete, Modifier.weight(1f)) {
                        save(apis.filterIndexed { n, _ -> n != i })
                    }
                }
            }
        }
        item {
            Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassField(name, tr("Название")) { name = it }
                GlassField(url, "https://example.com/lyrics?a={artist}&t={title}") { url = it }
                GlassField(header, tr("Заголовок (необязательно), например Authorization: Bearer ...")) { header = it }
                SolidPill(tr("Добавить API"), Icons.Filled.Add, Modifier.fillMaxWidth()) {
                    if (url.trim().startsWith("https://")) {
                        save(apis + CustomApi(name.trim(), url.trim(), header.trim()))
                        name = ""
                        url = ""
                        header = ""
                        result = ""
                    } else {
                        result = tr("Адрес должен начинаться с https://")
                    }
                }
                if (result.isNotEmpty()) Text(result, color = inkColor, fontSize = 13.sp)
                ActionPill(tr("Обновить журнал поиска"), Icons.Filled.Refresh, Modifier.fillMaxWidth()) { log = LyricsLog.text() }
                if (log.isNotEmpty()) Text(log, color = dim, fontSize = 11.sp)
                ActionPill(tr("Скрыть это меню"), Icons.Filled.Close, Modifier.fillMaxWidth()) {
                    vm.updateSettings(settings.copy(devMode = false))
                    onBack()
                }
            }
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
                    rimLens()
                },
                shadow = null,
                onDrawSurface = { drawRect(panelColor.copy(alpha = 0.18f)) }
            ),
            content = content
        )
    } else {
        Box(
            modifier.clip(shape)
                .background(if (settings.panelStyle == 0) panelColor else panelColor.copy(alpha = 0.58f))
                .border(1.dp, Color.White.copy(alpha = 0.16f), shape),
            content = content
        )
    }
}

/** Text size, 80% to 140%, applied while the thumb moves. */
@Composable
private fun TextSizeRow(value: Float, onChange: (Float) -> Unit) {
    val density = LocalDensity.current.density
    val phoneScale = LocalConfiguration.current.fontScale
    // The slider keeps its own, unchanging text scale: a change of it would drop the finger mid-drag.
    val steady = remember(density, phoneScale) { Density(density, phoneScale) }
    Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp).glass(16).padding(horizontal = 14.dp, vertical = 8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(tr("Размер текста"), color = inkColor, fontSize = 15.sp)
            Text("${(value * 100).roundToInt()}%", color = dim, fontSize = 14.sp)
        }
        CompositionLocalProvider(LocalDensity provides steady) {
            GlassSlider(
                LocalGlassBackdrop.current, LocalAppSettings.current.panelStyle,
                ((value - 0.8f) / 0.6f).coerceIn(0f, 1f),
                { f ->
                    val next = (80 + f * 60).roundToInt() / 100f
                    if (next != value) onChange(next)
                },
                Modifier.fillMaxWidth(), live = true
            )
        }
    }
}

/** A setting that is chosen in its own window with a live example. */
@Composable
private fun ResizeRow(title: String, value: String, onOpen: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 18.dp).glass(16).pressable(onOpen)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = inkColor, fontSize = 15.sp)
            Text(value, color = dim, fontSize = 12.sp)
        }
        Text(tr("Настроить"), color = accent, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

/**
 * A glass window with an RGB colour wheel and a brightness slider. The colour is applied at once.
 * Its own labels stay white, so the window is readable even after a very dark colour is picked.
 */
@Composable
private fun ColorPickerSheet(current: Long, sample: Boolean, onPick: (Long) -> Unit, onClose: () -> Unit) {
    // Kept as hue / saturation / brightness, so the hue survives when the colour goes to black or white.
    val start = remember { FloatArray(3).also { android.graphics.Color.colorToHSV(current.toInt(), it) } }
    var hue by remember { mutableStateOf(start[0]) }
    var saturation by remember { mutableStateOf(start[1]) }
    var brightness by remember { mutableStateOf(start[2]) }
    val apply = {
        onPick(android.graphics.Color.HSVToColor(floatArrayOf(hue, saturation, brightness)).toLong() and 0xFFFFFFFFL)
    }
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f))
            .pointerInput(Unit) { detectTapGestures { onClose() } }
            .statusBarsPadding().navigationBarsPadding().padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        LiquidPanel(Modifier.widthIn(max = 360.dp).fillMaxWidth().pointerInput(Unit) { detectTapGestures { } }, 26) {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(tr("Выбор цвета"), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                ColorWheel(hue, saturation, brightness) { h, s -> hue = h; saturation = s; apply() }
                Column(Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(tr("Яркость"), color = Color.White, fontSize = 14.sp)
                        Text("${(brightness * 100).roundToInt()}%", color = Color.White.copy(alpha = 0.62f), fontSize = 14.sp)
                    }
                    Slider(
                        value = brightness,
                        onValueChange = { brightness = it; apply() },
                        valueRange = 0f..1f,
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White, activeTrackColor = accent,
                            inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                        )
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(32.dp).clip(CircleShape).background(Color(current))
                            .border(2.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text("#%06X".format(current and 0xFFFFFFL), color = Color.White, fontSize = 14.sp)
                }
                if (sample) Text(tr("Пример текста"), color = Color(current), fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                SolidPill(tr("Готово"), Icons.Filled.Check, Modifier.fillMaxWidth(), onClose)
            }
        }
    }
}

/** The round palette: the angle is the hue, the distance from the middle is the saturation. */
@Composable
private fun ColorWheel(hue: Float, saturation: Float, brightness: Float, onChange: (Float, Float) -> Unit) {
    val latestChange by rememberUpdatedState(onChange)
    val hues = remember {
        listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red)
    }
    Canvas(
        Modifier.size(220.dp).pointerInput(Unit) {
            fun pick(p: Offset) {
                val dx = p.x - size.width / 2f
                val dy = p.y - size.height / 2f
                val degrees = Math.toDegrees(atan2(dy, dx).toDouble()).toFloat()
                latestChange((degrees + 360f) % 360f, (hypot(dx, dy) / (size.width / 2f)).coerceIn(0f, 1f))
            }
            awaitEachGesture {
                val down = awaitFirstDown()
                down.consume()
                pick(down.position)
                // Every move is consumed, so the window does not scroll while the colour is dragged.
                do {
                    val event = awaitPointerEvent()
                    event.changes.forEach { pick(it.position); it.consume() }
                } while (event.changes.any { it.pressed })
            }
        }
    ) {
        val radius = size.minDimension / 2f
        drawCircle(Brush.sweepGradient(hues, center), radius)
        drawCircle(Brush.radialGradient(listOf(Color.White, Color.Transparent), center, radius), radius)
        drawCircle(Color.Black.copy(alpha = (1f - brightness) * 0.75f), radius)
        val angle = Math.toRadians(hue.toDouble())
        val mark = center + Offset(cos(angle).toFloat(), sin(angle).toFloat()) * (saturation * radius)
        drawCircle(Color.Black.copy(alpha = 0.5f), 12.dp.toPx(), mark)
        drawCircle(Color.White, 10.dp.toPx(), mark)
        drawCircle(Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, saturation, brightness))), 7.dp.toPx(), mark)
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
            if (active && playing) {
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
            Text(track.title, color = if (active) accent else inkColor, fontSize = 12.sp,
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

/** The lyrics view: found in the background; if nothing is found, the user can type them in or search the web. */
@Composable
private fun LyricsPanel(vm: PlayerViewModel, track: Track, positionMs: Long, modifier: Modifier, onSeek: (Long) -> Unit) {
    val context = LocalContext.current
    var typing by remember(track.id) { mutableStateOf(false) }
    var searching by remember(track.id) { mutableStateOf(false) }
    var query by remember(track.id) { mutableStateOf<LyricsQuery?>(null) }
    // Usually the text is already here: it is fetched as soon as a track starts.
    LaunchedEffect(track.id) { vm.loadLyrics(track) }
    val lyrics = vm.lyrics[track.id]
    val listening = vm.listeningTo == track.id
    val loading = track.id in vm.lyricsBusy
    val listen = {
        searching = false
        vm.listenToTrack(track)
    }
    val current = lyrics
    Box(modifier, contentAlignment = Alignment.Center) {
        when {
            searching -> {
                val guess = remember(track.id) { query ?: guessQuery(track) }
                var artist by remember(track.id) { mutableStateOf(guess.artist) }
                var title by remember(track.id) { mutableStateOf(guess.title) }
                Column(
                    Modifier.fillMaxWidth(0.9f).verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GlassField(title, tr("Название")) { title = it }
                    GlassField(artist, tr("Исполнитель")) { artist = it }
                    SolidPill(tr("Найти"), Icons.Filled.Search, Modifier.fillMaxWidth()) {
                        val typed = LyricsQuery(artist.trim(), title.trim())
                        query = typed
                        vm.loadLyrics(track, typed)
                        searching = false
                    }
                    ActionPill(tr("Распознать на слух"), Icons.Filled.Mic, Modifier.fillMaxWidth()) { listen() }
                    ActionPill(tr("Отмена"), Icons.Filled.Close, Modifier.fillMaxWidth()) { searching = false }
                }
            }
            listening && current == null -> Text(tr("Слушаю трек..."), color = dim, fontSize = 14.sp)
            loading -> Text(tr("Загрузка текста..."), color = dim, fontSize = 14.sp)
            current == null -> Column(
                Modifier.fillMaxWidth(0.9f).verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(tr("Текст недоступен"), color = dim, fontSize = 16.sp)
                ActionPill(tr("Найти по названию"), Icons.Filled.Search, Modifier.fillMaxWidth()) { searching = true }
                ActionPill(tr("Распознать на слух"), Icons.Filled.Mic, Modifier.fillMaxWidth()) { listen() }
                ActionPill(tr("Вставить текст вручную"), Icons.Filled.Edit, Modifier.fillMaxWidth()) { typing = true }
                ActionPill(tr("Искать текст в интернете"), Icons.Filled.Search, Modifier.fillMaxWidth()) {
                    openLyricsSearch(context, track)
                }
            }
            current.lines.isNotEmpty() -> SyncedLyrics(current.lines, positionMs, onSeek)
            else -> PlainLyrics(current.plain)
        }
        if (current != null && !searching) {
            Text(
                "${tr("Источник")}: ${sourceName(current.source)} · ${tr("Найти другой")}",
                color = dim, fontSize = 12.sp,
                modifier = Modifier.align(Alignment.BottomCenter).pressable { searching = true }.padding(8.dp)
            )
        }
    }
    if (typing) {
        ManualLyricsDialog(
            onDismiss = { typing = false },
            onSave = { text ->
                vm.saveLyricsByHand(track, text)
                typing = false
            }
        )
    }
}

/**
 * Timed lyrics: the line that is playing is highlighted and kept in the middle. A tap on a line moves
 * the track there. While the user scrolls, the list does not jump back for a few seconds.
 */
@Composable
private fun SyncedLyrics(lines: List<LyricLine>, positionMs: Long, onSeek: (Long) -> Unit) {
    val active = lines.indexOfLast { it.timeMs <= positionMs }
    val listState = rememberLazyListState()
    val dragged by listState.interactionSource.collectIsDraggedAsState()
    var browsing by remember { mutableStateOf(false) }
    LaunchedEffect(dragged) {
        if (dragged) {
            browsing = true
        } else if (browsing) {
            delay(3000)
            browsing = false
        }
    }
    LaunchedEffect(active, browsing, lines) {
        if (!browsing) listState.animateScrollToItem(active.coerceAtLeast(0))
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(), state = listState,
            contentPadding = PaddingValues(top = maxHeight * 0.4f, bottom = maxHeight * 0.55f)
        ) {
            itemsIndexed(lines) { i, line ->
                val on = i == active
                val scale by animateFloatAsState(
                    targetValue = if (on) 1.18f else 1f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
                    label = "lineScale"
                )
                // The further from the singing line, the paler.
                val fade by animateFloatAsState(
                    targetValue = when {
                        on -> 1f
                        browsing -> 0.7f
                        else -> (0.66f - kotlin.math.abs(i - active) * 0.09f).coerceAtLeast(0.28f)
                    },
                    animationSpec = tween(350), label = "lineFade"
                )
                Text(
                    line.text.ifBlank { "♪" },
                    color = inkColor,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                        .graphicsLayer { scaleX = scale; scaleY = scale; alpha = fade }
                        .pressable {
                            browsing = false
                            onSeek(line.timeMs)
                        }
                        // Room for the line to grow without touching the edges.
                        .padding(horizontal = 32.dp, vertical = 10.dp)
                )
            }
        }
    }
}

/** Text without timing: scrolls with the finger. */
@Composable
private fun PlainLyrics(text: String) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 12.dp)) {
        Text(
            text,
            color = inkColor.copy(alpha = 0.92f),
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
    GlassSegmented(
        LocalGlassBackdrop.current, LocalAppSettings.current.panelStyle,
        listOf(tr("Трек"), tr("Текст")), if (showLyrics) 1 else 0,
        accent = accent, ink = inkColor, faded = dim, modifier = Modifier.fillMaxWidth(0.7f)
    ) { onChange(it == 1) }
}

/** Source label: the text the user typed in is shown with a translated name. */
private fun sourceName(source: String): String = when (source) {
    "manual" -> tr("Вручную")
    "whisper" -> tr("На слух")
    else -> source
}

/** Opens a web search for the lyrics. Only a link: the text itself is read on the website. */
private fun openLyricsSearch(context: Context, track: Track) {
    val query = URLEncoder.encode("${track.artist} ${track.title} lyrics", "UTF-8")
    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=$query")))
}
