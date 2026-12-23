package com.ringsound.app.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import com.ringsound.app.RingSoundApp
import com.ringsound.app.data.LrcParser
import com.ringsound.app.data.MusicSource
import com.ringsound.app.data.PlatformNames
import com.ringsound.app.data.Song
import com.ringsound.app.data.SourceKind
import com.ringsound.app.data.formatClock
import com.ringsound.app.data.formatDuration
import com.ringsound.app.ui.components.BottomNav
import com.ringsound.app.ui.components.CoverArt
import com.ringsound.app.ui.components.EmptyHint
import com.ringsound.app.ui.components.MiniPlayer
import com.ringsound.app.ui.components.RsIcons
import com.ringsound.app.ui.components.SectionHeader
import com.ringsound.app.ui.components.SongRow
import com.ringsound.app.ui.components.SourceChip
import com.ringsound.app.ui.components.listBottomSpace
import com.ringsound.app.ui.theme.DarkBg
import com.ringsound.app.ui.theme.DarkText
import com.ringsound.app.ui.theme.Faint
import com.ringsound.app.ui.theme.Gold
import com.ringsound.app.ui.theme.GoldDeep
import com.ringsound.app.ui.theme.Ink
import com.ringsound.app.ui.theme.Liked
import com.ringsound.app.ui.theme.Line
import com.ringsound.app.ui.theme.LineStrong
import com.ringsound.app.ui.theme.LocalDot
import com.ringsound.app.ui.theme.LxDot
import com.ringsound.app.ui.theme.Muted
import com.ringsound.app.ui.theme.NasDot
import com.ringsound.app.ui.theme.Paper
import com.ringsound.app.ui.theme.PaperRaised
import com.ringsound.app.ui.theme.Sans
import com.ringsound.app.ui.theme.Serif
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.format.TextStyle as JavaTextStyle
import java.util.Locale

private enum class Overlay { None, NowPlaying, AddSource, Queue, Lyrics }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RingSoundRoot(viewModel: AppViewModel) {
    val library by viewModel.state.collectAsState()
    val player = RingSoundApp.instance.player
    val playback by player.state.collectAsState()
    var tab by remember { mutableStateOf("home") }
    var overlay by remember { mutableStateOf(Overlay.None) }
    var switcher by remember { mutableStateOf(false) }
    var recommendSeed by remember { mutableIntStateOf(1) }
    var libraryTab by remember { mutableIntStateOf(0) }
    var sortByName by remember { mutableStateOf(true) }

    LaunchedEffect(playback.playing) {
        while (true) {
            player.tick()
            delay(400)
        }
    }

    val hasMini = playback.song != null && overlay != Overlay.NowPlaying
    Box(Modifier.fillMaxSize().background(Paper)) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Box(Modifier.weight(1f)) {
                when (tab) {
                    "home" -> HomeScreen(
                        viewModel, library, playback.song?.id, hasMini,
                        onSwitch = { switcher = true },
                        onSearch = { tab = "search" },
                        onPlay = { songs, index -> viewModel.play(songs, index) },
                        recommendSeed = recommendSeed,
                        onShuffleRecommend = { recommendSeed++ },
                    )
                    "search" -> SearchScreen(viewModel, library, playback.song?.id, hasMini) { songs, index ->
                        viewModel.play(songs, index)
                    }
                    "library" -> LibraryScreen(
                        viewModel, library, playback.song?.id, hasMini, libraryTab, { libraryTab = it },
                        sortByName, { sortByName = !sortByName },
                        onSwitch = { switcher = true },
                        onSearch = { tab = "search" },
                        onPlay = { songs, index -> viewModel.play(songs, index) },
                    )
                    else -> SourcesScreen(
                        viewModel, library, hasMini,
                        onAdd = { overlay = Overlay.AddSource },
                        onRefresh = {
                            viewModel.refreshLocal()
                            viewModel.refreshRemoteSources()
                        },
                    )
                }
            }
        }

        if (hasMini && overlay == Overlay.None) {
            Column(Modifier.align(Alignment.BottomCenter).padding(bottom = 60.dp)) {
                val song = playback.song!!
                val progress = if (playback.durationMs > 0) playback.positionMs.toFloat() / playback.durationMs else 0f
                MiniPlayer(song, playback.playing, progress, { overlay = Overlay.NowPlaying }, { player.toggle() }, { player.next() })
                Spacer(Modifier.height(8.dp))
            }
        }
        if (overlay != Overlay.NowPlaying && overlay != Overlay.AddSource) {
            Box(Modifier.align(Alignment.BottomCenter).background(Paper)) {
                BottomNav(tab) { tab = it }
            }
        }

        if (overlay == Overlay.NowPlaying && playback.song != null) {
            NowPlayingScreen(
                song = playback.song!!,
                playing = playback.playing,
                position = playback.positionMs,
                duration = playback.durationMs,
                shuffle = playback.shuffle,
                repeatMode = playback.repeatMode,
                liked = playback.song!!.id in library.favorites,
                onClose = { overlay = Overlay.None },
                onToggle = { player.toggle() },
                onNext = { player.next() },
                onPrev = { player.previous() },
                onSeek = { player.seek(it) },
                onShuffle = { player.toggleShuffle() },
                onRepeat = { player.cycleRepeat() },
                onLike = { viewModel.toggleFavorite(playback.song!!) },
                onQueue = { overlay = Overlay.Queue },
                onLyrics = { overlay = Overlay.Lyrics },
            )
        }
        if (overlay == Overlay.AddSource) {
            AddSourceScreen(
                viewModel = viewModel,
                preview = library.importPreview,
                importing = library.importing,
                onClose = {
                    viewModel.clearPreview()
                    overlay = Overlay.None
                },
            )
        }
        if (overlay == Overlay.Queue) {
            QueueSheet(playback.queue, playback.index, onDismiss = { overlay = Overlay.NowPlaying }) { player.playIndex(it) }
        }
        if (overlay == Overlay.Lyrics && playback.song != null) {
            LyricsSheet(playback.song!!, playback.positionMs) { overlay = Overlay.NowPlaying }
        }
        if (switcher) {
            SourceSwitchSheet(
                library = library,
                onDismiss = { switcher = false },
                onSelect = {
                    viewModel.selectSource(it)
                    switcher = false
                },
                onManage = {
                    switcher = false
                    tab = "sources"
                },
                onImport = {
                    switcher = false
                    overlay = Overlay.AddSource
                },
            )
        }
        if (library.message.isNotBlank()) {
            LaunchedEffect(library.message) {
                delay(2400)
                viewModel.clearMessage()
            }
        }
    }
}

