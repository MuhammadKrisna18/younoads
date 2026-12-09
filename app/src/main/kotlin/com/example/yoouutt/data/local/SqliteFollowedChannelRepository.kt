package com.example.yoouutt.data.local

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import com.example.yoouutt.data.model.FollowedChannel
import com.example.yoouutt.data.repository.FollowedChannelRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SqliteFollowedChannelRepository(
    context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val dbHelper: WatchHistoryDbHelper = WatchHistoryDbHelper(context)
) : FollowedChannelRepository {

    private val followedFlow = MutableStateFlow<List<FollowedChannel>>(emptyList())
    private val initScope = CoroutineScope(SupervisorJob() + ioDispatcher)

    init {
        initScope.launch {
            loadFollowedChannelsIntoFlow()
        }
    }

    override fun getFollowedChannels(): Flow<List<FollowedChannel>> = followedFlow.asStateFlow()

    override suspend fun isFollowing(channelUrl: String): Boolean = withContext(ioDispatcher) {
        if (channelUrl.isBlank()) return@withContext false
        val db = dbHelper.readableDatabase
        val cursor = db.query(
            WatchHistoryDbHelper.TABLE_FOLLOWED_CHANNELS,
            arrayOf(WatchHistoryDbHelper.COL_FC_URL),
            "${WatchHistoryDbHelper.COL_FC_URL} = ?",
            arrayOf(channelUrl),
            null,
            null,
            null
        )
        cursor.use { it.moveToFirst() }
    }

    override suspend fun followChannel(channel: FollowedChannel): Unit = withContext(ioDispatcher) {
        if (channel.channelUrl.isBlank()) return@withContext
        val db = dbHelper.writableDatabase
        val values = ContentValues().apply {
            put(WatchHistoryDbHelper.COL_FC_URL, channel.channelUrl)
            put(WatchHistoryDbHelper.COL_FC_NAME, channel.channelName)
            put(WatchHistoryDbHelper.COL_FC_AVATAR, channel.avatarUrl)
            put(WatchHistoryDbHelper.COL_FC_FOLLOWED_AT, channel.followedAt)
        }
        db.insertWithOnConflict(
            WatchHistoryDbHelper.TABLE_FOLLOWED_CHANNELS,
            null,
            values,
            SQLiteDatabase.CONFLICT_REPLACE
        )
        loadFollowedChannelsIntoFlow()
    }

    override suspend fun unfollowChannel(channelUrl: String): Unit = withContext(ioDispatcher) {
        if (channelUrl.isBlank()) return@withContext
        val db = dbHelper.writableDatabase
        db.delete(
            WatchHistoryDbHelper.TABLE_FOLLOWED_CHANNELS,
            "${WatchHistoryDbHelper.COL_FC_URL} = ?",
            arrayOf(channelUrl)
        )
        loadFollowedChannelsIntoFlow()
    }

    private fun loadFollowedChannelsIntoFlow() {
        val db = dbHelper.readableDatabase
        val cursor = db.query(
            WatchHistoryDbHelper.TABLE_FOLLOWED_CHANNELS,
            null,
            null,
            null,
            null,
            null,
            "${WatchHistoryDbHelper.COL_FC_FOLLOWED_AT} DESC"
        )
        val result = mutableListOf<FollowedChannel>()
        cursor.use {
            val urlIdx = it.getColumnIndexOrThrow(WatchHistoryDbHelper.COL_FC_URL)
            val nameIdx = it.getColumnIndexOrThrow(WatchHistoryDbHelper.COL_FC_NAME)
            val avatarIdx = it.getColumnIndexOrThrow(WatchHistoryDbHelper.COL_FC_AVATAR)
            val followedAtIdx = it.getColumnIndexOrThrow(WatchHistoryDbHelper.COL_FC_FOLLOWED_AT)
            while (it.moveToNext()) {
                result.add(
                    FollowedChannel(
                        channelUrl = it.getString(urlIdx),
                        channelName = it.getString(nameIdx),
                        avatarUrl = it.getString(avatarIdx),
                        followedAt = it.getLong(followedAtIdx)
                    )
                )
            }
        }
        followedFlow.value = result
    }
}
