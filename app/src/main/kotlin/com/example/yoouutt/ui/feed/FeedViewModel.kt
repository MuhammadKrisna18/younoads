package com.example.yoouutt.ui.feed

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.yoouutt.R
import com.example.yoouutt.data.model.FeedItem
import com.example.yoouutt.data.model.FollowedChannel
import com.example.yoouutt.data.model.PlaylistItem
import com.example.yoouutt.data.model.VideoItem
import com.example.yoouutt.data.model.WatchHistoryItem
import com.example.yoouutt.data.repository.FollowedChannelRepository
import com.example.yoouutt.data.repository.SearchHistoryRepository
import com.example.yoouutt.data.repository.VideoRepository
import com.example.yoouutt.data.repository.WatchHistoryRepository
import com.example.yoouutt.util.ErrorMessageMapper
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import org.schabi.newpipe.extractor.services.youtube.linkHandler.YoutubeSearchQueryHandlerFactory

class FeedViewModel(
    private val repository: VideoRepository,
    private val historyRepository: WatchHistoryRepository,
    private val searchHistoryRepository: SearchHistoryRepository,
    private val followedChannelRepository: FollowedChannelRepository
) : ViewModel() {

    companion object {
        const val CATEGORY_FOLLOWING = "Mengikuti"
        private const val FOLLOWING_CACHE_TTL_MS = 5 * 60 * 1000L
    }

    private val defaultCategories = listOf("Musik", "Gaming", "Berita", "Podcast", "Teknologi", "Film", "Anime")
    private val searchFilterCategories = listOf("Semua", "Video", "Playlist")

    private val _uiState = MutableStateFlow<FeedUiState>(FeedUiState.Loading)
    val uiState: StateFlow<FeedUiState> = _uiState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow("Semua")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _categories = MutableStateFlow<List<String>>(
        listOf("Semua", CATEGORY_FOLLOWING, "Trending") + defaultCategories
    )
    val categories: StateFlow<List<String>> = _categories.asStateFlow()

    val followedChannels: StateFlow<List<FollowedChannel>> = followedChannelRepository.getFollowedChannels()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedFollowedChannelUrl = MutableStateFlow<String?>(null)
    val selectedFollowedChannelUrl: StateFlow<String?> = _selectedFollowedChannelUrl.asStateFlow()

    private val _searchSuggestions = MutableStateFlow<List<String>>(emptyList())
    val searchSuggestions: StateFlow<List<String>> = _searchSuggestions.asStateFlow()

    val searchHistory: StateFlow<List<String>> = searchHistoryRepository.getSearchHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var currentHistory: List<WatchHistoryItem> = emptyList()
    private var currentPlaylists: List<PlaylistItem> = emptyList()
    private var suggestionJob: Job? = null
    private var followingJob: Job? = null
    private var cachedFollowingByChannel: Map<String, List<VideoItem>> = emptyMap()
    private var cachedFollowingSignature: String = ""
    private var cachedFollowingAtMs: Long = 0L

    init {
        viewModelScope.launch {
            historyRepository.getWatchedPlaylists().collect { playlists ->
                currentPlaylists = playlists
            }
        }
        viewModelScope.launch {
            historyRepository.getHistory().collect { history ->
                val wasEmpty = currentHistory.isEmpty()
                currentHistory = history
                updateHomeCategories()
                if (wasEmpty && history.isNotEmpty() && _selectedCategory.value == "Semua" && _searchQuery.value.isEmpty()) {
                    loadHomeFeed()
                }
            }
        }
        viewModelScope.launch {
            followedChannels.collect { channels ->
                val signature = channels.joinToString(",") { it.channelUrl }
                if (signature != cachedFollowingSignature) {
                    cachedFollowingSignature = ""
                    cachedFollowingByChannel = emptyMap()
                }
                if (_selectedCategory.value == CATEGORY_FOLLOWING && _searchQuery.value.isEmpty()) {
                    loadFollowingFeed(forceRefresh = false)
                }
            }
        }
        loadHomeFeed()
    }

    private fun updateHomeCategories() {
        if (_searchQuery.value.isNotEmpty()) {
            _categories.value = searchFilterCategories
            return
        }
        val watchedChannels = currentHistory
            .map { it.uploaderName }
            .filter { it.isNotBlank() }
            .distinct()
            .take(6)
        _categories.value = (listOf("Semua", CATEGORY_FOLLOWING, "Trending") + watchedChannels + defaultCategories).distinct()
    }

    fun onQueryChanged(newQuery: String) {
        _searchQuery.value = newQuery
        suggestionJob?.cancel()
        val trimmed = newQuery.trim()
        if (trimmed.isBlank()) {
            _searchSuggestions.value = emptyList()
            _selectedCategory.value = "Semua"
            updateHomeCategories()
        } else {
            suggestionJob = viewModelScope.launch {
                delay(250)
                repository.getSearchSuggestions(trimmed)
                    .onSuccess { suggestions ->
                        _searchSuggestions.value = suggestions
                    }
                    .onFailure {
                        _searchSuggestions.value = emptyList()
                    }
            }
        }
    }

    fun selectSuggestion(suggestion: String) {
        suggestionJob?.cancel()
        _searchQuery.value = suggestion
        _searchSuggestions.value = emptyList()
        search(suggestion)
    }

    fun clearSuggestions() {
        suggestionJob?.cancel()
        _searchSuggestions.value = emptyList()
    }

    fun selectCategory(category: String) {
        _selectedCategory.value = category
        if (_searchQuery.value.isNotBlank()) {
            val filter = when (category) {
                "Video" -> YoutubeSearchQueryHandlerFactory.VIDEOS
                "Playlist" -> YoutubeSearchQueryHandlerFactory.PLAYLISTS
                else -> null
            }
            search(_searchQuery.value, filter)
            return
        }
        when (category) {
            "Semua" -> {
                _searchQuery.value = ""
                loadHomeFeed()
            }
            CATEGORY_FOLLOWING -> {
                _searchQuery.value = ""
                _selectedFollowedChannelUrl.value = null
                loadFollowingFeed()
            }
            "Trending" -> {
                _searchQuery.value = ""
                loadTrending()
            }
            else -> {
                _searchQuery.value = category
                search(category)
            }
        }
    }

    fun selectFollowedChannel(channelUrl: String?) {
        _selectedFollowedChannelUrl.value = channelUrl
        if (_selectedCategory.value == CATEGORY_FOLLOWING && cachedFollowingByChannel.isNotEmpty()) {
            publishFollowingState(cachedFollowingByChannel, channelUrl)
        } else {
            loadFollowingFeed(forceRefresh = false)
        }
    }

    fun loadFollowingFeed(forceRefresh: Boolean = false) {
        suggestionJob?.cancel()
        followingJob?.cancel()
        _searchSuggestions.value = emptyList()
        _selectedCategory.value = CATEGORY_FOLLOWING
        _searchQuery.value = ""
        updateHomeCategories()

        val channels = followedChannels.value
        if (channels.isEmpty()) {
            _selectedFollowedChannelUrl.value = null
            _uiState.value = FeedUiState.Success(emptyList())
            return
        }

        val currentSignature = channels.joinToString(",") { it.channelUrl }
        val isCacheFresh = !forceRefresh &&
            cachedFollowingSignature == currentSignature &&
            cachedFollowingByChannel.isNotEmpty() &&
            (System.currentTimeMillis() - cachedFollowingAtMs) < FOLLOWING_CACHE_TTL_MS

        if (isCacheFresh) {
            publishFollowingState(cachedFollowingByChannel, _selectedFollowedChannelUrl.value)
            return
        }

        _uiState.value = FeedUiState.Loading
        followingJob = viewModelScope.launch {
            val semaphore = Semaphore(4)
            var successCount = 0
            var lastError: Throwable? = null
            val perChannelMap = coroutineScope {
                channels.map { channel ->
                    async {
                        semaphore.withPermit {
                            val result = repository.getChannelDetails(channel.channelUrl)
                            result.onSuccess { successCount++ }
                            result.onFailure { lastError = it }
                            val videos = result.getOrNull()?.videos.orEmpty().take(8)
                            channel.channelUrl to videos
                        }
                    }
                }.awaitAll().toMap()
            }

            if (successCount == 0 && lastError != null) {
                _uiState.value = FeedUiState.Error(
                    ErrorMessageMapper.map(lastError!!, fallbackResId = R.string.error_load_video)
                )
                return@launch
            }

            cachedFollowingByChannel = perChannelMap
            cachedFollowingSignature = currentSignature
            cachedFollowingAtMs = System.currentTimeMillis()
            publishFollowingState(perChannelMap, _selectedFollowedChannelUrl.value)
        }
    }

    private fun publishFollowingState(
        perChannelMap: Map<String, List<VideoItem>>,
        selectedUrl: String?
    ) {
        val selectedVideos = if (selectedUrl != null) {
            perChannelMap[selectedUrl].orEmpty()
        } else {
            perChannelMap.values
                .flatten()
                .distinctBy { it.id }
                .sortedByDescending { it.uploadDateMillis }
        }
        _uiState.value = FeedUiState.Success(selectedVideos.map { FeedItem.Video(it) })
    }

    fun loadHomeFeed() {
        suggestionJob?.cancel()
        _searchSuggestions.value = emptyList()
        _selectedCategory.value = "Semua"
        _searchQuery.value = ""
        updateHomeCategories()
        _uiState.value = FeedUiState.Loading
        viewModelScope.launch {
            repository.getPersonalizedFeed(currentHistory, currentPlaylists)
                .onSuccess { items ->
                    _uiState.value = FeedUiState.Success(items)
                }
                .onFailure { throwable ->
                    _uiState.value = FeedUiState.Error(
                        ErrorMessageMapper.map(throwable, fallbackResId = R.string.error_load_video)
                    )
                }
        }
    }

    fun loadTrending() {
        suggestionJob?.cancel()
        _searchSuggestions.value = emptyList()
        _selectedCategory.value = "Trending"
        _searchQuery.value = ""
        updateHomeCategories()
        _uiState.value = FeedUiState.Loading
        viewModelScope.launch {
            repository.getTrendingVideos()
                .onSuccess { videos ->
                    _uiState.value = FeedUiState.Success(videos.map { FeedItem.Video(it) })
                }
                .onFailure { throwable ->
                    _uiState.value = FeedUiState.Error(
                        ErrorMessageMapper.map(throwable, fallbackResId = R.string.error_load_video)
                    )
                }
        }
    }

    fun search(targetQuery: String? = null, filter: String? = null) {
        suggestionJob?.cancel()
        _searchSuggestions.value = emptyList()
        val query = (targetQuery ?: _searchQuery.value).trim()
        if (targetQuery != null) {
            _searchQuery.value = query
        }
        if (query.isBlank()) {
            loadHomeFeed()
            return
        }

        if (filter == null) {
            _selectedCategory.value = "Semua"
        }
        _categories.value = searchFilterCategories

        viewModelScope.launch {
            searchHistoryRepository.saveSearchQuery(query)
        }

        _uiState.value = FeedUiState.Loading
        viewModelScope.launch {
            repository.search(query, filter)
                .onSuccess { items ->
                    _uiState.value = FeedUiState.Success(items)
                }
                .onFailure { throwable ->
                    _uiState.value = FeedUiState.Error(
                        ErrorMessageMapper.map(throwable, fallbackResId = R.string.error_search_failed)
                    )
                }
        }
    }

    fun deleteSearchHistory(query: String) {
        viewModelScope.launch {
            searchHistoryRepository.deleteSearchQuery(query)
        }
    }

    fun clearAllSearchHistory() {
        viewModelScope.launch {
            searchHistoryRepository.clearAllSearchHistory()
        }
    }
}