@Composable
private fun HomeScreen(
    viewModel: AppViewModel,
    library: LibraryState,
    playingId: String?,
    hasMini: Boolean,
    onSwitch: () -> Unit,
    onSearch: () -> Unit,
    onPlay: (List<Song>, Int) -> Unit,
    recommendSeed: Int,
    onShuffleRecommend: () -> Unit,
) {
    val source = viewModel.currentSource()
    val recent = viewModel.recentSongs(8)
    val added = viewModel.recentlyAdded(20)
    val recommends = viewModel.recommendations(recommendSeed)
    val today = LocalDate.now()
    val week = today.dayOfWeek.getDisplayName(JavaTextStyle.FULL, Locale.CHINA)
    val hour = java.time.LocalTime.now().hour
    val greet = when (hour) {
        in 5..10 -> "早上好"
        in 11..13 -> "中午好"
        in 14..18 -> "下午好"
        else -> "晚上好"
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = listBottomSpace(hasMini))) {
        item {
            Row(
                Modifier.fillMaxWidth().height(48.dp).padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(Modifier.weight(1f), verticalAlignment = Alignment.Bottom) {
                    Text("响声", fontFamily = Serif, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = Ink, letterSpacing = 2.sp)
                    Spacer(Modifier.width(7.dp))
                    Text("RINGSOUND", color = Faint, fontSize = 9.5.sp, letterSpacing = 2.5.sp, fontFamily = Sans)
                }
                SourceChip(source.name, source.kind, onSwitch)
                Spacer(Modifier.width(4.dp))
                Box(Modifier.size(36.dp).clickable(onClick = onSearch), contentAlignment = Alignment.Center) {
                    Icon(RsIcons.Search, "搜索", tint = Color(0xFF3A3632), modifier = Modifier.size(20.dp))
                }
            }
            Column(Modifier.padding(start = 20.dp, top = 14.dp)) {
                Text("${today.monthValue} 月 ${today.dayOfMonth} 日 · $week", color = Faint, fontSize = 11.sp, letterSpacing = 1.5.sp, fontFamily = Sans)
                Text("$greet，听听点什么？", fontFamily = Serif, fontSize = 21.sp, fontWeight = FontWeight.SemiBold, color = Ink, modifier = Modifier.padding(top = 5.dp))
            }
        }
        item { SectionHeader("最近播放", "全部") }
        item {
            if (recent.isEmpty()) EmptyHint("还没有播放记录")
            else Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                recent.forEach { song ->
                    Column(Modifier.width(96.dp).clickable { onPlay(recent, recent.indexOf(song)) }) {
                        CoverArt(song, 96.dp, 10.dp)
                        Text(song.title, fontSize = 12.5.sp, color = Ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 7.dp), fontFamily = Sans)
                        Text(song.artist, fontSize = 11.sp, color = Muted, maxLines = 1, fontFamily = Sans)
                    }
                }
            }
        }
        item { SectionHeader("为你推荐", "换一批", onShuffleRecommend) }
        if (recommends.isEmpty()) {
            item { EmptyHint(if (source.kind == SourceKind.LX) "搜索歌曲后，这里会留下可播放的曲目" else "当前音乐源还没有歌曲") }
        } else {
            itemsIndexed(recommends) { index, pair ->
                Row(
                    Modifier.fillMaxWidth().height(58.dp).clickable { onPlay(pair.second, 0) }.padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("%02d".format(index + 1), fontFamily = Serif, color = Color(0xFFB3ACA3), fontSize = 12.sp, modifier = Modifier.width(16.dp))
                    Spacer(Modifier.width(12.dp))
                    CoverArt(pair.second.firstOrNull(), 42.dp, 8.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(pair.first, color = Ink, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, fontFamily = Sans)
                        Text("${pair.second.size} 首 · ${source.name}", color = Muted, fontSize = 11.sp, fontFamily = Sans)
                    }
                    Icon(RsIcons.Right, null, tint = Color(0xFFB3ACA3), modifier = Modifier.size(16.dp))
                }
            }
        }
        item { SectionHeader("最近添加", "全部") }
        if (added.isEmpty()) {
            item {
                EmptyHint(
                    when (source.kind) {
                        SourceKind.LX -> "洛雪音源没有固定曲库，去搜索页找歌"
                        SourceKind.LOCAL -> "没有扫描到本地音乐，请允许读取音频"
                        else -> "这个来源还没有歌曲"
                    },
                )
            }
        } else {
            items(added, key = { it.id }) { song ->
                SongRow(song, song.id == playingId, showSource = true, onClick = { onPlay(added, added.indexOf(song)) })
            }
        }
    }
}

