package com.ringsound.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class AppStore(context: Context) {
    private val prefs = context.getSharedPreferences("ringsound", Context.MODE_PRIVATE)
    private val scriptDir = File(context.filesDir, "lx-scripts").apply { mkdirs() }

    fun currentSourceId(): String = prefs.getString("currentSource", "local") ?: "local"

    fun setCurrentSourceId(id: String) {
        prefs.edit().putString("currentSource", id).apply()
    }

    fun localEnabled(): Boolean = prefs.getBoolean("localEnabled", true)

    fun setLocalEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("localEnabled", enabled).apply()
    }

    fun lastScanAt(): Long = prefs.getLong("lastScanAt", 0L)

    fun setLastScanAt(time: Long) {
        prefs.edit().putLong("lastScanAt", time).apply()
    }

    fun sources(): List<MusicSource> {
        val raw = prefs.getString("sources", "[]") ?: "[]"
        val array = JSONArray(raw)
        return buildList {
            for (i in 0 until array.length()) add(array.getJSONObject(i).toSource())
        }
    }

    fun saveSources(sources: List<MusicSource>) {
        val array = JSONArray()
        sources.forEach { array.put(it.toJson()) }
        prefs.edit().putString("sources", array.toString()).apply()
    }

    fun saveScript(id: String, script: String) {
        File(scriptDir, "$id.js").writeText(script)
    }

    fun readScript(id: String): String? {
        val file = File(scriptDir, "$id.js")
        return if (file.exists()) file.readText() else null
    }

    fun deleteScript(id: String) {
        File(scriptDir, "$id.js").delete()
    }

    fun favorites(): Set<String> = prefs.getStringSet("favorites", emptySet())?.toSet().orEmpty()

    fun setFavorites(ids: Set<String>) {
        prefs.edit().putStringSet("favorites", ids).apply()
    }

    fun history(): List<String> {
        val raw = prefs.getString("history", "[]") ?: "[]"
        val array = JSONArray(raw)
        return buildList { for (i in 0 until array.length()) add(array.getString(i)) }
    }

    fun pushHistory(id: String) {
        val next = (listOf(id) + history().filter { it != id }).take(200)
        val array = JSONArray()
        next.forEach { array.put(it) }
        prefs.edit().putString("history", array.toString()).apply()
    }

    fun catalog(sourceId: String): List<Song> {
        val raw = prefs.getString("catalog-$sourceId", "[]") ?: "[]"
        val array = JSONArray(raw)
        return buildList { for (i in 0 until array.length()) add(array.getJSONObject(i).toSong()) }
    }

    fun saveCatalog(sourceId: String, songs: List<Song>) {
        val array = JSONArray()
        songs.take(500).forEach { array.put(it.toJson()) }
        prefs.edit().putString("catalog-$sourceId", array.toString()).apply()
    }

    fun rememberSongs(songs: List<Song>) {
        songs.groupBy { it.sourceId }.forEach { (sourceId, group) ->
            if (sourceId == "local") return@forEach
            val merged = (group + catalog(sourceId)).distinctBy { it.id }
            saveCatalog(sourceId, merged)
        }
    }

    private fun MusicSource.toJson() = JSONObject()
        .put("id", id)
        .put("kind", kind.name)
        .put("name", name)
        .put("enabled", enabled)
        .put("detail", detail)
        .put("version", version)
        .put("author", author)
        .put("description", description)
        .put("homepage", homepage)
        .put("origin", origin)
        .put("platforms", JSONArray(platforms))
        .put("folderUri", folderUri)
        .put("webDavUrl", webDavUrl)
        .put("webDavUser", webDavUser)
        .put("webDavPassword", webDavPassword)
        .put("lastError", lastError)
        .put("importedAt", importedAt)

    private fun JSONObject.toSource() = MusicSource(
        id = getString("id"),
        kind = SourceKind.valueOf(optString("kind", "LX")),
        name = optString("name"),
        enabled = optBoolean("enabled", true),
        detail = optString("detail"),
        version = optString("version"),
        author = optString("author"),
        description = optString("description"),
        homepage = optString("homepage"),
        origin = optString("origin"),
        platforms = optJSONArray("platforms").toStringList(),
        folderUri = optString("folderUri"),
        webDavUrl = optString("webDavUrl"),
        webDavUser = optString("webDavUser"),
        webDavPassword = optString("webDavPassword"),
        lastError = optString("lastError"),
        importedAt = optLong("importedAt"),
    )

    private fun Song.toJson() = JSONObject()
        .put("id", id)
        .put("title", title)
        .put("artist", artist)
        .put("album", album)
        .put("durationMs", durationMs)
        .put("sourceId", sourceId)
        .put("sourceName", sourceName)
        .put("sourceKind", sourceKind.name)
        .put("uri", uri)
        .put("coverUri", coverUri)
        .put("platform", platform)
        .put("songmid", songmid)
        .put("hash", hash)
        .put("albumId", albumId)
        .put("copyrightId", copyrightId)
        .put("mediaMid", mediaMid)
        .put("songId", songId)
        .put("dateAdded", dateAdded)
        .put("hiRes", hiRes)
        .put("folder", folder)

    private fun JSONObject.toSong() = Song(
        id = getString("id"),
        title = optString("title"),
        artist = optString("artist"),
        album = optString("album"),
        durationMs = optLong("durationMs"),
        sourceId = optString("sourceId"),
        sourceName = optString("sourceName"),
        sourceKind = SourceKind.valueOf(optString("sourceKind", "LOCAL")),
        uri = optString("uri"),
        coverUri = optString("coverUri"),
        platform = optString("platform"),
        songmid = optString("songmid"),
        hash = optString("hash"),
        albumId = optString("albumId"),
        copyrightId = optString("copyrightId"),
        mediaMid = optString("mediaMid"),
        songId = optString("songId"),
        dateAdded = optLong("dateAdded"),
        hiRes = optBoolean("hiRes"),
        folder = optString("folder"),
    )

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return buildList { for (i in 0 until length()) add(optString(i)) }
    }
}
