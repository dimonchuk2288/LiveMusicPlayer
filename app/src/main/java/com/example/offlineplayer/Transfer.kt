package com.example.offlineplayer

import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.media.MediaScannerConnection
import android.net.Uri
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.core.content.FileProvider
import kotlinx.coroutines.suspendCancellableCoroutine
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlin.coroutines.resume

/** Extension of shared playlist files. Inside it is a normal zip archive. */
const val PLAYLIST_EXT = "olp"

/**
 * Imported tracks are saved to Android/media/<package>, a folder that is visible
 * in any file manager. Falls back to app storage if that folder is unavailable.
 */
fun importFolder(context: Context): File {
    val dir = context.externalMediaDirs.firstOrNull() ?: context.getExternalFilesDir(null) ?: context.filesDir
    return dir.apply { mkdirs() }
}

fun toast(context: Context, text: String) {
    Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
}

/** Packs a playlist (its tracks, order, name and cover) into one .olp file in the app cache. */
fun exportPlaylistFile(context: Context, playlist: Playlist, tracks: List<Track>): File {
    val resolver = context.contentResolver
    val outDir = File(context.cacheDir, "share").apply { mkdirs() }
    val safeName = playlist.name.replace(Regex("[^\\p{L}\\p{N} _-]"), "_").trim().ifBlank { "playlist" }
    val outFile = File(outDir, "$safeName.$PLAYLIST_EXT")
    ZipOutputStream(outFile.outputStream().buffered()).use { zip ->
        val items = JSONArray()
        tracks.forEachIndexed { i, track ->
            val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(resolver.getType(track.uri)) ?: "mp3"
            val entryName = "tracks/%03d.%s".format(i + 1, ext)
            zip.putNextEntry(ZipEntry(entryName))
            resolver.openInputStream(track.uri)?.use { it.copyTo(zip) }
            zip.closeEntry()
            items.put(JSONObject().apply {
                put("file", entryName)
                put("title", track.title)
                put("artist", track.artist)
                put("durationMs", track.durationMs)
            })
        }
        var hasCover = false
        playlist.cover?.let { cover ->
            try {
                resolver.openInputStream(Uri.parse(cover))?.use { input ->
                    zip.putNextEntry(ZipEntry("cover.jpg"))
                    input.copyTo(zip)
                    zip.closeEntry()
                    hasCover = true
                }
            } catch (e: Exception) {
                // The cover is optional; the playlist is exported without it.
            }
        }
        val meta = JSONObject().apply {
            put("format", 1)
            put("name", playlist.name)
            put("hasCover", hasCover)
            put("tracks", items)
        }
        zip.putNextEntry(ZipEntry("playlist.json"))
        zip.write(meta.toString().toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }
    return outFile
}

/** Opens the system share sheet for the given file. */
fun shareFile(context: Context, file: File) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "application/octet-stream"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, tr("Поделиться плейлистом")))
}

/**
 * Reads a shared .olp file and turns it into a playlist on this phone.
 * Tracks that already exist (same title, artist and length) are reused, the rest are copied
 * to Android/media/<package> and indexed, so they appear in the library.
 */
suspend fun importPlaylistFile(context: Context, uri: Uri, library: List<Track>): Playlist? {
    val resolver = context.contentResolver
    val tmp = File(context.cacheDir, "import_${System.currentTimeMillis()}").apply { mkdirs() }
    try {
        val input = resolver.openInputStream(uri) ?: return null
        ZipInputStream(input.buffered()).use { zin ->
            var entry = zin.nextEntry
            while (entry != null) {
                val target = File(tmp, entry.name)
                // Ignore entries that try to leave the temp folder.
                if (!entry.isDirectory && target.canonicalPath.startsWith(tmp.canonicalPath + File.separator)) {
                    target.parentFile?.mkdirs()
                    target.outputStream().use { zin.copyTo(it) }
                }
                zin.closeEntry()
                entry = zin.nextEntry
            }
        }

        val meta = JSONObject(File(tmp, "playlist.json").readText(Charsets.UTF_8))
        val items = meta.getJSONArray("tracks")
        val folder = importFolder(context)
        val newId = System.currentTimeMillis().toString()

        // 1) Reuse tracks the phone already has; copy the others.
        val trackIds = MutableList<Long?>(items.length()) { null }
        val toScan = mutableListOf<Pair<Int, File>>()
        for (i in 0 until items.length()) {
            val item = items.getJSONObject(i)
            val title = item.getString("title")
            val artist = item.getString("artist")
            val duration = item.getLong("durationMs")
            val existing = library.firstOrNull {
                it.title.equals(title, true) && it.artist.equals(artist, true) &&
                    kotlin.math.abs(it.durationMs - duration) < 1500L
            }
            if (existing != null) {
                trackIds[i] = existing.id
            } else {
                val src = File(tmp, item.getString("file"))
                if (!src.exists()) continue
                val ext = src.extension.ifBlank { "mp3" }
                val dest = uniqueFile(folder, "${safeFileName(title)}.$ext")
                src.copyTo(dest)
                toScan += i to dest
            }
        }

        // 2) Index the copied files, so MediaStore (and the library) knows about them.
        val ids = scanFiles(context, toScan.map { it.second })
        for ((i, dest) in toScan) {
            trackIds[i] = ids[dest.absolutePath]
        }

        // 3) Cover photo, if there is one.
        var cover: String? = null
        val coverSrc = File(tmp, "cover.jpg")
        if (meta.optBoolean("hasCover") && coverSrc.exists()) {
            val coverDir = File(context.filesDir, "covers").apply { mkdirs() }
            val dest = File(coverDir, "$newId.jpg")
            coverSrc.copyTo(dest, overwrite = true)
            cover = Uri.fromFile(dest).toString()
        }

        return Playlist(
            id = newId,
            name = meta.optString("name", tr("Импорт")).ifBlank { tr("Импорт") },
            icon = 0,
            trackIds = trackIds.filterNotNull(),
            cover = cover
        )
    } catch (e: Exception) {
        return null
    } finally {
        tmp.deleteRecursively()
    }
}

/** Asks the media scanner to index the files and returns the MediaStore id of each one, by path. */
private suspend fun scanFiles(context: Context, files: List<File>): Map<String, Long> {
    if (files.isEmpty()) return emptyMap()
    return suspendCancellableCoroutine { cont ->
        val result = ConcurrentHashMap<String, Long>()
        val left = AtomicInteger(files.size)
        MediaScannerConnection.scanFile(
            context,
            files.map { it.absolutePath }.toTypedArray(),
            files.map { mimeFor(it) }.toTypedArray()
        ) { path, uri ->
            if (path != null && uri != null) result[path] = ContentUris.parseId(uri)
            if (left.decrementAndGet() == 0 && cont.isActive) cont.resume(result.toMap())
        }
    }
}

private fun mimeFor(file: File): String =
    MimeTypeMap.getSingleton().getMimeTypeFromExtension(file.extension.lowercase()) ?: "audio/*"

private fun uniqueFile(dir: File, name: String): File {
    var candidate = File(dir, name)
    val base = name.substringBeforeLast('.')
    val ext = name.substringAfterLast('.', "")
    var n = 2
    while (candidate.exists()) {
        candidate = File(dir, if (ext.isEmpty()) "$base ($n)" else "$base ($n).$ext")
        n++
    }
    return candidate
}

private fun safeFileName(s: String): String =
    s.replace(Regex("[\\\\/:*?\"<>|]"), "_").trim().ifBlank { "track" }
