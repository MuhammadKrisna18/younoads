package com.example.yoouutt.data.repository.extractor

import com.example.yoouutt.data.model.StreamData
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.Collections
import java.util.concurrent.ExecutorCompletionService
import java.util.concurrent.Executors
import java.util.concurrent.Future
import java.util.concurrent.TimeUnit

class PipedFallbackExtractor(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()
) {
    private enum class ApiType {
        PIPED,
        INVIDIOUS
    }

    private data class FallbackEndpoint(
        val type: ApiType,
        val baseUrl: String
    )

    private val endpoints = listOf(
        FallbackEndpoint(ApiType.PIPED, "https://api.piped.private.coffee"),
        FallbackEndpoint(ApiType.PIPED, "https://pipedapi.ducks.party"),
        FallbackEndpoint(ApiType.INVIDIOUS, "https://yt.chocolatemoo53.com"),
        FallbackEndpoint(ApiType.PIPED, "https://pipedapi.kavin.rocks")
    )

    private val raceExecutor = Executors.newFixedThreadPool(endpoints.size)

    @Volatile
    private var lastWorkingEndpoint: FallbackEndpoint? = null

    fun extractStreamData(videoUrl: String): StreamData? {
        val videoId = extractVideoId(videoUrl)
        if (videoId.isBlank()) return null

        val orderedEndpoints = lastWorkingEndpoint?.let { preferred ->
            listOf(preferred) + endpoints.filter { it != preferred }
        } ?: endpoints

        val completionService = ExecutorCompletionService<Pair<FallbackEndpoint, StreamData?>>(raceExecutor)
        val activeCalls = Collections.synchronizedList(mutableListOf<Call>())
        val futures = orderedEndpoints.map { endpoint ->
            completionService.submit {
                endpoint to fetchFromEndpoint(endpoint, videoId, activeCalls)
            }
        }

        try {
            repeat(futures.size) {
                val completed: Future<Pair<FallbackEndpoint, StreamData?>> = completionService.take()
                val (endpoint, result) = try {
                    completed.get()
                } catch (_: Exception) {
                    null to null
                }
                if (result != null && endpoint != null) {
                    lastWorkingEndpoint = endpoint
                    futures.forEach { it.cancel(true) }
                    synchronized(activeCalls) {
                        activeCalls.forEach { it.cancel() }
                    }
                    return result
                }
            }
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
        } finally {
            futures.forEach { it.cancel(true) }
            synchronized(activeCalls) {
                activeCalls.forEach { it.cancel() }
            }
        }
        return null
    }

    private fun fetchFromEndpoint(
        endpoint: FallbackEndpoint,
        videoId: String,
        activeCalls: MutableList<Call>
    ): StreamData? {
        return try {
            val targetUrl = when (endpoint.type) {
                ApiType.PIPED -> "${endpoint.baseUrl}/streams/$videoId"
                ApiType.INVIDIOUS -> "${endpoint.baseUrl}/api/v1/videos/$videoId"
            }

            val request = Request.Builder()
                .url(targetUrl)
                .header("User-Agent", "Mozilla/5.0 (Android; Mobile; rv:130.0) Gecko/130.0 Firefox/130.0")
                .build()

            val call = client.newCall(request)
            activeCalls.add(call)
            try {
                call.execute().use { response ->
                    if (!response.isSuccessful) return null
                    val bodyString = response.body?.string().orEmpty()
                    if (bodyString.isBlank()) return null

                    val json = JSONObject(bodyString)
                    when (endpoint.type) {
                        ApiType.PIPED -> FallbackStreamParser.parsePipedResponse(videoId, json)
                        ApiType.INVIDIOUS -> FallbackStreamParser.parseInvidiousResponse(videoId, json)
                    }
                }
            } finally {
                activeCalls.remove(call)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun extractVideoId(url: String): String {
        return when {
            url.contains("v=") -> url.substringAfter("v=").substringBefore("&")
            url.contains("youtu.be/") -> url.substringAfter("youtu.be/").substringBefore("?").substringBefore("&")
            url.contains("embed/") -> url.substringAfter("embed/").substringBefore("?").substringBefore("&")
            url.contains("shorts/") -> url.substringAfter("shorts/").substringBefore("?").substringBefore("&")
            else -> url.trim().removePrefix("https://").removePrefix("http://")
        }
    }
}
