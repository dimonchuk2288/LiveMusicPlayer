package com.example.offlineplayer

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

/**
 * A tiny, strongly blurred copy of a picture. Stretched over the whole screen it makes a soft background,
 * on every Android version and without any work while it is shown.
 */
fun blurred(picture: ImageBitmap): ImageBitmap {
    val source = picture.asAndroidBitmap()
    val w = 64
    val h = (w * source.height / source.width.coerceAtLeast(1)).coerceIn(16, 128)
    // Halving step by step keeps the colours of the whole picture, not of a few of its dots.
    var small = source
    while (small.width > w * 2 && small.height > 2) {
        small = Bitmap.createScaledBitmap(small, small.width / 2, (small.height / 2).coerceAtLeast(1), true)
    }
    small = Bitmap.createScaledBitmap(small, w, h, true)
    val pixels = IntArray(w * h)
    small.getPixels(pixels, 0, w, 0, 0, w, h)
    val spare = IntArray(w * h)
    repeat(3) {
        boxPass(pixels, spare, w, h, 4, horizontal = true)
        boxPass(spare, pixels, w, h, 4, horizontal = false)
    }
    val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    out.setPixels(pixels, 0, w, 0, 0, w, h)
    return out.asImageBitmap()
}

/** One direction of a box blur. */
private fun boxPass(src: IntArray, dst: IntArray, w: Int, h: Int, radius: Int, horizontal: Boolean) {
    for (y in 0 until h) {
        for (x in 0 until w) {
            var r = 0
            var g = 0
            var b = 0
            for (d in -radius..radius) {
                val c = if (horizontal) src[y * w + (x + d).coerceIn(0, w - 1)]
                else src[(y + d).coerceIn(0, h - 1) * w + x]
                r += c shr 16 and 0xFF
                g += c shr 8 and 0xFF
                b += c and 0xFF
            }
            val n = radius * 2 + 1
            dst[y * w + x] = (0xFF shl 24) or (r / n shl 16) or (g / n shl 8) or (b / n)
        }
    }
}

/**
 * Cover pictures stored inside the audio files (ID3 / MP4 tags), read on demand, offline.
 * Pictures are cached in memory; tracks without a picture are remembered so they are not read twice.
 */
object CoverStore {
    private val uris = ConcurrentHashMap<Long, Uri>()
    private val missing: MutableSet<Long> = ConcurrentHashMap.newKeySet()

    private fun cacheOf(kilobytes: Int) = object : LruCache<Long, ImageBitmap>(kilobytes) {
        override fun sizeOf(key: Long, value: ImageBitmap): Int =
            (value.width * value.height * 4 / 1024).coerceAtLeast(1)
    }

    /** Lists scroll smoothly only if their pictures are small and stay in memory. */
    private val small = cacheOf((Runtime.getRuntime().maxMemory() / 1024 / 8).toInt())
    private val large = cacheOf(3 * 4 * 1024)

    /** Remembers where each track lives, so a picture can be read for it later. */
    fun register(tracks: List<Track>) {
        tracks.forEach { uris[it.id] = it.uri }
    }

    fun cached(id: Long, big: Boolean = false): ImageBitmap? {
        val cache = if (big) large else small
        return synchronized(cache) { cache.get(id) }
    }

    /** [big] is for the player; everywhere else a small copy is enough. */
    suspend fun load(context: Context, id: Long, big: Boolean = false): ImageBitmap? {
        if (id in missing) return null
        val uri = uris[id] ?: return null
        val limit = if (big) 1024 else 384
        val picture = withContext(Dispatchers.IO) {
            try {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(context, uri)
                    val bytes = retriever.embeddedPicture ?: return@withContext null
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                    val longest = maxOf(bounds.outWidth, bounds.outHeight)
                    var sample = 1
                    while (longest / (sample * 2) >= limit) sample *= 2
                    val options = BitmapFactory.Options().apply { inSampleSize = sample }
                    var bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
                        ?: return@withContext null
                    val side = maxOf(bitmap.width, bitmap.height)
                    if (side > limit) {
                        bitmap = Bitmap.createScaledBitmap(
                            bitmap, (bitmap.width * limit / side).coerceAtLeast(1),
                            (bitmap.height * limit / side).coerceAtLeast(1), true
                        )
                    }
                    // Sends the picture to the graphics chip now, not in the middle of a scroll.
                    bitmap.prepareToDraw()
                    bitmap.asImageBitmap()
                } finally {
                    retriever.release()
                }
            } catch (e: Exception) {
                null
            }
        }
        val cache = if (big) large else small
        if (picture != null) synchronized(cache) { cache.put(id, picture) } else missing.add(id)
        return picture
    }
}
