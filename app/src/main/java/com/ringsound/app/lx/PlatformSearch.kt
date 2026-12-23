package com.ringsound.app.lx

import com.ringsound.app.data.Http
import com.ringsound.app.data.Song
import com.ringsound.app.data.SourceKind
import org.json.JSONObject
import java.net.URLEncoder

object PlatformSearch {
    fun search(sourceId: String, sourceName: String, platforms: List<String>, query: String): List<Song> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        val keys = platforms.filter { it != "local" }.ifEmpty { listOf("kw", "kg") }
        val out = mutableListOf<Song>()
        keys.forEach { platform ->
            val found = runCatching {
                when (platform) {
                    "kw" -> searchKuwo(sourceId, sourceName, q)
                    "kg" -> searchKugou(sourceId, sourceName, q)
                    "tx" -> searchQq(sourceId, sourceName, q)
                    "wy" -> searchNetease(sourceId, sourceName, q)
                    "mg" -> searchMigu(sourceId, sourceName, q)
                    else -> emptyList()
                }
            }.getOrDefault(emptyList())
            out += found
        }
        return out
    }

    private fun enc(value: String) = URLEncoder.encode(value, "UTF-8")

    private fun searchKuwo(sourceId: String, sourceName: String, query: String): List<Song> {
        val url = "http://search.kuwo.cn/r.s?client=kt&all=${enc(query)}&pn=0&rn=12&vipver=1&ft=music&encoding=utf8&rformat=json&mobi=1"
        val json = JSONObject(Http.get(url))
        val list = json.optJSONArray("abslist") ?: return emptyList()
        return buildList {
            for (i in 0 until list.length()) {
                val item = list.optJSONObject(i) ?: continue
                val rid = item.optString("MUSICRID").removePrefix("MUSIC_")
                if (rid.isBlank()) continue
                add(
                    Song(
                        id = "$sourceId-kw-$rid",
                        title = item.optString("SONGNAME").ifBlank { "未知歌曲" },
                        artist = item.optString("ARTIST").ifBlank { "未知歌手" },
                        album = item.optString("ALBUM"),
                        durationMs = item.optString("DURATION").toLongOrNull()?.times(1000) ?: 0L,
                        sourceId = sourceId,
                        sourceName = sourceName,
                        sourceKind = SourceKind.LX,
                        platform = "kw",
                        songmid = rid,
                        albumId = item.optString("ALBUMID"),
                        dateAdded = System.currentTimeMillis(),
                    ),
                )
            }
        }
    }

    private fun searchKugou(sourceId: String, sourceName: String, query: String): List<Song> {
        val url = "http://mobilecdn.kugou.com/api/v3/search/song?format=json&keyword=${enc(query)}&page=1&pagesize=12&showtype=1"
        val json = JSONObject(Http.get(url))
        val list = json.optJSONObject("data")?.optJSONArray("info") ?: return emptyList()
        return buildList {
            for (i in 0 until list.length()) {
                val item = list.optJSONObject(i) ?: continue
                val hash = item.optString("hash")
                if (hash.isBlank()) continue
                add(
                    Song(
                        id = "$sourceId-kg-$hash",
                        title = item.optString("songname").ifBlank { "未知歌曲" },
                        artist = item.optString("singername").ifBlank { "未知歌手" },
                        album = item.optString("album_name"),
                        durationMs = item.optLong("duration") * 1000L,
                        sourceId = sourceId,
                        sourceName = sourceName,
                        sourceKind = SourceKind.LX,
                        platform = "kg",
                        songmid = item.optString("audio_id").ifBlank { hash },
                        hash = hash,
                        albumId = item.optString("album_id"),
                        songId = item.optString("album_audio_id"),
                        dateAdded = System.currentTimeMillis(),
                        hiRes = item.optString("sqhash").isNotBlank(),
                    ),
                )
            }
        }
    }

    private fun searchQq(sourceId: String, sourceName: String, query: String): List<Song> {
        val payload = """
            {"comm":{"ct":"11","cv":"14090508","v":"14090508","tmeAppID":"qqmusic"},
             "req":{"module":"music.search.SearchCgiService","method":"DoSearchForQQMusicMobile",
             "param":{"search_type":0,"query":${JSONObject.quote(query)},"page_num":1,"num_per_page":12}}}
        """.trimIndent()
        val json = JSONObject(
            Http.postJson(
                "https://u.y.qq.com/cgi-bin/musicu.fcg",
                payload,
                mapOf("User-Agent" to "QQMusic 14090508(android 12)"),
            ),
        )
        val list = json.optJSONObject("req")?.optJSONObject("data")?.optJSONObject("body")?.optJSONArray("item_song")
            ?: return emptyList()
        return buildList {
            for (i in 0 until list.length()) {
                val item = list.optJSONObject(i) ?: continue
                val mid = item.optString("mid")
                if (mid.isBlank()) continue
                val singers = item.optJSONArray("singer")
                val artist = buildString {
                    if (singers != null) {
                        for (s in 0 until singers.length()) {
                            if (s > 0) append(" / ")
                            append(singers.optJSONObject(s)?.optString("name").orEmpty())
                        }
                    }
                }.ifBlank { "未知歌手" }
                val album = item.optJSONObject("album")
                val file = item.optJSONObject("file")
                add(
                    Song(
                        id = "$sourceId-tx-$mid",
                        title = item.optString("name").ifBlank { item.optString("title") },
                        artist = artist,
                        album = album?.optString("name").orEmpty(),
                        durationMs = item.optLong("interval") * 1000L,
                        sourceId = sourceId,
                        sourceName = sourceName,
                        sourceKind = SourceKind.LX,
                        platform = "tx",
                        songmid = mid,
                        songId = item.optLong("id").toString(),
                        mediaMid = file?.optString("media_mid").orEmpty(),
                        albumId = album?.optString("mid").orEmpty(),
                        coverUri = album?.optString("mid")?.takeIf { it.isNotBlank() }
                            ?.let { "https://y.gtimg.cn/music/photo_new/T002R300x300M000$it.jpg" }.orEmpty(),
                        dateAdded = System.currentTimeMillis(),
                        hiRes = (file?.optLong("size_flac") ?: 0L) > 0L,
                    ),
                )
            }
        }
    }

    private fun searchNetease(sourceId: String, sourceName: String, query: String): List<Song> {
        val url = "https://music.163.com/api/cloudsearch/pc?s=${enc(query)}&type=1&offset=0&limit=12"
        val json = JSONObject(Http.get(url, mapOf("Referer" to "https://music.163.com/")))
        val list = json.optJSONObject("result")?.optJSONArray("songs") ?: return emptyList()
        return buildList {
            for (i in 0 until list.length()) {
                val item = list.optJSONObject(i) ?: continue
                val id = item.optLong("id").toString()
                val artists = item.optJSONArray("ar")
                val artist = buildString {
                    if (artists != null) {
                        for (s in 0 until artists.length()) {
                            if (s > 0) append(" / ")
                            append(artists.optJSONObject(s)?.optString("name").orEmpty())
                        }
                    }
                }.ifBlank { "未知歌手" }
                val album = item.optJSONObject("al")
                add(
                    Song(
                        id = "$sourceId-wy-$id",
                        title = item.optString("name").ifBlank { "未知歌曲" },
                        artist = artist,
                        album = album?.optString("name").orEmpty(),
                        durationMs = item.optLong("dt"),
                        sourceId = sourceId,
                        sourceName = sourceName,
                        sourceKind = SourceKind.LX,
                        platform = "wy",
                        songmid = id,
                        albumId = album?.optLong("id")?.toString().orEmpty(),
                        coverUri = album?.optString("picUrl").orEmpty(),
                        dateAdded = System.currentTimeMillis(),
                    ),
                )
            }
        }
    }

    private fun searchMigu(sourceId: String, sourceName: String, query: String): List<Song> {
        val url = "https://pd.musicapp.migu.cn/MIGUM2.0/v1.0/content/search_all.do?text=${enc(query)}&pageNo=1&pageSize=12&searchSwitch=%7B%22song%22%3A1%7D"
        val json = JSONObject(Http.get(url, mapOf("User-Agent" to "Android_migu", "Referer" to "http://music.migu.cn/")))
        val list = json.optJSONObject("songResultData")?.optJSONArray("result") ?: return emptyList()
        return buildList {
            for (i in 0 until list.length()) {
                val item = list.optJSONObject(i) ?: continue
                val id = item.optString("id").ifBlank { item.optString("songId") }
                val copyrightId = item.optString("copyrightId")
                if (id.isBlank() && copyrightId.isBlank()) continue
                add(
                    Song(
                        id = "$sourceId-mg-${id.ifBlank { copyrightId }}",
                        title = item.optString("name").ifBlank { "未知歌曲" },
                        artist = item.optJSONArray("singers")?.optJSONObject(0)?.optString("name")
                            ?: item.optString("singer").ifBlank { "未知歌手" },
                        album = item.optJSONArray("albums")?.optJSONObject(0)?.optString("name").orEmpty(),
                        durationMs = 0L,
                        sourceId = sourceId,
                        sourceName = sourceName,
                        sourceKind = SourceKind.LX,
                        platform = "mg",
                        songmid = id.ifBlank { copyrightId },
                        copyrightId = copyrightId,
                        dateAdded = System.currentTimeMillis(),
                    ),
                )
            }
        }
    }
}
