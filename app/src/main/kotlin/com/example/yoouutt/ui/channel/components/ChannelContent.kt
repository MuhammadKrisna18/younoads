package com.example.yoouutt.ui.channel.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.yoouutt.R
import com.example.yoouutt.data.model.ChannelData
import com.example.yoouutt.data.model.PlaylistItem
import com.example.yoouutt.data.model.VideoItem
import com.example.yoouutt.ui.channel.ChannelSortOption
import com.example.yoouutt.ui.channel.ChannelTab
import com.example.yoouutt.ui.channel.PlaylistCard

@Composable
fun ChannelContent(
    channel: ChannelData,
    videos: List<VideoItem>,
    selectedSort: ChannelSortOption,
    currentTab: ChannelTab,
    playlists: List<PlaylistItem>,
    isPlaylistsLoading: Boolean,
    isLoadingMore: Boolean,
    isSortingVideos: Boolean = false,
    isFollowing: Boolean = false,
    onToggleFollow: (() -> Unit)? = null,
    onTabChange: (ChannelTab) -> Unit,
    onSortChange: (ChannelSortOption) -> Unit,
    onLoadMore: () -> Unit,
    onVideoClick: (VideoItem) -> Unit,
    onPlaylistClick: ((playlistUrl: String, playlistTitle: String) -> Unit)?,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()

    val shouldLoadMore by remember {
        derivedStateOf {
            val totalItems = listState.layoutInfo.totalItemsCount
            val lastVisibleIndex = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            totalItems > 0 && lastVisibleIndex >= totalItems - 4
        }
    }

    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) {
            onLoadMore()
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 130.dp)
    ) {
        item(key = "header_section") {
            ChannelHeaderSection(
                channel = channel,
                isFollowing = isFollowing,
                onToggleFollow = onToggleFollow
            )
        }

        item(key = "nav_section") {
            ChannelTabNavigation(
                currentTab = currentTab,
                selectedSort = selectedSort,
                onTabChange = onTabChange,
                onSortChange = onSortChange
            )
        }

        if (currentTab == ChannelTab.VIDEOS) {
            if (isSortingVideos) {
                item(key = "sorting_videos") {
                    ChannelLoadingMoreIndicator()
                }
            } else if (videos.isEmpty()) {
                item(key = "empty_videos") {
                    ChannelEmptyView(message = stringResource(R.string.channel_empty_videos))
                }
            } else {
                items(
                    items = videos,
                    key = { it.id }
                ) { video ->
                    ChannelVideoRow(
                        video = video,
                        onClick = { onVideoClick(video) }
                    )
                }

                if (isLoadingMore) {
                    item(key = "loading_more") {
                        ChannelLoadingMoreIndicator()
                    }
                }
            }
        } else {
            if (isPlaylistsLoading) {
                item(key = "loading_playlists") {
                    ChannelPlaylistsLoadingIndicator()
                }
            } else if (playlists.isEmpty()) {
                item(key = "empty_playlists") {
                    ChannelEmptyView(message = stringResource(R.string.channel_empty_playlists))
                }
            } else {
                items(
                    items = playlists,
                    key = { it.id }
                ) { playlist ->
                    PlaylistCard(
                        playlist = playlist,
                        onClick = { onPlaylistClick?.invoke(playlist.url, playlist.title) }
                    )
                }
            }
        }
    }
}
