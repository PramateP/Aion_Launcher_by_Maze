package com.gacaion.vlauncher

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.VolumeProvider
import android.media.audiofx.DynamicsProcessing
import android.media.audiofx.Equalizer
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Base64
import android.util.Log
import android.view.KeyEvent
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import kotlin.math.log10
import kotlin.math.roundToInt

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

        private const val PREFS_NAME = "aion_v_launcher_prefs"
        private const val KEY_SW_VOLUME_PCT = "software_volume_pct"

        @Volatile
        private var softwareDspForced = false

        @Volatile
        private var lastVolumeMode = "stream"

        private var dynamicsProc: Any? = null
        private var globalEq: Equalizer? = null

        private fun prefs(context: Context) =
            context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        private fun getStreamPct(am: AudioManager): Int {
            val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            val cur = am.getStreamVolume(AudioManager.STREAM_MUSIC)
            return ((cur.toFloat() / max.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
        }

        private fun applySoftwareVolume(context: Context, targetPct: Int): Int {
            val pct = targetPct.coerceIn(0, 100)
            prefs(context).edit().putInt(KEY_SW_VOLUME_PCT, pct).apply()
            val gainDb = when {
                pct <= 0 -> -60f
                pct >= 100 -> 0f
                else -> (20.0 * log10(pct / 100.0)).toFloat().coerceIn(-42f, 0f)
            }
            var dspOk = false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                try {
                    val dp = (dynamicsProc as? DynamicsProcessing) ?: run {
                        val cfg = DynamicsProcessing.Config.Builder(
                            DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
                            2,
                            false, 0,
                            false, 0,
                            false, 0,
                            false
                        ).build()
                        DynamicsProcessing(0, 0, cfg).also { dynamicsProc = it }
                    }
                    dp.setInputGainAllChannelsTo(gainDb)
                    dp.enabled = pct < 100
                    dspOk = true
                } catch (e: Exception) {
                    Log.w(TAG, "DynamicsProcessing unavailable for session 0", e)
                    try { (dynamicsProc as? DynamicsProcessing)?.release() } catch (_: Exception) {}
                    dynamicsProc = null
                }
            }
            if (!dspOk) {
                try {
                    val eq = globalEq ?: Equalizer(0, 0).also { globalEq = it }
                    val range = eq.bandLevelRange
                    val minMb = range.getOrNull(0)?.toInt() ?: -1500
                    val maxMb = range.getOrNull(1)?.toInt() ?: 1500
                    val levelMb = (gainDb * 100f).roundToInt().coerceIn(minMb, maxMb).toShort()
                    val bands = eq.numberOfBands.toInt()
                    for (b in 0 until bands) {
                        eq.setBandLevel(b.toShort(), if (pct >= 100) 0.toShort() else levelMb)
                    }
                    eq.enabled = pct < 100
                    dspOk = true
                } catch (e: Exception) {
                    Log.w(TAG, "Global Equalizer unavailable for session 0", e)
                    try { globalEq?.release() } catch (_: Exception) {}
                    globalEq = null
                }
            }
            lastVolumeMode = if (dspOk) "software_dsp" else "fixed_carplay"
            return pct
        }

        private fun resetSoftwareDspIfUnity() {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    (dynamicsProc as? DynamicsProcessing)?.let {
                        it.setInputGainAllChannelsTo(0f)
                        it.enabled = false
                    }
                }
            } catch (_: Exception) {}
            try {
                globalEq?.let { eq ->
                    val bands = eq.numberOfBands.toInt()
                    for (b in 0 until bands) {
                        eq.setBandLevel(b.toShort(), 0.toShort())
                    }
                    eq.enabled = false
                }
            } catch (_: Exception) {}
        }

        fun getVolumeMode(context: Context): String {
            return try {
                val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                if (am != null && (am.isVolumeFixed || softwareDspForced) && lastVolumeMode == "stream") {
                    "software_dsp"
                } else {
                    lastVolumeMode
                }
            } catch (_: Exception) {
                lastVolumeMode
            }
        }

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
                if (am.isVolumeFixed || softwareDspForced) {
                    val saved = prefs(context).getInt(KEY_SW_VOLUME_PCT, 100).coerceIn(0, 100)
                    if (saved < 100) {
                        applySoftwareVolume(context, saved)
                    } else if (lastVolumeMode == "stream") {
                        lastVolumeMode = "software_dsp"
                    }
                    saved
                } else {
                    lastVolumeMode = "stream"
                    getStreamPct(am)
                }
            } catch (_: Exception) {
                60
            }
        }

        fun setVolumePercent(context: Context, percent: Int): Int {
            val pct = percent.coerceIn(0, 100)
            return try {
                val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return pct
                // Layer 2: Forward absolute volume to active MediaController when supported
                val svc = instance
                val controller = if (svc != null && isListenerEnabled(context)) svc.selectBestController() else null
                if (controller != null) {
                    try {
                        val pInfo = controller.playbackInfo
                        if (pInfo != null && pInfo.volumeControl == VolumeProvider.VOLUME_CONTROL_ABSOLUTE && pInfo.maxVolume > 0) {
                            val remoteIdx = ((pct / 100f) * pInfo.maxVolume).roundToInt().coerceIn(0, pInfo.maxVolume)
                            controller.setVolumeTo(remoteIdx, 0)
                        }
                    } catch (_: Exception) {}
                }

                // Layer 1: STREAM_MUSIC (when box is not fixed-volume)
                if (!am.isVolumeFixed && !softwareDspForced) {
                    val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                    val cur = am.getStreamVolume(AudioManager.STREAM_MUSIC)
                    val targetIdx = ((pct / 100f) * max).roundToInt().coerceIn(0, max)
                    try {
                        am.setStreamVolume(AudioManager.STREAM_MUSIC, targetIdx, 0)
                    } catch (_: SecurityException) {}
                    val after = am.getStreamVolume(AudioManager.STREAM_MUSIC)
                    if (targetIdx < cur && cur == max && after == max) {
                        // AI Box firmware refused to lower STREAM_MUSIC from max -> engage software DSP
                        softwareDspForced = true
                        return applySoftwareVolume(context, pct)
                    }
                    lastVolumeMode = "stream"
                    resetSoftwareDspIfUnity()
                    return getStreamPct(am)
                }

                // Layer 3: Software DSP gain attenuation fallback (fixed-volume CarPlay AI Boxes)
                applySoftwareVolume(context, pct)
            } catch (_: Exception) {
                getVolumePercent(context)
            }
        }

        fun adjustVolume(context: Context, direction: Int): Int {
            val stepDir = if (direction >= 0) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER
            return try {
                val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return 60
                // Layer 2: Forward relative step to active MediaController when supported
                val svc = instance
                val controller = if (svc != null && isListenerEnabled(context)) svc.selectBestController() else null
                if (controller != null) {
                    try {
                        val pInfo = controller.playbackInfo
                        if (pInfo != null && pInfo.volumeControl != VolumeProvider.VOLUME_CONTROL_FIXED) {
                            controller.adjustVolume(stepDir, 0)
                        }
                    } catch (_: Exception) {}
                }

                // Layer 1: STREAM_MUSIC (FLAG_SHOW_UI + explicit index fallback)
                if (!am.isVolumeFixed && !softwareDspForced) {
                    val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                    val cur = am.getStreamVolume(AudioManager.STREAM_MUSIC)
                    try {
                        am.adjustStreamVolume(AudioManager.STREAM_MUSIC, stepDir, AudioManager.FLAG_SHOW_UI)
                    } catch (_: SecurityException) {
                        try {
                            am.adjustStreamVolume(AudioManager.STREAM_MUSIC, stepDir, 0)
                        } catch (_: Exception) {}
                    }
                    var after = am.getStreamVolume(AudioManager.STREAM_MUSIC)
                    if (after == cur && ((direction >= 0 && cur < max) || (direction < 0 && cur > 0))) {
                        val targetIdx = (cur + if (direction >= 0) 1 else -1).coerceIn(0, max)
                        try {
                            am.setStreamVolume(AudioManager.STREAM_MUSIC, targetIdx, AudioManager.FLAG_SHOW_UI)
                        } catch (_: SecurityException) {
                            try {
                                am.setStreamVolume(AudioManager.STREAM_MUSIC, targetIdx, 0)
                            } catch (_: Exception) {}
                        }
                        after = am.getStreamVolume(AudioManager.STREAM_MUSIC)
                    }
                    if (direction < 0 && cur == max && after == max) {
                        // Firmware locked stream at 100% -> engage software DSP attenuation
                        softwareDspForced = true
                        val saved = prefs(context).getInt(KEY_SW_VOLUME_PCT, 100)
                        return applySoftwareVolume(context, saved - 5)
                    }
                    lastVolumeMode = "stream"
                    resetSoftwareDspIfUnity()
                    return getStreamPct(am)
                }

                // Layer 3: Software DSP gain attenuation fallback
                val saved = prefs(context).getInt(KEY_SW_VOLUME_PCT, 100)
                val delta = if (direction >= 0) 5 else -5
                applySoftwareVolume(context, saved + delta)
            } catch (_: Exception) {
                getVolumePercent(context)
            }
        }

        fun getStatusJson(context: Context): String {
            val svc = instance
            val perm = isListenerEnabled(context)
            val vol = getVolumePercent(context)
            val volMode = getVolumeMode(context)
            if (svc != null && perm) {
                val controller = svc.selectBestController()
                if (controller != null) {
                    return svc.buildSnapshotJson(controller, perm, vol, volMode)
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
                put("volumeMode", volMode)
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
        volPercent: Int,
        volMode: String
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
            put("volumeMode", volMode)
        }.toString()
    }
}
