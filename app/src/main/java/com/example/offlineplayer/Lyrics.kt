package com.example.offlineplayer

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Base64
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

/** One line of a song and the moment it starts, in milliseconds. */
data class LyricLine(val timeMs: Long, val text: String)

/**
 * Lyrics of one track. [lines] are timed lines when the source has them, [plain] is the plain text.
 * [source] says where they came from: the service name, "manual" for text typed in by the user,
 * or "whisper" for text written down by ear.
 */
data class Lyrics(val source: String, val lines: List<LyricLine>, val plain: String, val syncedRaw: String = "")

/** Parses LRC text such as "[01:23.45] line". One line may carry several time tags. */
fun parseLrc(text: String): List<LyricLine> {
    val timeTag = Regex("""\[(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?]""")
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

/** Timed lines back to LRC text, for saving. */
fun toLrc(lines: List<LyricLine>): String = lines.joinToString("\n") {
    val minutes = (it.timeMs / 60_000).toString().padStart(2, '0')
    val seconds = (it.timeMs / 1000 % 60).toString().padStart(2, '0')
    val hundredths = (it.timeMs % 1000 / 10).toString().padStart(2, '0')
    "[$minutes:$seconds.$hundredths]${it.text}"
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

    /** New keys or services were added: tracks without a text get another chance. */
    fun forgetMissing() { missing.clear() }
}

/** What is searched for. [artist] is empty when the file does not say who sings. */
data class LyricsQuery(val artist: String, val title: String)

/** The user's own service, added in the developer menu. The address may hold {artist}, {title}, {duration}. */
data class CustomApi(val name: String, val url: String, val header: String = "")

/** Everything the search takes from the settings. */
data class LyricsKeys(val custom: List<CustomApi> = emptyList())

fun parseCustomApis(text: String): List<CustomApi> = try {
    val array = JSONArray(text)
    (0 until array.length()).mapNotNull { array.optJSONObject(it) }
        .map { CustomApi(it.optString("name", ""), it.optString("url", ""), it.optString("header", "")) }
        .filter { it.url.isNotBlank() }
} catch (e: Exception) {
    emptyList()
}

fun customApisJson(list: List<CustomApi>): String {
    val array = JSONArray()
    list.forEach { array.put(JSONObject().put("name", it.name).put("url", it.url).put("header", it.header)) }
    return array.toString()
}

/** What happened during the latest searches; the developer menu shows it. */
object LyricsLog {
    private val lines = ArrayDeque<String>()

    @Synchronized
    fun add(line: String) {
        lines.addLast(line)
        while (lines.size > 60) lines.removeFirst()
    }

    @Synchronized
    fun text(): String = lines.joinToString("\n")
}

// ---- Names ----

private val junk = Regex(
    """[(\[【][^)\]】]*(official|video|audio|lyric|mv|hd|4k|клип|премьера)[^)\]】]*[)\]】]""", RegexOption.IGNORE_CASE
)

/** Turns file tags into a search query: drops "(Official Video)", channel names and file extensions. */
fun guessQuery(track: Track): LyricsQuery {
    var title = track.title.replace(junk, " ").replace(Regex("""\.(mp3|m4a|flac|ogg|wav)$""", RegexOption.IGNORE_CASE), "")
    var artist = track.artist.takeUnless { it == "<unknown>" }.orEmpty()
    // Tags of downloaded videos list channels: keep the first name that is not one.
    val suffix = Regex("""( - Topic|official( youtube)?( channel)?|VEVO)""", RegexOption.IGNORE_CASE)
    val parts = artist.split(',', ';').map { it.replace(suffix, "").trim() }.filter { it.isNotEmpty() }
    artist = parts.firstOrNull { !it.contains(Regex("channel|anime|records", RegexOption.IGNORE_CASE)) }
        ?: parts.firstOrNull().orEmpty()
    // Downloads are often named "Artist - Title".
    val dash = title.indexOf(" - ")
    if (artist.isEmpty() && dash > 0) {
        artist = title.substring(0, dash).trim()
        title = title.substring(dash + 3)
    }
    return LyricsQuery(artist, title.replace(Regex("""\s+"""), " ").trim())
}

private val brackets = Regex("""\([^()]*\)|\[[^\[\]]*]|【[^【】]*】|\{[^{}]*\}""")
private val sites = Regex(
    """(www\.)?\b[a-z0-9-]+\.(ru|com|net|org|me|cc|top|pro|fm|su|ua|kz|by|xyz|site|online)\b""", RegexOption.IGNORE_CASE
)
private val edits = Regex(
    """\b(slowed|reverb(ed)?|sped[ -]?up|speed[ -]?up|nightcore|bass[ -]?boost(ed)?|8d( audio)?|tik ?tok( version)?|official|music video|lyrics?|remix|\d{2,3} ?kbps)\b""",
    RegexOption.IGNORE_CASE
)
private val guests = Regex("""\b(feat|ft|prod)\b\.?.*""", RegexOption.IGNORE_CASE)

/** "07. straly_(slowed + reverb) muzfan.net" -> "straly". */
fun cleanName(name: String): String = name
    .replace('_', ' ')
    .replace(brackets, " ")
    .replace(sites, " ")
    .replace(edits, " ")
    .replace(guests, " ")
    .replace(Regex("""^\s*\d{1,3}\s*[.)]\s*"""), "")
    .replace(Regex("""\s+"""), " ")
    .trim { it.isWhitespace() || it in "-–—+|•,.&/()[]" }

private fun isLatin(text: String): Boolean =
    text.any { it in 'a'..'z' || it in 'A'..'Z' } && text.none { it in 'Ѐ'..'ӿ' }

private val translitPairs = listOf(
    "shch" to "щ", "sch" to "щ", "yo" to "ё", "jo" to "ё", "zh" to "ж", "kh" to "х", "ts" to "ц", "ch" to "ч",
    "sh" to "ш", "yu" to "ю", "ju" to "ю", "ya" to "я", "ja" to "я", "ye" to "е"
)
private val translitLetters = mapOf(
    'a' to "а", 'b' to "б", 'c' to "ц", 'd' to "д", 'e' to "е", 'f' to "ф", 'g' to "г", 'h' to "х", 'i' to "и",
    'j' to "й", 'k' to "к", 'l' to "л", 'm' to "м", 'n' to "н", 'o' to "о", 'p' to "п", 'q' to "к", 'r' to "р",
    's' to "с", 't' to "т", 'u' to "у", 'v' to "в", 'w' to "в", 'x' to "х", 'z' to "з", '\'' to "ь"
)

/**
 * Russian typed in Latin letters ("zakrichu na vesy mir") back to Cyrillic.
 * With [soft] a last "y" of a longer word is read as "ь" (vesy -> весь), otherwise as "ы".
 */
fun fromTranslit(text: String, soft: Boolean): String =
    Regex("""[a-z']+""").replace(text.lowercase()) { match ->
        val word = match.value
        val out = StringBuilder()
        var i = 0
        while (i < word.length) {
            val rest = word.substring(i)
            if (rest == "yy" || rest == "yi") { out.append("ый"); break }
            if (rest == "iy" || rest == "ij") { out.append("ий"); break }
            val pair = translitPairs.firstOrNull { rest.startsWith(it.first) }
            if (pair != null) {
                out.append(pair.second)
                i += pair.first.length
                continue
            }
            val c = word[i]
            out.append(
                when {
                    c == 'y' && i > 0 && word[i - 1] in "aeiou" -> "й"
                    c == 'y' && soft && i == word.lastIndex && word.length >= 4 -> "ь"
                    c == 'y' -> "ы"
                    c == 'e' && i == 0 && word in setOf("eto", "eta", "eti", "etot", "ey", "eh") -> "э"
                    else -> translitLetters[c] ?: c.toString()
                }
            )
            i++
        }
        out.toString()
    }

private val cyrillicSounds = mapOf(
    'а' to "a", 'б' to "b", 'в' to "v", 'г' to "g", 'д' to "d", 'е' to "e", 'ё' to "o", 'ж' to "zh", 'з' to "z",
    'и' to "i", 'й' to "", 'к' to "k", 'л' to "l", 'м' to "m", 'н' to "n", 'о' to "o", 'п' to "p", 'р' to "r",
    'с' to "s", 'т' to "t", 'у' to "u", 'ф' to "f", 'х' to "h", 'ц' to "c", 'ч' to "ch", 'ш' to "sh", 'щ' to "sh",
    'ъ' to "", 'ы' to "", 'ь' to "", 'э' to "e", 'ю' to "u", 'я' to "a", 'і' to "i", 'ї' to "i", 'є' to "e", 'ґ' to "g"
)

/** A rough "how it sounds" form, so "vesy mir" and «весь мир» compare as equal. */
private fun skeleton(text: String): String {
    val latin = StringBuilder()
    text.lowercase().forEach { latin.append(cyrillicSounds[it] ?: it.toString()) }
    val plain = latin.toString()
        .replace("shch", "sh").replace("sch", "sh").replace("kh", "h").replace("ts", "c")
        .replace('x', 'h').replace('w', 'v')
        .filter { it.isLetterOrDigit() && it != 'y' && it != 'j' }
    val out = StringBuilder()
    plain.forEach { if (out.isEmpty() || out.last() != it) out.append(it) }
    return out.toString()
}

fun similarNames(a: String, b: String): Boolean {
    val x = skeleton(cleanName(a))
    val y = skeleton(cleanName(b))
    if (x.isEmpty() || y.isEmpty()) return false
    return x == y || (minOf(x.length, y.length) >= 4 && (x.contains(y) || y.contains(x)))
}

/** The same song asked for in several ways, the most likely first. */
fun queryVariants(guess: LyricsQuery): List<LyricsQuery> {
    val artist = cleanName(guess.artist)
    val title = cleanName(guess.title)
    val out = LinkedHashSet<LyricsQuery>()
    fun add(a: String, t: String) {
        if (t.length >= 2) out.add(LyricsQuery(a.trim(), t.trim()))
    }
    add(guess.artist, guess.title)
    add(artist, title)
    val translit = isLatin(title)
    if (translit) {
        add(if (isLatin(artist)) fromTranslit(artist, true) else artist, fromTranslit(title, true))
        add("", fromTranslit(title, true))
    }
    add("", title)
    if (translit) {
        add(artist, fromTranslit(title, false))
        add("", fromTranslit(title, false))
    }
    val dash = title.split(Regex("""\s+[-–—]\s+"""), limit = 2)
    if (dash.size == 2) {
        add(dash[0], dash[1])
        add(dash[1], dash[0])
    }
    if (artist.isNotEmpty()) add(title, artist) // tags put the other way round
    return out.toList()
}

// ---- Network ----

private fun enc(s: String): String = URLEncoder.encode(s, "UTF-8")

/** Set once any server answers, so a search made without internet is not remembered as "nothing". */
@Volatile
private var reached = false

/** Downloads text; null on any network or server error. A [form] makes it a POST. */
private fun http(url: String, form: String? = null, referer: String? = null, header: String = ""): String? = try {
    val conn = URL(url).openConnection() as HttpURLConnection
    conn.connectTimeout = 6000
    conn.readTimeout = 7000
    conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Android) LiveMusicPlayer/1.1")
    if (referer != null) conn.setRequestProperty("Referer", referer)
    val colon = header.indexOf(':')
    if (colon > 0) conn.setRequestProperty(header.substring(0, colon).trim(), header.substring(colon + 1).trim())
    try {
        if (form != null) {
            conn.doOutput = true
            conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
            conn.outputStream.use { it.write(form.toByteArray(Charsets.UTF_8)) }
        }
        val code = conn.responseCode
        reached = true
        if (code != 200) null
        else conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
    } finally {
        conn.disconnect()
    }
} catch (e: Exception) {
    null
}

