package com.gacaion.vlauncher

import android.content.Context
import android.os.Build
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.io.PrintWriter
import java.io.StringWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Privacy-safe User Feedback, Bug Reporting & Crash/Error Collector for GAC Cockpit Launcher.
 *
 * - Delivers reports to Google Sheets (Apps Script Web App) or Google Form configured remotely
 *   in `feedback-config.json` on GitHub, so changing/activating the webhook never requires rebuilding APK.
 * - Never includes phone numbers, tokens/passwords, license plates, or full 17-character VINs.
 * - Queues reports offline when there is no signal or while the webhook URL is not yet configured,
 *   and flushes automatically once reachable.
 */
object FeedbackReporter {
    private const val TAG = "GacFeedback"
    private const val PREFS_NAME = "aion_v_launcher_prefs"

    private const val KEY_LAST_CRASH = "feedback_last_crash_json"
    private const val KEY_CRASH_UNPROMPTED = "feedback_crash_unprompted"
    private const val KEY_RECENT_ERRORS = "feedback_recent_errors_json"
    private const val KEY_PENDING_QUEUE = "feedback_pending_queue_json"
    private const val KEY_CONFIG_CACHE = "feedback_config_cache_json"
    private const val KEY_CONFIG_CACHE_MS = "feedback_config_cache_ms"

    private const val REMOTE_CONFIG_URL =
        "https://raw.githubusercontent.com/PramateP/Aion_Launcher_by_Maze/main/feedback-config.json"

    private const val CONFIG_CACHE_TTL_MS = 10 * 60 * 1000L
    private const val MAX_RECENT_ERRORS = 10
    private const val MAX_PENDING_QUEUE = 15
    private const val MAX_STACK_TRACE_CHARS = 3_500
    private const val CONNECT_TIMEOUT_MS = 12_000
    private const val READ_TIMEOUT_MS = 15_000
    private const val MAX_REDIRECTS = 5

    private val VIN_REGEX = Regex("""\b[A-HJ-NPR-Z0-9]{17}\b""")
    private val PHONE_REGEX = Regex("""(?:\+?\d{1,3}[\s-]?)?0\d{8,9}""")
    private val SECRET_REGEX = Regex(
        """(?i)(token|ticket|secret|authorization|sig|password|cookie)\s*[:=]\s*[^\s,;"]+"""
    )

    @Volatile
    private var crashHandlerInstalled = false

    private val lock = Any()

    data class SubmitResult(
        val deliveredNow: Boolean,
        val queued: Boolean,
        val queueSize: Int,
        val message: String
    )

    data class CrashInfo(
        val timestamp: String,
        val summary: String,
        val stackTrace: String
    )

    private data class RemoteConfig(
        val enabled: Boolean = true,
        val mode: String = "apps_script",
        val webhookUrl: String = "",
        val formResponseUrl: String = "",
        val formEntries: Map<String, String> = emptyMap()
    ) {
        val hasEndpoint: Boolean
            get() = (mode == "google_form" && formResponseUrl.startsWith("https://")) ||
                (webhookUrl.startsWith("https://")) ||
                (formResponseUrl.startsWith("https://"))
    }

    fun sanitizePii(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        return raw
            .replace(VIN_REGEX, "[VIN]")
            .replace(PHONE_REGEX, "[PHONE]")
            .replace(SECRET_REGEX) { m -> "${m.groupValues[1]}=[REDACTED]" }
            .trim()
    }

    // ==================== Uncaught Crash Handler ====================

