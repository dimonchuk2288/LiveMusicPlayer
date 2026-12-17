package com.example.offlineplayer

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap

/** One line of a song and the moment it starts, in milliseconds. */
data class LyricLine(val timeMs: Long, val text: String)

/**
 * Lyrics of one track. [lines] are timed lines when the source has them, [plain] is the plain text.
 * [source] says where they came from: "LRCLIB", or "manual" for text typed in by the user.
 */
data class Lyrics(val source: String, val lines: List<LyricLine>, val plain: String, val syncedRaw: String = "")

/** Parses LRC text such as "[01:23.45] line". One line may carry several time tags. */
fun parseLrc(text: String): List<LyricLine> {
    val timeTag = Regex("""\[(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?]""")
    val out = mutableListOf<LyricLine>()
    text.lineSequence().forEach { raw ->
        val tags = timeTag.findAll(raw).toList()
        if (tags.isEmpty()) return@forEach
        val content = raw.substring(tags.last().range.last + 1).trim()
        tags.forEach { m ->
            val minutes = m.groupValues[1].toLong()
            val seconds = m.groupValues[2].toLong()
            val fraction = m.groupValues[3]
            val millis = when (fraction.length) {
                0 -> 0L
                1 -> fraction.toLong() * 100
                2 -> fraction.toLong() * 10
                else -> fraction.toLong()
            }
            out += LyricLine(minutes * 60_000 + seconds * 1000 + millis, content)
        }
    }
    return out.sortedBy { it.timeMs }
}

/** Keeps found lyrics on the phone, so they work offline after the first lookup. */
object LyricsStore {
    private val missing = ConcurrentHashMap.newKeySet<Long>()

    private fun file(context: Context, id: Long): File =
        File(File(context.filesDir, "lyrics").apply { mkdirs() }, "$id.json")

    fun load(context: Context, id: Long): Lyrics? = try {
        val f = file(context, id)
        if (!f.exists()) {
            null
        } else {
            val o = JSONObject(f.readText(Charsets.UTF_8))
            val synced = o.optString("synced", "")
            Lyrics(
                o.optString("source", ""),
                if (synced.isBlank()) emptyList() else parseLrc(synced),
                o.optString("plain", ""),
                synced
            )
        }
    } catch (e: Exception) {
        null
    }

    fun save(context: Context, id: Long, lyrics: Lyrics) {
        val o = JSONObject()
            .put("source", lyrics.source)
            .put("synced", lyrics.syncedRaw)
            .put("plain", lyrics.plain)
        file(context, id).writeText(o.toString(), Charsets.UTF_8)
    }

    fun isMissing(id: Long): Boolean = missing.contains(id)
    fun markMissing(id: Long) { missing.add(id) }
}

/** LRCLIB: an open, community database of lyrics with timestamps. Lookups need no key. */
private object Lrclib {
    private const val BASE = "https://lrclib.net/api"

    /** Exact match on title and artist first (album is optional), then a fuzzy search. */
    fun lookup(track: Track): Lyrics? {
        val artist = track.artist.trim()
        val title = track.title.trim()
        if (artist.isBlank() || artist == "<unknown>" || title.isBlank()) return null
        val seconds = (track.durationMs / 1000).toString()
        val exact = "$BASE/get?track_name=${enc(title)}&artist_name=${enc(artist)}&duration=$seconds"
        toLyrics(getJson(exact) as? JSONObject)?.let { return it }
        val search = "$BASE/search?track_name=${enc(title)}&artist_name=${enc(artist)}"
        val results = getJson(search) as? JSONArray ?: return null
        for (i in 0 until results.length()) {
            toLyrics(results.optJSONObject(i))?.let { return it }
        }
        return null
    }

    private fun toLyrics(o: JSONObject?): Lyrics? {
        if (o == null) return null
        val synced = o.optString("syncedLyrics", "")
        val plain = o.optString("plainLyrics", "")
        if (synced.isBlank() && plain.isBlank()) return null
        return Lyrics("LRCLIB", if (synced.isBlank()) emptyList() else parseLrc(synced), plain, synced)
    }

    private fun getJson(url: String): Any? = try {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 8000
        conn.readTimeout = 8000
        conn.setRequestProperty("User-Agent", "OfflinePlayer/1.0 (Android)")
        try {
            if (conn.responseCode != 200) {
                null
            } else {
                val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                if (body.trimStart().startsWith("[")) JSONArray(body) else JSONObject(body)
            }
        } finally {
            conn.disconnect()
        }
    } catch (e: Exception) {
        null
    }

    private fun enc(s: String): String = URLEncoder.encode(s, "UTF-8")
}

/** Looks for the lyrics: the phone first, then LRCLIB. What is found is saved for offline use. */
suspend fun findLyrics(context: Context, track: Track): Lyrics? {
    LyricsStore.load(context, track.id)?.let { return it }
    if (LyricsStore.isMissing(track.id)) return null
    val found = withContext(Dispatchers.IO) { Lrclib.lookup(track) }
    if (found == null) {
        LyricsStore.markMissing(track.id)
    } else {
        LyricsStore.save(context, track.id, found)
    }
    return found
}

/** Saves the text the user typed in. */
fun saveManualLyrics(context: Context, track: Track, text: String): Lyrics {
    val lyrics = Lyrics("manual", emptyList(), text.trim())
    LyricsStore.save(context, track.id, lyrics)
    return lyrics
}