private fun json(text: String?): JSONObject? = try {
    text?.let { JSONObject(it) }
} catch (e: Exception) {
    null
}

private fun synced(source: String, raw: String): Lyrics? {
    val lines = parseLrc(raw)
    return if (lines.isEmpty()) null else Lyrics(source, lines, "", raw)
}

private fun plain(source: String, text: String): Lyrics? =
    if (text.isBlank()) null else Lyrics(source, emptyList(), text.trim())

// ---- Services ----

/** How careful to be with what a service returns. */
enum class Match { ANY, TITLE, STRICT }

private class Want(val q: LyricsQuery, val seconds: Long, val match: Match, val slowed: Boolean)

/** A song a service offers; [load] gets its text. [seconds] is 0 when the service does not say. */
private class Candidate(val artist: String, val title: String, val seconds: Long, val load: () -> Lyrics?)

/** Takes the best fitting song and its text: timed lines if any of the first few has them. */
private fun pick(want: Want, found: List<Candidate>): Lyrics? {
    val q = want.q
    fun sameArtist(c: Candidate) = q.artist.isNotEmpty() && similarNames(q.artist, c.artist)
    fun gap(c: Candidate) = if (c.seconds <= 0) 100_000L else abs(c.seconds - want.seconds)
    val fitting = found.filter { c ->
        if (want.match == Match.ANY) return@filter true
        if (!similarNames(q.title, c.title)) return@filter false
        if (want.match == Match.TITLE) return@filter true
        // An automatic search needs more than a title, so a namesake is not taken.
        val exact = skeleton(cleanName(q.title)) == skeleton(cleanName(c.title))
        sameArtist(c) || (exact && want.slowed) || gap(c) <= 5 || (exact && skeleton(q.title).length >= 10)
    }.sortedWith(compareBy<Candidate> { !sameArtist(it) }.thenBy { gap(it) })
    var text: Lyrics? = null
    for (c in fitting.take(3)) {
        val lyrics = c.load() ?: continue
        if (lyrics.lines.isNotEmpty()) return stretch(want, c.seconds, lyrics)
        if (text == null) text = lyrics
    }
    return text
}

