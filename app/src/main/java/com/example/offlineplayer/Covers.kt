package com.example.offlineplayer

import android.content.Context
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

/**
 * Cover pictures stored inside the audio files (ID3 / MP4 tags), read on demand, offline.
 * Pictures are cached in memory; tracks without a picture are remembered so they are not read twice.
 */
object CoverStore {
    private val uris = ConcurrentHashMap<Long, Uri>()
    private val missing: MutableSet<Long> = ConcurrentHashMap.newKeySet()
    private val cache = object : LruCache<Long, ImageBitmap>((Runtime.getRuntime().maxMemory() / 1024 / 16).toInt()) {
        override fun sizeOf(key: Long, value: ImageBitmap): Int =
            (value.width * value.height * 4 / 1024).coerceAtLeast(1)
    }

    /** Remembers where each track lives, so a picture can be read for it later. */
    fun register(tracks: List<Track>) {
        tracks.forEach { uris[it.id] = it.uri }
    }

    fun cached(id: Long): ImageBitmap? = synchronized(cache) { cache.get(id) }

    suspend fun load(context: Context, id: Long): ImageBitmap? {
        if (id in missing) return null
        val uri = uris[id] ?: return null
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
                    while (longest / sample > 1024) sample *= 2
                    val options = BitmapFactory.Options().apply { inSampleSize = sample }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)?.asImageBitmap()
                } finally {
                    retriever.release()
                }
            } catch (e: Exception) {
                null
            }
        }
        if (picture != null) synchronized(cache) { cache.put(id, picture) } else missing.add(id)
        return picture
    }
}
