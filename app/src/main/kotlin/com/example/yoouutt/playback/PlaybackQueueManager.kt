package com.example.yoouutt.playback

import com.example.yoouutt.data.model.PlaylistContext
import com.example.yoouutt.data.model.VideoItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class PlaybackQueueManager {
    private val _playlistContext = MutableStateFlow<PlaylistContext?>(null)
    val playlistContext: StateFlow<PlaylistContext?> = _playlistContext.asStateFlow()

    fun setPlaylist(context: PlaylistContext, index: Int): VideoItem? {
        if (index !in context.videos.indices) return null
        val updatedContext = context.copy(currentIndex = index)
        _playlistContext.value = updatedContext
        return updatedContext.videos[index]
    }

    fun getNextTarget(): Pair<PlaylistContext, VideoItem>? {
        val current = _playlistContext.value ?: return null
        val nextIndex = current.currentIndex + 1
        if (nextIndex !in current.videos.indices) return null
        val updatedContext = current.copy(currentIndex = nextIndex)
        _playlistContext.value = updatedContext
        return Pair(updatedContext, updatedContext.videos[nextIndex])
    }

    fun peekNextTarget(): VideoItem? {
        val current = _playlistContext.value ?: return null
        val nextIndex = current.currentIndex + 1
        if (nextIndex !in current.videos.indices) return null
        return current.videos[nextIndex]
    }

    fun getPreviousTarget(): Pair<PlaylistContext, VideoItem>? {
        val current = _playlistContext.value ?: return null
        val prevIndex = current.currentIndex - 1
        if (prevIndex !in current.videos.indices) return null
        val updatedContext = current.copy(currentIndex = prevIndex)
        _playlistContext.value = updatedContext
        return Pair(updatedContext, updatedContext.videos[prevIndex])
    }

    fun enqueue(video: VideoItem, currentPlayingVideo: VideoItem? = null): Int {
        val current = _playlistContext.value
        if (current != null && current.videos.isNotEmpty()) {
            val updatedVideos = current.videos.toMutableList().apply { add(video) }
            _playlistContext.value = current.copy(videos = updatedVideos)
            return updatedVideos.size
        } else if (currentPlayingVideo != null) {
            val newVideos = listOf(currentPlayingVideo, video)
            _playlistContext.value = PlaylistContext(
                playlistId = "queue",
                playlistTitle = "Antrean",
                videos = newVideos,
                currentIndex = 0
            )
            return newVideos.size
        } else {
            val newVideos = listOf(video)
            _playlistContext.value = PlaylistContext(
                playlistId = "queue",
                playlistTitle = "Antrean",
                videos = newVideos,
                currentIndex = 0
            )
            return 1
        }
    }

    fun removeAt(index: Int) {
        val current = _playlistContext.value ?: return
        if (index !in current.videos.indices) return
        val updatedVideos = current.videos.toMutableList().apply { removeAt(index) }
        if (updatedVideos.isEmpty() || (updatedVideos.size == 1 && current.playlistId == "queue")) {
            _playlistContext.value = null
            return
        }
        val newIndex = when {
            index < current.currentIndex -> (current.currentIndex - 1).coerceAtLeast(0)
            index == current.currentIndex -> current.currentIndex.coerceAtMost(updatedVideos.lastIndex)
            else -> current.currentIndex
        }
        _playlistContext.value = current.copy(videos = updatedVideos, currentIndex = newIndex)
    }

    fun moveItem(fromIndex: Int, toIndex: Int) {
        val current = _playlistContext.value ?: return
        if (fromIndex !in current.videos.indices || toIndex !in current.videos.indices || fromIndex == toIndex) return
        val updatedVideos = current.videos.toMutableList()
        val moved = updatedVideos.removeAt(fromIndex)
        updatedVideos.add(toIndex, moved)
        val cur = current.currentIndex
        val newIndex = when {
            cur == fromIndex -> toIndex
            fromIndex < cur && toIndex >= cur -> cur - 1
            fromIndex > cur && toIndex <= cur -> cur + 1
            else -> cur
        }
        _playlistContext.value = current.copy(videos = updatedVideos, currentIndex = newIndex)
    }

    fun clear() {
        _playlistContext.value = null
    }
}
