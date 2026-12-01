package com.example.yoouutt.util

import android.content.Context
import androidx.annotation.StringRes
import androidx.media3.common.PlaybackException
import com.example.yoouutt.R
import com.example.yoouutt.YoouuttApp
import java.io.InterruptedIOException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException

object ErrorMessageMapper {

    fun map(
        throwable: Throwable?,
        context: Context = YoouuttApp.instance,
        @StringRes fallbackResId: Int = R.string.error_generic
    ): String {
        if (throwable == null) {
            return context.getString(fallbackResId)
        }

        if (throwable is PlaybackException) {
            return mapPlaybackException(throwable, context)
        }

        val causes = generateSequence(throwable) { it.cause }.take(8).toList()

        for (cause in causes) {
            when (cause) {
                is UnknownHostException,
                is ConnectException,
                is NoRouteToHostException -> return context.getString(R.string.error_no_internet)
                is SocketTimeoutException -> return context.getString(R.string.error_timeout)
                is SSLException -> return context.getString(R.string.error_ssl)
                is InterruptedIOException -> {
                    val msg = cause.message.orEmpty().lowercase()
                    if (msg.contains("timeout")) {
                        return context.getString(R.string.error_timeout)
                    }
                }
            }

            val msg = cause.message.orEmpty().lowercase()
            when {
                msg.contains("unable to resolve host") ||
                    msg.contains("no address associated") ||
                    msg.contains("failed to connect") ||
                    msg.contains("network is unreachable") ||
                    msg.contains("software caused connection abort") -> {
                    return context.getString(R.string.error_no_internet)
                }
                msg.contains("timeout") || msg.contains("timed out") -> {
                    return context.getString(R.string.error_timeout)
                }
                msg.contains("http 5") ||
                    msg.contains("response code 5") ||
                    msg.contains("429") ||
                    msg.contains("too many requests") -> {
                    return context.getString(R.string.error_server)
                }
            }
        }

        return context.getString(fallbackResId)
    }

    fun mapPlaybackException(
        error: PlaybackException,
        context: Context = YoouuttApp.instance
    ): String {
        return when (error.errorCode) {
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED -> {
                context.getString(R.string.error_no_internet)
            }
            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT -> {
                context.getString(R.string.error_timeout)
            }
            PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS,
            PlaybackException.ERROR_CODE_IO_UNSPECIFIED -> {
                map(error.cause, context, R.string.error_playback_media)
            }
            PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND -> {
                context.getString(R.string.error_offline_file_missing)
            }
            else -> {
                map(error.cause, context, R.string.error_playback_media)
            }
        }
    }
}
