package com.ringsound.app.player

import android.net.Uri
import com.ringsound.app.RingSoundApp
import com.ringsound.app.data.Song
import com.ringsound.app.data.SourceKind
import com.ringsound.app.lx.LxHeaderParser

object SongResolver {
    private val songs = mutableMapOf<String, Song>()

    fun remember(song: Song) {
        songs[song.id] = song
    }

    fun song(id: String): Song? = songs[id]

    fun resolvePlayUri(song: Song): Uri {
        remember(song)
        return when (song.sourceKind) {
            SourceKind.LX -> Uri.parse("ringsound://play/${song.id}")
            else -> Uri.parse(song.uri)
        }
    }

    fun resolveHttp(uri: Uri): Uri {
        if (uri.scheme != "ringsound") return uri
        val id = uri.lastPathSegment ?: error("无效的播放地址")
        val song = songs[id] ?: error("找不到歌曲")
        val app = RingSoundApp.instance
        val source = app.store.sources().firstOrNull { it.id == song.sourceId }
            ?: error("音源不存在")
        if (!source.enabled) error("音源已停用")
        val script = app.store.readScript(source.id) ?: error("音源脚本缺失")
        if (app.lxRuntime.loadedSourceId != source.id) {
            val header = LxHeaderParser.parse(script)
            app.lxRuntime.load(source.id, script, header)
        }
        val quality = source.qualities[song.platform]?.let { list ->
            listOf("320k", "128k", "flac", "flac24bit").firstOrNull { it in list } ?: list.firstOrNull()
        } ?: "128k"
        val url = app.lxRuntime.musicUrl(song, quality)
        return Uri.parse(url)
    }
}
