package com.gacaion.vlauncher

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Log
import androidx.core.content.FileProvider
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Native GitHub OTA App Updater for AION V Cockpit Launcher on Android AI Box.
 *
 * Dual-source check strategy:
 *  A) GitHub Releases API (`/repos/{owner}/{repo}/releases/latest`, fallback `/releases?per_page=3`)
 *  B) Branch Metadata fallback (`version.json` on branch, fallback `android/app/build.gradle.kts` + `CHANGELOG.md`)
 *
 * Downloads `.apk` via streaming HTTP (manual redirect handling that strips `Authorization`
 * when redirecting away from `*.github.com` to signed S3 URLs on `githubusercontent.com`),
 * verifies ZIP/APK magic bytes (`PK`), and launches the system Package Installer via `FileProvider`.
 */
class GitAppUpdater(
    private val activity: Activity,
    private val onProgress: (String) -> Unit
) {
    companion object {
        private const val TAG = "AionGitUpdater"
        private const val PREFS_NAME = "aion_v_launcher_prefs"
        private const val KEY_CONFIG = "git_updater_config_v1"
        private const val KEY_LAST_APK_PATH = "git_updater_last_apk_path"
        private const val KEY_LAST_APK_NAME = "git_updater_last_apk_name"

        const val DEFAULT_OWNER = "PramateP"
        const val DEFAULT_REPO = "Aion_Launcher_by_Maze"
        const val DEFAULT_BRANCH = "main"

        private const val CONNECT_TIMEOUT_MS = 12_000
        private const val READ_TIMEOUT_MS = 15_000
        private const val DOWNLOAD_READ_TIMEOUT_MS = 45_000
        private const val MAX_REDIRECTS = 6
        private const val PROGRESS_THROTTLE_MS = 150L
        private const val MIN_VALID_APK_BYTES = 10_240L
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private val downloadExecutor = Executors.newSingleThreadExecutor()
    private val downloading = AtomicBoolean(false)

    @Volatile
    private var cancelRequested = false

    private val prefs
        get() = activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private data class UpdaterConfig(
        val owner: String,
        val repo: String,
        val branch: String,
        val token: String,
        val autoCheckIntervalMin: Int
    )

    private data class HttpFetchResult(
        val status: Int,
        val body: String,
        val error: String = ""
    )

    fun getCurrentVersionName(): String {
        return try {
            val info = activity.packageManager.getPackageInfo(activity.packageName, 0)
            info.versionName?.takeIf { it.isNotBlank() } ?: "2.19.2"
        } catch (_: Exception) {
            "2.19.2"
        }
    }

    fun getConfigJson(): String {
        val raw = prefs.getString(KEY_CONFIG, null)
        val obj = try {
            if (!raw.isNullOrBlank()) JSONObject(raw) else JSONObject()
        } catch (_: Exception) {
            JSONObject()
        }
        val owner = obj.optString("owner", DEFAULT_OWNER).trim().ifEmpty { DEFAULT_OWNER }
        val repo = obj.optString("repo", DEFAULT_REPO).trim().ifEmpty { DEFAULT_REPO }
        val branch = obj.optString("branch", DEFAULT_BRANCH).trim().ifEmpty { DEFAULT_BRANCH }
        val token = obj.optString("token", "").trim()
        val autoMin = obj.optInt("autoCheckIntervalMin", 0)
        return JSONObject().apply {
            put("owner", owner)
            put("repo", repo)
            put("branch", branch)
            put("token", token)
            put("autoCheckIntervalMin", autoMin)
        }.toString()
    }

    fun saveConfigJson(jsonStr: String): Boolean {
        return try {
            val obj = JSONObject(jsonStr)
            val cleaned = JSONObject().apply {
                put("owner", obj.optString("owner", DEFAULT_OWNER).trim().ifEmpty { DEFAULT_OWNER })
                put("repo", obj.optString("repo", DEFAULT_REPO).trim().ifEmpty { DEFAULT_REPO })
                put("branch", obj.optString("branch", DEFAULT_BRANCH).trim().ifEmpty { DEFAULT_BRANCH })
                put("token", obj.optString("token", "").trim())
                put("autoCheckIntervalMin", obj.optInt("autoCheckIntervalMin", 0))
            }
            prefs.edit().putString(KEY_CONFIG, cleaned.toString()).commit()
        } catch (e: Exception) {
            Log.w(TAG, "saveConfigJson failed", e)
            false
        }
    }

    private fun parseConfig(overrideJson: String?): UpdaterConfig {
        val base = JSONObject(getConfigJson())
        if (!overrideJson.isNullOrBlank()) {
            try {
                val ov = JSONObject(overrideJson)
                if (ov.has("owner")) base.put("owner", ov.optString("owner", ""))
                if (ov.has("repo")) base.put("repo", ov.optString("repo", ""))
                if (ov.has("branch")) base.put("branch", ov.optString("branch", ""))
                if (ov.has("token")) base.put("token", ov.optString("token", ""))
                if (ov.has("autoCheckIntervalMin")) {
                    base.put("autoCheckIntervalMin", ov.optInt("autoCheckIntervalMin", 0))
                }
            } catch (_: Exception) {}
        }
        return UpdaterConfig(
            owner = base.optString("owner", DEFAULT_OWNER).trim().ifEmpty { DEFAULT_OWNER },
            repo = base.optString("repo", DEFAULT_REPO).trim().ifEmpty { DEFAULT_REPO },
            branch = base.optString("branch", DEFAULT_BRANCH).trim().ifEmpty { DEFAULT_BRANCH },
            token = base.optString("token", "").trim(),
            autoCheckIntervalMin = base.optInt("autoCheckIntervalMin", 0)
        )
    }

    // ==================== SemVer Comparison ====================

    fun compareSemver(current: String, latest: String): Int {
        val curParts = extractVersionParts(current)
        val latParts = extractVersionParts(latest)
        val maxLen = maxOf(curParts.size, latParts.size)
        for (i in 0 until maxLen) {
            val c = if (i < curParts.size) curParts[i] else 0
            val l = if (i < latParts.size) latParts[i] else 0
            if (l != c) return l.compareTo(c)
        }
        return 0
    }

    private fun extractVersionParts(raw: String): List<Int> {
        val cleaned = raw.trim().removePrefix("v").removePrefix("V")
            .substringBefore('-')
            .substringBefore('+')
        val parts = cleaned.split('.').mapNotNull { it.trim().toIntOrNull() }
        return if (parts.isEmpty()) listOf(0) else parts
    }

    private fun normalizeVersionLabel(raw: String): String {
        val t = raw.trim().removePrefix("v").removePrefix("V")
        return t.ifEmpty { "0.0.0" }
    }

    // ==================== Dual-Source Git Version Check ====================

    fun checkUpdateSync(overrideConfigJson: String? = null): JSONObject {
        val cfg = parseConfig(overrideConfigJson)
        val currentVersion = getCurrentVersionName()
        val nowMs = System.currentTimeMillis()
        val canInstall = canInstallPackages()

        if (cfg.owner.isBlank() || cfg.repo.isBlank()) {
            return errorResult(currentVersion, canInstall, nowMs, "กรุณาระบุ Owner และ Repo ของ GitHub ให้ครบถ้วน")
        }

        // Strategy A: GitHub Releases API (/releases/latest, fallback /releases?per_page=3)
        val releaseResult = tryCheckGitHubRelease(cfg, currentVersion, canInstall, nowMs)
        if (releaseResult != null) return releaseResult

        // Strategy B1: version.json on branch
        val metadataResult = tryCheckVersionJson(cfg, currentVersion, canInstall, nowMs)
        if (metadataResult != null) return metadataResult

        // Strategy B2: android/app/build.gradle.kts + CHANGELOG.md fallback
        val gradleResult = tryCheckGradleFallback(cfg, currentVersion, canInstall, nowMs)
        if (gradleResult != null) return gradleResult

        return errorResult(
            currentVersion,
            canInstall,
            nowMs,
            "ไม่พบข้อมูล Release หรือไฟล์ version.json บน ${cfg.owner}/${cfg.repo} (${cfg.branch}) หรือไม่สามารถเชื่อมต่อ GitHub ได้"
        )
    }

    private fun tryCheckGitHubRelease(
        cfg: UpdaterConfig,
        currentVersion: String,
        canInstall: Boolean,
        nowMs: Long
    ): JSONObject? {
        val ua = "AionVCockpitLauncher/$currentVersion"
        val latestUrl = "https://api.github.com/repos/${cfg.owner}/${cfg.repo}/releases/latest"
        val latestRes = httpGetText(latestUrl, cfg.token, "application/vnd.github+json", ua)

        var releaseObj: JSONObject? = null
        if (latestRes.status == 200) {
            releaseObj = try { JSONObject(latestRes.body) } catch (_: Exception) { null }
        } else if (latestRes.status == 404) {
            // Maybe only pre-releases exist -> check /releases?per_page=3
            val listUrl = "https://api.github.com/repos/${cfg.owner}/${cfg.repo}/releases?per_page=3"
            val listRes = httpGetText(listUrl, cfg.token, "application/vnd.github+json", ua)
            if (listRes.status == 200) {
                try {
                    val arr = JSONArray(listRes.body)
                    for (i in 0 until arr.length()) {
                        val candidate = arr.optJSONObject(i) ?: continue
                        if (!candidate.optBoolean("draft", false)) {
                            releaseObj = candidate
                            break
                        }
                    }
                } catch (_: Exception) {}
            }
        } else if (latestRes.status == 401 || latestRes.status == 403) {
            // Return explicit auth/rate-limit error rather than masking it
            return errorResult(
                currentVersion,
                canInstall,
                nowMs,
                if (latestRes.status == 401) {
                    "GitHub Token ไม่ถูกต้องหรือหมดอายุ (HTTP 401)"
                } else {
                    "ถูกจำกัดอัตราการเรียก GitHub API หรือไม่มีสิทธิ์เข้าถึง Repo (HTTP 403) — ลองใส่ Token"
                }
            )
        } else if (latestRes.status == 0) {
            return errorResult(
                currentVersion,
                canInstall,
                nowMs,
                "ไม่สามารถเชื่อมต่อ GitHub ได้ (${latestRes.error.ifBlank { "ไม่มีสัญญาณอินเทอร์เน็ต" }})"
            )
        }

        if (releaseObj == null) return null

        val rawTag = releaseObj.optString("tag_name", "").ifBlank { releaseObj.optString("name", "") }
        val latestVersion = normalizeVersionLabel(rawTag)
        val cmp = compareSemver(currentVersion, latestVersion)
        val hasUpdate = cmp > 0
        val status = when {
            cmp > 0 -> "update_available"
            cmp < 0 -> "ahead"
            else -> "up_to_date"
        }

        val assetsArr = releaseObj.optJSONArray("assets") ?: JSONArray()
        var apkBrowserUrl = ""
        var apkApiAssetUrl = ""
        var apkFileName = ""
        var apkSizeBytes = 0L
        for (i in 0 until assetsArr.length()) {
            val a = assetsArr.optJSONObject(i) ?: continue
            val name = a.optString("name", "")
            if (name.lowercase().endsWith(".apk")) {
                apkFileName = name
                apkBrowserUrl = a.optString("browser_download_url", "")
                apkApiAssetUrl = a.optString("url", "")
                apkSizeBytes = a.optLong("size", 0L)
                break
            }
        }

        val htmlUrl = releaseObj.optString("html_url", "https://github.com/${cfg.owner}/${cfg.repo}/releases")
        val notes = releaseObj.optString("body", "").trim()
        val publishedAt = releaseObj.optString("published_at", "")

        return JSONObject().apply {
            put("ok", true)
            put("source", "github_release")
            put("owner", cfg.owner)
            put("repo", cfg.repo)
            put("branch", cfg.branch)
            put("currentVersion", currentVersion)
            put("latestVersion", latestVersion)
            put("hasUpdate", hasUpdate)
            put("status", status)
            put("releaseNotes", notes)
            put("publishedAt", publishedAt)
            put("htmlUrl", htmlUrl)
            put("apkDownloadUrl", apkBrowserUrl)
            put("apkApiAssetUrl", if (cfg.token.isNotBlank()) apkApiAssetUrl else "")
            put("apkFileName", apkFileName)
            put("apkSizeBytes", apkSizeBytes)
            put("canInstallPackages", canInstall)
            put("checkedAtMs", nowMs)
            put(
                "message",
                when (status) {
                    "update_available" -> "พบเวอร์ชันใหม่ v$latestVersion บน GitHub Releases!"
                    "ahead" -> "เวอร์ชันในเครื่อง (v$currentVersion) ใหม่กว่า Release ล่าสุด (v$latestVersion)"
                    else -> "คุณใช้เวอร์ชันล่าสุดแล้ว (v$currentVersion)"
                }
            )
        }
    }

    private fun tryCheckVersionJson(
        cfg: UpdaterConfig,
        currentVersion: String,
        canInstall: Boolean,
        nowMs: Long
    ): JSONObject? {
        val ua = "AionVCockpitLauncher/$currentVersion"
        val res = fetchBranchFile(cfg, "version.json", ua)
        if (res.status != 200 || res.body.isBlank()) return null

        val obj = try {
            JSONObject(res.body)
        } catch (_: Exception) {
            return null
        }

        val latestVersion = normalizeVersionLabel(
            obj.optString("versionName", obj.optString("version", ""))
        )
        if (latestVersion == "0.0.0") return null

        val cmp = compareSemver(currentVersion, latestVersion)
        val hasUpdate = cmp > 0
        val status = when {
            cmp > 0 -> "update_available"
            cmp < 0 -> "ahead"
            else -> "up_to_date"
        }

        val apkFile = obj.optString("apkFile", "AION-V-Cockpit-Launcher-v$latestVersion.apk").trim()
        val explicitUrl = obj.optString("apkUrl", "").trim()
        val encodedBranch = URLEncoder.encode(cfg.branch, "UTF-8")
        val apkBrowserUrl = explicitUrl.ifEmpty {
            "https://raw.githubusercontent.com/${cfg.owner}/${cfg.repo}/${cfg.branch}/$apkFile"
        }
        val apkApiUrl = if (cfg.token.isNotBlank() && explicitUrl.isEmpty()) {
            "https://api.github.com/repos/${cfg.owner}/${cfg.repo}/contents/$apkFile?ref=$encodedBranch"
        } else {
            ""
        }

        val notes = obj.optString("releaseNotes", "").trim()
        val publishedAt = obj.optString("publishedAt", "")
        val htmlUrl = obj.optString(
            "releaseUrl",
            "https://github.com/${cfg.owner}/${cfg.repo}/commits/${cfg.branch}"
        )

        return JSONObject().apply {
            put("ok", true)
            put("source", "branch_metadata")
            put("owner", cfg.owner)
            put("repo", cfg.repo)
            put("branch", cfg.branch)
            put("currentVersion", currentVersion)
            put("latestVersion", latestVersion)
            put("hasUpdate", hasUpdate)
            put("status", status)
            put("releaseNotes", notes)
            put("publishedAt", publishedAt)
            put("htmlUrl", htmlUrl)
            put("apkDownloadUrl", apkBrowserUrl)
            put("apkApiAssetUrl", apkApiUrl)
            put("apkFileName", apkFile)
            put("apkSizeBytes", obj.optLong("apkSizeBytes", 0L))
            put("canInstallPackages", canInstall)
            put("checkedAtMs", nowMs)
            put(
                "message",
                when (status) {
                    "update_available" -> "พบเวอร์ชันใหม่ v$latestVersion บน Branch ${cfg.branch}!"
                    "ahead" -> "เวอร์ชันในเครื่อง (v$currentVersion) ใหม่กว่าบน Branch ${cfg.branch} (v$latestVersion)"
                    else -> "คุณใช้เวอร์ชันล่าสุดแล้ว (v$currentVersion)"
                }
            )
        }
    }

    private fun tryCheckGradleFallback(
        cfg: UpdaterConfig,
        currentVersion: String,
        canInstall: Boolean,
        nowMs: Long
    ): JSONObject? {
        val ua = "AionVCockpitLauncher/$currentVersion"
        val gradleRes = fetchBranchFile(cfg, "android/app/build.gradle.kts", ua)
        if (gradleRes.status != 200 || gradleRes.body.isBlank()) return null

        val match = Regex("""versionName\s*=\s*"([^"]+)"""").find(gradleRes.body) ?: return null
        val latestVersion = normalizeVersionLabel(match.groupValues[1])

        // Best-effort extract top section of CHANGELOG.md
        var notes = ""
        val changelogRes = fetchBranchFile(cfg, "CHANGELOG.md", ua)
        if (changelogRes.status == 200 && changelogRes.body.isNotBlank()) {
            notes = extractLatestChangelogSection(changelogRes.body)
        }

        val cmp = compareSemver(currentVersion, latestVersion)
        val hasUpdate = cmp > 0
        val status = when {
            cmp > 0 -> "update_available"
            cmp < 0 -> "ahead"
            else -> "up_to_date"
        }

        val apkFile = "AION-V-Cockpit-Launcher-v$latestVersion.apk"
        val encodedBranch = URLEncoder.encode(cfg.branch, "UTF-8")
        val apkBrowserUrl = "https://raw.githubusercontent.com/${cfg.owner}/${cfg.repo}/${cfg.branch}/$apkFile"
        val apkApiUrl = if (cfg.token.isNotBlank()) {
            "https://api.github.com/repos/${cfg.owner}/${cfg.repo}/contents/$apkFile?ref=$encodedBranch"
        } else {
            ""
        }

        return JSONObject().apply {
            put("ok", true)
            put("source", "gradle_fallback")
            put("owner", cfg.owner)
            put("repo", cfg.repo)
            put("branch", cfg.branch)
            put("currentVersion", currentVersion)
            put("latestVersion", latestVersion)
            put("hasUpdate", hasUpdate)
            put("status", status)
            put("releaseNotes", notes)
            put("publishedAt", "")
            put("htmlUrl", "https://github.com/${cfg.owner}/${cfg.repo}/commits/${cfg.branch}")
            put("apkDownloadUrl", apkBrowserUrl)
            put("apkApiAssetUrl", apkApiUrl)
            put("apkFileName", apkFile)
            put("apkSizeBytes", 0L)
            put("canInstallPackages", canInstall)
            put("checkedAtMs", nowMs)
            put(
                "message",
                when (status) {
                    "update_available" -> "พบเวอร์ชันใหม่ v$latestVersion จาก build.gradle.kts บน Branch ${cfg.branch}"
                    "ahead" -> "เวอร์ชันในเครื่อง (v$currentVersion) ใหม่กว่าบน Branch ${cfg.branch} (v$latestVersion)"
                    else -> "คุณใช้เวอร์ชันล่าสุดแล้ว (v$currentVersion)"
                }
            )
        }
    }

    private fun extractLatestChangelogSection(md: String): String {
        val lines = md.lines()
        val sb = StringBuilder()
        var capturing = false
        for (line in lines) {
            if (line.startsWith("## ")) {
                if (capturing) break
                capturing = true
                sb.appendLine(line.removePrefix("## ").trim())
                continue
            }
            if (capturing) {
                if (line.trim() == "---") break
                sb.appendLine(line)
                if (sb.length > 1200) break
            }
        }
        return sb.toString().trim()
    }

    private fun fetchBranchFile(cfg: UpdaterConfig, path: String, userAgent: String): HttpFetchResult {
        return if (cfg.token.isNotBlank()) {
            val encodedBranch = URLEncoder.encode(cfg.branch, "UTF-8")
            val apiUrl = "https://api.github.com/repos/${cfg.owner}/${cfg.repo}/contents/$path?ref=$encodedBranch"
            httpGetText(apiUrl, cfg.token, "application/vnd.github.raw", userAgent)
        } else {
            val rawUrl = "https://raw.githubusercontent.com/${cfg.owner}/${cfg.repo}/${cfg.branch}/$path"
            httpGetText(rawUrl, "", "*/*", userAgent)
        }
    }

    private fun httpGetText(urlStr: String, token: String, accept: String, userAgent: String): HttpFetchResult {
        var conn: HttpURLConnection? = null
        return try {
            var currentUrl = URL(urlStr)
            var hops = 0
            while (hops < MAX_REDIRECTS) {
                conn = (currentUrl.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    instanceFollowRedirects = false
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    setRequestProperty("User-Agent", userAgent)
                    setRequestProperty("Accept", accept)
                    setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
                    if (token.isNotBlank() && shouldSendGitHubAuth(currentUrl.host)) {
                        setRequestProperty("Authorization", "Bearer $token")
                    }
                }
                ModernTlsHelper.configure(conn, activity)
                val status = conn.responseCode
                if (status in listOf(301, 302, 303, 307, 308)) {
                    val loc = conn.getHeaderField("Location")
                    conn.disconnect()
                    conn = null
                    if (loc.isNullOrBlank()) {
                        return HttpFetchResult(status, "", "Redirect missing Location header")
                    }
                    currentUrl = URL(currentUrl, loc)
                    hops++
                    continue
                }
                val stream = if (status in 200..299) conn.inputStream else (conn.errorStream ?: conn.inputStream)
                val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
                return HttpFetchResult(status, body)
            }
            HttpFetchResult(0, "", "Too many redirects")
        } catch (e: Exception) {
            Log.w(TAG, "httpGetText failed for $urlStr: ${e.message}")
            HttpFetchResult(0, "", e.message ?: "Network error")
        } finally {
            conn?.disconnect()
        }
    }

    private fun shouldSendGitHubAuth(host: String?): Boolean {
        val h = host?.lowercase() ?: return false
        return h == "github.com" || h.endsWith(".github.com")
    }

    private fun errorResult(
        currentVersion: String,
        canInstall: Boolean,
        nowMs: Long,
        message: String
    ): JSONObject {
        return JSONObject().apply {
            put("ok", false)
            put("source", "error")
            put("currentVersion", currentVersion)
            put("latestVersion", "")
            put("hasUpdate", false)
            put("status", "error")
            put("canInstallPackages", canInstall)
            put("checkedAtMs", nowMs)
            put("error", message)
            put("message", message)
        }
    }

    // ==================== Streaming APK Download & Package Installer ====================

    fun canInstallPackages(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                activity.packageManager.canRequestPackageInstalls()
            } catch (_: Exception) {
                false
            }
        } else {
            true
        }
    }

    fun getStatusJson(): String {
        val lastPath = prefs.getString(KEY_LAST_APK_PATH, "") ?: ""
        val lastFile = if (lastPath.isNotBlank()) File(lastPath) else null
        val validFile = lastFile != null && lastFile.exists() && lastFile.length() > MIN_VALID_APK_BYTES
        return JSONObject().apply {
            put("canInstallPackages", canInstallPackages())
            put("hasDownloadedApk", validFile)
            put("downloadedApkName", if (validFile) (lastFile?.name ?: "") else "")
            put("downloading", downloading.get())
        }.toString()
    }

    fun openUnknownSourcesSettings(): Boolean {
        return try {
            val candidates = mutableListOf<Intent>()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                candidates.add(
                    Intent(
                        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:${activity.packageName}")
                    )
                )
            }
            candidates.add(Intent(Settings.ACTION_SECURITY_SETTINGS))
            candidates.add(
                Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:${activity.packageName}")
                )
            )
            candidates.add(Intent(Settings.ACTION_SETTINGS))

            for (intent in candidates) {
                try {
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    activity.startActivity(intent)
                    return true
                } catch (_: Exception) {}
            }
            false
        } catch (_: Exception) {
            false
        }
    }

    fun openExternalUrl(urlStr: String): Boolean {
        val clean = urlStr.trim()
        if (!clean.startsWith("https://", ignoreCase = true) &&
            !clean.startsWith("http://", ignoreCase = true)
        ) {
            return false
        }
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(clean)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            activity.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.w(TAG, "openExternalUrl failed: ${e.message}")
            false
        }
    }

    fun cancelDownload(): Boolean {
        return if (downloading.get()) {
            cancelRequested = true
            true
        } else {
            false
        }
    }

    fun startDownloadAndInstall(
        downloadUrl: String,
        apiAssetUrl: String,
        fileName: String,
        tokenOverride: String
    ): JSONObject {
        val cfg = parseConfig(null)
        val token = tokenOverride.trim().ifEmpty { cfg.token }
        val useApiAsset = token.isNotBlank() && apiAssetUrl.trim().isNotEmpty()
        val targetUrl = if (useApiAsset) apiAssetUrl.trim() else downloadUrl.trim()

        if (targetUrl.isBlank()) {
            return JSONObject().apply {
                put("ok", false)
                put("message", "ไม่พบลิงก์ดาวน์โหลดไฟล์ .apk สำหรับเวอร์ชันนี้")
            }
        }
        if (!downloading.compareAndSet(false, true)) {
            return JSONObject().apply {
                put("ok", false)
                put("message", "กำลังดาวน์โหลดไฟล์อัปเดตอยู่แล้ว กรุณารอสักครู่")
            }
        }

        cancelRequested = false
        val safeName = sanitizeApkFileName(fileName)

        downloadExecutor.execute {
            val updatesDir = getUpdatesDirectory()
            val partFile = File(updatesDir, "$safeName.part")
            val apkFile = File(updatesDir, safeName)
            var conn: HttpURLConnection? = null

            try {
                emitProgress(
                    state = "starting",
                    percent = 0,
                    downloadedBytes = 0L,
                    totalBytes = 0L,
                    fileName = safeName,
                    message = "กำลังเตรียมดาวน์โหลด $safeName ..."
                )

                // Clean old cached APKs to keep AI Box storage tidy
                updatesDir.listFiles()?.forEach { old ->
                    if (old.isFile && (old.name.endsWith(".apk") || old.name.endsWith(".part"))) {
                        try { old.delete() } catch (_: Exception) {}
                    }
                }
                prefs.edit().remove(KEY_LAST_APK_PATH).remove(KEY_LAST_APK_NAME).apply()

                var currentUrl = URL(targetUrl)
                var hops = 0
                var status = 0
                val acceptHeader = when {
                    useApiAsset && targetUrl.contains("/contents/") -> "application/vnd.github.raw"
                    useApiAsset -> "application/octet-stream"
                    else -> "application/vnd.android.package-archive, application/octet-stream, */*"
                }

                while (hops < MAX_REDIRECTS) {
                    if (cancelRequested) {
                        throw InterruptedException("ยกเลิกการดาวน์โหลดแล้ว")
                    }
                    val sendAuth = token.isNotBlank() && shouldSendGitHubAuth(currentUrl.host)
                    conn = (currentUrl.openConnection() as HttpURLConnection).apply {
                        requestMethod = "GET"
                        instanceFollowRedirects = false
                        connectTimeout = CONNECT_TIMEOUT_MS
                        readTimeout = DOWNLOAD_READ_TIMEOUT_MS
                        setRequestProperty("User-Agent", "AionVCockpitLauncher/${getCurrentVersionName()}")
                        if (sendAuth) {
                            setRequestProperty("Authorization", "Bearer $token")
                            setRequestProperty("Accept", acceptHeader)
                            setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
                        } else {
                            setRequestProperty("Accept", "*/*")
                        }
                    }
                    ModernTlsHelper.configure(conn, activity)
                    status = conn.responseCode
                    if (status in listOf(301, 302, 303, 307, 308)) {
                        val loc = conn.getHeaderField("Location")
                        conn.disconnect()
                        conn = null
                        if (loc.isNullOrBlank()) {
                            throw IllegalStateException("Redirect ไม่มีปลายทาง Location")
                        }
                        currentUrl = URL(currentUrl, loc)
                        hops++
                        continue
                    }
                    break
                }

                if (status !in 200..299 || conn == null) {
                    val errText = when (status) {
                        404 -> "ไม่พบไฟล์ .apk บน Git (HTTP 404)"
                        401, 403 -> "ไม่มีสิทธิ์ดาวน์โหลดไฟล์จาก Git (HTTP $status) — ตรวจสอบ Token"
                        else -> "ดาวน์โหลดไม่สำเร็จ (HTTP $status)"
                    }
                    throw IllegalStateException(errText)
                }

                val totalBytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    conn.contentLengthLong.coerceAtLeast(0L)
                } else {
                    conn.contentLength.toLong().coerceAtLeast(0L)
                }

                var downloaded = 0L
                var lastEmitMs = 0L
                val buf = ByteArray(16 * 1024)

                conn.inputStream.use { input ->
                    FileOutputStream(partFile).use { output ->
                        while (true) {
                            if (cancelRequested) {
                                throw InterruptedException("ยกเลิกการดาวน์โหลดแล้ว")
                            }
                            val read = input.read(buf)
                            if (read <= 0) break
                            output.write(buf, 0, read)
                            downloaded += read
                            val now = System.currentTimeMillis()
                            if (now - lastEmitMs >= PROGRESS_THROTTLE_MS || (totalBytes > 0 && downloaded >= totalBytes)) {
                                lastEmitMs = now
                                val pct = if (totalBytes > 0) {
                                    ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 100)
                                } else {
                                    -1
                                }
                                emitProgress(
                                    state = "downloading",
                                    percent = pct,
                                    downloadedBytes = downloaded,
                                    totalBytes = totalBytes,
                                    fileName = safeName,
                                    message = if (pct >= 0) {
                                        "กำลังดาวน์โหลด $safeName ($pct%)"
                                    } else {
                                        "กำลังดาวน์โหลด $safeName (${formatMb(downloaded)})"
                                    }
                                )
                            }
                        }
                        output.flush()
                    }
                }

                // Verify downloaded file is actually a ZIP/APK archive (starts with 'PK' = 0x50 0x4B)
                if (!isValidApkFile(partFile)) {
                    try { partFile.delete() } catch (_: Exception) {}
                    throw IllegalStateException("ไฟล์ที่ดาวน์โหลดไม่ใช่ไฟล์ .apk ที่ถูกต้อง (อาจเป็นหน้า HTML หรือไฟล์เสียหาย)")
                }

                if (apkFile.exists()) {
                    try { apkFile.delete() } catch (_: Exception) {}
                }
                if (!partFile.renameTo(apkFile)) {
                    partFile.copyTo(apkFile, overwrite = true)
                    partFile.delete()
                }

                prefs.edit()
                    .putString(KEY_LAST_APK_PATH, apkFile.absolutePath)
                    .putString(KEY_LAST_APK_NAME, apkFile.name)
                    .commit()

                emitProgress(
                    state = "downloaded",
                    percent = 100,
                    downloadedBytes = apkFile.length(),
                    totalBytes = apkFile.length(),
                    fileName = apkFile.name,
                    message = "ดาวน์โหลดเสร็จสิ้น (${formatMb(apkFile.length())}) กำลังเปิดหน้าติดตั้ง..."
                )

                installApkFile(apkFile)
            } catch (ie: InterruptedException) {
                try { partFile.delete() } catch (_: Exception) {}
                emitProgress(
                    state = "cancelled",
                    percent = 0,
                    downloadedBytes = 0L,
                    totalBytes = 0L,
                    fileName = safeName,
                    message = "ยกเลิกการดาวน์โหลดไฟล์อัปเดตแล้ว"
                )
            } catch (e: Exception) {
                Log.e(TAG, "APK download failed", e)
                try { partFile.delete() } catch (_: Exception) {}
                emitProgress(
                    state = "error",
                    percent = 0,
                    downloadedBytes = 0L,
                    totalBytes = 0L,
                    fileName = safeName,
                    message = e.message ?: "ดาวน์โหลดไฟล์ .apk ไม่สำเร็จ"
                )
            } finally {
                conn?.disconnect()
                downloading.set(false)
                cancelRequested = false
            }
        }

        return JSONObject().apply {
            put("ok", true)
            put("started", true)
            put("fileName", safeName)
            put("message", "เริ่มดาวน์โหลดไฟล์ $safeName แล้ว...")
        }
    }

    fun installLastDownloadedApk(): JSONObject {
        val path = prefs.getString(KEY_LAST_APK_PATH, "") ?: ""
        if (path.isBlank()) {
            return JSONObject().apply {
                put("ok", false)
                put("state", "missing")
                put("message", "ยังไม่มีไฟล์ .apk ที่ดาวน์โหลดไว้ กรุณากดดาวน์โหลดก่อน")
            }
        }
        val file = File(path)
        if (!file.exists() || !isValidApkFile(file)) {
            return JSONObject().apply {
                put("ok", false)
                put("state", "missing")
                put("message", "ไม่พบไฟล์ .apk ที่ดาวน์โหลดไว้ หรือไฟล์ไม่สมบูรณ์ กรุณาดาวน์โหลดใหม่")
            }
        }
        return installApkFile(file)
    }

    private fun installApkFile(apkFile: File): JSONObject {
        if (!canInstallPackages()) {
            val msg = "ดาวน์โหลด APK เสร็จแล้ว กรุณากดอนุญาต 'ติดตั้งแอปที่ไม่รู้จัก (Install unknown apps)' เพื่อติดตั้ง"
            emitProgress(
                state = "needs_install_permission",
                percent = 100,
                downloadedBytes = apkFile.length(),
                totalBytes = apkFile.length(),
                fileName = apkFile.name,
                message = msg
            )
            return JSONObject().apply {
                put("ok", false)
                put("state", "needs_install_permission")
                put("fileName", apkFile.name)
                put("message", msg)
            }
        }

        return try {
            val uri = FileProvider.getUriForFile(
                activity,
                "${activity.packageName}.fileprovider",
                apkFile
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            mainHandler.post {
                try {
                    activity.startActivity(installIntent)
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to start package installer", e)
                    emitProgress(
                        state = "error",
                        percent = 100,
                        downloadedBytes = apkFile.length(),
                        totalBytes = apkFile.length(),
                        fileName = apkFile.name,
                        message = "เปิดหน้าติดตั้งไม่สำเร็จ: ${e.message ?: "ไม่รองรับ"}"
                    )
                }
            }
            val msg = "เปิดหน้าติดตั้ง ${apkFile.name} แล้ว — กด 'อัปเดต (Update)' เพื่อติดตั้ง"
            emitProgress(
                state = "installer_launched",
                percent = 100,
                downloadedBytes = apkFile.length(),
                totalBytes = apkFile.length(),
                fileName = apkFile.name,
                message = msg
            )
            JSONObject().apply {
                put("ok", true)
                put("state", "installer_launched")
                put("fileName", apkFile.name)
                put("message", msg)
            }
        } catch (e: Exception) {
            Log.e(TAG, "installApkFile failed", e)
            val msg = "สร้างลิงก์ติดตั้งไฟล์ APK ไม่สำเร็จ: ${e.message ?: "error"}"
            emitProgress(
                state = "error",
                percent = 100,
                downloadedBytes = apkFile.length(),
                totalBytes = apkFile.length(),
                fileName = apkFile.name,
                message = msg
            )
            JSONObject().apply {
                put("ok", false)
                put("state", "error")
                put("message", msg)
            }
        }
    }

    private fun getUpdatesDirectory(): File {
        val base = activity.externalCacheDir ?: activity.cacheDir
        val dir = File(base, "updates")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun sanitizeApkFileName(raw: String): String {
        val cleaned = raw.trim().replace(Regex("""[^A-Za-z0-9._\-]"""), "_")
        val base = cleaned.ifEmpty { "aion-v-update.apk" }
        return if (base.lowercase().endsWith(".apk")) base else "$base.apk"
    }

    private fun isValidApkFile(file: File): Boolean {
        if (!file.exists() || file.length() <= MIN_VALID_APK_BYTES) return false
        return try {
            FileInputStream(file).use { fis ->
                val b0 = fis.read()
                val b1 = fis.read()
                b0 == 0x50 && b1 == 0x4B // 'P', 'K'
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun formatMb(bytes: Long): String {
        val mb = bytes.toDouble() / (1024.0 * 1024.0)
        return String.format("%.2f MB", mb)
    }

    private fun emitProgress(
        state: String,
        percent: Int,
        downloadedBytes: Long,
        totalBytes: Long,
        fileName: String,
        message: String
    ) {
        val json = JSONObject().apply {
            put("state", state)
            put("percent", percent)
            put("downloadedBytes", downloadedBytes)
            put("totalBytes", totalBytes)
            put("fileName", fileName)
            put("canInstallPackages", canInstallPackages())
            put("message", message)
        }.toString()
        mainHandler.post { onProgress(json) }
    }

    fun shutdown() {
        cancelRequested = true
        try {
            downloadExecutor.shutdownNow()
        } catch (_: Exception) {}
    }
}
