package com.example.yoouutt.ui.feed.components

import android.widget.Toast
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.yoouutt.R
import com.example.yoouutt.YoouuttApp
import com.example.yoouutt.data.model.FeedItem
import com.example.yoouutt.data.model.SavedVideo
import com.example.yoouutt.data.model.VideoItem
import com.example.yoouutt.ui.channel.PlaylistCard
import com.example.yoouutt.ui.feed.VideoCard
import com.example.yoouutt.ui.player.PlayerUtils
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@Composable
fun FeedContentList(
    items: List<FeedItem>,
    onVideoClick: (VideoItem) -> Unit,
    onChannelClick: (channelUrl: String, channelName: String) -> Unit,
    onPlaylistClick: (playlistUrl: String, playlistTitle: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val savedVideoRepository = YoouuttApp.instance.container.savedVideoRepository
    val savedIdsFlow = remember {
        savedVideoRepository.getSavedVideos().map { list -> list.map { it.videoId }.toSet() }
    }
    val savedIds by savedIdsFlow.collectAsStateWithLifecycle(initialValue = emptySet())

    LazyColumn(
        contentPadding = PaddingValues(top = 0.dp, bottom = 130.dp),
        modifier = modifier.fillMaxSize()
    ) {
        items(
            items = items,
            key = { it.id }
        ) { feedItem ->
            when (feedItem) {
                is FeedItem.Video -> {
                    val video = feedItem.video
                    val targetId = video.id.ifBlank { PlayerUtils.extractVideoId(video.url) }
                    val isSaved = targetId in savedIds
                    VideoCard(
                        video = video,
                        onClick = { onVideoClick(video) },
                        onChannelClick = onChannelClick,
                        isSaved = isSaved,
                        onToggleSave = {
                            scope.launch {
                                if (savedVideoRepository.isSaved(targetId)) {
                                    savedVideoRepository.removeSavedVideo(targetId)
                                    Toast.makeText(
                                        context,
                                        context.getString(R.string.options_removed_toast),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                } else {
                                    savedVideoRepository.saveVideo(
                                        SavedVideo(
                                            videoId = targetId,
                                            url = video.url,
                                            title = video.title,
                                            uploader = video.uploaderName,
                                            thumbnailUrl = video.thumbnailUrl,
                                            savedAt = System.currentTimeMillis()
                                        )
                                    )
                                    Toast.makeText(
                                        context,
                                        context.getString(R.string.options_saved_toast),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        }
                    )
                }
                is FeedItem.Playlist -> {
                    PlaylistCard(
                        playlist = feedItem.playlist,
                        onClick = { onPlaylistClick(feedItem.playlist.url, feedItem.playlist.title) }
                    )
                }
            }
        }
    }
}