/** A slowed or sped up file: the times of the original song are stretched to its length. */
private fun stretch(want: Want, songSeconds: Long, lyrics: Lyrics): Lyrics {
    if (!want.slowed || songSeconds <= 0 || want.seconds <= 0) return lyrics
    val ratio = want.seconds.toDouble() / songSeconds
    if (ratio < 0.6 || ratio > 1.6 || abs(ratio - 1) < 0.03) return lyrics
    val lines = lyrics.lines.map { LyricLine((it.timeMs * ratio).toLong(), it.text) }
    return Lyrics(lyrics.source, lines, "", toLrc(lines))
}

/** LRCLIB: an open, community database of lyrics with timestamps. No key. */
private fun lrclib(want: Want): Lyrics? {
    val q = want.q
    val url = if (q.artist.isEmpty()) "https://lrclib.net/api/search?q=${enc(q.title)}"
    else "https://lrclib.net/api/search?track_name=${enc(q.title)}&artist_name=${enc(q.artist)}"
    val results = try {
        JSONArray(http(url) ?: return null)
    } catch (e: Exception) {
        return null
    }
    fun field(o: JSONObject, name: String) = if (o.isNull(name)) "" else o.optString(name, "")
    return pick(want, (0 until results.length()).mapNotNull { results.optJSONObject(it) }.map { o ->
        Candidate(field(o, "artistName"), field(o, "trackName"), o.optDouble("duration", 0.0).toLong()) {
            synced("LRCLIB", field(o, "syncedLyrics")) ?: plain("LRCLIB", field(o, "plainLyrics"))
        }
    })
}

