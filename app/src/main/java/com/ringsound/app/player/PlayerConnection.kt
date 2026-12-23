package com.ringsound.app.player

import android.content.ComponentName
import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.MoreExecutors
import com.ringsound.app.data.Song
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

data class PlayerUiState(
    val song: Song? = null,
    val playing: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffle: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val queue: List<Song> = emptyList(),
    val index: Int = 0,
)

class PlayerConnection(private val context: Context) {
    private val _state = MutableStateFlow(PlayerUiState())
    val state: StateFlow<PlayerUiState> = _state

    private var controller: MediaController? = null
    private var queue: List<Song> = emptyList()
    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            publish(player)
        }
    }

    fun connect() {
        if (controller != null) return
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        future.addListener({
            val media = future.get()
            controller = media
            media.addListener(listener)
            publish(media)
        }, MoreExecutors.directExecutor())
    }

    fun play(songs: List<Song>, startIndex: Int) {
        if (songs.isEmpty()) return
        queue = songs
        songs.forEach { SongResolver.remember(it) }
        val items = songs.map { song ->
            PlaybackService.mediaItem(
                songId = song.id,
                uri = SongResolver.resolvePlayUri(song),
                title = song.title,
                artist = song.artist,
                album = song.album,
                artwork = song.coverUri,
            )
        }
        val media = controller ?: return
        media.setMediaItems(items, startIndex.coerceIn(0, items.lastIndex), 0L)
        media.prepare()
        media.play()
        _state.update { it.copy(queue = songs, index = startIndex, song = songs.getOrNull(startIndex)) }
    }

    fun toggle() {
        val media = controller ?: return
        if (media.isPlaying) media.pause() else media.play()
    }

    fun next() {
        controller?.seekToNextMediaItem()
    }

    fun previous() {
        val media = controller ?: return
        if (media.currentPosition > 3000) media.seekTo(0) else media.seekToPreviousMediaItem()
    }

    fun seek(positionMs: Long) {
        controller?.seekTo(positionMs)
    }

    fun toggleShuffle() {
        val media = controller ?: return
        media.shuffleModeEnabled = !media.shuffleModeEnabled
    }

    fun cycleRepeat() {
        val media = controller ?: return
        media.repeatMode = when (media.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }

    fun playIndex(index: Int) {
        val media = controller ?: return
        if (index in queue.indices) {
            media.seekTo(index, 0L)
            media.play()
        }
    }

    fun tick() {
        controller?.let { publish(it) }
    }

    private fun publish(player: Player) {
        val index = player.currentMediaItemIndex.coerceAtLeast(0)
        val song = queue.getOrNull(index)
        _state.value = PlayerUiState(
            song = song,
            playing = player.isPlaying,
            positionMs = player.currentPosition.coerceAtLeast(0L),
            durationMs = player.duration.takeIf { it > 0 } ?: song?.durationMs ?: 0L,
            shuffle = player.shuffleModeEnabled,
            repeatMode = player.repeatMode,
            queue = queue,
            index = index,
        )
    }
}
