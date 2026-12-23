package com.ringsound.app.data

import android.util.Base64
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.net.URLDecoder

object WebDavClient {
    fun listAudio(source: MusicSource): List<Song> {
        val root = source.webDavUrl.trimEnd('/') + "/"
        val songs = mutableListOf<Song>()
        walk(source, root, songs, 0)
        return songs
    }

    private fun walk(source: MusicSource, url: String, out: MutableList<Song>, depth: Int) {
        if (depth > 6 || out.size > 3000) return
        val entries = propfind(source, url)
        entries.forEach { entry ->
            if (entry.href.trimEnd('/') == url.trimEnd('/')) return@forEach
            if (entry.collection) {
                walk(source, entry.href, out, depth + 1)
            } else if (LocalScanner.isAudio(entry.name)) {
                out += Song(
                    id = "${source.id}-${entry.href}",
                    title = entry.name.substringBeforeLast('.'),
                    artist = "未知歌手",
                    album = source.name,
                    durationMs = 0L,
                    sourceId = source.id,
                    sourceName = source.name,
                    sourceKind = SourceKind.WEBDAV,
                    uri = entry.href,
                    dateAdded = System.currentTimeMillis(),
                    folder = url,
                )
            }
        }
    }

    private fun propfind(source: MusicSource, url: String): List<DavEntry> {
        val body = """
            <?xml version="1.0" encoding="utf-8"?>
            <d:propfind xmlns:d="DAV:">
              <d:prop><d:displayname/><d:resourcetype/><d:getcontentlength/></d:prop>
            </d:propfind>
        """.trimIndent()
        val builder = Request.Builder()
            .url(url)
            .method("PROPFIND", body.toRequestBody("application/xml".toMediaType()))
            .header("Depth", "1")
        if (source.webDavUser.isNotBlank()) {
            val token = Base64.encodeToString(
                "${source.webDavUser}:${source.webDavPassword}".toByteArray(),
                Base64.NO_WRAP,
            )
            builder.header("Authorization", "Basic $token")
        }
        Http.client.newCall(builder.build()).execute().use { resp ->
            val xml = resp.body?.string().orEmpty()
            if (!resp.isSuccessful && resp.code != 207) error("WebDAV ${resp.code}")
            return parse(xml, url)
        }
    }

    private fun parse(xml: String, base: String): List<DavEntry> {
        val parser = XmlPullParserFactory.newInstance().newPullParser()
        parser.setInput(xml.reader())
        val entries = mutableListOf<DavEntry>()
        var href = ""
        var name = ""
        var collection = false
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            val tag = parser.name?.substringAfter(':').orEmpty()
            when (event) {
                XmlPullParser.START_TAG -> when (tag) {
                    "response" -> {
                        href = ""
                        name = ""
                        collection = false
                    }
                    "collection" -> collection = true
                }
                XmlPullParser.TEXT -> {
                    // handled below via parent tracking is awkward; read text on end
                }
            }
            if (event == XmlPullParser.START_TAG && (tag == "href" || tag == "displayname")) {
                val text = parser.nextText()
                if (tag == "href") href = resolve(base, text)
                if (tag == "displayname") name = text
            }
            if (event == XmlPullParser.END_TAG && tag == "response" && href.isNotBlank()) {
                val decoded = URLDecoder.decode(href, "UTF-8")
                entries += DavEntry(
                    href = decoded,
                    name = name.ifBlank { decoded.trimEnd('/').substringAfterLast('/') },
                    collection = collection,
                )
            }
            event = parser.next()
        }
        return entries
    }

    private fun resolve(base: String, href: String): String {
        if (href.startsWith("http")) return href
        val origin = Regex("^(https?://[^/]+)").find(base)?.groupValues?.get(1) ?: base
        return if (href.startsWith("/")) origin + href else base.trimEnd('/') + "/" + href
    }

    private data class DavEntry(val href: String, val name: String, val collection: Boolean)
}
