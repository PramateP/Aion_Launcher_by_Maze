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
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.support.v4.media.session.MediaControllerCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import android.util.Base64
import android.util.Log
import android.view.KeyEvent
import androidx.media3.common.Player
import androidx.media3.session.MediaController as Media3Controller
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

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

        fun getStatusJson(context: Context): String {
            val svc = instance
            val perm = isListenerEnabled(context)
            if (svc != null && perm) {
                val controller = svc.selectBestController()
                if (controller != null) {
                    return svc.buildSnapshotJson(controller, perm)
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
                put("shuffleEnabled", false)
                put("shuffleSupported", false)
            }.toString()
        }

        fun toggleShuffleDetailed(context: Context): JSONObject {
            if (!isListenerEnabled(context)) {
                return JSONObject()
                    .put("ok", false)
                    .put("reason", "no_permission")
                    .put("message", "กรุณาเปิดสิทธิ์ Media Listener ก่อนใช้งานปุ่มสุ่มเพลง")
            }
            val svc = instance
            val controller = svc?.selectBestController()
            if (svc == null || controller == null) {
                return JSONObject()
                    .put("ok", false)
                    .put("reason", "no_session")
                    .put("message", "เปิดเล่นเพลงใน Spotify หรือ YouTube Music ก่อนสั่งสุ่มเพลง")
            }

            val pkg = controller.packageName.orEmpty()
            val (beforeEnabled, supported) = svc.resolveShuffleState(controller)
            val beforeReported = svc.readReportedShuffleOrNull(controller)
            val targetEnabled = !beforeEnabled
            val targetMode = if (targetEnabled) PlaybackStateCompat.SHUFFLE_MODE_ALL else PlaybackStateCompat.SHUFFLE_MODE_NONE

            val customAct = svc.findShuffleCustomAction(controller.playbackState)
            val notifAct = svc.findShuffleNotificationAction(pkg)
            var dispatchedVia = "none"

            try {
                when {
                    customAct != null -> {
                        controller.transportControls.sendCustomAction(customAct, customAct.extras)
                        dispatchedVia = "custom_action"
                    }
                    svc.m3SupportsShuffle && svc.activeMedia3Controller != null -> {
                        svc.mainHandler.post {
                            try {
                                svc.activeMedia3Controller?.shuffleModeEnabled = targetEnabled
                            } catch (_: Exception) {}
                        }
                        dispatchedVia = "media3"
                    }
                    svc.activeCompatController != null -> {
                        svc.activeCompatController?.transportControls?.setShuffleMode(targetMode)
                        dispatchedVia = "compat"
                    }
                    notifAct != null -> {
                        notifAct.actionIntent.send()
                        dispatchedVia = "notification"
                    }
                    else -> {
                        val b = Bundle().apply {
                            putInt("android.support.v4.media.session.action.ARGUMENT_SHUFFLE_MODE", targetMode)
                        }
                        controller.transportControls.sendCustomAction(
                            "android.support.v4.media.session.action.SET_SHUFFLE_MODE",
                            b
                        )
                        dispatchedVia = "raw_custom_action"
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Primary shuffle dispatch ($dispatchedVia) failed", e)
            }

            if (beforeReported == null) {
                svc.optimisticShuffleByPkg[pkg] = targetEnabled
                svc.emitSnapshot()
            }

            svc.mainHandler.postDelayed({
                val cur = svc.selectBestController() ?: return@postDelayed
                if (cur.packageName != pkg) return@postDelayed
                val afterReported = svc.readReportedShuffleOrNull(cur)
                if (beforeReported != null && afterReported == beforeReported) {
                    try {
                        if (dispatchedVia == "custom_action") {
                            if (svc.m3SupportsShuffle && svc.activeMedia3Controller != null) {
                                svc.activeMedia3Controller?.shuffleModeEnabled = targetEnabled
                            } else if (svc.activeCompatController != null) {
                                svc.activeCompatController?.transportControls?.setShuffleMode(targetMode)
                            }
                        } else {
                            val ca2 = svc.findShuffleCustomAction(cur.playbackState)
                            if (ca2 != null) {
                                cur.transportControls.sendCustomAction(ca2, ca2.extras)
                            } else {
                                svc.findShuffleNotificationAction(pkg)?.let { it.actionIntent.send() }
                            }
                        }
                    } catch (_: Exception) {}
                }
                svc.emitSnapshot()
                svc.mainHandler.postDelayed({ svc.emitSnapshot() }, 320L)
            }, 280L)

            return JSONObject()
                .put("ok", true)
                .put("supported", supported)
                .put("dispatchedVia", dispatchedVia)
                .put("beforeEnabled", beforeEnabled)
                .put("targetEnabled", targetEnabled)
                .put("hasReportedState", beforeReported != null)
        }

        fun controlPlayback(context: Context, action: String): Boolean {
            if (action.equals("shuffle", ignoreCase = true)) {
                return toggleShuffleDetailed(context).optBoolean("ok", false)
            }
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

    private val mainHandler = Handler(Looper.getMainLooper())
    private var mediaSessionManager: MediaSessionManager? = null
    private var activeController: MediaController? = null
    private var activeCompatController: MediaControllerCompat? = null
    private var activeMedia3Future: ListenableFuture<Media3Controller>? = null
    private var activeMedia3Controller: Media3Controller? = null

    @Volatile
    private var m3ShuffleEnabled: Boolean = false

    @Volatile
    private var m3SupportsShuffle: Boolean = false

    private val optimisticShuffleByPkg = ConcurrentHashMap<String, Boolean>()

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

    private val compatCallback = object : MediaControllerCompat.Callback() {
        override fun onSessionReady() {
            emitSnapshot()
        }

        override fun onShuffleModeChanged(shuffleMode: Int) {
            activeController?.packageName?.let { optimisticShuffleByPkg.remove(it) }
            emitSnapshot()
        }

        override fun onPlaybackStateChanged(state: PlaybackStateCompat?) {
            emitSnapshot()
        }
    }

    private val media3Listener = object : Player.Listener {
        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            m3ShuffleEnabled = shuffleModeEnabled
            activeController?.packageName?.let { optimisticShuffleByPkg.remove(it) }
            emitSnapshot()
        }

        override fun onAvailableCommandsChanged(availableCommands: Player.Commands) {
            val ctrl = activeMedia3Controller
            if (ctrl != null) {
                m3SupportsShuffle = availableCommands.contains(Player.COMMAND_SET_SHUFFLE_MODE)
                m3ShuffleEnabled = ctrl.shuffleModeEnabled
                emitSnapshot()
            }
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

    private fun detachExtendedControllers() {
        try {
            activeCompatController?.unregisterCallback(compatCallback)
        } catch (_: Exception) {}
        activeCompatController = null
        m3ShuffleEnabled = false
        m3SupportsShuffle = false

        val oldFuture = activeMedia3Future
        val oldM3 = activeMedia3Controller
        activeMedia3Future = null
        activeMedia3Controller = null
        if (oldFuture != null || oldM3 != null) {
            mainHandler.post {
                try {
                    oldM3?.removeListener(media3Listener)
                } catch (_: Exception) {}
                if (oldFuture != null) {
                    try {
                        Media3Controller.releaseFuture(oldFuture)
                    } catch (_: Exception) {}
                } else {
                    try {
                        oldM3?.release()
                    } catch (_: Exception) {}
                }
            }
        }
    }

    private fun cleanupSessionHooks() {
        try {
            activeController?.unregisterCallback(controllerCallback)
        } catch (_: Exception) {}
        detachExtendedControllers()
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
        detachExtendedControllers()
        activeController = controller
        try {
            controller?.registerCallback(controllerCallback)
        } catch (_: Exception) {}

        if (controller != null) {
            // Layer 1: Bind MediaControllerCompat immediately so extra binder handshake completes ahead of click
            try {
                val compatToken = MediaSessionCompat.Token.fromToken(controller.sessionToken)
                if (compatToken != null) {
                    val compat = MediaControllerCompat(this, compatToken)
                    compat.registerCallback(compatCallback, mainHandler)
                    activeCompatController = compat
                }
            } catch (e: Exception) {
                Log.w(TAG, "MediaControllerCompat bind failed", e)
            }

            // Layer 2: Bind Media3 MediaController asynchronously on Main Looper
            mainHandler.post {
                if (activeController !== controller) return@post
                try {
                    val tokenFuture = SessionToken.createSessionToken(this, controller.sessionToken)
                    tokenFuture.addListener({
                        try {
                            if (activeController !== controller) return@addListener
                            val sToken = tokenFuture.get()
                            val ctrlFuture = Media3Controller.Builder(this, sToken).buildAsync()
                            activeMedia3Future = ctrlFuture
                            ctrlFuture.addListener({
                                try {
                                    if (activeController !== controller) {
                                        Media3Controller.releaseFuture(ctrlFuture)
                                        return@addListener
                                    }
                                    val m3 = ctrlFuture.get()
                                    activeMedia3Controller = m3
                                    m3SupportsShuffle = m3.isCommandAvailable(Player.COMMAND_SET_SHUFFLE_MODE)
                                    m3ShuffleEnabled = m3.shuffleModeEnabled
                                    m3.addListener(media3Listener)
                                    emitSnapshot()
                                } catch (_: Exception) {}
                            }, mainExecutor)
                        } catch (_: Exception) {}
                    }, mainExecutor)
                } catch (_: Exception) {}
            }
        }
    }

    internal fun findShuffleCustomAction(pb: PlaybackState?): PlaybackState.CustomAction? {
        val actions = pb?.customActions ?: return null
        return actions.firstOrNull { ca ->
            val act = ca.action.orEmpty().lowercase(Locale.ROOT)
            val lbl = ca.name?.toString().orEmpty().lowercase(Locale.ROOT)
            val matchesShuffle = act.contains("shuffle") || lbl.contains("shuffle") || lbl.contains("สุ่ม")
            val isRepeat = act.contains("repeat") || lbl.contains("repeat")
            matchesShuffle && !isRepeat
        }
    }

    internal fun inferShuffleStateFromCustomAction(ca: PlaybackState.CustomAction?): Boolean? {
        if (ca == null) return null
        val extras = ca.extras
        if (extras != null) {
            for (key in listOf("shuffle", "shuffle_enabled", "shuffle_state", "is_shuffled", "enabled")) {
                if (extras.containsKey(key)) {
                    @Suppress("DEPRECATION")
                    val v = extras.get(key)
                    if (v is Boolean) return v
                    if (v is Int) return v > 0
                }
            }
        }
        val act = ca.action.orEmpty().lowercase(Locale.ROOT)
        val lbl = ca.name?.toString().orEmpty().lowercase(Locale.ROOT)
        val turnOffHints = listOf(
            "turn_shuffle_off", "shuffle_off", "disable_shuffle", "unshuffle",
            "turn shuffle off", "shuffle is on", "shuffle: on",
            "ปิดการสุ่ม", "ปิดสุ่ม", "หยุดสุ่ม"
        )
        if (turnOffHints.any { act.contains(it) || lbl.contains(it) }) return true

        val turnOnHints = listOf(
            "turn_shuffle_on", "shuffle_on", "enable_shuffle",
            "turn shuffle on", "shuffle is off", "shuffle: off",
            "เปิดการสุ่ม", "เปิดสุ่ม"
        )
        if (turnOnHints.any { act.contains(it) || lbl.contains(it) }) return false

        return null
    }

    internal fun findShuffleNotificationAction(pkg: String): Notification.Action? {
        if (pkg.isBlank()) return null
        return try {
            val active = activeNotifications ?: return null
            active.asSequence()
                .filter { it.packageName == pkg }
                .flatMap { (it.notification?.actions ?: emptyArray()).asSequence() }
                .firstOrNull { act ->
                    val title = act.title?.toString().orEmpty().lowercase(Locale.ROOT)
                    act.actionIntent != null && (title.contains("shuffle") || title.contains("สุ่ม"))
                }
        } catch (_: Exception) {
            null
        }
    }

    internal fun readReportedShuffleOrNull(controller: MediaController): Boolean? {
        inferShuffleStateFromCustomAction(findShuffleCustomAction(controller.playbackState))?.let { return it }
        if (m3SupportsShuffle) return m3ShuffleEnabled

        val compat = activeCompatController
        if (compat != null && compat.isSessionReady) {
            val mode = try {
                compat.shuffleMode
            } catch (_: Exception) {
                PlaybackStateCompat.SHUFFLE_MODE_INVALID
            }
            if (mode != PlaybackStateCompat.SHUFFLE_MODE_INVALID) {
                return mode == PlaybackStateCompat.SHUFFLE_MODE_ALL ||
                    mode == PlaybackStateCompat.SHUFFLE_MODE_GROUP
            }
        }

        val extras = controller.playbackState?.extras
        if (extras != null) {
            if (extras.containsKey("android.media.extra.SHUFFLE_MODE")) {
                return extras.getInt("android.media.extra.SHUFFLE_MODE", 0) > 0
            }
            if (extras.containsKey("shuffle_mode")) {
                return extras.getInt("shuffle_mode", 0) > 0
            }
            if (extras.containsKey("shuffle")) {
                return extras.getBoolean("shuffle", false)
            }
        }
        return null
    }

    internal fun resolveShuffleState(controller: MediaController): Pair<Boolean, Boolean> {
        val pkg = controller.packageName.orEmpty()
        val pb = controller.playbackState
        val customAct = findShuffleCustomAction(pb)
        val notifAct = findShuffleNotificationAction(pkg)
        val reported = readReportedShuffleOrNull(controller)
        val actions = pb?.actions ?: 0L
        @Suppress("DEPRECATION")
        val hasActionBit = (actions and PlaybackStateCompat.ACTION_SET_SHUFFLE_MODE) != 0L ||
            (actions and PlaybackStateCompat.ACTION_SET_SHUFFLE_MODE_ENABLED) != 0L
        val supported = customAct != null || m3SupportsShuffle || hasActionBit ||
            reported != null || notifAct != null ||
            pkg == "com.spotify.music" || pkg == "com.google.android.apps.youtube.music"
        val enabled = reported ?: (optimisticShuffleByPkg[pkg] ?: false)
        return enabled to supported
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
        permGranted: Boolean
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
        val (shuffleEnabled, shuffleSupported) = resolveShuffleState(controller)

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
            put("shuffleEnabled", shuffleEnabled)
            put("shuffleSupported", shuffleSupported)
        }.toString()
    }
}
