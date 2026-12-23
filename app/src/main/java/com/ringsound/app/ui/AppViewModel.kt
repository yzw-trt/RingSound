package com.ringsound.app.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ringsound.app.RingSoundApp
import com.ringsound.app.data.AlbumGroup
import com.ringsound.app.data.ArtistGroup
import com.ringsound.app.data.FolderGroup
import com.ringsound.app.data.LocalScanner
import com.ringsound.app.data.MusicSource
import com.ringsound.app.data.Song
import com.ringsound.app.data.SourceKind
import com.ringsound.app.data.WebDavClient
import com.ringsound.app.lx.LxHeaderParser
import com.ringsound.app.lx.PlatformSearch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

data class LibraryState(
    val sources: List<MusicSource> = emptyList(),
    val currentSourceId: String = "local",
    val localEnabled: Boolean = true,
    val songsBySource: Map<String, List<Song>> = emptyMap(),
    val favorites: Set<String> = emptySet(),
    val historyIds: List<String> = emptyList(),
    val scanning: Boolean = false,
    val message: String = "",
    val searchQuery: String = "",
    val searchScope: String = "all",
    val searchSongs: List<Song> = emptyList(),
    val searching: Boolean = false,
    val importPreview: ImportPreview? = null,
    val importing: Boolean = false,
)

data class ImportPreview(
    val script: String,
    val name: String,
    val version: String,
    val author: String,
    val description: String,
    val origin: String,
    val platforms: List<String>,
    val error: String = "",
)

