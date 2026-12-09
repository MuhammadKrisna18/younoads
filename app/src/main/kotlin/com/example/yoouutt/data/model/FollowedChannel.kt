package com.example.yoouutt.data.model

data class FollowedChannel(
    val channelUrl: String,
    val channelName: String,
    val avatarUrl: String = "",
    val followedAt: Long = System.currentTimeMillis()
)
