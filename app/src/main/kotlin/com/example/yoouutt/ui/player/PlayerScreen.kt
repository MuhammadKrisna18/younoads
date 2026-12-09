package com.example.yoouutt.ui.player

import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.graphics.Rect
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.yoouutt.LocalActivity
import com.example.yoouutt.LocalInPipMode
import com.example.yoouutt.MainActivity
import com.example.yoouutt.R
import com.example.yoouutt.ui.common.AppThemeBackdrop
import com.example.yoouutt.ui.common.AppViewModelProvider
import com.example.yoouutt.ui.player.components.AddToPlaylistBottomSheet
import com.example.yoouutt.ui.player.components.CreatePlaylistDialog
import com.example.yoouutt.ui.player.components.DownloadSelectionDialog
import com.example.yoouutt.ui.player.components.PlaybackSpeedSelectionDialog
import com.example.yoouutt.ui.player.components.PlayerDetailContent
import com.example.yoouutt.ui.player.components.PlayerSettingsBottomSheet
import com.example.yoouutt.ui.player.components.ResolutionSelectionDialog
import com.example.yoouutt.ui.player.components.SeekIntervalSelectionDialog
import com.example.yoouutt.ui.player.components.ShareBottomSheet
import com.example.yoouutt.ui.player.components.VideoPlayerSection
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun PlayerScreen(
    videoUrl: String,
    fallbackTitle: String,
    fallbackUploader: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onChannelClick: ((channelUrl: String, channelName: String) -> Unit)? = null,
    viewModel: PlayerViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val context = LocalContext.current
    val activity = LocalActivity.current ?: context.findActivity()
    val configuration = LocalConfiguration.current
    val isDeviceLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    val currentPlayback by viewModel.currentPlayback.collectAsStateWithLifecycle()
    val isFullscreen by viewModel.isFullscreen.collectAsStateWithLifecycle()
    val isEffectiveFullscreen = isFullscreen || isDeviceLandscape
    val isDescriptionExpanded by viewModel.isDescriptionExpanded.collectAsStateWithLifecycle()
    val isSaved by viewModel.isSaved.collectAsStateWithLifecycle()
    val isDownloaded by viewModel.isDownloaded.collectAsStateWithLifecycle()
    val isFollowingChannel by viewModel.isFollowingChannel.collectAsStateWithLifecycle()
    val isDownloadDialogVisible by viewModel.isDownloadDialogVisible.collectAsStateWithLifecycle()
    val downloadProgressMap by viewModel.downloadProgressMap.collectAsStateWithLifecycle()
    val isAutoplayEnabled by viewModel.isAutoplayEnabled.collectAsStateWithLifecycle()
    val isLoopEnabled by viewModel.isLoopEnabled.collectAsStateWithLifecycle()
    val speedIndex by viewModel.speedIndex.collectAsStateWithLifecycle()
    val currentResolution by viewModel.currentResolution.collectAsStateWithLifecycle()
    val availableResolutions by viewModel.availableResolutions.collectAsStateWithLifecycle()
    val isResolutionDialogVisible by viewModel.isResolutionDialogVisible.collectAsStateWithLifecycle()
    val isSettingsSheetVisible by viewModel.isSettingsSheetVisible.collectAsStateWithLifecycle()
    val isSpeedDialogVisible by viewModel.isSpeedDialogVisible.collectAsStateWithLifecycle()
    val seekIntervalSeconds by viewModel.seekIntervalSeconds.collectAsStateWithLifecycle()
    val isSeekIntervalDialogVisible by viewModel.isSeekIntervalDialogVisible.collectAsStateWithLifecycle()
    val playlistContext by viewModel.playlistContext.collectAsStateWithLifecycle()
    val isPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()
    val recommendedVideos by viewModel.recommendedVideos.collectAsStateWithLifecycle()
    val isLoadingRecommendations by viewModel.isLoadingRecommendations.collectAsStateWithLifecycle()
    val customPlaylists by viewModel.customPlaylists.collectAsStateWithLifecycle()
    val isAddToPlaylistSheetVisible by viewModel.isAddToPlaylistSheetVisible.collectAsStateWithLifecycle()
    val isCreatePlaylistDialogVisible by viewModel.isCreatePlaylistDialogVisible.collectAsStateWithLifecycle()
    val currentVideoPlaylistIds by viewModel.currentVideoPlaylistIds.collectAsStateWithLifecycle()
    val resolutionLabel = currentResolution?.label.orEmpty()

    val isInPipMode = LocalInPipMode.current
    var videoBounds by remember { mutableStateOf<Rect?>(null) }
    var isShareSheetVisible by remember { mutableStateOf(false) }

    val swipeOffsetY = remember { Animatable(0f) }
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current
    val dismissThreshold = with(density) { 90.dp.toPx() }

    LaunchedEffect(isPlaying, videoBounds) {
        (activity as? MainActivity)?.setPlayerActive(true, videoBounds)
    }

    DisposableEffect(Unit) {
        onDispose {
            (activity as? MainActivity)?.setPlayerActive(false, null)
        }
    }

    LaunchedEffect(videoUrl) {
        viewModel.initVideo(videoUrl)
    }

    DisposableEffect(isFullscreen, isDeviceLandscape) {
        if (isFullscreen) {
            activity?.setFullscreen(true)
        } else {
            activity?.setImmersiveMode(isDeviceLandscape)
        }
        onDispose {
            activity?.setFullscreen(false)
        }
    }

    LaunchedEffect(isDeviceLandscape) {
        if (!isDeviceLandscape && !isFullscreen) {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    LaunchedEffect(isInPipMode) {
        if (isInPipMode) {
            viewModel.hideControls()
        }
    }

    val handleToggleFullscreen: () -> Unit = {
        if (isEffectiveFullscreen) {
            if (isDeviceLandscape) {
                activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            }
            viewModel.setFullscreen(false)
        } else {
            viewModel.setFullscreen(true)
        }
    }

    BackHandler(enabled = isEffectiveFullscreen) {
        handleToggleFullscreen()
    }

    val playerBody = @Composable {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            val baseModifier = if (isEffectiveFullscreen) {
                Modifier.fillMaxSize()
            } else {
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(Color.Black)
            }
            val videoBoxModifier = baseModifier
                .onGloballyPositioned { coordinates ->
                    val bounds = coordinates.boundsInWindow()
                    videoBounds = Rect(
                        bounds.left.toInt(),
                        bounds.top.toInt(),
                        bounds.right.toInt(),
                        bounds.bottom.toInt()
                    )
                }
                .pointerInput(isEffectiveFullscreen) {
                    if (!isEffectiveFullscreen) {
                        detectVerticalDragGestures(
                            onDragEnd = {
                                if (swipeOffsetY.value >= dismissThreshold) {
                                    onBack()
                                } else {
                                    coroutineScope.launch {
                                        swipeOffsetY.animateTo(
                                            targetValue = 0f,
                                            animationSpec = spring(
                                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                                stiffness = Spring.StiffnessLow
                                            )
                                        )
                                    }
                                }
                            },
                            onDragCancel = {
                                coroutineScope.launch {
                                    swipeOffsetY.animateTo(
                                        targetValue = 0f,
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                            stiffness = Spring.StiffnessLow
                                        )
                                    )
                                }
                            },
                            onVerticalDrag = { change, dragAmount ->
                                if (dragAmount > 0 || swipeOffsetY.value > 0) {
                                    change.consume()
                                    coroutineScope.launch {
                                        val newOffset = (swipeOffsetY.value + dragAmount).coerceAtLeast(0f)
                                        swipeOffsetY.snapTo(newOffset)
                                    }
                                }
                            }
                        )
                    }
                }

            VideoPlayerSection(
                viewModel = viewModel,
                videoUrl = videoUrl,
                fallbackTitle = fallbackTitle,
                fallbackUploader = fallbackUploader,
                isFullscreen = isEffectiveFullscreen,
                isInPipMode = isInPipMode,
                resolutionLabel = resolutionLabel,
                hasPlaylist = playlistContext != null,
                hasPrevious = (playlistContext?.currentIndex ?: 0) > 0,
                hasNext = (playlistContext?.let { it.currentIndex + 1 < it.videos.size } ?: false),
                onPreviousClick = viewModel::playPreviousInPlaylist,
                onNextClick = viewModel::playNextInPlaylist,
                onBack = onBack,
                onToggleFullscreen = handleToggleFullscreen,
                modifier = videoBoxModifier
            )

            if (!isEffectiveFullscreen) {
                val currentTitle = currentPlayback?.title?.takeIf { it.isNotBlank() } ?: fallbackTitle
                val currentUploader = currentPlayback?.uploaderName?.takeIf { it.isNotBlank() } ?: fallbackUploader
                val streamData = currentPlayback?.streamData
                val currentDownloadProgress = currentPlayback?.videoId?.let { downloadProgressMap[it] }

                PlayerDetailContent(
                    currentTitle = currentTitle,
                    currentUploader = currentUploader,
                    streamData = streamData,
                    playlistContext = playlistContext,
                    isSaved = isSaved,
                    isDownloaded = isDownloaded,
                    isFollowingChannel = isFollowingChannel,
                    downloadProgress = currentDownloadProgress,
                    isDescriptionExpanded = isDescriptionExpanded,
                    onShareClick = { isShareSheetVisible = true },
                    onToggleSave = viewModel::toggleSave,
                    onToggleFollowChannel = viewModel::toggleFollowChannel,
                    onAddToPlaylistClick = viewModel::showAddToPlaylistSheet,
                    onDownloadClick = viewModel::showDownloadDialog,
                    onSettingsClick = viewModel::showSettingsSheet,
                    onToggleDescription = viewModel::toggleDescription,
                    onPlaylistVideoClick = viewModel::playPlaylistIndex,
                    onRemoveQueueItem = viewModel::removeQueueItem,
                    onMoveQueueItem = viewModel::moveQueueItem,
                    onClearQueue = viewModel::clearQueue,
                    onChannelClick = onChannelClick,
                    onRelatedVideoClick = { relVideo ->
                        viewModel.playRelatedVideo(relVideo.url, relVideo.title, relVideo.uploaderName)
                    },
                    recommendedVideos = recommendedVideos,
                    isLoadingRecommendations = isLoadingRecommendations,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            }
        }
    }

    if (isEffectiveFullscreen) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            playerBody()
        }
    } else {
        AppThemeBackdrop(
            modifier = modifier
                .fillMaxSize()
                .offset { IntOffset(0, swipeOffsetY.value.roundToInt()) }
        ) {
            playerBody()
        }
    }

    if (isResolutionDialogVisible) {
        ResolutionSelectionDialog(
            availableResolutions = availableResolutions,
            currentResolution = currentResolution,
            onSelectResolution = viewModel::selectResolution,
            onDismiss = viewModel::dismissResolutionDialog
        )
    }

    if (isSettingsSheetVisible) {
        val currentSpeed = viewModel.speeds[speedIndex]
        val formattedSpeedText = if (currentSpeed == 1.0f) stringResource(R.string.settings_speed_normal) else "${currentSpeed}x"

        PlayerSettingsBottomSheet(
            resolutionLabel = resolutionLabel,
            speedText = formattedSpeedText,
            seekIntervalText = stringResource(R.string.settings_seconds_suffix, seekIntervalSeconds),
            isLoopEnabled = isLoopEnabled,
            isAutoplayEnabled = isAutoplayEnabled,
            onSelectQualityClick = {
                viewModel.dismissSettingsSheet()
                viewModel.showResolutionDialog()
            },
            onSelectSpeedClick = {
                viewModel.dismissSettingsSheet()
                viewModel.showSpeedDialog()
            },
            onSelectSeekIntervalClick = {
                viewModel.dismissSettingsSheet()
                viewModel.showSeekIntervalDialog()
            },
            onToggleLoop = viewModel::toggleLoop,
            onToggleAutoplay = viewModel::toggleAutoplay,
            onDismiss = viewModel::dismissSettingsSheet
        )
    }

    if (isSeekIntervalDialogVisible) {
        SeekIntervalSelectionDialog(
            availableIntervals = viewModel.availableSeekIntervals,
            currentIntervalSeconds = seekIntervalSeconds,
            onSelectInterval = viewModel::selectSeekInterval,
            onDismiss = viewModel::dismissSeekIntervalDialog
        )
    }

    if (isSpeedDialogVisible) {
        PlaybackSpeedSelectionDialog(
            availableSpeeds = viewModel.speeds,
            currentSpeedIndex = speedIndex,
            onSelectSpeed = { index ->
                viewModel.selectSpeed(index)
                viewModel.dismissSpeedDialog()
            },
            onDismiss = viewModel::dismissSpeedDialog
        )
    }

    if (isShareSheetVisible) {
        val currentTitle = currentPlayback?.title?.takeIf { it.isNotBlank() } ?: fallbackTitle
        val currentUploader = currentPlayback?.uploaderName?.takeIf { it.isNotBlank() } ?: fallbackUploader
        ShareBottomSheet(
            videoUrl = videoUrl,
            videoTitle = currentTitle,
            uploaderName = currentUploader,
            currentPositionMs = viewModel.currentPositionMs.value,
            onDismiss = { isShareSheetVisible = false }
        )
    }

    if (isAddToPlaylistSheetVisible) {
        AddToPlaylistBottomSheet(
            playlists = customPlaylists,
            selectedPlaylistIds = currentVideoPlaylistIds,
            onTogglePlaylist = viewModel::toggleVideoInPlaylist,
            onCreateNewPlaylistClick = viewModel::showCreatePlaylistDialog,
            onDismiss = viewModel::dismissAddToPlaylistSheet
        )
    }

    if (isCreatePlaylistDialogVisible) {
        CreatePlaylistDialog(
            onDismiss = viewModel::dismissCreatePlaylistDialog,
            onCreate = viewModel::createPlaylistAndAddCurrentVideo
        )
    }

    if (isDownloadDialogVisible) {
        DownloadSelectionDialog(
            streamData = currentPlayback?.streamData,
            onSelectDownload = { qualityLabel, downloadUrl, audioDownloadUrl, isAudioOnly ->
                viewModel.startDownload(qualityLabel, downloadUrl, audioDownloadUrl, isAudioOnly)
            },
            onDismiss = viewModel::dismissDownloadDialog
        )
    }
}
