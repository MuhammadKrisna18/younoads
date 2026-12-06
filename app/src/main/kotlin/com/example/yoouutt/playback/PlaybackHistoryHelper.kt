package com.example.yoouutt.playback

import com.example.yoouutt.data.model.PlaylistContext
import com.example.yoouutt.data.model.PlaylistItem
import com.example.yoouutt.data.model.VideoItem
import com.example.yoouutt.data.model.WatchHistoryItem
import com.example.yoouutt.data.repository.WatchHistoryRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

internal class PlaybackHistoryHelper(
    private val historyRepository: WatchHistoryRepository,
    private val scope: CoroutineScope
) {
    fun saveProgress(current: ActivePlayback?, positionMs: Long, durationMs: Long) {
        if (current == null) return
        val videoId = current.videoId
        if (videoId.isBlank() || positionMs < 1000L) return

        val thumbnail = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
        scope.launch {
            val item = WatchHistoryItem(
                videoId = videoId,
                videoUrl = current.videoUrl,
                title = current.title,
                uploaderName = current.uploaderName,
                thumbnailUrl = thumbnail,
                lastPlaybackPositionMs = positionMs,
                totalDurationMs = durationMs,
                lastWatchedTimestamp = System.currentTimeMillis()
            )
            historyRepository.saveWatchHistory(item)
        }
    }

    suspend fun resolveResumePosition(videoId: String): Long? {
        val history = historyRepository.getWatchHistory(videoId) ?: return null
        val isValidResume = history.lastPlaybackPositionMs > 5000L &&
            (history.totalDurationMs <= 0L || history.lastPlaybackPositionMs < (history.totalDurationMs * 0.95))
        return if (isValidResume) history.lastPlaybackPositionMs else null
    }

    fun recordWatchedPlaylist(context: PlaylistContext, targetVideo: VideoItem) {
        scope.launch {
            val playlistItem = PlaylistItem(
                id = context.playlistId,
                url = context.playlistId,
                title = context.playlistTitle,
                thumbnailUrl = targetVideo.thumbnailUrl,
                uploaderName = targetVideo.uploaderName,
                streamCount = context.videos.size.toLong()
            )
            historyRepository.saveWatchedPlaylist(playlistItem)
        }
    }
}