    fun installCrashHandler(context: Context) {
        if (crashHandlerInstalled) return
        synchronized(lock) {
            if (crashHandlerInstalled) return
            val appCtx = context.applicationContext
            val previous = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
                try {
                    persistCrashSnapshot(appCtx, thread.name, throwable)
                } catch (_: Throwable) {
                    // Never interfere with default crash handling
                }
                previous?.uncaughtException(thread, throwable)
            }
            crashHandlerInstalled = true
        }
    }

    private fun persistCrashSnapshot(context: Context, threadName: String, throwable: Throwable) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val pkgInfo = try {
            context.packageManager.getPackageInfo(context.packageName, 0)
        } catch (_: Exception) {
            null
        }
        val verName = pkgInfo?.versionName ?: "?"
        val verCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            pkgInfo?.longVersionCode ?: 0L
        } else {
            @Suppress("DEPRECATION")
            (pkgInfo?.versionCode ?: 0).toLong()
        }
        val sw = StringWriter()
        throwable.printStackTrace(PrintWriter(sw))
        val sanitizedTrace = sanitizePii(sw.toString()).take(MAX_STACK_TRACE_CHARS)
        val excName = throwable.javaClass.simpleName
        val excMsg = sanitizePii(throwable.message).take(220)
        val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())

        val obj = JSONObject().apply {
            put("timestamp", stamp)
            put("appVersion", "v$verName ($verCode)")
            put("thread", threadName)
            put("summary", "$excName: ${excMsg.ifBlank { "(no message)" }}")
            put("device", "${Build.MANUFACTURER} ${Build.MODEL} • Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})")
            put("stackTrace", sanitizedTrace)
        }
        prefs.edit()
            .putString(KEY_LAST_CRASH, obj.toString())
            .putBoolean(KEY_CRASH_UNPROMPTED, true)
            .commit()
    }

    fun getLastCrash(context: Context): CrashInfo? {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LAST_CRASH, null) ?: return null
        return try {
            val o = JSONObject(raw)
            CrashInfo(
                timestamp = o.optString("timestamp", ""),
                summary = o.optString("summary", "Crash detected"),
                stackTrace = buildString {
                    appendLine("[${o.optString("timestamp")}] ${o.optString("appVersion")} • thread=${o.optString("thread")}")
                    appendLine(o.optString("device"))
                    append(o.optString("stackTrace"))
                }.trim()
            )
        } catch (_: Exception) {
            null
        }
    }

    fun consumeUnpromptedCrashFlag(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val unprompted = prefs.getBoolean(KEY_CRASH_UNPROMPTED, false)
        if (unprompted) {
            prefs.edit().putBoolean(KEY_CRASH_UNPROMPTED, false).apply()
        }
        return unprompted && getLastCrash(context) != null
    }

    fun clearLastCrash(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_LAST_CRASH)
            .putBoolean(KEY_CRASH_UNPROMPTED, false)
            .apply()
    }

    // ==================== Non-Fatal Error Ring Buffer ====================

    fun recordNonFatalError(context: Context, area: String, message: String) {
        val cleanMsg = sanitizePii(message).take(260)
        if (cleanMsg.isBlank()) return
        synchronized(lock) {
            try {
                val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                val arr = try {
                    JSONArray(prefs.getString(KEY_RECENT_ERRORS, "[]") ?: "[]")
                } catch (_: Exception) {
                    JSONArray()
                }
                val stamp = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
                val entry = "[$stamp] $area: $cleanMsg"
                val next = JSONArray()
                val start = maxOf(0, arr.length() - (MAX_RECENT_ERRORS - 1))
                for (i in start until arr.length()) {
                    next.put(arr.optString(i))
                }
                next.put(entry)
                prefs.edit().putString(KEY_RECENT_ERRORS, next.toString()).apply()
            } catch (_: Exception) {}
        }
    }

    fun getRecentErrors(context: Context): List<String> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_RECENT_ERRORS, "[]") ?: "[]"
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }
        } catch (_: Exception) {
            emptyList()
        }
    }

    // ==================== Remote Config & Offline Queue ====================

    fun getPendingQueueSize(context: Context): Int {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_PENDING_QUEUE, "[]") ?: "[]"
        return try {
            JSONArray(raw).length()
        } catch (_: Exception) {
            0
        }
    }

    private fun enqueuePayload(context: Context, payload: JSONObject): Int {
        synchronized(lock) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val arr = try {
                JSONArray(prefs.getString(KEY_PENDING_QUEUE, "[]") ?: "[]")
            } catch (_: Exception) {
                JSONArray()
            }
            val next = JSONArray()
            val start = maxOf(0, arr.length() - (MAX_PENDING_QUEUE - 1))
            for (i in start until arr.length()) {
                next.put(arr.optJSONObject(i) ?: continue)
            }
            next.put(payload)
            prefs.edit().putString(KEY_PENDING_QUEUE, next.toString()).apply()
            return next.length()
        }
    }

    private fun loadRemoteConfig(context: Context): RemoteConfig {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val cachedRaw = prefs.getString(KEY_CONFIG_CACHE, null)
        val cachedMs = prefs.getLong(KEY_CONFIG_CACHE_MS, 0L)
        val cachedCfg = cachedRaw?.let { parseRemoteConfig(it) }

        val cacheFresh = cachedCfg != null &&
            cachedCfg.hasEndpoint &&
            (System.currentTimeMillis() - cachedMs) < CONFIG_CACHE_TTL_MS

        if (cacheFresh && cachedCfg != null) return cachedCfg

        var conn: HttpURLConnection? = null
        return try {
            val url = URL("$REMOTE_CONFIG_URL?ts=${System.currentTimeMillis() / 60000L}")
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8_000
                readTimeout = 8_000
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "GacCockpitLauncher/Feedback")
            }
            ModernTlsHelper.configure(conn, context)
            if (conn.responseCode in 200..299) {
                val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                val parsed = parseRemoteConfig(body)
                if (parsed != null) {
                    prefs.edit()
                        .putString(KEY_CONFIG_CACHE, body)
                        .putLong(KEY_CONFIG_CACHE_MS, System.currentTimeMillis())
                        .apply()
                    return parsed
                }
            }
            cachedCfg ?: RemoteConfig()
        } catch (e: Exception) {
            Log.w(TAG, "loadRemoteConfig failed: ${e.message}")
            cachedCfg ?: RemoteConfig()
        } finally {
            conn?.disconnect()
        }
    }

    private fun parseRemoteConfig(jsonStr: String): RemoteConfig? {
        return try {
            val o = JSONObject(jsonStr)
            val entriesObj = o.optJSONObject("formEntries")
            val entries = mutableMapOf<String, String>()
            if (entriesObj != null) {
                val keys = entriesObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val v = entriesObj.optString(k, "").trim()
                    if (v.isNotBlank()) entries[k] = v
                }
            }
            RemoteConfig(
                enabled = o.optBoolean("enabled", true),
                mode = o.optString("mode", "apps_script").trim().lowercase(Locale.US),
                webhookUrl = o.optString("webhookUrl", "").trim(),
                formResponseUrl = o.optString("formResponseUrl", "").trim(),
                formEntries = entries
            )
        } catch (_: Exception) {
            null
        }
    }

    // ==================== Delivery (Apps Script / Google Form) ====================

    fun submitOrQueue(context: Context, payload: JSONObject, includeDiagnostics: Boolean): SubmitResult {
        val cfg = loadRemoteConfig(context)
        if (!cfg.enabled || !cfg.hasEndpoint) {
            val qSize = enqueuePayload(context, payload)
            return SubmitResult(
                deliveredNow = false,
                queued = true,
                queueSize = qSize,
                message = "บันทึกรายงานไว้ในเครื่องแล้ว (รอส่งอัตโนมัติ $qSize รายการ) ขอบคุณสำหรับความคิดเห็นครับ"
            )
        }

        val ok = sendToEndpoint(context, cfg, payload)
        return if (ok) {
            if (includeDiagnostics) clearLastCrash(context)
            val remaining = flushPendingQueue(context, cfg)
            SubmitResult(
                deliveredNow = true,
                queued = false,
                queueSize = remaining,
                message = "ส่งข้อความถึงทีมพัฒนาเรียบร้อยแล้ว ขอบคุณครับ!"
            )
        } else {
            val qSize = enqueuePayload(context, payload)
            SubmitResult(
                deliveredNow = false,
                queued = true,
                queueSize = qSize,
                message = "ยังไม่สามารถส่งได้ในขณะนี้ บันทึกรายงานไว้ในเครื่องแล้วและจะส่งให้อัตโนมัติเมื่อต่อเน็ตสำเร็จ"
            )
        }
    }

    fun flushPendingQueue(context: Context): Int {
        if (getPendingQueueSize(context) == 0) return 0
        val cfg = loadRemoteConfig(context)
        if (!cfg.enabled || !cfg.hasEndpoint) return getPendingQueueSize(context)
        return flushPendingQueue(context, cfg)
    }

    private fun flushPendingQueue(context: Context, cfg: RemoteConfig): Int {
        synchronized(lock) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val arr = try {
                JSONArray(prefs.getString(KEY_PENDING_QUEUE, "[]") ?: "[]")
            } catch (_: Exception) {
                return 0
            }
            if (arr.length() == 0) return 0

            val remaining = JSONArray()
            var stillOnline = true
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                if (!stillOnline) {
                    remaining.put(item)
                    continue
                }
                val delivered = sendToEndpoint(context, cfg, item)
                if (!delivered) {
                    stillOnline = false
                    remaining.put(item)
                }
            }
            prefs.edit().putString(KEY_PENDING_QUEUE, remaining.toString()).apply()
            return remaining.length()
        }
    }

    private fun sendToEndpoint(context: Context, cfg: RemoteConfig, payload: JSONObject): Boolean {
        return try {
            if (cfg.mode == "google_form" && cfg.formResponseUrl.startsWith("https://")) {
                postGoogleForm(context, cfg.formResponseUrl, cfg.formEntries, payload)
            } else if (cfg.webhookUrl.startsWith("https://")) {
                postAppsScriptJson(context, cfg.webhookUrl, payload)
            } else if (cfg.formResponseUrl.startsWith("https://")) {
                postGoogleForm(context, cfg.formResponseUrl, cfg.formEntries, payload)
            } else {
                false
            }
        } catch (e: Exception) {
            Log.w(TAG, "sendToEndpoint failed: ${e.message}")
            false
        }
    }

    private fun postAppsScriptJson(context: Context, webhookUrl: String, payload: JSONObject): Boolean {
        val bodyBytes = payload.toString().toByteArray(Charsets.UTF_8)
        var currentUrl = URL(webhookUrl)
        var method = "POST"
        var sendBody = true

        repeat(MAX_REDIRECTS) {
            var conn: HttpURLConnection? = null
            try {
                conn = (currentUrl.openConnection() as HttpURLConnection).apply {
                    requestMethod = method
                    instanceFollowRedirects = false
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    doOutput = sendBody
                    setRequestProperty("Accept", "application/json, text/plain, */*")
                    setRequestProperty("User-Agent", "GacCockpitLauncher/Feedback")
                    if (sendBody) {
                        setRequestProperty("Content-Type", "text/plain; charset=utf-8")
                    }
                }
                ModernTlsHelper.configure(conn, context)
                if (sendBody) {
                    conn.outputStream.use { it.write(bodyBytes) }
                }
                val code = conn.responseCode
                if (code in listOf(301, 302, 303, 307, 308)) {
                    val loc = conn.getHeaderField("Location") ?: return false
                    currentUrl = URL(currentUrl, loc)
                    // Google Apps Script returns 302 to script.googleusercontent.com/macros/echo?...
                    if (code in listOf(301, 302, 303)) {
                        method = "GET"
                        sendBody = false
                    }
                    return@repeat
                }
                if (code in 200..299) {
                    val text = try {
                        conn.inputStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
                    } catch (_: Exception) {
                        ""
                    }
                    return if (text.trim().startsWith("{")) {
                        try {
                            JSONObject(text).optBoolean("ok", true)
                        } catch (_: Exception) {
                            true
                        }
                    } else {
                        true
                    }
                }
                Log.w(TAG, "Apps Script returned HTTP $code")
                return false
            } finally {
                conn?.disconnect()
            }
        }
        return false
    }

    private fun postGoogleForm(
        context: Context,
        formUrl: String,
        entries: Map<String, String>,
        payload: JSONObject
    ): Boolean {
        val pairs = mutableListOf<String>()
        entries.forEach { (field, entryId) ->
            if (entryId.isNotBlank()) {
                val valStr = payload.optString(field, "")
                pairs.add("${URLEncoder.encode(entryId, "UTF-8")}=${URLEncoder.encode(valStr, "UTF-8")}")
            }
        }
        if (pairs.isEmpty()) return false
        val encoded = pairs.joinToString("&")
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(formUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                instanceFollowRedirects = true
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                doOutput = true
                setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
            }
            ModernTlsHelper.configure(conn, context)
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(encoded) }
            conn.responseCode in 200..399
        } finally {
            conn?.disconnect()
        }
    }
}
