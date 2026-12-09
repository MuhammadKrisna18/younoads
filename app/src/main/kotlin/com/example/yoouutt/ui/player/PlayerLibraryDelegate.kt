package com.example.yoouutt.ui.player

import com.example.yoouutt.data.download.VideoDownloadManager
import com.example.yoouutt.data.model.CustomPlaylist
import com.example.yoouutt.data.model.CustomPlaylistItem
import com.example.yoouutt.data.model.DownloadRequest
import com.example.yoouutt.data.model.DownloadStatus
import com.example.yoouutt.data.model.FollowedChannel
import com.example.yoouutt.data.model.SavedVideo
import com.example.yoouutt.data.repository.CustomPlaylistRepository
import com.example.yoouutt.data.repository.FollowedChannelRepository
import com.example.yoouutt.data.repository.SavedVideoRepository
import com.example.yoouutt.playback.ActivePlayback
import com.example.yoouutt.playback.PlaybackManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

internal class PlayerLibraryDelegate(
    private val playbackManager: PlaybackManager,
    private val savedVideoRepository: SavedVideoRepository,
    private val customPlaylistRepository: CustomPlaylistRepository,
    private val downloadManager: VideoDownloadManager,
    private val followedChannelRepository: FollowedChannelRepository,
    private val scope: CoroutineScope
) {
    val customPlaylists: StateFlow<List<CustomPlaylist>> = customPlaylistRepository
        .getCustomPlaylists()
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isAddToPlaylistSheetVisible = MutableStateFlow(false)
    val isAddToPlaylistSheetVisible: StateFlow<Boolean> = _isAddToPlaylistSheetVisible.asStateFlow()

    private val _isCreatePlaylistDialogVisible = MutableStateFlow(false)
    val isCreatePlaylistDialogVisible: StateFlow<Boolean> = _isCreatePlaylistDialogVisible.asStateFlow()

    private val _currentVideoPlaylistIds = MutableStateFlow<Set<Long>>(emptySet())
    val currentVideoPlaylistIds: StateFlow<Set<Long>> = _currentVideoPlaylistIds.asStateFlow()

    private val _isSaved = MutableStateFlow(false)
    val isSaved: StateFlow<Boolean> = _isSaved.asStateFlow()

    private val _isDownloaded = MutableStateFlow(false)
    val isDownloaded: StateFlow<Boolean> = _isDownloaded.asStateFlow()

    private val _isFollowingChannel = MutableStateFlow(false)
    val isFollowingChannel: StateFlow<Boolean> = _isFollowingChannel.asStateFlow()

    private val _isDownloadDialogVisible = MutableStateFlow(false)
    val isDownloadDialogVisible: StateFlow<Boolean> = _isDownloadDialogVisible.asStateFlow()

    val downloadProgressMap: StateFlow<Map<String, Int>> = downloadManager.downloadProgressMap

    init {
        observeDownloads()
    }

    private fun observeDownloads() {
        scope.launch {
            downloadManager.getDownloads().collect { downloads ->
                val currentId = playbackManager.currentPlayback.value?.videoId.orEmpty()
                if (currentId.isNotBlank()) {
                    _isDownloaded.value = downloads.any {
                        it.videoId == currentId && it.status == DownloadStatus.COMPLETED
                    }
                }
            }
        }
    }

    fun onPlaybackChanged(playback: ActivePlayback?) {
        if (playback == null) {
            _isSaved.value = false
            _isDownloaded.value = false
            _isFollowingChannel.value = false
            return
        }
        val videoKey = playback.videoId.ifBlank { playback.videoUrl }
        scope.launch {
            _isSaved.value = savedVideoRepository.isSaved(videoKey)
        }
        val channelUrl = playback.streamData?.uploaderUrl?.takeIf { it.isNotBlank() } ?: playback.uploaderName
        if (channelUrl.isBlank()) {
            _isFollowingChannel.value = false
        } else {
            scope.launch {
                _isFollowingChannel.value = followedChannelRepository.isFollowing(channelUrl)
            }
        }
        if (playback.videoId.isBlank()) {
            _isDownloaded.value = false
        } else {
            scope.launch {
                _isDownloaded.value = downloadManager.isDownloaded(playback.videoId)
            }
        }
    }

    fun showDownloadDialog() {
        _isDownloadDialogVisible.value = true
    }

    fun dismissDownloadDialog() {
        _isDownloadDialogVisible.value = false
    }

    fun startDownload(
        qualityLabel: String,
        downloadUrl: String,
        audioDownloadUrl: String?,
        isAudioOnly: Boolean,
        durationMs: Long
    ) {
        val playback = playbackManager.currentPlayback.value ?: return
        val id = playback.videoId.ifBlank { PlayerUtils.extractVideoId(playback.videoUrl) }
        val thumbUrl = if (id.isNotBlank()) "https://i.ytimg.com/vi/$id/hqdefault.jpg" else ""
        val request = DownloadRequest(
            videoId = id,
            videoUrl = playback.videoUrl,
            title = playback.title,
            uploader = playback.uploaderName,
            thumbnailUrl = thumbUrl,
            downloadUrl = downloadUrl,
            audioDownloadUrl = audioDownloadUrl,
            qualityLabel = qualityLabel,
            isAudioOnly = isAudioOnly,
            durationMs = durationMs
        )
        downloadManager.startDownload(request)
        _isDownloadDialogVisible.value = false
    }

    fun toggleSave() {
        val playback = playbackManager.currentPlayback.value ?: return
        val id = playback.videoId.ifBlank { PlayerUtils.extractVideoId(playback.videoUrl) }
        val thumbUrl = if (id.isNotBlank()) "https://i.ytimg.com/vi/$id/hqdefault.jpg" else ""
        scope.launch {
            if (_isSaved.value) {
                savedVideoRepository.removeSavedVideo(id)
                _isSaved.value = false
            } else {
                val video = SavedVideo(
                    videoId = id,
                    url = playback.videoUrl,
                    title = playback.title,
                    uploader = playback.uploaderName,
                    thumbnailUrl = thumbUrl,
                    savedAt = System.currentTimeMillis()
                )
                savedVideoRepository.saveVideo(video)
                _isSaved.value = true
            }
        }
    }

    fun toggleFollowChannel() {
        val playback = playbackManager.currentPlayback.value ?: return
        val channelUrl = playback.streamData?.uploaderUrl?.takeIf { it.isNotBlank() } ?: playback.uploaderName
        if (channelUrl.isBlank()) return
        val channelName = playback.uploaderName.ifBlank { channelUrl }
        val avatarUrl = playback.streamData?.uploaderAvatarUrl.orEmpty()
        scope.launch {
            if (_isFollowingChannel.value) {
                followedChannelRepository.unfollowChannel(channelUrl)
                _isFollowingChannel.value = false
            } else {
                followedChannelRepository.followChannel(
                    FollowedChannel(
                        channelUrl = channelUrl,
                        channelName = channelName,
                        avatarUrl = avatarUrl
                    )
                )
                _isFollowingChannel.value = true
            }
        }
    }

    fun showAddToPlaylistSheet() {
        val playback = playbackManager.currentPlayback.value ?: return
        val id = playback.videoId.ifBlank { PlayerUtils.extractVideoId(playback.videoUrl) }
        scope.launch {
            updateCurrentVideoPlaylists(id)
            _isAddToPlaylistSheetVisible.value = true
        }
    }

    fun dismissAddToPlaylistSheet() {
        _isAddToPlaylistSheetVisible.value = false
    }

    fun showCreatePlaylistDialog() {
        _isCreatePlaylistDialogVisible.value = true
    }

    fun dismissCreatePlaylistDialog() {
        _isCreatePlaylistDialogVisible.value = false
    }

    fun createPlaylistAndAddCurrentVideo(title: String, description: String, durationMs: Long) {
        val playback = playbackManager.currentPlayback.value ?: return
        val id = playback.videoId.ifBlank { PlayerUtils.extractVideoId(playback.videoUrl) }
        val thumbUrl = if (id.isNotBlank()) "https://i.ytimg.com/vi/$id/hqdefault.jpg" else ""
        val durFormatted = if (durationMs > 0) PlayerUtils.formatTime(durationMs) else ""
        scope.launch {
            val newPlaylistId = customPlaylistRepository.createPlaylist(title, description)
            val item = CustomPlaylistItem(
                playlistId = newPlaylistId,
                videoId = id,
                url = playback.videoUrl,
                title = playback.title,
                uploader = playback.uploaderName,
                thumbnailUrl = thumbUrl,
                duration = durFormatted
            )
            customPlaylistRepository.addVideoToPlaylist(newPlaylistId, item)
            updateCurrentVideoPlaylists(id)
            _isCreatePlaylistDialogVisible.value = false
        }
    }

    fun toggleVideoInPlaylist(playlistId: Long, durationMs: Long) {
        val playback = playbackManager.currentPlayback.value ?: return
        val id = playback.videoId.ifBlank { PlayerUtils.extractVideoId(playback.videoUrl) }
        val thumbUrl = if (id.isNotBlank()) "https://i.ytimg.com/vi/$id/hqdefault.jpg" else ""
        val durFormatted = if (durationMs > 0) PlayerUtils.formatTime(durationMs) else ""
        scope.launch {
            val isInPlaylist = customPlaylistRepository.isVideoInPlaylist(playlistId, id)
            if (isInPlaylist) {
                customPlaylistRepository.removeVideoFromPlaylist(playlistId, id)
            } else {
                val item = CustomPlaylistItem(
                    playlistId = playlistId,
                    videoId = id,
                    url = playback.videoUrl,
                    title = playback.title,
                    uploader = playback.uploaderName,
                    thumbnailUrl = thumbUrl,
                    duration = durFormatted
                )
                customPlaylistRepository.addVideoToPlaylist(playlistId, item)
            }
            updateCurrentVideoPlaylists(id)
        }
    }

    private suspend fun updateCurrentVideoPlaylists(videoId: String) {
        val playlists = customPlaylistRepository.getCustomPlaylists().firstOrNull().orEmpty()
        val containingIds = mutableSetOf<Long>()
        for (p in playlists) {
            if (customPlaylistRepository.isVideoInPlaylist(p.id, videoId)) {
                containingIds.add(p.id)
            }
        }
        _currentVideoPlaylistIds.value = containingIds
    }
}