class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as RingSoundApp
    private val store = app.store
    private val _state = MutableStateFlow(LibraryState())
    val state: StateFlow<LibraryState> = _state

    init {
        reloadMeta()
        refreshLocal()
        refreshRemoteSources()
    }

    fun currentSource(): MusicSource {
        val id = _state.value.currentSourceId
        if (id == "local") {
            return MusicSource("local", SourceKind.LOCAL, "本地音乐", _state.value.localEnabled, "手机存储")
        }
        return _state.value.sources.firstOrNull { it.id == id }
            ?: MusicSource("local", SourceKind.LOCAL, "本地音乐", true, "手机存储")
    }

    fun songsOf(sourceId: String): List<Song> = _state.value.songsBySource[sourceId].orEmpty()

    fun currentSongs(): List<Song> = songsOf(_state.value.currentSourceId)

    fun allSongs(): List<Song> = _state.value.songsBySource.values.flatten()

    fun songById(id: String): Song? = allSongs().firstOrNull { it.id == id }
        ?: _state.value.historyIds.firstNotNullOfOrNull { hid -> allSongs().firstOrNull { it.id == hid } }

    fun recentSongs(limit: Int = 12): List<Song> {
        val pool = currentSongs().associateBy { it.id } + allSongs().associateBy { it.id }
        return _state.value.historyIds.mapNotNull { pool[it] }
            .filter { _state.value.currentSourceId == "all" || it.sourceId == _state.value.currentSourceId }
            .take(limit)
    }

    fun recentlyAdded(limit: Int = 30): List<Song> =
        currentSongs().sortedByDescending { it.dateAdded }.take(limit)

    fun favoriteSongs(): List<Song> {
        val ids = _state.value.favorites
        return currentSongs().filter { it.id in ids }.ifEmpty {
            allSongs().filter { it.id in ids && it.sourceId == _state.value.currentSourceId }
        }
    }

    fun albums(): List<AlbumGroup> = currentSongs()
        .groupBy { it.album.ifBlank { "未知专辑" } }
        .map { (name, songs) -> AlbumGroup(name, songs.first().artist, songs) }
        .sortedBy { it.name }

    fun artists(): List<ArtistGroup> = currentSongs()
        .groupBy { it.artist.ifBlank { "未知歌手" } }
        .map { (name, songs) -> ArtistGroup(name, songs) }
        .sortedBy { it.name }

    fun folders(): List<FolderGroup> = currentSongs()
        .groupBy { it.folder.ifBlank { "未分类" } }
        .map { (path, songs) -> FolderGroup(path, songs) }
        .sortedBy { it.path }

    fun recommendations(seed: Int): List<Pair<String, List<Song>>> {
        val songs = currentSongs()
        if (songs.isEmpty()) return emptyList()
        val shuffled = songs.shuffled(kotlin.random.Random(seed.toLong() + 7))
        return listOf(
            "每日推荐" to shuffled.take(30),
            "最近喜欢" to favoriteSongs().ifEmpty { shuffled.take(12) },
            "随便听听" to shuffled.drop(8).take(24).ifEmpty { shuffled },
        )
    }

    fun selectSource(id: String) {
        store.setCurrentSourceId(id)
        _state.update { it.copy(currentSourceId = id) }
    }

    fun setSourceEnabled(id: String, enabled: Boolean) {
        if (id == "local") {
            store.setLocalEnabled(enabled)
            _state.update { it.copy(localEnabled = enabled) }
            return
        }
        val next = store.sources().map { if (it.id == id) it.copy(enabled = enabled) else it }
        store.saveSources(next)
        reloadMeta()
    }

    fun deleteSource(id: String) {
        store.deleteScript(id)
        store.saveSources(store.sources().filter { it.id != id })
        if (store.currentSourceId() == id) store.setCurrentSourceId("local")
        reloadMeta()
        _state.update { current ->
            current.copy(songsBySource = current.songsBySource - id)
        }
    }

    fun toggleFavorite(song: Song) {
        val next = store.favorites().toMutableSet()
        if (!next.add(song.id)) next.remove(song.id)
        store.setFavorites(next)
        _state.update { it.copy(favorites = next) }
    }

    fun play(songs: List<Song>, index: Int) {
        val song = songs.getOrNull(index) ?: return
        store.rememberSongs(songs)
        store.pushHistory(song.id)
        _state.update { current ->
            val merged = current.songsBySource.toMutableMap()
            songs.groupBy { it.sourceId }.forEach { (sid, group) ->
                merged[sid] = (group + merged[sid].orEmpty()).distinctBy { it.id }
            }
            current.copy(
                songsBySource = merged,
                historyIds = store.history(),
            )
        }
        app.player.play(songs, index)
    }

    fun refreshLocal() {
        viewModelScope.launch {
            _state.update { it.copy(scanning = true) }
            val songs = withContext(Dispatchers.IO) {
                runCatching { LocalScanner.scanMediaStore(getApplication()) }.getOrDefault(emptyList())
            }
            store.setLastScanAt(System.currentTimeMillis())
            _state.update { current ->
                current.copy(
                    scanning = false,
                    songsBySource = current.songsBySource + ("local" to songs),
                )
            }
        }
    }

    fun refreshRemoteSources() {
        viewModelScope.launch {
            val sources = store.sources().filter { it.enabled && it.kind != SourceKind.LX }
            sources.forEach { source ->
                val songs = withContext(Dispatchers.IO) {
                    runCatching {
                        when (source.kind) {
                            SourceKind.FOLDER -> LocalScanner.scanFolder(getApplication(), source)
                            SourceKind.WEBDAV -> WebDavClient.listAudio(source)
                            else -> emptyList()
                        }
                    }.getOrElse { emptyList() }
                }
                _state.update { current ->
                    current.copy(songsBySource = current.songsBySource + (source.id to songs))
                }
            }
            store.sources().filter { it.kind == SourceKind.LX }.forEach { source ->
                val cached = store.catalog(source.id)
                _state.update { current ->
                    current.copy(songsBySource = current.songsBySource + (source.id to cached))
                }
            }
        }
    }

    fun search(query: String, scope: String = _state.value.searchScope) {
        _state.update { it.copy(searchQuery = query, searchScope = scope, searching = query.isNotBlank()) }
        if (query.isBlank()) {
            _state.update { it.copy(searchSongs = emptyList(), searching = false) }
            return
        }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { runSearch(query, scope) }
            store.rememberSongs(result)
            _state.update { current ->
                val merged = current.songsBySource.toMutableMap()
                result.groupBy { it.sourceId }.forEach { (sid, group) ->
                    if (sid != "local") merged[sid] = (group + merged[sid].orEmpty()).distinctBy { it.id }
                }
                current.copy(searchSongs = result, searching = false, songsBySource = merged)
            }
        }
    }

    fun previewImport(script: String, origin: String) {
        val header = LxHeaderParser.parse(script)
        val error = when {
            header.name.isBlank() -> "没有读到 @name，这不像洛雪音源脚本"
            !LxHeaderParser.looksLikeLxScript(script) -> "脚本缺少洛雪自定义源接口"
            else -> ""
        }
        _state.update {
            it.copy(
                importPreview = ImportPreview(
                    script = script,
                    name = header.name.ifBlank { "未命名音源" },
                    version = header.version,
                    author = header.author,
                    description = header.description,
                    origin = origin,
                    platforms = emptyList(),
                    error = error,
                ),
            )
        }
        if (error.isBlank()) {
            viewModelScope.launch {
                val platforms = withContext(Dispatchers.IO) {
                    runCatching {
                        app.lxRuntime.load("preview", script, header).platforms
                    }.getOrDefault(emptyList())
                }
                _state.update { current ->
                    current.copy(importPreview = current.importPreview?.copy(platforms = platforms))
                }
            }
        }
    }

    fun importFromUrl(url: String) {
        viewModelScope.launch {
            _state.update { it.copy(importing = true, message = "") }
            val normalized = normalizeUrl(url)
            val script = withContext(Dispatchers.IO) {
                runCatching { com.ringsound.app.data.Http.get(normalized) }.getOrElse {
                    _state.update { s -> s.copy(importing = false, message = "下载失败：${it.message}") }
                    return@withContext null
                }
            } ?: return@launch
            _state.update { it.copy(importing = false) }
            previewImport(script, normalized)
        }
    }

    fun importFromText(script: String, origin: String) {
        previewImport(script, origin)
    }

    fun commitImport(useNow: Boolean) {
        val preview = _state.value.importPreview ?: return
        if (preview.error.isNotBlank()) return
        viewModelScope.launch {
            _state.update { it.copy(importing = true) }
            val header = LxHeaderParser.parse(preview.script)
            val id = "lx-" + UUID.randomUUID().toString().take(8)
            val init = withContext(Dispatchers.IO) {
                runCatching { app.lxRuntime.load(id, preview.script, header) }
            }
            val platforms = init.getOrNull()?.platforms ?: preview.platforms
            val source = MusicSource(
                id = id,
                kind = SourceKind.LX,
                name = header.name,
                enabled = true,
                detail = "洛雪音源",
                version = header.version,
                author = header.author,
                description = header.description,
                homepage = header.homepage,
                origin = preview.origin,
                platforms = platforms,
                qualities = init.getOrNull()?.qualities ?: emptyMap(),
                lastError = init.exceptionOrNull()?.message.orEmpty(),
                importedAt = System.currentTimeMillis(),
            )
            store.saveScript(id, preview.script)
            store.saveSources(store.sources() + source)
            if (useNow) store.setCurrentSourceId(id)
            reloadMeta()
            _state.update {
                it.copy(
                    importing = false,
                    importPreview = null,
                    currentSourceId = if (useNow) id else it.currentSourceId,
                    message = if (source.lastError.isBlank()) "已导入 ${source.name}" else "已导入，但脚本初始化失败：${source.lastError}",
                )
            }
        }
    }

    fun addFolder(uri: Uri, name: String) {
        val id = "folder-" + UUID.randomUUID().toString().take(8)
        val source = MusicSource(
            id = id,
            kind = SourceKind.FOLDER,
            name = name.ifBlank { "本地文件夹" },
            detail = "本地文件夹",
            folderUri = uri.toString(),
            importedAt = System.currentTimeMillis(),
        )
        store.saveSources(store.sources() + source)
        reloadMeta()
        refreshRemoteSources()
    }

    fun addWebDav(name: String, url: String, user: String, password: String) {
        val id = "dav-" + UUID.randomUUID().toString().take(8)
        val source = MusicSource(
            id = id,
            kind = SourceKind.WEBDAV,
            name = name.ifBlank { "NAS" },
            detail = "WebDAV",
            webDavUrl = url.trim(),
            webDavUser = user.trim(),
            webDavPassword = password,
            importedAt = System.currentTimeMillis(),
        )
        store.saveSources(store.sources() + source)
        reloadMeta()
        refreshRemoteSources()
    }

    fun clearMessage() {
        _state.update { it.copy(message = "") }
    }

    fun clearPreview() {
        _state.update { it.copy(importPreview = null) }
    }

    private fun reloadMeta() {
        _state.update {
            it.copy(
                sources = store.sources(),
                currentSourceId = store.currentSourceId(),
                localEnabled = store.localEnabled(),
                favorites = store.favorites(),
                historyIds = store.history(),
            )
        }
    }

    private fun runSearch(query: String, scope: String): List<Song> {
        val q = query.trim()
        val sources = enabledSources()
        val targets = if (scope == "all") sources else sources.filter { it.id == scope }
        val out = mutableListOf<Song>()
        targets.forEach { source ->
            when (source.kind) {
                SourceKind.LX -> out += PlatformSearch.search(source.id, source.name, source.platforms, q)
                else -> out += songsOf(source.id).filter { song ->
                    song.title.contains(q, true) || song.artist.contains(q, true) || song.album.contains(q, true)
                }
            }
        }
        return out.distinctBy { it.id }
    }

    fun enabledSources(): List<MusicSource> {
        val list = mutableListOf<MusicSource>()
        if (_state.value.localEnabled) {
            list += MusicSource("local", SourceKind.LOCAL, "本地音乐", true, "手机存储")
        }
        list += _state.value.sources.filter { it.enabled }
        return list
    }

    private fun normalizeUrl(raw: String): String {
        val trimmed = raw.trim()
        return if (trimmed.startsWith("http")) trimmed else "https://$trimmed"
    }
}