/** NetEase Cloud Music: its public web endpoints (unofficial, no key). Good for Asian songs. */
private fun netease(want: Want): Lyrics? {
    val referer = "https://music.163.com"
    val form = "s=${enc("${want.q.artist} ${want.q.title}".trim())}&type=1&limit=10&offset=0"
    val songs = json(http("https://music.163.com/api/search/get", form, referer))
        ?.optJSONObject("result")?.optJSONArray("songs") ?: return null
    return pick(want, (0 until songs.length()).mapNotNull { songs.optJSONObject(it) }.map { o ->
        val names = o.optJSONArray("artists")
        val artist = if (names == null) "" else (0 until names.length())
            .joinToString(", ") { names.optJSONObject(it)?.optString("name").orEmpty() }
        Candidate(artist, o.optString("name"), o.optLong("duration") / 1000) {
            val raw = json(http("https://music.163.com/api/song/lyric?id=${o.optLong("id")}&lv=1&kv=1&tv=-1", null, referer))
                ?.optJSONObject("lrc")?.optString("lyric")
            if (raw == null || raw.contains("纯音乐")) { // "instrumental"
                null
            } else {
                // Drop the credit lines (writer, composer...) the service puts before the song.
                val credits = Regex("""\](\s*)(作词|作曲|编曲|制作人)\s*[:：]""")
                synced("NetEase", raw.lineSequence().filterNot { credits.containsMatchIn(it) }.joinToString("\n"))
            }
        }
    })
}

