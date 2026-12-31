package com.example.offlineplayer

import android.app.Application
import android.content.ComponentName
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import kotlin.random.Random

data class Playlist(
    val id: String,
    val name: String,
    val icon: Int,
    val trackIds: List<Long>,
    val cover: String? = null
)

/** The user's look and language settings. Colours are ARGB values. */
data class AppSettings(
    val top: Long = 0xFF1D1F30L,
    val bottom: Long = 0xFF0B0C12L,
    val bgImage: String? = null,
    val listCover: Float = 50f, // dp
    val playerCover: Float = 0.9f, // part of the width
    val panelStyle: Int = 2,
    val gridMode: Boolean = false,
    val gridColumns: Int = 3,
    val ink: Long = 0xFFFFFFFFL,
    val textScale: Float = 1f,
    val playerStyle: Int = 0,
    val accent: Long = 0xFFFF375FL,
    val customApis: String = "",
    val devMode: Boolean = false,
    val language: String = SYSTEM_LANGUAGE
)

class PlayerViewModel(app: Application) : AndroidViewModel(app) {

    private val prefs = app.getSharedPreferences("player", 0)
    private var controller: MediaController? = null

    var library by mutableStateOf<List<Track>>(emptyList()); private set
    var queue by mutableStateOf<List<Track>>(emptyList()); private set
    var currentId by mutableStateOf<String?>(null); private set
    var isPlaying by mutableStateOf(false); private set
    var positionMs by mutableStateOf(0L); private set
    var durationMs by mutableStateOf(0L); private set
    var shuffle by mutableStateOf(false); private set
    var repeatMode by mutableStateOf(Player.REPEAT_MODE_OFF); private set
    var favorites by mutableStateOf(prefs.getStringSet("fav", emptySet())?.toSet() ?: emptySet()); private set
    var playlists by mutableStateOf(loadPlaylists()); private set
    /** Goes up every time a track starts, so the full player opens by itself. */
    var playRequest by mutableStateOf(0); private set
    var settings by mutableStateOf(loadSettings()); private set

    /** Texts found so far, by track. Filled in the background as tracks start playing. */
    val lyrics = mutableStateMapOf<Long, Lyrics>()
    var lyricsBusy by mutableStateOf(emptySet<Long>()); private set
    var listeningTo by mutableStateOf<Long?>(null); private set
    private val lyricsJobs = HashMap<Long, Job>()
    private val heardBefore = HashSet<Long>()
    private val oneEar = Mutex()
    private var prefetch: Job? = null

    val currentTrack: Track?
        get() = currentId?.let { id ->
            queue.firstOrNull { it.id.toString() == id } ?: library.firstOrNull { it.id.toString() == id }
        }

    init {
        connect()
        PlayerVolume.load(prefs.getFloat("volume", 1f))
        reload()
        viewModelScope.launch {
            while (isActive) {
                controller?.let {
                    positionMs = it.currentPosition.coerceAtLeast(0L)
                    durationMs = it.duration.coerceAtLeast(0L)
                }
                delay(if (isPlaying) 250L else 500L)
            }
        }
    }

