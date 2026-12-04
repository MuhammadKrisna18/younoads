package com.example.yoouutt.data.repository.extractor

import android.util.Log
import com.example.yoouutt.data.model.VideoItem
import com.example.yoouutt.ui.channel.ChannelSortOption
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class InnerTubeChannelSortHelper(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    fun fetchSortedVideos(
        channelId: String,
        channelName: String,
        channelAvatarUrl: String,
        sort: ChannelSortOption
    ): Pair<List<VideoItem>, String?>? {
        if (channelId.isBlank()) return null

        return try {
            val payload = JSONObject().apply {
                put("context", buildClientContext())
                put("browseId", channelId)
                put("params", VIDEOS_TAB_PARAMS)
            }

            val root = executeBrowseRequest(payload) ?: return null
            val richGrid = findRichGridRenderer(root) ?: return null
            val chipToken = findSortChipToken(richGrid, sort)

            if (chipToken != null && sort != ChannelSortOption.NEWEST) {
                return fetchContinuation(chipToken, channelName, channelAvatarUrl)
            }

            val items = richGrid.optJSONArray("contents") ?: return null
            parseGridItems(items, channelName, channelAvatarUrl)
        } catch (e: Exception) {
            Log.w(TAG, "InnerTube sorted fetch failed for $channelId ($sort)", e)
            null
        }
    }

    fun fetchContinuation(
        continuationToken: String,
        channelName: String,
        channelAvatarUrl: String
    ): Pair<List<VideoItem>, String?>? {
        if (continuationToken.isBlank()) return null

        return try {
            val payload = JSONObject().apply {
                put("context", buildClientContext())
                put("continuation", continuationToken)
            }

            val root = executeBrowseRequest(payload) ?: return null
            val actions = root.optJSONArray("onResponseReceivedActions") ?: return null

            val videos = mutableListOf<VideoItem>()
            var nextToken: String? = null

            for (i in 0 until actions.length()) {
                val action = actions.optJSONObject(i) ?: continue
                val items = action.optJSONObject("reloadContinuationItemsCommand")?.optJSONArray("continuationItems")
                    ?: action.optJSONObject("appendContinuationItemsAction")?.optJSONArray("continuationItems")
                    ?: continue
                val parsed = parseGridItems(items, channelName, channelAvatarUrl)
                videos.addAll(parsed.first)
                if (parsed.second != null) {
                    nextToken = parsed.second
                }
            }

            Pair(videos, nextToken)
        } catch (e: Exception) {
            Log.w(TAG, "InnerTube continuation fetch failed", e)
            null
        }
    }

    private fun executeBrowseRequest(payload: JSONObject): JSONObject? {
        val request = Request.Builder()
            .url(BROWSE_URL)
            .header("User-Agent", USER_AGENT)
            .header("Content-Type", "application/json")
            .header("Origin", "https://www.youtube.com")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                Log.w(TAG, "InnerTube browse HTTP ${response.code}")
                return null
            }
            val body = response.body?.string().orEmpty()
            if (body.isBlank()) return null
            return JSONObject(body)
        }
    }

    private fun buildClientContext(): JSONObject {
        return JSONObject().apply {
            put("client", JSONObject().apply {
                put("clientName", "WEB")
                put("clientVersion", "2.20241120.01.00")
                put("hl", "en")
                put("gl", "US")
            })
        }
    }

    private fun findRichGridRenderer(root: JSONObject): JSONObject? {
        val tabs = root.optJSONObject("contents")
            ?.optJSONObject("twoColumnBrowseResultsRenderer")
            ?.optJSONArray("tabs") ?: return null

        for (i in 0 until tabs.length()) {
            val tabRenderer = tabs.optJSONObject(i)?.optJSONObject("tabRenderer") ?: continue
            val richGrid = tabRenderer.optJSONObject("content")?.optJSONObject("richGridRenderer")
            if (richGrid != null) return richGrid
        }
        return null
    }

    private fun findSortChipToken(richGrid: JSONObject, sort: ChannelSortOption): String? {
        val chips = richGrid.optJSONObject("header")
            ?.optJSONObject("feedFilterChipBarRenderer")
            ?.optJSONArray("contents") ?: return null

        val targetIndex = when (sort) {
            ChannelSortOption.NEWEST -> 0
            ChannelSortOption.POPULAR -> 1
            ChannelSortOption.OLDEST -> 2
        }

        val targetLabels = when (sort) {
            ChannelSortOption.NEWEST -> setOf("latest", "terbaru", "newest")
            ChannelSortOption.POPULAR -> setOf("popular", "populer")
            ChannelSortOption.OLDEST -> setOf("oldest", "terlama")
        }

        var fallbackToken: String? = null

        for (i in 0 until chips.length()) {
            val chip = chips.optJSONObject(i)?.optJSONObject("chipCloudChipRenderer") ?: continue
            val text = extractText(chip.optJSONObject("text")).trim().lowercase()
            val token = chip.optJSONObject("navigationEndpoint")
                ?.optJSONObject("continuationCommand")
                ?.optString("token")
                ?.takeIf { it.isNotBlank() }

            if (i == targetIndex && token != null) {
                fallbackToken = token
            }
            if (text in targetLabels && token != null) {
                return token
            }
        }

        return fallbackToken
    }

    private fun parseGridItems(
        items: JSONArray,
        channelName: String,
        channelAvatarUrl: String
    ): Pair<List<VideoItem>, String?> {
        val videos = mutableListOf<VideoItem>()
        var nextToken: String? = null

        for (i in 0 until items.length()) {
            val item = items.optJSONObject(i) ?: continue
            val videoRenderer = item.optJSONObject("richItemRenderer")
                ?.optJSONObject("content")
                ?.optJSONObject("videoRenderer")

            if (videoRenderer != null) {
                parseVideoRenderer(videoRenderer, channelName, channelAvatarUrl)?.let {
                    videos.add(it)
                }
                continue
            }

            val contToken = item.optJSONObject("continuationItemRenderer")
                ?.optJSONObject("continuationEndpoint")
                ?.optJSONObject("continuationCommand")
                ?.optString("token")
                ?.takeIf { it.isNotBlank() }

            if (contToken != null) {
                nextToken = contToken
            }
        }

        return Pair(videos, nextToken)
    }

    private fun parseVideoRenderer(
        renderer: JSONObject,
        channelName: String,
        channelAvatarUrl: String
    ): VideoItem? {
        val videoId = renderer.optString("videoId").takeIf { it.isNotBlank() } ?: return null
        val title = extractText(renderer.optJSONObject("title")).ifBlank { "Untitled" }
        val durationText = extractText(renderer.optJSONObject("lengthText"))
        val viewCountText = extractText(renderer.optJSONObject("shortViewCountText"))
            .ifBlank { extractText(renderer.optJSONObject("viewCountText")) }
        val uploadDateText = extractText(renderer.optJSONObject("publishedTimeText"))

        val thumbnails = renderer.optJSONObject("thumbnail")?.optJSONArray("thumbnails")
        var bestThumb = ""
        if (thumbnails != null && thumbnails.length() > 0) {
            bestThumb = thumbnails.optJSONObject(thumbnails.length() - 1)?.optString("url").orEmpty()
        }
        if (bestThumb.isBlank()) {
            bestThumb = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
        }

        return VideoItem(
            id = videoId,
            title = title,
            uploaderName = channelName,
            uploaderAvatarUrl = channelAvatarUrl,
            thumbnailUrl = bestThumb,
            durationText = durationText,
            viewCountText = viewCountText,
            uploadDateText = uploadDateText,
            url = "https://www.youtube.com/watch?v=$videoId",
            viewCount = parseCompactCount(viewCountText)
        )
    }

    private fun extractText(obj: JSONObject?): String {
        if (obj == null) return ""
        val simple = obj.optString("simpleText")
        if (simple.isNotBlank()) return simple
        val runs = obj.optJSONArray("runs") ?: return ""
        val sb = StringBuilder()
        for (i in 0 until runs.length()) {
            sb.append(runs.optJSONObject(i)?.optString("text").orEmpty())
        }
        return sb.toString()
    }

    private fun parseCompactCount(text: String): Long {
        val clean = text.lowercase().replace("views", "").replace("view", "").replace(",", "").trim()
        if (clean.isBlank()) return 0L
        return try {
            when {
                clean.endsWith("b") -> (clean.dropLast(1).toDouble() * 1_000_000_000).toLong()
                clean.endsWith("m") -> (clean.dropLast(1).toDouble() * 1_000_000).toLong()
                clean.endsWith("k") -> (clean.dropLast(1).toDouble() * 1_000).toLong()
                else -> clean.filter { it.isDigit() }.toLongOrNull() ?: 0L
            }
        } catch (_: Exception) {
            0L
        }
    }

    companion object {
        private const val TAG = "InnerTubeChannelSort"
        private const val BROWSE_URL = "https://www.youtube.com/youtubei/v1/browse?prettyPrint=false"
        private const val VIDEOS_TAB_PARAMS = "EgZ2aWRlb3PyBgQKAjoA"
        private const val USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
    }
}