/** Kugou: its public endpoints (unofficial, no key). Has many Russian and Asian songs. */
private fun kugou(want: Want): Lyrics? {
    val keyword = if (want.q.artist.isEmpty()) want.q.title else "${want.q.artist} - ${want.q.title}"
    val url = "https://krcs.kugou.com/search?ver=1&man=yes&client=mobi&keyword=${enc(keyword)}" +
        "&duration=${want.seconds * 1000}&hash="
    val found = json(http(url))?.optJSONArray("candidates") ?: return null
    return pick(want, (0 until found.length()).mapNotNull { found.optJSONObject(it) }.map { o ->
        Candidate(o.optString("singer"), o.optString("song"), o.optLong("duration") / 1000) {
            val download = "https://lyrics.kugou.com/download?ver=1&client=pc&fmt=lrc&charset=utf8" +
                "&id=${enc(o.optString("id"))}&accesskey=${enc(o.optString("accesskey"))}"
            val content = json(http(download))?.optString("content").orEmpty()
            try {
                synced("Kugou", String(Base64.getMimeDecoder().decode(content), Charsets.UTF_8).removePrefix("\uFEFF"))
            } catch (e: IllegalArgumentException) {
                null
            }
        }
    })
}

/** lyrics.ovh: free, plain text only, needs the artist. */
private fun lyricsOvh(q: LyricsQuery): Lyrics? {
    if (q.artist.isEmpty()) return null
    fun path(s: String) = enc(s).replace("+", "%20")
    val o = json(http("https://api.lyrics.ovh/v1/${path(q.artist)}/${path(q.title)}")) ?: return null
    return plain("lyrics.ovh", o.optString("lyrics", ""))
}

private val timeStamp = Regex("""\[\d{1,3}:\d{2}""")
private val textKeys = listOf("syncedLyrics", "lyrics", "lyric", "plainLyrics", "lyrics_body", "plain", "lrc", "text")

private fun findString(node: Any?, depth: Int, accept: (String, String) -> Boolean): String? {
    if (depth > 6) return null
    when (node) {
        is JSONObject -> {
            val names = node.keys().asSequence().toList().sortedBy { textKeys.indexOf(it).let { i -> if (i < 0) 99 else i } }
            for (name in names) {
                val value = node.opt(name)
                if (value is String && accept(name, value)) return value
                findString(value, depth + 1, accept)?.let { return it }
            }
        }
        is JSONArray -> for (i in 0 until node.length()) findString(node.opt(i), depth + 1, accept)?.let { return it }
    }
    return null
}

/** Reads whatever a custom service answers: LRC text, plain text, or JSON with the text somewhere inside. */
fun readLyrics(source: String, body: String): Lyrics? {
    val text = body.trim().removePrefix("\uFEFF")
    val isJson = text.startsWith("{") || (text.startsWith("[") && text.drop(1).trimStart().startsWith("{"))
    if (!isJson) {
        if (text.startsWith("<")) return null // a web page, not lyrics
        return synced(source, text) ?: plain(source, text)
    }
    val root: Any = try {
        if (text.startsWith("{")) JSONObject(text) else JSONArray(text)
    } catch (e: Exception) {
        return null
    }
    findString(root, 0) { _, value -> timeStamp.containsMatchIn(value) }?.let { return synced(source, it) }
    return findString(root, 0) { name, value -> name in textKeys && value.isNotBlank() }?.let { plain(source, it) }
}

/** The user's own service from the developer menu. */
fun customLyrics(api: CustomApi, q: LyricsQuery, seconds: Long): Lyrics? {
    val url = api.url.replace("{artist}", enc(q.artist)).replace("{title}", enc(q.title))
        .replace("{duration}", seconds.toString())
    val body = http(url, header = api.header) ?: return null
    return readLyrics(api.name.ifBlank { "API" }, body)
}

/** iTunes search knows how a song is properly spelled; used when nothing else answered. */
private fun properName(q: LyricsQuery): LyricsQuery? {
    val url = "https://itunes.apple.com/search?media=music&limit=5&country=ru&term=" +
        enc("${q.artist} ${q.title}".trim())
    val results = json(http(url))?.optJSONArray("results") ?: return null
    val song = (0 until results.length()).mapNotNull { results.optJSONObject(it) }
        .firstOrNull { similarNames(q.title, it.optString("trackName")) } ?: return null
    return LyricsQuery(song.optString("artistName"), song.optString("trackName"))
}

