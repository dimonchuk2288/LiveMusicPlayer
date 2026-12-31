package com.example.offlineplayer

import android.content.Context
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.nio.ByteOrder
import java.util.Base64
import java.util.UUID

/** What listening to a track gave. [done] is false when the service could not be asked at all. */
class Heard(val lyrics: Lyrics?, val message: String, val done: Boolean)

private const val CLIP_SECONDS = 12

private class Clip(val samples: ShortArray, val rate: Int)

/** Where in the track to listen, and how much faster to play the piece (to undo "slowed"). */
private class Attempt(val place: Double, val speed: Double)

private class Song(val artist: String, val title: String, val lyrics: String)

/**
 * For tracks whose name leads nowhere: Shazam recognises the song by its sound, then the text is searched
 * by the proper name. Free and without any keys. Only a small fingerprint leaves the phone, not the sound.
 */
suspend fun recognizeLyrics(context: Context, track: Track, keys: LyricsKeys): Heard = withContext(Dispatchers.IO) {
    val attempts = mutableListOf(Attempt(0.3, 1.0), Attempt(0.55, 1.0))
    if (isStretched(track.title)) {
        if (track.title.contains("slow", ignoreCase = true)) {
            attempts += Attempt(0.3, 1.18)
            attempts += Attempt(0.3, 1.26)
        } else {
            attempts += Attempt(0.3, 0.84)
            attempts += Attempt(0.3, 0.8)
        }
    }
    attempts += Attempt(0.1, 1.0)

    var song: Song? = null
    var answered = false
    var readable = false
    for (attempt in attempts) {
        ensureActive()
        val longest = (track.durationMs - CLIP_SECONDS * 1000L).coerceAtLeast(0L)
        val from = (track.durationMs * attempt.place).toLong().coerceAtMost(longest)
        val clip = decodeClip(context, track.uri, from) ?: continue
        readable = true
        val samples = toShazamRate(clip.samples, clip.rate, attempt.speed)
        val answer = ask(shazamSignature(samples), samples.size * 1000L / SHAZAM_RATE) ?: break
        answered = true
        val found = answer.optJSONObject("track")
        if (found != null) {
            song = Song(found.optString("subtitle"), found.optString("title"), textOf(found))
            break
        }
        delay(700)
    }

    val heard = song
    if (heard == null) {
        val message = when {
            !readable -> tr("Не удалось прочитать файл")
            !answered -> tr("Нет связи с сервисом")
            else -> tr("Shazam не узнал этот трек")
        }
        LyricsLog.add("Shazam: $message")
        return@withContext Heard(null, message, answered)
    }
    LyricsLog.add("Shazam heard: '${heard.artist}' / '${heard.title}'")
    val name = LyricsQuery(heard.artist, heard.title)
    val lyrics = searchLyrics(name, track.durationMs / 1000, keys, Match.TITLE, isStretched(track.title))
        // Shazam's own answer sometimes carries the text too, without timing.
        ?: heard.lyrics.takeIf { it.isNotBlank() }?.let { Lyrics("Shazam", emptyList(), it) }
    val who = "${heard.artist} — ${heard.title}"
    if (lyrics == null) return@withContext Heard(null, who + ": " + tr("Текст недоступен"), true)
    ensureActive()
    LyricsStore.save(context, track.id, lyrics)
    Heard(lyrics, who, true)
}

private fun textOf(found: JSONObject): String {
    val sections = found.optJSONArray("sections") ?: return ""
    for (i in 0 until sections.length()) {
        val section = sections.optJSONObject(i) ?: continue
        if (section.optString("type") != "LYRICS") continue
        val lines = section.optJSONArray("text") ?: continue
        return (0 until lines.length()).joinToString("\n") { lines.optString(it) }.trim()
    }
    return ""
}

