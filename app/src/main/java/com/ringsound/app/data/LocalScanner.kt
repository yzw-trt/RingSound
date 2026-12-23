package com.ringsound.app.data

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.documentfile.provider.DocumentFile

object LocalScanner {
    fun scanMediaStore(context: Context): List<Song> {
        val songs = mutableListOf<Song>()
        val collection = if (Build.VERSION.SDK_INT >= 29) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DATA,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.IS_MUSIC,
        )
        val selection = "${MediaStore.Audio.Media.IS_MUSIC}!=0 AND ${MediaStore.Audio.Media.DURATION}>=15000"
        context.contentResolver.query(
            collection,
            projection,
            selection,
            null,
            "${MediaStore.Audio.Media.TITLE} COLLATE LOCALIZED ASC",
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val durCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val addedCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
            val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val dataCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val albumId = cursor.getLong(albumIdCol)
                val path = if (dataCol >= 0) cursor.getString(dataCol).orEmpty() else ""
                val uri = ContentUris.withAppendedId(collection, id).toString()
                val cover = ContentUris.withAppendedId(
                    Uri.parse("content://media/external/audio/albumart"),
                    albumId,
                ).toString()
                songs += Song(
                    id = "local-$id",
                    title = cursor.getString(titleCol).orUnknown("未知歌曲"),
                    artist = cursor.getString(artistCol).cleanArtist(),
                    album = cursor.getString(albumCol).orUnknown("未知专辑"),
                    durationMs = cursor.getLong(durCol),
                    sourceId = "local",
                    sourceName = "本地音乐",
                    sourceKind = SourceKind.LOCAL,
                    uri = uri,
                    coverUri = cover,
                    albumId = albumId.toString(),
                    dateAdded = cursor.getLong(addedCol) * 1000L,
                    folder = path.substringBeforeLast('/', ""),
                    hiRes = path.endsWith(".flac", true) || path.endsWith(".wav", true),
                )
            }
        }
        return songs
    }

    fun scanFolder(context: Context, source: MusicSource): List<Song> {
        val root = DocumentFile.fromTreeUri(context, Uri.parse(source.folderUri)) ?: return emptyList()
        val songs = mutableListOf<Song>()
        walk(root, source, songs, 0)
        return songs
    }

    private fun walk(dir: DocumentFile, source: MusicSource, out: MutableList<Song>, depth: Int) {
        if (depth > 8 || out.size > 4000) return
        dir.listFiles().forEach { file ->
            if (file.isDirectory) {
                walk(file, source, out, depth + 1)
            } else if (file.isFile && isAudio(file.name.orEmpty())) {
                val name = file.name.orEmpty()
                out += Song(
                    id = "${source.id}-${file.uri}",
                    title = name.substringBeforeLast('.'),
                    artist = "未知歌手",
                    album = dir.name.orEmpty().ifBlank { source.name },
                    durationMs = 0L,
                    sourceId = source.id,
                    sourceName = source.name,
                    sourceKind = source.kind,
                    uri = file.uri.toString(),
                    dateAdded = file.lastModified(),
                    folder = dir.uri.toString(),
                    hiRes = name.endsWith(".flac", true) || name.endsWith(".wav", true),
                )
            }
        }
    }

    fun isAudio(name: String): Boolean {
        val lower = name.lowercase()
        return AUDIO_EXT.any { lower.endsWith(it) }
    }

    private val AUDIO_EXT = listOf(".mp3", ".flac", ".m4a", ".aac", ".ogg", ".wav", ".opus", ".wma")

    private fun String?.orUnknown(fallback: String): String {
        val value = this?.trim().orEmpty()
        return if (value.isBlank() || value == "<unknown>") fallback else value
    }

    private fun String?.cleanArtist(): String {
        val value = this?.trim().orEmpty()
        return if (value.isBlank() || value == "<unknown>") "未知歌手" else value
    }
}
