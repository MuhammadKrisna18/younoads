package com.example.yoouutt.ui.player

import com.example.yoouutt.data.model.FeedItem
import com.example.yoouutt.data.model.VideoItem
import com.example.yoouutt.data.repository.VideoRepository
import com.example.yoouutt.data.repository.WatchHistoryRepository
import com.example.yoouutt.playback.ActivePlayback
import com.example.yoouutt.playback.PlaybackManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

internal class PlayerRecommendationsDelegate(
    private val playbackManager: PlaybackManager,
    private val historyRepository: WatchHistoryRepository,
    private val videoRepository: VideoRepository,
    private val scope: CoroutineScope
) {
    private val _recommendedVideos = MutableStateFlow<List<VideoItem>>(emptyList())
    val recommendedVideos: StateFlow<List<VideoItem>> = _recommendedVideos.asStateFlow()

    private val _isLoadingRecommendations = MutableStateFlow(false)
    val isLoadingRecommendations: StateFlow<Boolean> = _isLoadingRecommendations.asStateFlow()

    private var recommendationJob: Job? = null
    private var currentLoadedVideoKey: String? = null

    fun onPlaybackChanged(playback: ActivePlayback?) {
        if (playback == null) {
            clear()
            return
        }
        val videoKey = playback.videoId.ifBlank { playback.videoUrl }
        if (playback.videoUrl.startsWith("file:")) {
            _isLoadingRecommendations.value = false
            _recommendedVideos.value = emptyList()
        } else if (playback.streamData != null) {
            if (currentLoadedVideoKey != videoKey) {
                currentLoadedVideoKey = videoKey
                loadRecommendations(playback)
            }
        } else {
            _isLoadingRecommendations.value = true
        }
    }

    fun clear() {
        currentLoadedVideoKey = null
        recommendationJob?.cancel()
        _recommendedVideos.value = emptyList()
        playbackManager.setUpcomingRecommendations(emptyList())
        _isLoadingRecommendations.value = false
    }

    private fun extractTopicQuery(title: String, uploader: String): String {
        val stopWords = setOf(
            "dan", "yang", "di", "ke", "dari", "ini", "itu", "untuk", "pada", "dengan", "adalah",
            "buat", "full", "eps", "episode", "part", "official", "video", "the", "a", "an", "in",
            "on", "at", "to", "for", "of", "with", "by"
        )
        val cleanedWords = title.replace(Regex("[^a-zA-Z0-9\\s]"), " ")
            .split("\\s+".toRegex())
            .filter { it.isNotBlank() && it.length > 2 && it.lowercase() !in stopWords }
        val topicKeywords = cleanedWords.take(4).joinToString(" ")
        return if (topicKeywords.isNotBlank()) {
            topicKeywords
        } else if (uploader.isNotBlank()) {
            uploader
        } else {
            title.take(30)
        }
    }

    private fun loadRecommendations(playback: ActivePlayback) {
        recommendationJob?.cancel()
        recommendationJob = scope.launch {
            _isLoadingRecommendations.value = true
            val streamData = playback.streamData
            val currentId = playback.videoId
            val currentUrl = playback.videoUrl

            val existingRelated = streamData?.relatedVideos.orEmpty().filter {
                it.id != currentId && it.url != currentUrl
            }

            val targetChannel = streamData?.uploaderUrl?.takeIf { it.isNotBlank() } ?: playback.uploaderName
            val topicQuery = extractTopicQuery(playback.title, playback.uploaderName)

            coroutineScope {
                val channelDeferred = async {
                    if (targetChannel.isNotBlank()) {
                        videoRepository.getChannelDetails(targetChannel)
                            .getOrNull()
                            ?.videos
                            .orEmpty()
                            .filter { it.id != currentId && it.url != currentUrl }
                            .take(3)
                    } else {
                        emptyList()
                    }
                }

                val similarDeferred = async {
                    if (topicQuery.isNotBlank()) {
                        videoRepository.searchVideos(topicQuery)
                            .getOrNull()
                            .orEmpty()
                            .filter { it.id != currentId && it.url != currentUrl }
                            .take(8)
                    } else {
                        emptyList()
                    }
                }

                val personalDeferred = async {
                    val watchedHistory = historyRepository.getHistory().firstOrNull().orEmpty()
                    if (watchedHistory.isNotEmpty()) {
                        videoRepository.getPersonalizedFeed(watchedHistory)
                            .getOrNull()
                            .orEmpty()
                            .filterIsInstance<FeedItem.Video>()
                            .map { it.video }
                            .filter { it.id != currentId && it.url != currentUrl }
                            .take(6)
                    } else {
                        emptyList()
                    }
                }

                val channelVideos = channelDeferred.await()
                val similarVideos = similarDeferred.await()
                val personalVideos = personalDeferred.await()

                val pool = mutableListOf<VideoItem>()
                pool.addAll(existingRelated.take(4))
                pool.addAll(similarVideos)
                pool.addAll(personalVideos)
                pool.addAll(channelVideos)

                val distinctCandidates = pool.distinctBy { it.id }
                val finalRecommendations = if (distinctCandidates.isNotEmpty()) {
                    distinctCandidates.shuffled()
                } else {
                    existingRelated
                }

                _recommendedVideos.value = finalRecommendations
                playbackManager.setUpcomingRecommendations(finalRecommendations)
                _isLoadingRecommendations.value = false
            }
        }
    }
}