@Composable
private fun LibraryScreen(
    viewModel: AppViewModel,
    library: LibraryState,
    playingId: String?,
    hasMini: Boolean,
    tab: Int,
    onTab: (Int) -> Unit,
    sortByName: Boolean,
    onSort: () -> Unit,
    onSwitch: () -> Unit,
    onSearch: () -> Unit,
    onPlay: (List<Song>, Int) -> Unit,
) {
    val source = viewModel.currentSource()
    val songs = viewModel.currentSongs().let { list ->
        if (sortByName) list.sortedBy { it.title } else list.sortedByDescending { it.dateAdded }
    }
    val tabs = listOf("歌曲", "专辑", "歌手", "文件夹")
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().height(48.dp).padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("曲库", fontFamily = Serif, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = Ink, modifier = Modifier.weight(1f))
            SourceChip(source.name, source.kind, onSwitch)
            Box(Modifier.size(36.dp).clickable(onClick = onSearch), contentAlignment = Alignment.Center) {
                Icon(RsIcons.Search, null, tint = Color(0xFF3A3632), modifier = Modifier.size(20.dp))
            }
        }
        Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(22.dp)) {
            tabs.forEachIndexed { index, label ->
                Column(Modifier.clickable { onTab(index) }.padding(top = 10.dp, bottom = 9.dp)) {
                    Text(label, color = if (tab == index) Ink else Muted, fontSize = 13.sp, fontWeight = if (tab == index) FontWeight.SemiBold else FontWeight.Medium, fontFamily = Sans)
                    Spacer(Modifier.height(8.dp))
                    Box(Modifier.height(1.5.dp).width(28.dp).background(if (tab == index) Gold else Color.Transparent))
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(Line))
        if (tab == 0) {
            Row(Modifier.padding(horizontal = 20.dp, vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickCard("我喜欢", "${viewModel.favoriteSongs().size} 首", RsIcons.Heart, Modifier.weight(1f)) {
                    val fav = viewModel.favoriteSongs()
                    if (fav.isNotEmpty()) onPlay(fav, 0)
                }
                QuickCard("最近播放", "${viewModel.recentSongs(200).size} 首", RsIcons.History, Modifier.weight(1f)) {
                    val recent = viewModel.recentSongs(200)
                    if (recent.isNotEmpty()) onPlay(recent, 0)
                }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier.height(30.dp).clip(RoundedCornerShape(15.dp)).background(Ink).clickable { if (songs.isNotEmpty()) onPlay(songs, 0) }.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(RsIcons.Play, null, tint = Paper, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("播放全部", color = Paper, fontSize = 12.sp, fontFamily = Sans)
                }
                Spacer(Modifier.width(10.dp))
                Text("${songs.size} 首", color = Muted, fontSize = 11.5.sp, modifier = Modifier.weight(1f), fontFamily = Sans)
                Row(Modifier.clickable(onClick = onSort), verticalAlignment = Alignment.CenterVertically) {
                    Icon(RsIcons.Sort, null, tint = Color(0xFF6E6861), modifier = Modifier.size(15.dp))
                    Text(if (sortByName) "按名称" else "按添加", color = Color(0xFF6E6861), fontSize = 11.5.sp, fontFamily = Sans)
                }
            }
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = listBottomSpace(hasMini))) {
            when (tab) {
                0 -> {
                    if (songs.isEmpty()) item { EmptyHint(emptyLibraryText(source)) }
                    items(songs, key = { it.id }) { song ->
                        SongRow(song, song.id == playingId, false, onClick = { onPlay(songs, songs.indexOf(song)) })
                    }
                }
                1 -> items(viewModel.albums()) { album ->
                    GroupRow(album.name, "${album.artist} · ${album.songs.size} 首", album.songs.firstOrNull()) {
                        onPlay(album.songs, 0)
                    }
                }
                2 -> items(viewModel.artists()) { artist ->
                    GroupRow(artist.name, "${artist.songs.size} 首", artist.songs.firstOrNull()) {
                        onPlay(artist.songs, 0)
                    }
                }
                else -> items(viewModel.folders()) { folder ->
                    GroupRow(folder.path.substringAfterLast('/').ifBlank { folder.path }, "${folder.songs.size} 首", folder.songs.firstOrNull()) {
                        onPlay(folder.songs, 0)
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchScreen(
    viewModel: AppViewModel,
    library: LibraryState,
    playingId: String?,
    hasMini: Boolean,
    onPlay: (List<Song>, Int) -> Unit,
) {
    val scopes = buildList {
        add("all" to "全部已启用")
        viewModel.enabledSources().forEach { add(it.id to it.name) }
    }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().height(52.dp).padding(start = 10.dp, end = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.weight(1f).height(42.dp).clip(RoundedCornerShape(21.dp)).background(PaperRaised).border(1.dp, Color(0xFFE0DBD2), RoundedCornerShape(21.dp)).padding(horizontal = 14.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(RsIcons.Search, null, tint = Muted, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    BasicTextField(
                        value = library.searchQuery,
                        onValueChange = { viewModel.search(it, library.searchScope) },
                        singleLine = true,
                        textStyle = TextStyle(color = Ink, fontSize = 14.sp, fontFamily = Sans, fontWeight = FontWeight.Medium),
                        modifier = Modifier.weight(1f),
                        decorationBox = { inner ->
                            if (library.searchQuery.isEmpty()) Text("搜索歌曲、歌手", color = Faint, fontSize = 14.sp, fontFamily = Sans)
                            inner()
                        },
                    )
                    if (library.searchQuery.isNotEmpty()) {
                        Icon(RsIcons.Close, null, tint = Muted, modifier = Modifier.size(16.dp).clickable { viewModel.search("") })
                    }
                }
            }
        }
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            scopes.forEach { (id, label) ->
                val on = library.searchScope == id
                Column(Modifier.clickable { viewModel.search(library.searchQuery, id) }.padding(vertical = 9.dp)) {
                    Text(label, color = if (on) Ink else Muted, fontSize = 12.5.sp, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium, fontFamily = Sans)
                    Spacer(Modifier.height(8.dp))
                    Box(Modifier.height(1.5.dp).fillMaxWidth().background(if (on) Gold else Color.Transparent))
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(Line))
        val songs = library.searchSongs
        val artists = songs.groupBy { it.artist }.entries.take(6)
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = listBottomSpace(hasMini))) {
            item {
                Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("单曲", fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = Ink, fontFamily = Sans)
                    Text(
                        if (library.searching) "搜索中" else "${songs.size} 个结果",
                        color = Muted,
                        fontSize = 11.sp,
                        fontFamily = Sans,
                    )
                }
            }
            if (library.searchQuery.isNotBlank() && songs.isEmpty() && !library.searching) {
                item { EmptyHint("没有找到相关歌曲") }
            }
            items(songs, key = { it.id }) { song ->
                SongRow(song, song.id == playingId, showSource = true, onClick = { onPlay(songs, songs.indexOf(song)) })
            }
            if (artists.isNotEmpty()) {
                item { SectionHeader("歌手") }
                items(artists.toList()) { entry ->
                    Row(Modifier.fillMaxWidth().clickable { onPlay(entry.value, 0) }.padding(horizontal = 20.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        CoverArt(entry.value.first(), 40.dp, 20.dp)
                        Spacer(Modifier.width(11.dp))
                        Column {
                            Text(entry.key, color = Ink, fontSize = 13.5.sp, fontFamily = Sans)
                            Text("歌手 · ${entry.value.first().sourceName} · ${entry.value.size} 首", color = Muted, fontSize = 11.sp, fontFamily = Sans)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SourcesScreen(
    viewModel: AppViewModel,
    library: LibraryState,
    hasMini: Boolean,
    onAdd: () -> Unit,
    onRefresh: () -> Unit,
) {
    val current = viewModel.currentSource()
    val songs = viewModel.songsOf(current.id)
    val albums = songs.map { it.album }.distinct().size
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = listBottomSpace(hasMini))) {
        item {
            Row(Modifier.fillMaxWidth().height(48.dp).padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("音乐源", fontFamily = Serif, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = Ink, modifier = Modifier.weight(1f))
                Box(Modifier.size(36.dp).clickable(onClick = onRefresh), contentAlignment = Alignment.Center) {
                    Icon(RsIcons.Refresh, null, tint = Color(0xFF3A3632), modifier = Modifier.size(18.dp))
                }
            }
            Column(
                Modifier.padding(horizontal = 20.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Ink).padding(16.dp),
            ) {
                Text("当前使用", color = Liked, fontSize = 10.sp, letterSpacing = 2.sp, fontFamily = Sans)
                Text(current.name, color = Color(0xFFF3EEE7), fontFamily = Serif, fontSize = 20.sp, modifier = Modifier.padding(top = 6.dp))
                Text(current.detail.ifBlank { current.kind.name }, color = Color(0xFFB8ADA4), fontSize = 11.5.sp, modifier = Modifier.padding(top = 5.dp), fontFamily = Sans)
                Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                    Stat("${songs.size}", "首歌曲")
                    Stat("$albums", "张专辑")
                    Stat(if (library.scanning) "扫描中" else "已就绪", "曲库")
                }
            }
        }
        item { GroupLabel("本地") }
        item {
            SourceManageRow(
                title = "本地音乐",
                subtitle = "手机存储 · ${viewModel.songsOf("local").size} 首",
                kind = SourceKind.LOCAL,
                current = library.currentSourceId == "local",
                enabled = library.localEnabled,
                onUse = { viewModel.selectSource("local") },
                onToggle = { viewModel.setSourceEnabled("local", !library.localEnabled) },
            )
        }
        item { GroupLabel("洛雪音源", "已导入 ${library.sources.count { it.kind == SourceKind.LX }} 个") }
        items(library.sources.filter { it.kind == SourceKind.LX }, key = { it.id }) { source ->
            SourceManageRow(
                title = source.name,
                subtitle = if (source.enabled) source.platforms.joinToString(" ") { PlatformNames.label(it) }.ifBlank { "洛雪音源" } else "已停用 · ${source.origin.ifBlank { "本地导入" }}",
                kind = SourceKind.LX,
                current = library.currentSourceId == source.id,
                enabled = source.enabled,
                version = source.version,
                onUse = { viewModel.selectSource(source.id) },
                onToggle = { viewModel.setSourceEnabled(source.id, !source.enabled) },
                onDelete = { viewModel.deleteSource(source.id) },
            )
        }
        item { GroupLabel("其他来源") }
        items(library.sources.filter { it.kind != SourceKind.LX }, key = { it.id }) { source ->
            SourceManageRow(
                title = source.name,
                subtitle = "${source.detail} · ${viewModel.songsOf(source.id).size} 首",
                kind = source.kind,
                current = library.currentSourceId == source.id,
                enabled = source.enabled,
                onUse = { viewModel.selectSource(source.id) },
                onToggle = { viewModel.setSourceEnabled(source.id, !source.enabled) },
                onDelete = { viewModel.deleteSource(source.id) },
            )
        }
        item {
            Row(
                Modifier.fillMaxWidth().clickable(onClick = onAdd).padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(36.dp).border(1.dp, Color(0xFFCDBFA8), RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
                    Icon(RsIcons.Plus, null, tint = GoldDeep, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("添加音乐源", color = GoldDeep, fontSize = 13.5.sp, fontFamily = Sans)
                    Text("导入洛雪音源链接或本地 .js 文件，也可添加本地文件夹", color = Muted, fontSize = 11.sp, fontFamily = Sans)
                }
                Icon(RsIcons.Right, null, tint = Color(0xFFB3ACA3), modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun AddSourceScreen(
    viewModel: AppViewModel,
    preview: ImportPreview?,
    importing: Boolean,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var mode by remember { mutableStateOf("url") }
    var url by remember { mutableStateOf("") }
    var folderName by remember { mutableStateOf("") }
    var davName by remember { mutableStateOf("家庭 NAS") }
    var davUrl by remember { mutableStateOf("") }
    var davUser by remember { mutableStateOf("") }
    var davPass by remember { mutableStateOf("") }
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
            viewModel.importFromText(text, uri.lastPathSegment ?: "本地文件")
        }
    }
    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            viewModel.addFolder(uri, folderName.ifBlank { "本地文件夹" })
            onClose()
        }
    }
    Column(Modifier.fillMaxSize().background(Paper).statusBarsPadding().verticalScroll(rememberScrollState())) {
        Row(Modifier.height(48.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(36.dp).clickable(onClick = onClose), contentAlignment = Alignment.Center) {
                Icon(RsIcons.Back, null, tint = Ink, modifier = Modifier.size(20.dp))
            }
            Text("添加音乐源", fontFamily = Serif, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = Ink)
        }
        Text("导入洛雪音源", color = Color(0xFF9A948C), fontSize = 10.5.sp, letterSpacing = 1.2.sp, modifier = Modifier.padding(start = 20.dp, top = 18.dp, bottom = 8.dp), fontFamily = Sans)
        WayCard("在线链接导入", "粘贴洛雪音源 .js 链接，自动读取脚本信息", mode == "url", RsIcons.Link) { mode = "url" }
        WayCard("从本地文件导入", "选择手机中的 .js 音源脚本", mode == "file", RsIcons.Folder) { mode = "file" }
        if (mode == "url") {
            Row(
                Modifier.padding(horizontal = 20.dp, vertical = 10.dp).fillMaxWidth().height(44.dp).clip(RoundedCornerShape(12.dp)).border(1.dp, Color(0xFFD6D0C7), RoundedCornerShape(12.dp)).background(Color.White).padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicTextField(
                    value = url,
                    onValueChange = { url = it },
                    singleLine = true,
                    textStyle = TextStyle(fontSize = 12.sp, color = Ink, fontFamily = Sans),
                    modifier = Modifier.weight(1f),
                    decorationBox = { inner ->
                        if (url.isEmpty()) Text("https://raw.githubusercontent.com/…/latest.js", color = Faint, fontSize = 11.5.sp, maxLines = 1)
                        inner()
                    },
                )
                Text("粘贴", modifier = Modifier.clip(RoundedCornerShape(9.dp)).background(Color(0xFFF1EEE8)).clickable {
                    url = clipboard.getText()?.text.orEmpty()
                }.padding(horizontal = 11.dp, vertical = 7.dp), fontSize = 11.5.sp, color = Ink, fontFamily = Sans)
            }
            Text("支持 GitHub 原始链接与加速链接", color = Color(0xFF9A948C), fontSize = 10.5.sp, modifier = Modifier.padding(horizontal = 22.dp), fontFamily = Sans)
            PillButton(if (importing) "读取中" else "读取脚本", filled = true, modifier = Modifier.padding(20.dp)) {
                if (url.isNotBlank()) viewModel.importFromUrl(url)
            }
        } else {
            Box(
                Modifier.padding(20.dp).fillMaxWidth().height(64.dp).border(1.dp, Color(0xFFCDBFA8), RoundedCornerShape(14.dp)).clickable {
                    filePicker.launch(arrayOf("application/javascript", "text/javascript", "text/plain", "*/*"))
                },
                contentAlignment = Alignment.Center,
            ) { Text("选择 .js 音源脚本", color = GoldDeep, fontSize = 12.5.sp, fontFamily = Sans) }
        }
        preview?.let { item ->
            Text("解析结果", color = Color(0xFF9A948C), fontSize = 10.5.sp, modifier = Modifier.padding(start = 20.dp, top = 8.dp, bottom = 8.dp), fontFamily = Sans)
            Column(Modifier.padding(horizontal = 20.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).border(1.dp, LineStrong, RoundedCornerShape(16.dp)).background(PaperRaised).padding(16.dp)) {
                Text(if (item.error.isBlank()) "已识别为洛雪音源脚本" else item.error, color = if (item.error.isBlank()) LocalDot else Color(0xFFB8685A), fontSize = 10.5.sp, fontFamily = Sans)
                Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(40.dp).clip(RoundedCornerShape(11.dp)).background(Ink), contentAlignment = Alignment.Center) {
                        Icon(RsIcons.Code, null, tint = Paper, modifier = Modifier.size(19.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(item.name, fontFamily = Serif, fontSize = 18.sp, color = Ink)
                    if (item.version.isNotBlank()) Text("版本 v${item.version}", color = Muted, fontSize = 11.sp, modifier = Modifier.padding(start = 6.dp), fontFamily = Sans)
                }
                if (item.platforms.isNotEmpty()) {
                    Text("支持平台  " + item.platforms.joinToString("  ") { PlatformNames.label(it) }, color = Muted, fontSize = 11.5.sp, modifier = Modifier.padding(top = 12.dp), fontFamily = Sans)
                }
                Text("来源  ${item.origin}", color = Muted, fontSize = 11.5.sp, modifier = Modifier.padding(top = 6.dp), fontFamily = Sans, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text("@name ${item.name} · @version ${item.version.ifBlank { "未标注" }}", color = Muted, fontSize = 11.5.sp, modifier = Modifier.padding(top = 4.dp), fontFamily = Sans)
            }
            if (item.error.isBlank()) {
                Row(Modifier.padding(20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PillButton("仅导入", filled = false, modifier = Modifier.weight(1f)) {
                        viewModel.commitImport(false)
                        onClose()
                    }
                    PillButton("导入并使用", filled = true, modifier = Modifier.weight(1.4f)) {
                        viewModel.commitImport(true)
                        onClose()
                    }
                }
            }
        }
        Text("其他方式", color = Color(0xFF9A948C), fontSize = 10.5.sp, modifier = Modifier.padding(start = 20.dp, top = 8.dp, bottom = 8.dp), fontFamily = Sans)
        Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SmallAction("本地文件夹", Modifier.weight(1f)) { folderPicker.launch(null) }
        }
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("NAS / WebDAV", color = Ink, fontSize = 13.sp, fontFamily = Sans)
            MiniField(davName, { davName = it }, "名称")
            MiniField(davUrl, { davUrl = it }, "https://nas.example/dav")
            MiniField(davUser, { davUser = it }, "用户名，可留空")
            MiniField(davPass, { davPass = it }, "密码，可留空")
            PillButton("添加 WebDAV", filled = false) {
                if (davUrl.isNotBlank()) {
                    viewModel.addWebDav(davName, davUrl, davUser, davPass)
                    onClose()
                }
            }
        }
        Text("洛雪音源为第三方 JavaScript 脚本，导入前请确认来源可信。", color = Color(0xFFA39D95), fontSize = 10.5.sp, modifier = Modifier.padding(horizontal = 22.dp, vertical = 8.dp), fontFamily = Sans)
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun NowPlayingScreen(
    song: Song,
    playing: Boolean,
    position: Long,
    duration: Long,
    shuffle: Boolean,
    repeatMode: Int,
    liked: Boolean,
    onClose: () -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onSeek: (Long) -> Unit,
    onShuffle: () -> Unit,
    onRepeat: () -> Unit,
    onLike: () -> Unit,
    onQueue: () -> Unit,
    onLyrics: () -> Unit,
) {
    var lyricLines by remember(song.id) { mutableStateOf(emptyList<com.ringsound.app.data.LyricLine>()) }
    LaunchedEffect(song.id) {
        lyricLines = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            loadLyrics(song)
        }
    }
    val index = LrcParser.lineIndex(lyricLines, position)
    Column(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF3A2E2C), Color(0xFF241D1C), DarkBg))).statusBarsPadding(),
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clickable(onClick = onClose), contentAlignment = Alignment.Center) {
                Icon(RsIcons.Down, null, tint = DarkText, modifier = Modifier.size(20.dp))
            }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("正在播放", color = Color(0xFFB8ADA4), fontSize = 10.sp, letterSpacing = 3.sp, fontFamily = Sans)
                Text(song.sourceName, color = Color(0xFFE3D9CF), fontSize = 11.5.sp, fontFamily = Sans)
            }
            Spacer(Modifier.size(40.dp))
        }
        Box(Modifier.fillMaxWidth().padding(top = 24.dp), contentAlignment = Alignment.Center) {
            CoverArt(song, 292.dp, 18.dp)
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 28.dp), verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Text(song.title, color = DarkText, fontFamily = Serif, fontSize = 23.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(song.subtitle, color = Color(0xFFB8ADA4), fontSize = 12.5.sp, modifier = Modifier.padding(top = 6.dp), fontFamily = Sans)
            }
            Box(Modifier.size(38.dp).clickable(onClick = onLike), contentAlignment = Alignment.Center) {
                Icon(if (liked) RsIcons.HeartFill else RsIcons.Heart, null, tint = if (liked) Liked else Color(0xFFE3D9CF), modifier = Modifier.size(20.dp))
            }
        }
        val slider = if (duration > 0) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f
        Slider(
            value = slider,
            onValueChange = { onSeek((it * duration).toLong()) },
            modifier = Modifier.padding(horizontal = 24.dp),
            colors = SliderDefaults.colors(thumbColor = Color(0xFFF4EBDD), activeTrackColor = Color(0xFFE8DCCB), inactiveTrackColor = Color.White.copy(alpha = 0.16f)),
        )
        Row(Modifier.fillMaxWidth().padding(horizontal = 32.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatClock(position), color = Color(0xFF9E938A), fontSize = 10.5.sp, fontFamily = Sans)
            Text(formatClock(duration), color = Color(0xFF9E938A), fontSize = 10.5.sp, fontFamily = Sans)
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 36.dp, vertical = 18.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Icon(RsIcons.Shuffle, null, tint = if (shuffle) Liked else Color(0xFFB8ADA4), modifier = Modifier.size(22.dp).clickable(onClick = onShuffle))
            Icon(RsIcons.Prev, null, tint = DarkText, modifier = Modifier.size(28.dp).clickable(onClick = onPrev))
            Box(Modifier.size(66.dp).border(1.dp, Color(0xB3F4EBDD), CircleShape).clickable(onClick = onToggle), contentAlignment = Alignment.Center) {
                Icon(if (playing) RsIcons.Pause else RsIcons.Play, null, tint = Color(0xFFF4EBDD), modifier = Modifier.size(28.dp))
            }
            Icon(RsIcons.Next, null, tint = DarkText, modifier = Modifier.size(28.dp).clickable(onClick = onNext))
            Icon(RsIcons.Repeat, null, tint = if (repeatMode != Player.REPEAT_MODE_OFF) Liked else Color(0xFFB8ADA4), modifier = Modifier.size(22.dp).clickable(onClick = onRepeat))
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = 32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(lyricLines.getOrNull(index - 1)?.text ?: " ", color = Color.White.copy(alpha = 0.38f), fontFamily = Serif, fontSize = 12.5.sp, maxLines = 1)
            Text(lyricLines.getOrNull(index)?.text ?: "暂无歌词", color = Color(0xFFF1E6D8), fontFamily = Serif, fontSize = 16.sp, modifier = Modifier.padding(top = 10.dp), maxLines = 2)
            Text(lyricLines.getOrNull(index + 1)?.text ?: " ", color = Color.White.copy(alpha = 0.38f), fontFamily = Serif, fontSize = 12.5.sp, modifier = Modifier.padding(top = 10.dp), maxLines = 1)
            Text("查看完整歌词", color = Color(0xFFB8ADA4), fontSize = 11.sp, modifier = Modifier.padding(top = 16.dp).clickable(onClick = onLyrics), fontFamily = Sans)
        }
        Spacer(Modifier.weight(1f))
        Row(Modifier.fillMaxWidth().padding(bottom = 28.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            BottomAction(RsIcons.Device, "播放设备") {}
            BottomAction(RsIcons.Lyrics, "歌词", onLyrics)
            BottomAction(RsIcons.Queue, "播放队列", onQueue)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SourceSwitchSheet(
    library: LibraryState,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit,
    onManage: () -> Unit,
    onImport: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = PaperRaised, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 28.dp)) {
            Text("切换音乐源", fontFamily = Serif, fontSize = 18.sp, color = Ink)
            Text("切换后，首页、曲库和搜索都会显示该音乐源的内容", color = Muted, fontSize = 11.5.sp, modifier = Modifier.padding(top = 4.dp, bottom = 8.dp), fontFamily = Sans)
            Text("本地", color = Color(0xFF9A948C), fontSize = 10.5.sp, letterSpacing = 1.2.sp, modifier = Modifier.padding(top = 8.dp), fontFamily = Sans)
            SwitchRow("本地音乐", "手机存储", SourceKind.LOCAL, library.currentSourceId == "local", library.localEnabled) { onSelect("local") }
            Text("洛雪音源", color = Color(0xFF9A948C), fontSize = 10.5.sp, modifier = Modifier.padding(top = 12.dp), fontFamily = Sans)
            library.sources.filter { it.kind == SourceKind.LX }.forEach { source ->
                SwitchRow(source.name, source.platforms.joinToString(" · ") { PlatformNames.label(it) }.ifBlank { "洛雪音源" }, SourceKind.LX, library.currentSourceId == source.id, source.enabled) {
                    if (source.enabled) onSelect(source.id)
                }
            }
            val others = library.sources.filter { it.kind != SourceKind.LX }
            if (others.isNotEmpty()) {
                Text("其他来源", color = Color(0xFF9A948C), fontSize = 10.5.sp, modifier = Modifier.padding(top = 12.dp), fontFamily = Sans)
                others.forEach { source ->
                    SwitchRow(source.name, source.detail, source.kind, library.currentSourceId == source.id, source.enabled) {
                        if (source.enabled) onSelect(source.id)
                    }
                }
            }
            Row(Modifier.padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PillButton("管理音乐源", false, Modifier.weight(1f), onManage)
                PillButton("导入洛雪音源", true, Modifier.weight(1f), onImport)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QueueSheet(queue: List<Song>, index: Int, onDismiss: () -> Unit, onPlay: (Int) -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = PaperRaised) {
        Text("播放队列", fontFamily = Serif, fontSize = 18.sp, color = Ink, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
        LazyColumn(Modifier.height(420.dp)) {
            itemsIndexed(queue) { i, song ->
                SongRow(song, i == index, false, onClick = { onPlay(i) })
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LyricsSheet(song: Song, position: Long, onDismiss: () -> Unit) {
    var lines by remember { mutableStateOf(emptyList<com.ringsound.app.data.LyricLine>()) }
    LaunchedEffect(song.id) {
        lines = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { loadLyrics(song) }
    }
    val current = LrcParser.lineIndex(lines, position)
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = PaperRaised) {
        Text(song.title, fontFamily = Serif, fontSize = 18.sp, modifier = Modifier.padding(horizontal = 20.dp), color = Ink)
        LazyColumn(Modifier.height(460.dp).padding(top = 8.dp)) {
            if (lines.isEmpty()) item { EmptyHint("暂无歌词") }
            itemsIndexed(lines) { i, line ->
                Text(
                    line.text,
                    color = if (i == current) GoldDeep else Muted,
                    fontFamily = Serif,
                    fontSize = if (i == current) 16.sp else 14.sp,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                )
            }
        }
    }
}

private fun loadLyrics(song: Song): List<com.ringsound.app.data.LyricLine> {
    if (song.sourceKind == SourceKind.LX) {
        val app = RingSoundApp.instance
        val source = app.store.sources().firstOrNull { it.id == song.sourceId } ?: return emptyList()
        val script = app.store.readScript(source.id) ?: return emptyList()
        return runCatching {
            if (app.lxRuntime.loadedSourceId != source.id) {
                app.lxRuntime.load(source.id, script, com.ringsound.app.lx.LxHeaderParser.parse(script))
            }
            val raw = app.lxRuntime.lyric(song)
            LrcParser.parse(raw)
        }.getOrDefault(emptyList())
    }
    return emptyList()
}

@Composable
private fun QuickCard(title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier.clip(RoundedCornerShape(12.dp)).border(1.dp, LineStrong, RoundedCornerShape(12.dp)).background(PaperRaised).clickable(onClick = onClick).padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(32.dp).clip(RoundedCornerShape(9.dp)).background(Color(0xFFF1EEE8)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = Color(0xFF3A3632), modifier = Modifier.size(17.dp))
        }
        Spacer(Modifier.width(10.dp))
        Column {
            Text(title, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = Ink, fontFamily = Sans)
            Text(subtitle, fontSize = 10.5.sp, color = Muted, fontFamily = Sans)
        }
    }
}

@Composable
private fun GroupRow(title: String, subtitle: String, song: Song?, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        CoverArt(song, 42.dp, 8.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = Ink, fontSize = 13.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, fontFamily = Sans)
            Text(subtitle, color = Muted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, fontFamily = Sans)
        }
    }
}

@Composable
private fun SourceManageRow(
    title: String,
    subtitle: String,
    kind: SourceKind,
    current: Boolean,
    enabled: Boolean,
    version: String = "",
    onUse: () -> Unit,
    onToggle: () -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(if (current) Ink else Color(0xFFF1EEE8)).border(1.dp, if (current) Ink else LineStrong, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(if (kind == SourceKind.LX) RsIcons.Code else if (kind == SourceKind.LOCAL) RsIcons.Folder else RsIcons.Cloud, null, tint = if (current) Paper else Ink, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f).clickable(onClick = onUse)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, color = if (enabled) Ink else Muted, fontSize = 13.5.sp, fontFamily = Sans)
                if (version.isNotBlank()) Text(" v$version", color = Muted, fontSize = 10.sp, fontFamily = Sans)
                if (current) Text("  当前", color = GoldDeep, fontSize = 10.sp, fontFamily = Sans)
            }
            Text(subtitle, color = Muted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, fontFamily = Sans)
        }
        if (!current && enabled) {
            Text("使用", color = Ink, fontSize = 11.5.sp, modifier = Modifier.border(1.dp, Color(0xFFD6D0C7), RoundedCornerShape(13.dp)).clickable(onClick = onUse).padding(horizontal = 11.dp, vertical = 5.dp), fontFamily = Sans)
            Spacer(Modifier.width(8.dp))
        }
        Box(
            Modifier.width(38.dp).height(22.dp).clip(RoundedCornerShape(11.dp)).background(if (enabled) Ink else Color(0xFFE4DFD7)).clickable(onClick = onToggle),
        ) {
            Box(Modifier.align(if (enabled) Alignment.CenterEnd else Alignment.CenterStart).padding(3.dp).size(16.dp).clip(CircleShape).background(Paper))
        }
        if (onDelete != null) {
            Spacer(Modifier.width(6.dp))
            Icon(RsIcons.Close, "删除", tint = Faint, modifier = Modifier.size(16.dp).clickable(onClick = onDelete))
        }
    }
}

@Composable
private fun SwitchRow(title: String, subtitle: String, kind: SourceKind, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(enabled = enabled, onClick = onClick).padding(vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(if (selected) Ink else Color(0xFFF1EEE8)), contentAlignment = Alignment.Center) {
            Icon(if (kind == SourceKind.LX) RsIcons.Code else RsIcons.Folder, null, tint = if (selected) Paper else Ink, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = if (enabled) Ink else Muted, fontSize = 13.5.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium, fontFamily = Sans)
            Text(if (enabled) subtitle else "已停用", color = Muted, fontSize = 11.sp, fontFamily = Sans)
        }
        Box(
            Modifier.size(18.dp).clip(CircleShape).then(if (selected) Modifier.background(Gold) else Modifier.border(1.dp, Color(0xFFC9C2B8), CircleShape)),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) Icon(RsIcons.Check, null, tint = Color.White, modifier = Modifier.size(11.dp))
        }
    }
}

@Composable private fun Stat(value: String, label: String) {
    Row(verticalAlignment = Alignment.Bottom) {
        Text(value, color = Color(0xFFF3EEE7), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, fontFamily = Sans)
        Text(label, color = Color(0xFF9E938A), fontSize = 10.5.sp, modifier = Modifier.padding(start = 4.dp), fontFamily = Sans)
    }
}

@Composable private fun GroupLabel(title: String, extra: String = "") {
    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(title, color = Color(0xFF3A3632), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = Sans)
        if (extra.isNotBlank()) Text(extra, color = Muted, fontSize = 11.sp, fontFamily = Sans)
    }
}

@Composable private fun WayCard(title: String, subtitle: String, on: Boolean, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Row(
        Modifier.padding(horizontal = 20.dp, vertical = 4.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp)).border(1.dp, if (on) Ink else LineStrong, RoundedCornerShape(14.dp)).background(PaperRaised).clickable(onClick = onClick).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(if (on) Ink else Color(0xFFF1EEE8)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = if (on) Paper else Ink, modifier = Modifier.size(17.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = Ink, fontSize = 13.5.sp, fontFamily = Sans)
            Text(subtitle, color = Muted, fontSize = 11.sp, fontFamily = Sans)
        }
    }
}

@Composable private fun PillButton(text: String, filled: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier.height(42.dp).clip(RoundedCornerShape(21.dp)).background(if (filled) Ink else Color.Transparent).border(1.dp, if (filled) Ink else Color(0xFFD6D0C7), RoundedCornerShape(21.dp)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = if (filled) Paper else Ink, fontSize = 13.sp, fontFamily = Sans)
    }
}

