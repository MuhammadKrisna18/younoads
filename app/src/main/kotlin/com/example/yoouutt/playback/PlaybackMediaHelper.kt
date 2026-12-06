package com.example.yoouutt.playback

import android.net.Uri
import androidx.media3.common.MediaMetadata
import com.example.yoouutt.data.model.DefaultVideoQuality
import com.example.yoouutt.data.model.VideoResolutionOption

internal object PlaybackMediaHelper {

    fun resolveInitialResolution(
        available: List<VideoResolutionOption>,
        defaultExtractorResolution: VideoResolutionOption?,
        preferredQuality: DefaultVideoQuality
    ): VideoResolutionOption? {
        if (available.isEmpty()) return defaultExtractorResolution
        if (preferredQuality == DefaultVideoQuality.AUTO) {
            return defaultExtractorResolution ?: available.firstOrNull()
        }
        val target = preferredQuality.targetHeight
        val exactMatch = available.find { it.height == target }
        if (exactMatch != null) return exactMatch

        val closestBelow = available.filter { it.height <= target }.maxByOrNull { it.height }
        if (closestBelow != null) return closestBelow

        val lowest = available.minByOrNull { it.height }
        return lowest ?: defaultExtractorResolution ?: available.firstOrNull()
    }

    fun buildMetadata(title: String, uploaderName: String, videoId: String): MediaMetadata {
        val artworkUri = if (videoId.isNotBlank()) {
            Uri.parse("https://i.ytimg.com/vi/$videoId/hqdefault.jpg")
        } else {
            null
        }
        return MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(uploaderName)
            .setArtworkUri(artworkUri)
            .build()
    }
}
