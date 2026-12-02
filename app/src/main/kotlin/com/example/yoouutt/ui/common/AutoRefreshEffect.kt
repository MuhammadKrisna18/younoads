package com.example.yoouutt.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.yoouutt.YoouuttApp

@Composable
fun AutoRefreshOnReconnectEffect(
    isError: Boolean,
    onRefresh: () -> Unit
) {
    val isOnline by YoouuttApp.instance.networkMonitor.isOnline.collectAsStateWithLifecycle()
    var wasOffline by remember { mutableStateOf(!isOnline) }

    LaunchedEffect(isOnline, isError) {
        if (!isOnline) {
            wasOffline = true
        } else if (wasOffline && isError) {
            wasOffline = false
            onRefresh()
        } else {
            wasOffline = false
        }
    }
}