/** Asks all services about one spelling at the same time. The order of the list is the order of trust. */
private suspend fun askAll(want: Want, keys: LyricsKeys): Lyrics? = coroutineScope {
    val services = mutableListOf<Pair<String, () -> Lyrics?>>()
    keys.custom.forEach { api -> services.add(api.name to { customLyrics(api, want.q, want.seconds) }) }
    services.add("LRCLIB" to { lrclib(want) })
    services.add("NetEase" to { netease(want) })
    services.add("Kugou" to { kugou(want) })
    services.add("lyrics.ovh" to { lyricsOvh(want.q) })
    val answers = services.map { (name, ask) ->
        async(Dispatchers.IO) {
            val answer = try {
                ask()
            } catch (e: Exception) {
                null
            }
            val result = when {
                answer == null -> "—"
                answer.lines.isNotEmpty() -> "+ (${answer.lines.size} lines)"
                else -> "+ (text)"
            }
            LyricsLog.add("$name: '${want.q.artist}' / '${want.q.title}' $result")
            answer
        }
    }.awaitAll()
    answers.firstOrNull { it != null && it.lines.isNotEmpty() } ?: answers.firstOrNull { it != null }
}

/**
 * Tries the spellings one after another. Timed lyrics end the search at once; after a plain text
 * two more spellings are tried in the hope of timed ones.
 */
suspend fun searchLyrics(
    guess: LyricsQuery, seconds: Long, keys: LyricsKeys, match: Match, slowed: Boolean
): Lyrics? {
    if (guess.title.isBlank()) return null
    val started = System.currentTimeMillis()
    var text: Lyrics? = null
    var extra = 0
    val variants = queryVariants(guess)
    for ((index, q) in variants.withIndex()) {
        // Words the user typed are trusted as they are; our own rewrites must at least keep the title.
        val level = if (match == Match.ANY && index > 0) Match.TITLE else match
        val found = askAll(Want(q, seconds, level, slowed), keys)
        if (found != null && found.lines.isNotEmpty()) return found
        if (text == null) text = found
        if (text != null && ++extra > 2) break
        if (System.currentTimeMillis() - started > 40_000) break
    }
    if (text != null) return text
    val proper = withContext(Dispatchers.IO) { properName(variants.getOrElse(1) { guess }) } ?: return null
    if (proper in variants) return null
    return askAll(Want(proper, seconds, if (match == Match.STRICT) Match.TITLE else match, slowed), keys)
}

/** True for files whose name says the song was slowed down or sped up. */
fun isStretched(title: String): Boolean =
    Regex("slowed|sped|speed ?up|nightcore", RegexOption.IGNORE_CASE).containsMatchIn(title)

/**
 * The phone first, then the internet. What is found is saved for offline use.
 * A [query] typed by the user skips the saved copy and searches again.
 */
suspend fun findLyrics(context: Context, track: Track, keys: LyricsKeys, query: LyricsQuery? = null): Lyrics? {
    if (query == null) {
        LyricsStore.load(context, track.id)?.let { return it }
        if (LyricsStore.isMissing(track.id)) return null
    }
    reached = false
    val found = withContext(Dispatchers.IO) {
        val seconds = track.durationMs / 1000
        val slowed = isStretched(track.title)
        if (query != null) searchLyrics(query, seconds, keys, Match.ANY, slowed)
        else searchLyrics(guessQuery(track), seconds, keys, Match.STRICT, slowed)
    }
    if (found == null) {
        if (query == null && reached) LyricsStore.markMissing(track.id)
    } else {
        LyricsStore.save(context, track.id, found)
    }
    return found
}

/** Saves the text the user typed in. */
fun saveManualLyrics(context: Context, track: Track, text: String): Lyrics {
    val timed = parseLrc(text)
    val lyrics = if (timed.isEmpty()) Lyrics("manual", emptyList(), text.trim())
    else Lyrics("manual", timed, "", text)
    LyricsStore.save(context, track.id, lyrics)
    return lyrics
}
