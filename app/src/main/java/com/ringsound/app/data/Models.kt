package com.ringsound.app.data

enum class SourceKind { LOCAL, LX, FOLDER, WEBDAV }

data class MusicSource(
    val id: String,
    val kind: SourceKind,
    val name: String,
    val enabled: Boolean = true,
    val detail: String = "",
    val version: String = "",
    val author: String = "",
    val description: String = "",
    val homepage: String = "",
    val origin: String = "",
    val platforms: List<String> = emptyList(),
    val qualities: Map<String, List<String>> = emptyMap(),
    val folderUri: String = "",
    val webDavUrl: String = "",
    val webDavUser: String = "",
    val webDavPassword: String = "",
    val lastError: String = "",
    val importedAt: Long = 0L,
)

data class Song(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val sourceId: String,
    val sourceName: String,
    val sourceKind: SourceKind,
    val uri: String = "",
    val coverUri: String = "",
    val platform: String = "",
    val songmid: String = "",
    val hash: String = "",
    val albumId: String = "",
    val copyrightId: String = "",
    val mediaMid: String = "",
    val songId: String = "",
    val dateAdded: Long = 0L,
    val hiRes: Boolean = false,
    val folder: String = "",
) {
    val subtitle: String
        get() = listOf(artist, album).filter { it.isNotBlank() }.joinToString(" · ")
}

data class AlbumGroup(
    val name: String,
    val artist: String,
    val songs: List<Song>,
)

data class ArtistGroup(
    val name: String,
    val songs: List<Song>,
)

data class FolderGroup(
    val path: String,
    val songs: List<Song>,
)

data class LyricLine(
    val timeMs: Long,
    val text: String,
)

object PlatformNames {
    val order = listOf("kw", "kg", "tx", "wy", "mg", "local")

    fun label(key: String): String = when (key) {
        "kw" -> "酷我"
        "kg" -> "酷狗"
        "tx" -> "QQ"
        "wy" -> "网易"
        "mg" -> "咪咕"
        "local" -> "本地"
        else -> key
    }
}

fun formatDuration(ms: Long): String {
    if (ms <= 0L) return "--:--"
    val total = (ms / 1000L).toInt()
    val m = total / 60
    val s = total % 60
    return "%02d:%02d".format(m, s)
}

fun formatClock(ms: Long): String {
    val total = (ms.coerceAtLeast(0L) / 1000L).toInt()
    val m = total / 60
    val s = total % 60
    return "%d:%02d".format(m, s)
}
