package com.example.yoouutt.ui.channel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.yoouutt.R
import com.example.yoouutt.data.model.ChannelData
import com.example.yoouutt.data.model.FollowedChannel
import com.example.yoouutt.data.model.PlaylistItem
import com.example.yoouutt.data.model.VideoItem
import com.example.yoouutt.data.repository.FollowedChannelRepository
import com.example.yoouutt.data.repository.VideoRepository
import com.example.yoouutt.util.ErrorMessageMapper
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface ChannelUiState {
    data object Loading : ChannelUiState
    data class Success(
        val channel: ChannelData,
        val sortedVideos: List<VideoItem>,
        val currentSort: ChannelSortOption,
        val isLoadingMore: Boolean = false,
        val isSortingVideos: Boolean = false,
        val searchQuery: String = "",
        val currentTab: ChannelTab = ChannelTab.VIDEOS,
        val playlists: List<PlaylistItem> = emptyList(),
        val isPlaylistsLoading: Boolean = false,
        val isFollowing: Boolean = false
    ) : ChannelUiState
    data class Error(val message: String) : ChannelUiState
}

class ChannelViewModel(
    private val videoRepository: VideoRepository,
    private val followedChannelRepository: FollowedChannelRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<ChannelUiState>(ChannelUiState.Loading)
    val uiState: StateFlow<ChannelUiState> = _uiState.asStateFlow()

    private var currentChannel: ChannelData? = null
    private var currentChannelUrl: String = ""
    private val allLoadedVideos = mutableListOf<VideoItem>()
    private val allLoadedPlaylists = mutableListOf<PlaylistItem>()
    private var isPlaylistsLoaded = false
    private var isPlaylistsLoading = false
    private var activeSort: ChannelSortOption = ChannelSortOption.NEWEST
    private var activeTab: ChannelTab = ChannelTab.VIDEOS
    private var currentSearchQuery = ""
    private var isLoadingMore = false
    private var isSortingVideos = false
    private var isServerSorted = false
    private var sortJob: Job? = null
    private var isFollowingChannel = false

    init {
        viewModelScope.launch {
            followedChannelRepository.getFollowedChannels().collect { list ->
                val targetUrl = currentChannel?.url?.takeIf { it.isNotBlank() } ?: currentChannelUrl
                if (targetUrl.isNotBlank()) {
                    val followed = list.any { it.channelUrl == targetUrl }
                    if (followed != isFollowingChannel) {
                        isFollowingChannel = followed
                        if (currentChannel != null) {
                            applySortAndFilter()
                        }
                    }
                }
            }
        }
    }

    fun loadChannel(channelUrl: String) {
        sortJob?.cancel()
        currentChannelUrl = channelUrl
        activeSort = ChannelSortOption.NEWEST
        activeTab = ChannelTab.VIDEOS
        currentSearchQuery = ""
        isPlaylistsLoaded = false
        isPlaylistsLoading = false
        isSortingVideos = false
        isServerSorted = false
        allLoadedPlaylists.clear()
        viewModelScope.launch {
            _uiState.value = ChannelUiState.Loading
            allLoadedVideos.clear()
            videoRepository.getChannelDetails(channelUrl)
                .onSuccess { data ->
                    currentChannel = data
                    allLoadedVideos.addAll(data.videos)
                    val targetUrl = data.url.ifBlank { channelUrl }
                    isFollowingChannel = followedChannelRepository.isFollowing(targetUrl)
                    applySortAndFilter()
                }
                .onFailure { error ->
                    _uiState.value = ChannelUiState.Error(
                        ErrorMessageMapper.map(error, fallbackResId = R.string.error_load_channel)
                    )
                }
        }
    }

    fun onTabSelected(tab: ChannelTab) {
        if (activeTab == tab) return
        activeTab = tab
        applySortAndFilter()

        if (tab == ChannelTab.PLAYLISTS && !isPlaylistsLoaded && !isPlaylistsLoading) {
            loadPlaylists()
        }
    }

    private fun loadPlaylists() {
        if (currentChannelUrl.isBlank()) return
        isPlaylistsLoading = true
        applySortAndFilter()

        viewModelScope.launch {
            videoRepository.getChannelPlaylists(currentChannelUrl)
                .onSuccess { playlists ->
                    allLoadedPlaylists.clear()
                    allLoadedPlaylists.addAll(playlists)
                    isPlaylistsLoaded = true
                    isPlaylistsLoading = false
                    applySortAndFilter()
                }
                .onFailure { error ->
                    Log.w("ChannelViewModel", "Failed to load channel playlists", error)
                    isPlaylistsLoading = false
                    applySortAndFilter()
                }
        }
    }

    fun loadMore() {
        if (activeTab != ChannelTab.VIDEOS || isLoadingMore || currentChannel == null) return
        isLoadingMore = true
        updateLoadingMoreState(true)

        viewModelScope.launch {
            videoRepository.getMoreChannelVideos()
                .onSuccess { moreVideos ->
                    if (moreVideos.isNotEmpty()) {
                        val newItems = moreVideos.filter { newVid -> allLoadedVideos.none { it.id == newVid.id } }
                        allLoadedVideos.addAll(newItems)
                    }
                    isLoadingMore = false
                    applySortAndFilter()
                }
                .onFailure { error ->
                    Log.w("ChannelViewModel", "Failed to load more channel videos", error)
                    isLoadingMore = false
                    updateLoadingMoreState(false)
                }
        }
    }

    fun onSortSelected(option: ChannelSortOption) {
        if (activeSort == option && !isSortingVideos) return
        activeSort = option
        sortJob?.cancel()

        if (currentChannelUrl.isBlank()) {
            isServerSorted = false
            applySortAndFilter()
            return
        }

        isSortingVideos = true
        isLoadingMore = false
        applySortAndFilter()

        sortJob = viewModelScope.launch {
            videoRepository.getChannelVideosSorted(currentChannelUrl, option)
                .onSuccess { sortedList ->
                    allLoadedVideos.clear()
                    allLoadedVideos.addAll(sortedList)
                    isServerSorted = option != ChannelSortOption.NEWEST
                    isSortingVideos = false
                    applySortAndFilter()
                }
                .onFailure { error ->
                    Log.w("ChannelViewModel", "Server-side sort failed, falling back to local sort", error)
                    isServerSorted = false
                    isSortingVideos = false
                    applySortAndFilter()
                }
        }
    }

    fun onSearchQueryChanged(query: String) {
        currentSearchQuery = query
        applySortAndFilter()
    }

    fun toggleFollow() {
        val channel = currentChannel ?: return
        val targetUrl = channel.url.ifBlank { currentChannelUrl }
        if (targetUrl.isBlank()) return
        viewModelScope.launch {
            if (isFollowingChannel) {
                followedChannelRepository.unfollowChannel(targetUrl)
                isFollowingChannel = false
            } else {
                followedChannelRepository.followChannel(
                    FollowedChannel(
                        channelUrl = targetUrl,
                        channelName = channel.name,
                        avatarUrl = channel.avatarUrl
                    )
                )
                isFollowingChannel = true
            }
            applySortAndFilter()
        }
    }

    private fun updateLoadingMoreState(loading: Boolean) {
        val current = _uiState.value
        if (current is ChannelUiState.Success) {
            _uiState.value = current.copy(isLoadingMore = loading)
        }
    }

    private fun applySortAndFilter() {
        val channel = currentChannel ?: return
        val filteredVideos = if (currentSearchQuery.isBlank()) {
            allLoadedVideos
        } else {
            allLoadedVideos.filter {
                it.title.contains(currentSearchQuery, ignoreCase = true)
            }
        }

        val sortedVideos = if (isServerSorted) {
            filteredVideos.toList()
        } else {
            when (activeSort) {
                ChannelSortOption.NEWEST -> {
                    filteredVideos.sortedWith(
                        compareByDescending<VideoItem> { it.uploadDateMillis }
                            .thenByDescending { it.viewCount }
                    )
                }
                ChannelSortOption.OLDEST -> {
                    filteredVideos.sortedWith(
                        compareBy<VideoItem> { it.uploadDateMillis }
                            .thenBy { it.viewCount }
                    )
                }
                ChannelSortOption.POPULAR -> {
                    filteredVideos.sortedByDescending { it.viewCount }
                }
            }
        }

        val filteredPlaylists = if (currentSearchQuery.isBlank()) {
            allLoadedPlaylists
        } else {
            allLoadedPlaylists.filter {
                it.title.contains(currentSearchQuery, ignoreCase = true)
            }
        }

        _uiState.value = ChannelUiState.Success(
            channel = channel,
            sortedVideos = sortedVideos,
            currentSort = activeSort,
            isLoadingMore = isLoadingMore,
            isSortingVideos = isSortingVideos,
            searchQuery = currentSearchQuery,
            currentTab = activeTab,
            playlists = filteredPlaylists,
            isPlaylistsLoading = isPlaylistsLoading,
            isFollowing = isFollowingChannel
        )
    }
}
