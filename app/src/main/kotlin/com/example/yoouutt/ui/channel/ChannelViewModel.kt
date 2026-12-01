package com.example.yoouutt.ui.channel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.yoouutt.R
import com.example.yoouutt.data.model.ChannelData
import com.example.yoouutt.data.model.PlaylistItem
import com.example.yoouutt.data.model.VideoItem
import com.example.yoouutt.data.repository.VideoRepository
import com.example.yoouutt.util.ErrorMessageMapper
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
        val searchQuery: String = "",
        val currentTab: ChannelTab = ChannelTab.VIDEOS,
        val playlists: List<PlaylistItem> = emptyList(),
        val isPlaylistsLoading: Boolean = false
    ) : ChannelUiState
    data class Error(val message: String) : ChannelUiState
}

class ChannelViewModel(
    private val videoRepository: VideoRepository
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

    fun loadChannel(channelUrl: String) {
        currentChannelUrl = channelUrl
        activeTab = ChannelTab.VIDEOS
        isPlaylistsLoaded = false
        isPlaylistsLoading = false
        allLoadedPlaylists.clear()
        viewModelScope.launch {
            _uiState.value = ChannelUiState.Loading
            allLoadedVideos.clear()
            videoRepository.getChannelDetails(channelUrl)
                .onSuccess { data ->
                    currentChannel = data
                    allLoadedVideos.addAll(data.videos)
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
        activeSort = option
        applySortAndFilter()
    }

    fun onSearchQueryChanged(query: String) {
        currentSearchQuery = query
        applySortAndFilter()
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

        val sortedVideos = when (activeSort) {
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
            searchQuery = currentSearchQuery,
            currentTab = activeTab,
            playlists = filteredPlaylists,
            isPlaylistsLoading = isPlaylistsLoading
        )
    }
}
