package com.example.yoouutt.data.repository

import com.example.yoouutt.data.model.FollowedChannel
import kotlinx.coroutines.flow.Flow

interface FollowedChannelRepository {
    fun getFollowedChannels(): Flow<List<FollowedChannel>>
    suspend fun isFollowing(channelUrl: String): Boolean
    suspend fun followChannel(channel: FollowedChannel)
    suspend fun unfollowChannel(channelUrl: String)
}