@Composable private fun SmallAction(text: String, modifier: Modifier, onClick: () -> Unit) {
    Box(modifier.height(40.dp).clip(RoundedCornerShape(12.dp)).border(1.dp, LineStrong, RoundedCornerShape(12.dp)).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Text(text, color = Color(0xFF6E6861), fontSize = 12.sp, fontFamily = Sans)
    }
}

@Composable private fun MiniField(value: String, onChange: (String) -> Unit, hint: String) {
    BasicTextField(
        value = value,
        onValueChange = onChange,
        singleLine = true,
        textStyle = TextStyle(color = Ink, fontSize = 13.sp, fontFamily = Sans),
        modifier = Modifier.fillMaxWidth().height(42.dp).clip(RoundedCornerShape(12.dp)).border(1.dp, LineStrong, RoundedCornerShape(12.dp)).background(Color.White).padding(horizontal = 12.dp, vertical = 12.dp),
        decorationBox = { inner ->
            if (value.isEmpty()) Text(hint, color = Faint, fontSize = 12.sp, fontFamily = Sans)
            inner()
        },
    )
}

@Composable private fun BottomAction(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Column(Modifier.clickable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, label, tint = Color(0xFFB8ADA4), modifier = Modifier.size(20.dp))
        Text(label, color = Color(0xFFB8ADA4), fontSize = 10.sp, modifier = Modifier.padding(top = 5.dp), fontFamily = Sans)
    }
}

private fun emptyLibraryText(source: MusicSource): String = when (source.kind) {
    SourceKind.LX -> "洛雪音源通过搜索获取歌曲，播放过的曲目会留在这里"
    SourceKind.LOCAL -> "还没有本地歌曲。请授予音频读取权限后下拉刷新音乐源页。"
    else -> "这个来源还没有扫描到歌曲"
}