/** Sends the fingerprint to Shazam. Null means there is no connection or the service refuses. */
private fun ask(signature: ByteArray, millis: Long): JSONObject? = try {
    fun id() = UUID.randomUUID().toString().uppercase()
    val url = "https://amp.shazam.com/discovery/v5/ru/RU/iphone/-/tag/${id()}/${id()}" +
        "?sync=true&webv3=true&sampling=true&connected=&shazamapiversion=v3&sharehub=true" +
        "&hubv5minorversion=v5.1&hidelb=true&video=v3"
    val body = JSONObject()
        .put("timezone", "Europe/London")
        .put(
            "signature", JSONObject()
                .put("uri", "data:audio/vnd.shazam.sig;base64," + Base64.getEncoder().encodeToString(signature))
                .put("samplems", millis)
        )
        .put("timestamp", System.currentTimeMillis())
        .put("context", JSONObject())
        .put("geolocation", JSONObject())
        .toString().toByteArray(Charsets.UTF_8)
    val conn = URL(url).openConnection() as HttpURLConnection
    try {
        conn.connectTimeout = 8_000
        conn.readTimeout = 12_000
        conn.doOutput = true
        conn.setRequestProperty("Content-Type", "application/json")
        conn.setRequestProperty("Accept", "*/*")
        conn.setRequestProperty("Accept-Language", "ru")
        conn.setRequestProperty("X-Shazam-Platform", "IPHONE")
        conn.setRequestProperty("X-Shazam-AppVersion", "14.1.0")
        conn.setRequestProperty("User-Agent", "Shazam/3685 CFNetwork/1197 Darwin/20.0.0")
        conn.outputStream.use { it.write(body) }
        if (conn.responseCode != 200) {
            LyricsLog.add("Shazam: HTTP ${conn.responseCode}")
            null
        } else {
            JSONObject(conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() })
        }
    } finally {
        conn.disconnect()
    }
} catch (e: Exception) {
    null
}

/** Decodes [CLIP_SECONDS] of the track, starting at [fromMs], into mono 16-bit sound at the file's own rate. */
private fun decodeClip(context: Context, uri: Uri, fromMs: Long): Clip? {
    val extractor = MediaExtractor()
    var codec: MediaCodec? = null
    return try {
        extractor.setDataSource(context, uri, null)
        val index = (0 until extractor.trackCount).first {
            extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME).orEmpty().startsWith("audio/")
        }
        extractor.selectTrack(index)
        val format = extractor.getTrackFormat(index)
        extractor.seekTo(fromMs * 1000, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
        val decoder = MediaCodec.createDecoderByType(format.getString(MediaFormat.KEY_MIME)!!)
        codec = decoder
        decoder.configure(format, null, null, 0)
        decoder.start()

        var rate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
        var channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
        var floats = false
        var out = ShortArray(rate * CLIP_SECONDS)
        var filled = 0
        var fed = false
        var idle = 0
        val info = MediaCodec.BufferInfo()
        while (filled < out.size && idle < 200) {
            if (!fed) {
                val slot = decoder.dequeueInputBuffer(10_000)
                if (slot >= 0) {
                    val size = extractor.readSampleData(decoder.getInputBuffer(slot)!!, 0)
                    if (size < 0) {
                        decoder.queueInputBuffer(slot, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                        fed = true
                    } else {
                        decoder.queueInputBuffer(slot, 0, size, extractor.sampleTime, 0)
                        extractor.advance()
                    }
                }
            }
            val slot = decoder.dequeueOutputBuffer(info, 10_000)
            if (slot == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                val actual = decoder.outputFormat
                channels = actual.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                floats = actual.containsKey(MediaFormat.KEY_PCM_ENCODING) &&
                    actual.getInteger(MediaFormat.KEY_PCM_ENCODING) == AudioFormat.ENCODING_PCM_FLOAT
                val newRate = actual.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                if (newRate != rate && filled == 0) {
                    rate = newRate
                    out = ShortArray(rate * CLIP_SECONDS)
                }
            } else if (slot >= 0) {
                idle = 0
                val buffer = decoder.getOutputBuffer(slot)!!
                buffer.order(ByteOrder.nativeOrder())
                buffer.limit(info.offset + info.size)
                buffer.position(info.offset)
                if (floats) {
                    val data = buffer.asFloatBuffer()
                    while (data.remaining() >= channels && filled < out.size) {
                        var sum = 0f
                        repeat(channels) { sum += data.get() }
                        out[filled++] = (sum / channels * 32767f).coerceIn(-32768f, 32767f).toInt().toShort()
                    }
                } else {
                    val data = buffer.asShortBuffer()
                    while (data.remaining() >= channels && filled < out.size) {
                        var sum = 0
                        repeat(channels) { sum += data.get() }
                        out[filled++] = (sum / channels).toShort()
                    }
                }
                decoder.releaseOutputBuffer(slot, false)
                if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) break
            } else {
                idle++
            }
        }
        // Less than three seconds is too little to recognise anything.
        if (filled < rate * 3) null else Clip(out.copyOf(filled), rate)
    } catch (e: Exception) {
        null
    } finally {
        codec?.release()
        extractor.release()
    }
}
