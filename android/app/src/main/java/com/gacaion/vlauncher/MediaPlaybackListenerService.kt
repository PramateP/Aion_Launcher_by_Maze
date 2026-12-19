package com.gacaion.vlauncher

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Base64
import android.util.Log
import android.view.KeyEvent
import org.json.JSONObject
import java.io.ByteArrayOutputStream

/**
 * NotificationListenerService + MediaSessionManager bridge for real playback telemetry & controls
 * with Spotify, YouTube Music, and other Android AI Box media apps.
 */
class MediaPlaybackListenerService : NotificationListenerService() {

    companion object {
        private const val TAG = "AionMediaBridge"
        private val PREFERRED_PACKAGES = listOf(
            "com.spotify.music",
            "com.google.android.apps.youtube.music",
            "com.google.android.youtube"
        )

        @Volatile
        var instance: MediaPlaybackListenerService? = null
            private set

        @Volatile
        var onMediaUpdateListener: ((String) -> Unit)? = null

        @Volatile
        var onMapsNavUpdateListener: ((String) -> Unit)? = null

        @Volatile
        var activeMapsNavJson: String = "{\"active\":false}"
            private set

        @Volatile
        var latestArtworkBitmap: Bitmap? = null
            private set

        @Volatile
        var activePackageName: String = ""
            private set

        @Volatile
        var preferredSourcePkg: String = ""

        @Volatile
        private var cachedArtworkKey: String = ""

        @Volatile
        private var cachedArtworkBase64: String = ""

        fun getActiveSessionPackages(context: Context): List<String> {
            val svc = instance ?: return emptyList()
            if (!isListenerEnabled(context)) return emptyList()
            return try {
                val component = ComponentName(context, MediaPlaybackListenerService::class.java)
                val list = svc.mediaSessionManager?.getActiveSessions(component) ?: emptyList()
                list.mapNotNull { it.packageName?.takeIf { p -> p.isNotBlank() } }.distinct()
            } catch (_: Exception) {
                emptyList()
            }
        }

        fun selectMediaSource(context: Context, packageName: String, launchIfInactive: Boolean = true): Boolean {
            val pkg = packageName.trim()
            if (pkg.isBlank()) return false
            preferredSourcePkg = pkg
            val svc = instance
            if (svc != null && isListenerEnabled(context)) {
                try {
                    val component = ComponentName(context, MediaPlaybackListenerService::class.java)
                    val list = svc.mediaSessionManager?.getActiveSessions(component) ?: emptyList()
                    val matched = list.firstOrNull { it.packageName == pkg }
                    if (matched != null) {
                        svc.attachController(matched)
                        svc.emitSnapshot()
                        return true
                    }
                } catch (_: Exception) {}
            }
            if (!launchIfInactive) return false
            return openActiveMediaApp(context, fallbackPkg = pkg)
        }

        fun openActiveMediaApp(context: Context, fallbackPkg: String = "com.spotify.music"): Boolean {
            return try {
                val targetPkg = fallbackPkg.takeIf { it.isNotBlank() && it != "com.spotify.music" }
                    ?: activePackageName.takeIf { it.isNotBlank() }
                    ?: fallbackPkg
                val pm = context.packageManager
                val intent = pm.getLaunchIntentForPackage(targetPkg)
                    ?: pm.getLaunchIntentForPackage("com.spotify.music")
                    ?: pm.getLaunchIntentForPackage("com.google.android.apps.youtube.music")
                    ?: pm.getLaunchIntentForPackage("com.google.android.youtube")
                    ?: return false
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                true
            } catch (_: Exception) {
                false
            }
        }

        fun isListenerEnabled(context: Context): Boolean {
            return try {
                val enabled = Settings.Secure.getString(
                    context.contentResolver,
                    "enabled_notification_listeners"
                ) ?: ""
                val component = ComponentName(context, MediaPlaybackListenerService::class.java).flattenToString()
                val shortComponent = ComponentName(context, MediaPlaybackListenerService::class.java).flattenToShortString()
                enabled.contains(component) || enabled.contains(shortComponent)
            } catch (_: Exception) {
                false
            }
        }

        fun getVolumePercent(context: Context): Int {
            return try {
                val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return 60
                val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                val cur = am.getStreamVolume(AudioManager.STREAM_MUSIC)
                ((cur.toFloat() / max.toFloat()) * 100f).toInt().coerceIn(0, 100)
            } catch (_: Exception) {
                60
            }
        }

        fun setVolumePercent(context: Context, percent: Int): Int {
            return try {
                val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return 60
                val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                val target = ((percent.coerceIn(0, 100) / 100f) * max).toInt().coerceIn(0, max)
                am.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
                getVolumePercent(context)
            } catch (_: Exception) {
                getVolumePercent(context)
            }
        }

        fun adjustVolume(context: Context, direction: Int): Int {
            return try {
                val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return 60
                val dir = if (direction >= 0) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER
                am.adjustStreamVolume(AudioManager.STREAM_MUSIC, dir, 0)
                getVolumePercent(context)
            } catch (_: Exception) {
                getVolumePercent(context)
            }
        }

        fun getStatusJson(context: Context): String {
            val svc = instance
            val perm = isListenerEnabled(context)
            val vol = getVolumePercent(context)
            if (svc != null && perm) {
                val controller = svc.selectBestController()
                if (controller != null) {
                    return svc.buildSnapshotJson(controller, perm, vol)
                }
            }
            return JSONObject().apply {
                put("hasSession", false)
                put("permissionGranted", perm)
                put("packageName", "")
                put("preferredPackage", preferredSourcePkg)
                put("activeSessionPackages", org.json.JSONArray(getActiveSessionPackages(context)))
                put("sourceName", if (perm) "พร้อมรับเสียง Spotify / YT Music" else "โหมดจำลอง (รออนุญาต Media Listener)")
                put("title", "")
                put("artist", "")
                put("album", "")
                put("playing", false)
                put("positionMs", 0L)
                put("durationMs", 0L)
                put("artworkBase64", "")
                put("volumePercent", vol)
            }.toString()
        }

        fun controlPlayback(context: Context, action: String): Boolean {
            val svc = instance
            val controller = if (svc != null && isListenerEnabled(context)) svc.selectBestController() else null
            if (controller != null) {
                return try {
                    val tc = controller.transportControls
                    when (action.lowercase()) {
                        "play" -> tc.play()
                        "pause" -> tc.pause()
                        "toggle" -> {
                            val isPlaying = controller.playbackState?.state == PlaybackState.STATE_PLAYING
                            if (isPlaying) tc.pause() else tc.play()
                        }
                        "next" -> tc.skipToNext()
                        "prev", "previous" -> tc.skipToPrevious()
                        else -> return false
                    }
                    true
                } catch (e: Exception) {
                    Log.w(TAG, "TransportControls failed, falling back to media key", e)
                    dispatchMediaKeyFallback(context, action)
                }
            }
            return dispatchMediaKeyFallback(context, action)
        }

        private fun dispatchMediaKeyFallback(context: Context, action: String): Boolean {
            return try {
                val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return false
                val keyCode = when (action.lowercase()) {
                    "play" -> KeyEvent.KEYCODE_MEDIA_PLAY
                    "pause" -> KeyEvent.KEYCODE_MEDIA_PAUSE
                    "toggle" -> KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
                    "next" -> KeyEvent.KEYCODE_MEDIA_NEXT
                    "prev", "previous" -> KeyEvent.KEYCODE_MEDIA_PREVIOUS
                    else -> return false
                }
                am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
                am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    private var mediaSessionManager: MediaSessionManager? = null
    private var activeController: MediaController? = null

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        attachController(pickPreferredController(controllers ?: emptyList()))
        emitSnapshot()
    }

    private val controllerCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            emitSnapshot()
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
            emitSnapshot()
        }

        override fun onSessionDestroyed() {
            refreshActiveSessions()
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        instance = this
        try {
            val msm = getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
            mediaSessionManager = msm
            val component = ComponentName(this, MediaPlaybackListenerService::class.java)
            msm?.addOnActiveSessionsChangedListener(sessionsListener, component)
            refreshActiveSessions()
            scanActiveMapsNotifications()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to bind MediaSessionManager", e)
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        if (sbn.packageName == "com.google.android.apps.maps") {
            updateMapsNavFromNotification(sbn)
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        if (sbn == null) return
        if (sbn.packageName == "com.google.android.apps.maps" && sbn.isOngoing) {
            scanActiveMapsNotifications()
        }
    }

    private fun scanActiveMapsNotifications() {
        try {
            val active = activeNotifications ?: emptyArray()
            val mapsNotif = active.firstOrNull {
                it.packageName == "com.google.android.apps.maps" && it.isOngoing
            }
            if (mapsNotif != null) {
                updateMapsNavFromNotification(mapsNotif)
            } else {
                activeMapsNavJson = JSONObject().apply { put("active", false) }.toString()
                onMapsNavUpdateListener?.invoke(activeMapsNavJson)
            }
        } catch (_: Exception) {}
    }

    private fun updateMapsNavFromNotification(sbn: StatusBarNotification) {
        try {
            if (!sbn.isOngoing) return
            val extras = sbn.notification?.extras ?: return
            val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
            val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
            val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()?.trim().orEmpty()
            val isActive = title.isNotBlank() || text.isNotBlank()
            activeMapsNavJson = JSONObject().apply {
                put("active", isActive)
                put("title", title)
                put("text", text)
                put("eta", subText)
                put("updatedAt", System.currentTimeMillis())
            }.toString()
            onMapsNavUpdateListener?.invoke(activeMapsNavJson)
        } catch (_: Exception) {}
    }

    override fun onListenerDisconnected() {
        cleanupSessionHooks()
        if (instance === this) instance = null
        super.onListenerDisconnected()
    }

    override fun onDestroy() {
        cleanupSessionHooks()
        if (instance === this) instance = null
        super.onDestroy()
    }

    private fun cleanupSessionHooks() {
        try {
            activeController?.unregisterCallback(controllerCallback)
        } catch (_: Exception) {}
        activeController = null
        try {
            mediaSessionManager?.removeOnActiveSessionsChangedListener(sessionsListener)
        } catch (_: Exception) {}
    }

    private fun refreshActiveSessions() {
        try {
            val component = ComponentName(this, MediaPlaybackListenerService::class.java)
            val list = mediaSessionManager?.getActiveSessions(component) ?: emptyList()
            attachController(pickPreferredController(list))
            emitSnapshot()
        } catch (e: Exception) {
            Log.w(TAG, "refreshActiveSessions error", e)
        }
    }

    internal fun selectBestController(): MediaController? {
        return try {
            val component = ComponentName(this, MediaPlaybackListenerService::class.java)
            val list = mediaSessionManager?.getActiveSessions(component) ?: emptyList()
            val picked = pickPreferredController(list)
            if (picked !== activeController) {
                attachController(picked)
            }
            picked
        } catch (_: Exception) {
            activeController
        }
    }

    private fun pickPreferredController(controllers: List<MediaController>): MediaController? {
        if (controllers.isEmpty()) return null
        if (preferredSourcePkg.isNotBlank()) {
            controllers.firstOrNull { it.packageName == preferredSourcePkg }?.let { return it }
        }
        val playingPreferred = controllers.firstOrNull {
            it.packageName in PREFERRED_PACKAGES && it.playbackState?.state == PlaybackState.STATE_PLAYING
        }
        if (playingPreferred != null) return playingPreferred

        val anyPlaying = controllers.firstOrNull {
            it.playbackState?.state == PlaybackState.STATE_PLAYING
        }
        if (anyPlaying != null) return anyPlaying

        val anyPreferred = controllers.firstOrNull { it.packageName in PREFERRED_PACKAGES }
        return anyPreferred ?: controllers.firstOrNull()
    }

    private fun attachController(controller: MediaController?) {
        if (activeController === controller) return
        try {
            activeController?.unregisterCallback(controllerCallback)
        } catch (_: Exception) {}
        activeController = controller
        try {
            controller?.registerCallback(controllerCallback)
        } catch (_: Exception) {}
    }

    private fun emitSnapshot() {
        val json = getStatusJson(this)
        onMediaUpdateListener?.invoke(json)
    }

    private fun friendlySourceName(pkg: String): String {
        return when (pkg) {
            "com.spotify.music" -> "SPOTIFY • AI BOX"
            "com.google.android.apps.youtube.music" -> "YOUTUBE MUSIC"
            "com.google.android.youtube" -> "YOUTUBE"
            else -> try {
                val appInfo = packageManager.getApplicationInfo(pkg, 0)
                packageManager.getApplicationLabel(appInfo).toString().uppercase()
            } catch (_: Exception) {
                pkg.uppercase()
            }
        }
    }

    private fun bitmapToBase64(bmp: Bitmap?, cacheKey: String): String {
        if (bmp == null) return ""
        if (cacheKey.isNotEmpty() && cacheKey == cachedArtworkKey && cachedArtworkBase64.isNotEmpty()) {
            return cachedArtworkBase64
        }
        return try {
            val scaled = Bitmap.createScaledBitmap(bmp, 128, 128, true)
            val stream = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 78, stream)
            val encoded = Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)
            cachedArtworkKey = cacheKey
            cachedArtworkBase64 = encoded
            encoded
        } catch (_: Exception) {
            ""
        }
    }

    internal fun buildSnapshotJson(
        controller: MediaController,
        permGranted: Boolean,
        volPercent: Int
    ): String {
        val meta = controller.metadata
        val pb = controller.playbackState
        val pkg = controller.packageName ?: ""
        val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: ""
        val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)
            ?: ""
        val album = meta?.getString(MediaMetadata.METADATA_KEY_ALBUM) ?: ""
        val duration = meta?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L
        val pos = pb?.position ?: 0L
        val isPlaying = pb?.state == PlaybackState.STATE_PLAYING
        val artBmp = meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_ART)
        activePackageName = pkg
        latestArtworkBitmap = artBmp
        val artB64 = bitmapToBase64(artBmp, "$pkg|$title|$artist")

        return JSONObject().apply {
            put("hasSession", true)
            put("permissionGranted", permGranted)
            put("packageName", pkg)
            put("preferredPackage", preferredSourcePkg)
            put("activeSessionPackages", org.json.JSONArray(getActiveSessionPackages(this@MediaPlaybackListenerService)))
            put("sourceName", friendlySourceName(pkg))
            put("title", title)
            put("artist", artist)
            put("album", album)
            put("playing", isPlaying)
            put("positionMs", pos.coerceAtLeast(0L))
            put("durationMs", duration.coerceAtLeast(0L))
            put("artworkBase64", artB64)
            put("volumePercent", volPercent)
        }.toString()
    }
}