    private fun connect() {
        val app = getApplication<Application>()
        val token = SessionToken(app, ComponentName(app, PlaybackService::class.java))
        val future = MediaController.Builder(app, token).buildAsync()
        future.addListener({
            val c = future.get()
            controller = c
            // Playlists loop by default: after the last track, start again from the first.
            if (c.repeatMode == Player.REPEAT_MODE_OFF) c.repeatMode = Player.REPEAT_MODE_ALL
            isPlaying = c.isPlaying
            shuffle = c.shuffleModeEnabled
            repeatMode = c.repeatMode
            currentId = c.currentMediaItem?.mediaId
            prefetchLyrics()
            c.addListener(object : Player.Listener {
                override fun onIsPlayingChanged(playing: Boolean) {
                    isPlaying = playing
                }

                override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                    currentId = mediaItem?.mediaId
                    prefetchLyrics()
                    // When a track ends and the next one starts on its own, keep it playing.
                    if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) c.play()
                }

                override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                    shuffle = shuffleModeEnabled
                }

                override fun onRepeatModeChanged(repeatMode: Int) {
                    this@PlayerViewModel.repeatMode = repeatMode
                }
            })
        }, ContextCompat.getMainExecutor(app))
    }

    fun reload() {
        viewModelScope.launch {
            library = withContext(Dispatchers.IO) { loadTracks(getApplication()) }
            CoverStore.register(library)
            prefetchLyrics()
        }
    }

    fun play(list: List<Track>, startIndex: Int) {
        val c = controller ?: return
        if (list.isEmpty()) return
        playRequest++
        queue = list
        if (c.repeatMode == Player.REPEAT_MODE_OFF) c.repeatMode = Player.REPEAT_MODE_ALL
        c.setMediaItems(list.map { it.toMediaItem() }, startIndex, 0L)
        c.prepare()
        c.play()
    }

    fun playAll(list: List<Track>, shuffled: Boolean) {
        val c = controller ?: return
        if (list.isEmpty()) return
        c.shuffleModeEnabled = shuffled
        play(list, if (shuffled) Random.nextInt(list.size) else 0)
    }

    fun togglePlay() {
        controller?.let { if (it.isPlaying) it.pause() else it.play() }
    }

    fun next() {
        val c = controller ?: return
        // Next track; from the last one it starts again from the first.
        if (c.hasNextMediaItem()) c.seekToNextMediaItem() else if (c.mediaItemCount > 0) c.seekTo(0, 0L)
    }

    fun previous() {
        controller?.seekToPrevious()
    }

    fun seekTo(ms: Long) {
        controller?.seekTo(ms)
        // Show the new position at once, so the bar does not jump back before the player catches up.
        positionMs = ms
    }

    fun toggleShuffle() {
        controller?.let { it.shuffleModeEnabled = !it.shuffleModeEnabled }
    }

    fun cycleRepeat() {
        controller?.let {
            it.repeatMode = when (it.repeatMode) {
                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                else -> Player.REPEAT_MODE_OFF
            }
        }
    }

    fun toggleFavorite(id: Long) {
        val key = id.toString()
        favorites = if (key in favorites) favorites - key else favorites + key
        prefs.edit().putStringSet("fav", favorites).apply()
    }

    /** Removes a track from the library, favourites and playlists after it was deleted from the phone. */
    fun forgetTrack(id: Long) {
        val key = id.toString()
        favorites = favorites - key
        prefs.edit().putStringSet("fav", favorites).apply()
        playlists = playlists.map { p -> p.copy(trackIds = p.trackIds.filter { it != id }) }
        savePlaylists()
        library = library.filter { it.id != id }
        if (currentId == key) next()
    }

    // ---- Lyrics ----

    private fun lyricsKeys() = LyricsKeys(parseCustomApis(settings.customApis))

    /** Gets the text of the playing track, then of the one after it, before anyone opens it. */
    private fun prefetchLyrics() {
        val now = currentTrack ?: return
        prefetch?.cancel()
        prefetch = viewModelScope.launch {
            loadLyrics(now)?.join()
            val c = controller ?: return@launch
            val next = c.nextMediaItemIndex
            if (next == C.INDEX_UNSET) return@launch
            val id = c.getMediaItemAt(next).mediaId
            val after = library.firstOrNull { it.id.toString() == id } ?: return@launch
            if (after.id != now.id) loadLyrics(after)
        }
    }

    /**
     * The saved copy, then the search by name, then (for the playing track only) Shazam.
     * A [query] typed by the user searches again. Returns the running work, if there is any.
     */
    fun loadLyrics(track: Track, query: LyricsQuery? = null): Job? {
        val running = lyricsJobs[track.id]?.takeIf { it.isActive }
        if (query == null) {
            if (running != null) return running
            if (lyrics.containsKey(track.id)) return null
        }
        running?.cancel()
        val app = getApplication<Application>()
        lyricsBusy = lyricsBusy + track.id
        // Started only after it is noted below: a saved text returns at once, without ever waiting.
        val job = viewModelScope.launch(start = CoroutineStart.LAZY) {
            try {
                val keys = lyricsKeys()
                var found = findLyrics(app, track, keys, query)
                if (found == null && query == null && track.id !in heardBefore) {
                    found = listen(track, keys, onlyIfPlaying = true)?.lyrics
                }
                if (found != null) lyrics[track.id] = found
                else if (query != null) toast(app, tr("Ничего не найдено"))
            } finally {
                // A newer search for the same track may already be running.
                if (lyricsJobs[track.id] === coroutineContext[Job]) lyricsBusy = lyricsBusy - track.id
            }
        }
        lyricsJobs[track.id] = job
        job.start()
        return job
    }

    /** One track is listened to at a time. */
    private suspend fun listen(track: Track, keys: LyricsKeys, onlyIfPlaying: Boolean): Heard? = oneEar.withLock {
        if (onlyIfPlaying && currentId != track.id.toString()) return@withLock null
        listeningTo = track.id
        try {
            recognizeLyrics(getApplication(), track, keys).also { if (it.done) heardBefore.add(track.id) }
        } finally {
            listeningTo = null
        }
    }

    fun listenToTrack(track: Track) {
        viewModelScope.launch {
            val heard = listen(track, lyricsKeys(), onlyIfPlaying = false) ?: return@launch
            heard.lyrics?.let { lyrics[track.id] = it }
            toast(getApplication(), heard.message)
        }
    }

    fun saveLyricsByHand(track: Track, text: String) {
        lyricsJobs[track.id]?.cancel()
        lyrics[track.id] = saveManualLyrics(getApplication(), track, text)
    }

    /** The player's own volume; saved, so it stays the same after a restart. */
    fun setPlayerVolume(value: Float) {
        PlayerVolume.set(value)
        prefs.edit().putFloat("volume", PlayerVolume.volume).apply()
    }

    fun favoriteTracks(): List<Track> = library.filter { it.id.toString() in favorites }

    // ---- Playlists ----

    fun playlistTracks(id: String): List<Track> {
        val p = playlists.firstOrNull { it.id == id } ?: return emptyList()
        val byId = library.associateBy { it.id }
        return p.trackIds.mapNotNull { byId[it] }
    }

    fun createPlaylist(name: String) {
        val p = Playlist(System.currentTimeMillis().toString(), name.trim(), 0, emptyList())
        playlists = playlists + p
        savePlaylists()
    }

    fun deletePlaylist(id: String) {
        playlists = playlists.filter { it.id != id }
        savePlaylists()
    }

    fun setPlaylistIcon(id: String, icon: Int) {
        playlists = playlists.map { if (it.id == id) it.copy(icon = icon) else it }
        savePlaylists()
    }

    fun setPlaylistCover(id: String, uri: String) {
        playlists = playlists.map { if (it.id == id) it.copy(cover = uri) else it }
        savePlaylists()
    }

    fun toggleTrackInPlaylist(playlistId: String, trackId: Long) {
        playlists = playlists.map { p ->
            when {
                p.id != playlistId -> p
                trackId in p.trackIds -> p.copy(trackIds = p.trackIds - trackId)
                else -> p.copy(trackIds = p.trackIds + trackId)
            }
        }
        savePlaylists()
    }

    private fun loadSettings(): AppSettings {
        val loaded = AppSettings(
            top = prefs.getLong("bg_top", 0xFF1D1F30L),
            bottom = prefs.getLong("bg_bottom", 0xFF0B0C12L),
            bgImage = prefs.getString("bg_image", null),
            // The old three fixed sizes become the starting point of the free size.
            listCover = prefs.getFloat("list_cover_dp",
                when (prefs.getInt("list_cover", 1)) { 0 -> 40f; 2 -> 64f; else -> 50f }),
            playerCover = prefs.getFloat("player_cover_part",
                when (prefs.getInt("player_cover", 1)) { 0 -> 0.7f; 2 -> 1f; else -> 0.9f }),
            panelStyle = prefs.getInt("panel_style", 2),
            gridMode = prefs.getBoolean("grid_mode", false),
            gridColumns = prefs.getInt("grid_columns", 3),
            // Older versions stored only "white or pink"; keep that choice after the update.
            ink = prefs.getLong("ink_color", if (prefs.getBoolean("ink_pink", false)) 0xFFFF375FL else 0xFFFFFFFFL),
            textScale = prefs.getFloat("text_scale", 1f),
            playerStyle = prefs.getInt("player_style", 0),
            accent = prefs.getLong("accent_color", 0xFFFF375FL),
            customApis = prefs.getString("custom_apis", "") ?: "",
            devMode = prefs.getBoolean("dev_mode", false),
            language = prefs.getString("lang", SYSTEM_LANGUAGE) ?: SYSTEM_LANGUAGE
        )
        I18n.lang = resolveLanguage(loaded.language)
        return loaded
    }

    fun updateSettings(new: AppSettings) {
        if (new.customApis != settings.customApis) LyricsStore.forgetMissing()
        settings = new
        I18n.lang = resolveLanguage(new.language)
        prefs.edit()
            .putLong("bg_top", new.top)
            .putLong("bg_bottom", new.bottom)
            .putString("bg_image", new.bgImage)
            .putFloat("list_cover_dp", new.listCover)
            .putFloat("player_cover_part", new.playerCover)
            .putInt("panel_style", new.panelStyle)
            .putBoolean("grid_mode", new.gridMode)
            .putInt("grid_columns", new.gridColumns)
            .putLong("ink_color", new.ink)
            .putFloat("text_scale", new.textScale)
            .putInt("player_style", new.playerStyle)
            .putLong("accent_color", new.accent)
            .putString("custom_apis", new.customApis)
            .putBoolean("dev_mode", new.devMode)
            .remove("musix_key")
            .remove("audd_token")
            .remove("groq_key")
            .putString("lang", new.language)
            .apply()
    }

    /** Imports a shared .olp playlist file picked by the user. */
    fun importPlaylist(uri: Uri) {
        viewModelScope.launch {
            val app = getApplication<Application>()
            val imported = withContext(Dispatchers.IO) { importPlaylistFile(app, uri, library) }
            if (imported != null) {
                playlists = playlists + imported
                savePlaylists()
                reload()
                toast(app, tr("Плейлист добавлен") + ": " + imported.name)
            } else {
                toast(app, tr("Не удалось открыть файл плейлиста"))
            }
        }
    }

    /** Moves a track one place up (delta = -1) or down (delta = +1) inside the playlist. */
    fun moveTrack(playlistId: String, trackId: Long, delta: Int) {
        playlists = playlists.map { p ->
            if (p.id != playlistId) {
                p
            } else {
                val ids = p.trackIds.toMutableList()
                val from = ids.indexOf(trackId)
                val to = from + delta
                if (from < 0 || to !in ids.indices) {
                    p
                } else {
                    ids.removeAt(from)
                    ids.add(to, trackId)
                    p.copy(trackIds = ids)
                }
            }
        }
        savePlaylists()
    }

    private fun savePlaylists() {
        val arr = JSONArray()
        playlists.forEach { p ->
            arr.put(JSONObject().apply {
                put("id", p.id)
                put("name", p.name)
                put("icon", p.icon)
                put("cover", p.cover ?: "")
                put("tracks", JSONArray(p.trackIds))
            })
        }
        prefs.edit().putString("playlists", arr.toString()).apply()
    }

    private fun loadPlaylists(): List<Playlist> = try {
        val raw = prefs.getString("playlists", null)
        if (raw.isNullOrBlank()) {
            emptyList()
        } else {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                val ids = o.getJSONArray("tracks")
                Playlist(
                    o.getString("id"),
                    o.getString("name"),
                    o.getInt("icon"),
                    List(ids.length()) { ids.getLong(it) },
                    o.optString("cover", "").ifEmpty { null }
                )
            }
        }
    } catch (e: Exception) {
        emptyList()
    }

    override fun onCleared() {
        controller?.release()
        super.onCleared()
    }
}
