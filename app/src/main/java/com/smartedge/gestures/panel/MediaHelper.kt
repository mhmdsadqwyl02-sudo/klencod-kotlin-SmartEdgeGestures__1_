package com.smartedge.gestures.panel

import android.content.ComponentName
import android.content.Context
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.provider.Settings
import android.view.KeyEvent

object MediaHelper {
    fun listenerEnabled(c: Context): Boolean {
        val list = Settings.Secure.getString(c.contentResolver, "enabled_notification_listeners") ?: return false
        val me = ComponentName(c, MediaListenerService::class.java).flattenToString()
        return list.split(':').any { it.equals(me, ignoreCase = true) }
    }

    /** Needs the notification-access permission; returns null without it. */
    fun controller(c: Context): MediaController? = try {
        val msm = c.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
        val all = msm.getActiveSessions(ComponentName(c, MediaListenerService::class.java))
        all.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING } ?: all.firstOrNull()
    } catch (_: Throwable) { null }

    fun title(c: Context): String? = try {
        val m = controller(c)?.metadata
        val t = m?.getString(MediaMetadata.METADATA_KEY_TITLE)
        val a = m?.getString(MediaMetadata.METADATA_KEY_ARTIST)
        when { t.isNullOrBlank() -> null; a.isNullOrBlank() -> t; else -> "$t • $a" }
    } catch (_: Throwable) { null }

    fun isPlaying(c: Context): Boolean =
        controller(c)?.playbackState?.state == PlaybackState.STATE_PLAYING ||
            (c.getSystemService(Context.AUDIO_SERVICE) as AudioManager).isMusicActive

    /** Works without any permission: the system routes the key to the active media app. */
    fun key(c: Context, code: Int) {
        try {
            val am = c.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code))
            am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code))
        } catch (_: Throwable) {}
    }
}
