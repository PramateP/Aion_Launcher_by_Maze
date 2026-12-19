package com.gacaion.vlauncher

import android.content.Context
import android.util.Base64
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.KeyFactory
import java.security.SecureRandom
import java.security.interfaces.RSAPrivateCrtKey
import java.security.interfaces.RSAPrivateKey
import java.security.interfaces.RSAPublicKey
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.RSAPublicKeySpec
import java.util.Locale
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Native Kotlin implementation of the GAC / AION International connected-car protocol
 * (inspired by wattferry/gac-connect). Handles RSA+AES-CBC envelope encryption,
 * HMAC-SHA256 `sig` request signing, anji-plus block-puzzle captcha, SMS OTP login,
 * single-use IoV refresh token rotation, vehicle telemetry parsing, and remote commands.
 */
class GacConnectNativeClient(private val context: Context) {

    data class RegionConfig(
        val code: String,
        val mainHost: String,
        val iovHost: String,
        val tel: String,
        val tz: String
    )

    data class Material(
        val iovPrivate: RSAPrivateKey,
        val iovPublic: RSAPublicKey,
        val mainPrivate: RSAPrivateKey,
        val mainPublic: RSAPublicKey,
        val iovHmac: ByteArray,
        val mainHmac: ByteArray,
        val captchaKey: ByteArray
    )

    data class PendingCaptcha(
        val region: String,
        val token: String,
        val secretKey: String,
        val background: String,
        val piece: String
    )

    companion object {
        private const val TAG = "AionGacNative"
        private const val PREFS_SESSION = "aion_v_gac_session_v2"
        private const val KEY_SESSION_JSON = "session_json"
        private const val MATERIAL_ASSET = "gac_material.pem"

        private const val APP_VERSION = "2.0.25"
        private const val MAIN_APP_ID = "app-android"
        private const val IOV_APP_ID = "2"
        private const val IOV_VERSION = "v1"
        private const val USER_AGENT = "Dart/3.7 (dart:io)"
        private const val SSO_SERVICE_ID = "AIA-TSP"
        private const val ENV_SEP = "@DS@"
        private const val ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789"

        private val MAIN_FIELDS = listOf("fnc-app-id", "fnc-requestId", "fnc-timestamp")
        private val IOV_FIELDS = listOf("fnc-app-id", "fnc-request-id", "fnc-timestamp", "fnc-version")
        private val SUCCESS_CODES = setOf("0", "0000", "1000", "2000", "13000")

        private val REGIONS: Map<String, RegionConfig> = mapOf(
            "TH" to RegionConfig("TH", "sg-app-api.gac-international.com", "sea-public-iov-sdk-access.gac-international.com", "+66", "Asia/Bangkok"),
            "SG" to RegionConfig("SG", "sg-app-api.gac-international.com", "sea-public-iov-sdk-access.gac-international.com", "+65", "Asia/Singapore"),
            "MY" to RegionConfig("MY", "sg-app-api.gac-international.com", "sea-public-iov-sdk-access.gac-international.com", "+60", "Asia/Kuala_Lumpur"),
            "ID" to RegionConfig("ID", "sg-app-api.gac-international.com", "sea-public-iov-sdk-access.gac-international.com", "+62", "Asia/Jakarta"),
            "PH" to RegionConfig("PH", "sg-app-api.gac-international.com", "sea-public-iov-sdk-access.gac-international.com", "+63", "Asia/Manila"),
            "VN" to RegionConfig("VN", "sg-app-api.gac-international.com", "sea-public-iov-sdk-access.gac-international.com", "+84", "Asia/Ho_Chi_Minh"),
            "KH" to RegionConfig("KH", "sg-app-api.gac-international.com", "sea-public-iov-sdk-access.gac-international.com", "+855", "Asia/Phnom_Penh"),
            "HK" to RegionConfig("HK", "sg-app-api.gac-international.com", "sea-public-iov-sdk-access.gac-international.com", "+852", "Asia/Hong_Kong"),
            "AU" to RegionConfig("AU", "nl-app-api.gac-international.com", "eu-iov-sdk-access.gac-international.com", "+61", "Australia/Brisbane"),
            "NZ" to RegionConfig("NZ", "nl-app-api.gac-international.com", "eu-iov-sdk-access.gac-international.com", "+64", "Pacific/Auckland"),
            "AE" to RegionConfig("AE", "sa-app-api.gac-international.com", "me-iov-sdk-access.gac-international.com", "+971", "Asia/Dubai")
        )
    }

    private val rng = SecureRandom()
    private val requestLock = Any()
    private val refreshLock = Any()
    private val materialLock = Any()

    @Volatile private var cachedMaterial: Material? = null
    @Volatile private var pendingCaptcha: PendingCaptcha? = null
    @Volatile private var verifyCodeTicket: String? = null
    @Volatile private var lastRequestAtMs: Long = 0L
    @Volatile private var rateLimitUntilMs: Long = 0L

    private val sessionPrefs by lazy {
        context.getSharedPreferences(PREFS_SESSION, Context.MODE_PRIVATE)
    }

    private fun getRegion(code: String?): RegionConfig {
        val norm = (code ?: "TH").trim().uppercase(Locale.US)
        return REGIONS[norm] ?: REGIONS.getValue("TH")
    }

    private fun loadMaterial(): Material {
        cachedMaterial?.let { return it }
        synchronized(materialLock) {
            cachedMaterial?.let { return it }
            val text = context.assets.open(MATERIAL_ASSET).bufferedReader(Charsets.UTF_8).use { it.readText() }
            val blocks = HashMap<String, String>()
            val blockRegex = Regex(
                """#\s*@(\w+)\s*\r?\n(-----BEGIN [A-Z ]*PRIVATE KEY-----.*?-----END [A-Z ]*PRIVATE KEY-----)""",
                setOf(RegexOption.DOT_MATCHES_ALL)
            )
            blockRegex.findAll(text).forEach { m ->
                blocks[m.groupValues[1].trim().lowercase(Locale.US)] = m.groupValues[2]
            }
            val meta = HashMap<String, String>()
            Regex("""^#\s*(\w+):\s*(.+?)\s*$""", RegexOption.MULTILINE).findAll(text).forEach { m ->
                meta[m.groupValues[1].trim().lowercase(Locale.US)] = m.groupValues[2].trim()
            }

            val iovPem = blocks["iov"] ?: throw IllegalStateException("Missing @iov key in $MATERIAL_ASSET")
            val mainPem = blocks["main"] ?: throw IllegalStateException("Missing @main key in $MATERIAL_ASSET")
            val iovHmac = (meta["iov_hmac"] ?: throw IllegalStateException("Missing iov_hmac")).toByteArray(Charsets.UTF_8)
            val mainHmac = (meta["main_hmac"] ?: throw IllegalStateException("Missing main_hmac")).toByteArray(Charsets.UTF_8)
            val captchaKey = (meta["captcha_key"] ?: "").toByteArray(Charsets.UTF_8)

            val (iovPriv, iovPub) = parseRsaPrivateAndPublic(iovPem)
            val (mainPriv, mainPub) = parseRsaPrivateAndPublic(mainPem)
            val mat = Material(iovPriv, iovPub, mainPriv, mainPub, iovHmac, mainHmac, captchaKey)
            cachedMaterial = mat
            return mat
        }
    }

    private fun parseRsaPrivateAndPublic(pem: String): Pair<RSAPrivateKey, RSAPublicKey> {
        val base64Body = pem
            .replace(Regex("""-----[A-Z ]+-----"""), "")
            .replace(Regex("""\s+"""), "")
        val der = Base64.decode(base64Body, Base64.DEFAULT)
        val kf = KeyFactory.getInstance("RSA")
        val priv = kf.generatePrivate(PKCS8EncodedKeySpec(der)) as RSAPrivateKey
        val crt = priv as? RSAPrivateCrtKey
            ?: throw IllegalStateException("RSA private key is not PKCS#8 CRT format")
        val pubSpec = RSAPublicKeySpec(crt.modulus, crt.publicExponent)
        val pub = kf.generatePublic(pubSpec) as RSAPublicKey
        return priv to pub
    }

    // ==================== Compact JSON & Cryptography ====================

    private fun jsonEscapeString(s: String): String {
        val sb = StringBuilder(s.length + 2)
        sb.append('"')
        for (ch in s) {
            when (ch) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> {
                    if (ch.code < 0x20) {
                        sb.append(String.format(Locale.US, "\\u%04x", ch.code))
                    } else {
                        sb.append(ch)
                    }
                }
            }
        }
        sb.append('"')
        return sb.toString()
    }

    /**
     * Exact equivalent of Python json.dumps(obj, ensure_ascii=False, separators=(",", ":"))
     * without escaping '/' into '\/' like org.json.JSONObject does.
     */
    private fun toCompactJson(value: Any?): String {
        return when (value) {
            null, JSONObject.NULL -> "null"
            is Boolean -> if (value) "true" else "false"
            is Int, is Long, is Float, is Double -> value.toString()
            is String -> jsonEscapeString(value)
            is Map<*, *> -> {
                val sb = StringBuilder("{")
                var first = true
                for ((k, v) in value) {
                    if (!first) sb.append(',')
                    first = false
                    sb.append(jsonEscapeString(k.toString()))
                    sb.append(':')
                    sb.append(toCompactJson(v))
                }
                sb.append('}')
                sb.toString()
            }
            is Iterable<*> -> {
                val sb = StringBuilder("[")
                var first = true
                for (item in value) {
                    if (!first) sb.append(',')
                    first = false
                    sb.append(toCompactJson(item))
                }
                sb.append(']')
                sb.toString()
            }
            else -> jsonEscapeString(value.toString())
        }
    }

    private fun randomKeyIv(keySize: Int = 32): Pair<ByteArray, ByteArray> {
        val k = CharArray(keySize) { ALPHABET[rng.nextInt(ALPHABET.length)] }
        val iv = CharArray(16) { ALPHABET[rng.nextInt(ALPHABET.length)] }
        return String(k).toByteArray(Charsets.UTF_8) to String(iv).toByteArray(Charsets.UTF_8)
    }

    private fun aesCbcEncrypt(key: ByteArray, iv: ByteArray, plaintext: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), IvParameterSpec(iv))
        return cipher.doFinal(plaintext)
    }

    private fun aesCbcDecrypt(key: ByteArray, iv: ByteArray, ciphertext: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), IvParameterSpec(iv))
        return cipher.doFinal(ciphertext)
    }

    private fun aesEcbEncrypt(key: ByteArray, plaintext: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/ECB/PKCS5Padding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"))
        return cipher.doFinal(plaintext)
    }

    private fun aesEcbDecrypt(key: ByteArray, ciphertext: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/ECB/PKCS5Padding")
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"))
        return cipher.doFinal(ciphertext)
    }

    /**
     * Encrypts anji-plus captcha payload (`pointJson` / `captchaTicket`) across
     * GAC's `@DS@` CBC format, wrapped captchaKey envelope, or standard AES-ECB.
     */
    private fun encryptCaptchaValue(secretKey: String, plaintext: String): String {
        val plainBytes = plaintext.toByteArray(Charsets.UTF_8)
        val trimmed = secretKey.trim()

        // Case 1: direct key@DS@iv format
        if (trimmed.contains(ENV_SEP)) {
            val sepIdx = trimmed.indexOf(ENV_SEP)
            val cKey = trimmed.substring(0, sepIdx).toByteArray(Charsets.UTF_8)
            val cIv = trimmed.substring(sepIdx + ENV_SEP.length).toByteArray(Charsets.UTF_8)
            return Base64.encodeToString(aesCbcEncrypt(cKey, cIv, plainBytes), Base64.NO_WRAP)
        }

        // Case 2: secretKey wrapped by material captchaKey via AES-ECB
        val matCaptchaKey = try { loadMaterial().captchaKey } catch (_: Exception) { ByteArray(0) }
        if (trimmed.isNotEmpty() && matCaptchaKey.size in setOf(16, 24, 32)) {
            try {
                val decoded = Base64.decode(trimmed, Base64.DEFAULT)
                val unwrapped = String(aesEcbDecrypt(matCaptchaKey, decoded), Charsets.UTF_8).trim()
                if (unwrapped.contains(ENV_SEP)) {
                    val sepIdx = unwrapped.indexOf(ENV_SEP)
                    val cKey = unwrapped.substring(0, sepIdx).toByteArray(Charsets.UTF_8)
                    val cIv = unwrapped.substring(sepIdx + ENV_SEP.length).toByteArray(Charsets.UTF_8)
                    return Base64.encodeToString(aesCbcEncrypt(cKey, cIv, plainBytes), Base64.NO_WRAP)
                }
                val unwrappedBytes = unwrapped.toByteArray(Charsets.UTF_8)
                if (unwrappedBytes.size in setOf(16, 24, 32)) {
                    return Base64.encodeToString(aesEcbEncrypt(unwrappedBytes, plainBytes), Base64.NO_WRAP)
                }
            } catch (_: Exception) {
                // Not wrapped with captchaKey; try direct AES-ECB below
            }
        }

        // Case 3: standard anji-plus raw 16/24/32 byte AES-ECB key
        val rawKeyBytes = trimmed.toByteArray(Charsets.UTF_8)
        if (rawKeyBytes.size in setOf(16, 24, 32)) {
            return Base64.encodeToString(aesEcbEncrypt(rawKeyBytes, plainBytes), Base64.NO_WRAP)
        }

        // Case 4: blank secretKey -> fall back to bundled material captchaKey (AES-ECB)
        if (trimmed.isEmpty() && matCaptchaKey.size in setOf(16, 24, 32)) {
            return Base64.encodeToString(aesEcbEncrypt(matCaptchaKey, plainBytes), Base64.NO_WRAP)
        }

        throw IllegalStateException("Captcha secretKey รูปแบบไม่รองรับ (length=${rawKeyBytes.size})")
    }

    private fun rsaEncrypt(publicKey: RSAPublicKey, plaintext: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("RSA/ECB/PKCS1Padding")
        cipher.init(Cipher.ENCRYPT_MODE, publicKey)
        return cipher.doFinal(plaintext)
    }

    private fun rsaDecrypt(privateKey: RSAPrivateKey, ciphertext: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("RSA/ECB/PKCS1Padding")
        cipher.init(Cipher.DECRYPT_MODE, privateKey)
        return cipher.doFinal(ciphertext)
    }

    private data class SealedEnvelope(
        val wrapperJson: String,
        val key: ByteArray,
        val iv: ByteArray
    )

    private fun encryptEnvelope(body: Map<String, Any?>, publicKey: RSAPublicKey, keySize: Int = 32): SealedEnvelope {
        val (key, iv) = randomKeyIv(keySize)
        val plainBytes = toCompactJson(body).toByteArray(Charsets.UTF_8)
        val encData = Base64.encodeToString(aesCbcEncrypt(key, iv, plainBytes), Base64.NO_WRAP)

        val keyIvOut = ByteArrayOutputStream(key.size + 4 + iv.size)
        keyIvOut.write(key)
        keyIvOut.write(ENV_SEP.toByteArray(Charsets.UTF_8))
        keyIvOut.write(iv)
        val encKey = Base64.encodeToString(rsaEncrypt(publicKey, keyIvOut.toByteArray()), Base64.NO_WRAP)

        val wrapperJson = toCompactJson(
            linkedMapOf(
                "encryptKey" to encKey,
                "encryptData" to encData
            )
        )
        return SealedEnvelope(wrapperJson, key, iv)
    }

    private fun decryptEnvelope(outer: JSONObject, privateKey: RSAPrivateKey): JSONObject? {
        val encKey = outer.optString("encryptKey", "")
        val encData = outer.optString("encryptData", "")
        if (encKey.isBlank() || encData.isBlank()) return null
        return try {
            val unwrapped = String(rsaDecrypt(privateKey, Base64.decode(encKey, Base64.DEFAULT)), Charsets.UTF_8)
            val sepIdx = unwrapped.indexOf(ENV_SEP)
            if (sepIdx <= 0) return null
            val key = unwrapped.substring(0, sepIdx).toByteArray(Charsets.UTF_8)
            val iv = unwrapped.substring(sepIdx + ENV_SEP.length).toByteArray(Charsets.UTF_8)
            val plain = String(aesCbcDecrypt(key, iv, Base64.decode(encData, Base64.DEFAULT)), Charsets.UTF_8)
            JSONObject(plain)
        } catch (e: Exception) {
            Log.w(TAG, "Envelope decrypt failed: ${e.message}")
            null
        }
    }

    private fun encryptSensitive(value: String, key: ByteArray, iv: ByteArray): String {
        return Base64.encodeToString(
            aesCbcEncrypt(key, iv, value.toByteArray(Charsets.UTF_8)),
            Base64.NO_WRAP
        )
    }

    private fun signHeaders(
        headers: Map<String, String>,
        wrapperJson: String,
        fields: List<String>,
        hmacKey: ByteArray
    ): String {
        val payload = HashMap<String, String>()
        for (f in fields) {
            val v = headers[f]
            if (v != null) payload[f] = v
        }
        payload["body"] = wrapperJson

        val canonical = payload.keys.sorted().joinToString(separator = "") { k -> k + payload.getValue(k) }
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(hmacKey, "HmacSHA256"))
        val digest = mac.doFinal(canonical.toByteArray(Charsets.UTF_8))
        return digest.joinToString(separator = "") { b -> "%02X".format(b) }
    }

    // ==================== HTTP Transport ====================

    private fun requestId(): String = String.format(Locale.US, "%08d", rng.nextInt(100_000_000))
    private fun nowMsStr(): String = System.currentTimeMillis().toString()

    private fun postGateway(
        host: String,
        path: String,
        wrapperJson: String,
        headers: Map<String, String>,
        decryptKey: RSAPrivateKey
    ): JSONObject {
        synchronized(requestLock) {
            val now = System.currentTimeMillis()
            if (now < rateLimitUntilMs) {
                val waitSec = ((rateLimitUntilMs - now) / 1000L).coerceAtLeast(1L)
                throw IllegalStateException("GAC API จำกัดความถี่ชั่วคราว กรุณารอ $waitSec วินาที")
            }
            val sinceLast = now - lastRequestAtMs
            if (sinceLast in 0 until 1000L) {
                try {
                    Thread.sleep(1000L - sinceLast)
                } catch (_: InterruptedException) {}
            }
            lastRequestAtMs = System.currentTimeMillis()
        }

        var conn: HttpURLConnection? = null
        try {
            val url = URL("https://$host$path")
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                instanceFollowRedirects = false
                connectTimeout = 20000
                readTimeout = 20000
                doOutput = true
            }
            for ((k, v) in headers) {
                conn.setRequestProperty(k, v)
            }
            conn.outputStream.use { os ->
                os.write(wrapperJson.toByteArray(Charsets.UTF_8))
            }

            val status = conn.responseCode
            if (status == 429) {
                val retryAfter = conn.getHeaderField("Retry-After")?.toLongOrNull() ?: 60L
                rateLimitUntilMs = System.currentTimeMillis() + (retryAfter.coerceIn(5L, 600L) * 1000L)
                throw IllegalStateException("GAC API rate limit (HTTP 429) — รอ $retryAfter วินาที")
            }
            val stream = if (status in 200..299) conn.inputStream else (conn.errorStream ?: conn.inputStream)
            val rawText = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""

            if (status >= 400) {
                var detail = "HTTP $status"
                try {
                    var errObj = JSONObject(rawText)
                    if (errObj.has("encryptData")) {
                        errObj = decryptEnvelope(errObj, decryptKey) ?: errObj
                    }
                    val code = errObj.optString("code", "")
                    val msg = errObj.optString("msg", errObj.optString("message", ""))
                    if (code.isNotBlank() || msg.isNotBlank()) {
                        detail = "$detail ($code $msg)".trim()
                    }
                } catch (_: Exception) {}
                throw IllegalStateException("$detail from $path")
            }

            val outer = JSONObject(rawText)
            if (outer.has("encryptData") || outer.has("encryptKey")) {
                return decryptEnvelope(outer, decryptKey)
                    ?: throw IllegalStateException("ถอดรหัสคำตอบจาก GAC ไม่สำเร็จ ($path)")
            }
            return outer
        } finally {
            conn?.disconnect()
        }
    }

    private fun mainCall(
        regionCode: String,
        path: String,
        body: Map<String, Any?>,
        authorization: String? = null
    ): JSONObject {
        val mat = loadMaterial()
        val cfg = getRegion(regionCode)
        val sealed = encryptEnvelope(body, mat.mainPublic, 32)
        val headers = linkedMapOf(
            "user-agent" to USER_AGENT,
            "fnc-app-type" to "android",
            "locale" to "en",
            "fnc-fnc-os-version-type" to APP_VERSION,
            "fnc-app-id" to MAIN_APP_ID,
            "fnc-timestamp" to nowMsStr(),
            "region" to cfg.code,
            "fnc-client-timezone" to cfg.tz,
            "fnc-requestId" to requestId(),
            "content-type" to "application/json; charset=utf-8"
        )
        if (!authorization.isNullOrBlank()) {
            headers["Authorization"] = authorization
        }
        headers["sig"] = signHeaders(headers, sealed.wrapperJson, MAIN_FIELDS, mat.mainHmac)
        return postGateway(cfg.mainHost, "/gateway/v1$path", sealed.wrapperJson, headers, mat.mainPrivate)
    }

    private fun iovCall(
        regionCode: String,
        path: String,
        body: Map<String, Any?>,
        token: String? = null,
        sensitiveVin: String? = null
    ): JSONObject {
        val mat = loadMaterial()
        val cfg = getRegion(regionCode)
        val sealed = encryptEnvelope(body, mat.iovPublic, 32)
        val headers = linkedMapOf(
            "user-agent" to USER_AGENT,
            "fnc-app-type" to "android",
            "locale" to "en",
            "fnc-fnc-os-version-type" to APP_VERSION,
            "fnc-request-id" to requestId(),
            "content-type" to "application/json; charset=utf-8",
            "fnc-version" to IOV_VERSION,
            "fnc-app-id" to IOV_APP_ID,
            "fnc-timestamp" to nowMsStr(),
            "fnc-icv-timezone" to cfg.tz
        )
        if (!token.isNullOrBlank()) {
            headers["token"] = token
        }
        if (!sensitiveVin.isNullOrBlank()) {
            headers["vin"] = encryptSensitive(sensitiveVin, sealed.key, sealed.iv)
            headers["fnc-sensitive-fields"] = "vin"
        }
        headers["sig"] = signHeaders(headers, sealed.wrapperJson, IOV_FIELDS, mat.iovHmac)
        return postGateway(cfg.iovHost, "/gateway$path", sealed.wrapperJson, headers, mat.iovPrivate)
    }

    // ==================== Session Persistence & Rotation ====================

    private fun loadSessionObj(): JSONObject {
        val raw = sessionPrefs.getString(KEY_SESSION_JSON, null)
        if (!raw.isNullOrBlank()) {
            try {
                return JSONObject(raw)
            } catch (_: Exception) {}
        }
        return JSONObject().apply {
            put("region", "TH")
            put("expired", false)
        }
    }

    private fun saveSessionObj(obj: JSONObject) {
        sessionPrefs.edit().putString(KEY_SESSION_JSON, obj.toString()).commit()
    }

    fun clearSession() {
        pendingCaptcha = null
        verifyCodeTicket = null
        sessionPrefs.edit()
            .remove(KEY_SESSION_JSON)
            .remove("pending_verify_ticket")
            .remove("pending_verify_region")
            .remove("pending_verify_mobile")
            .remove("pending_verify_saved_ms")
            .commit()
    }

    fun selectVin(vin: String) {
        val clean = vin.trim()
        if (clean.isBlank()) return
        val s = loadSessionObj()
        s.put("vin", clean)
        saveSessionObj(s)
    }

    fun isAuthenticated(): Boolean {
        val s = loadSessionObj()
        if (s.optBoolean("expired", false)) return false
        val hasIov = s.optString("token", "").isNotBlank() && s.optString("refreshToken", "").isNotBlank()
        val hasMain = s.optString("mainToken", "").isNotBlank()
        return hasIov || hasMain
    }

    fun getSessionStatusJson(): String {
        val s = loadSessionObj()
        val regionCode = s.optString("region", "TH")
        val cfg = getRegion(regionCode)
        val now = System.currentTimeMillis()
        val exp = s.optLong("expireTime", 0L)
        val rexp = s.optLong("rexpireTime", 0L)
        return JSONObject().apply {
            put("authenticated", isAuthenticated())
            put("expired", s.optBoolean("expired", false))
            put("region", cfg.code)
            put("telCode", cfg.tel)
            put("mainHost", cfg.mainHost)
            put("iovHost", cfg.iovHost)
            put("mobile", s.optString("mobile", ""))
            put("vin", s.optString("vin", ""))
            put("accessValid", s.optString("token", "").isNotBlank() && exp > now + 5000L)
            put("refreshValid", s.optString("refreshToken", "").isNotBlank() && rexp > now)
            put("expireTime", exp)
            put("vehicles", s.optJSONArray("vehicles") ?: JSONArray())
        }.toString()
    }

    private fun isSuccess(resp: JSONObject): Boolean = resp.optBoolean("success", false)

    private fun extractMsg(resp: JSONObject): String {
        val m = resp.optString("msg", "")
        if (m.isNotBlank()) return m
        val c = resp.opt("code")?.toString() ?: ""
        return if (c.isNotBlank()) "code $c" else "Unknown GAC response"
    }

    private fun localMobile(raw: String, countryTel: String): String {
        val compact = raw.replace(Regex("""[\s()\-]"""), "")
        if (!compact.matches(Regex("""^(?:\+|00)?[0-9]+$"""))) {
            throw IllegalArgumentException("กรุณากรอกเบอร์มือถือเป็นตัวเลขเท่านั้น เช่น 0812345678")
        }
        var digits = compact
        val prefix = countryTel.removePrefix("+")
        if (compact.startsWith("+") || compact.startsWith("00")) {
            digits = if (compact.startsWith("+")) compact.substring(1) else compact.substring(2)
            if (!digits.startsWith(prefix)) {
                throw IllegalArgumentException("รหัสประเทศในเบอร์โทรไม่ตรงกับภูมิภาค ($countryTel)")
            }
            digits = digits.substring(prefix.length)
        } else if (digits.startsWith(prefix) && digits.length > 9) {
            digits = digits.substring(prefix.length)
        }
        digits = digits.trimStart('0')
        if (digits.length < 6) {
            throw IllegalArgumentException("เบอร์มือถือไม่ครบถ้วน")
        }
        return digits
    }

    // ==================== 3-Step Interactive Captcha + SMS Login ====================

    fun startCaptcha(regionCode: String): JSONObject {
        return try {
            val cfg = getRegion(regionCode)
            val resp = mainCall(cfg.code, "/support/api/captcha/v1/get/sec", mapOf("captchaType" to "blockPuzzle"))
            if (!isSuccess(resp)) {
                return JSONObject().apply {
                    put("ok", false)
                    put("error", "ไม่สามารถโหลดภาพจิ๊กซอว์จาก GAC (${cfg.mainHost}): ${extractMsg(resp)}")
                }
            }
            val data = resp.optJSONObject("data")
                ?: throw IllegalStateException("GAC captcha response ไม่มี data")
            val cap = PendingCaptcha(
                region = cfg.code,
                token = data.getString("token"),
                secretKey = data.getString("secretKey"),
                background = data.getString("originalImageBase64"),
                piece = data.getString("jigsawImageBase64")
            )
            pendingCaptcha = cap
            JSONObject().apply {
                put("ok", true)
                put("region", cfg.code)
                put("mainHost", cfg.mainHost)
                put("iovHost", cfg.iovHost)
                put("background", cap.background)
                put("piece", cap.piece)
                put("width", 310)
                put("height", 155)
                put("pieceWidth", 47)
                put("maxX", 263)
            }
        } catch (e: Exception) {
            Log.e(TAG, "startCaptcha failed", e)
            JSONObject().apply {
                put("ok", false)
                put("error", e.message ?: "โหลดจิ๊กซอว์ Captcha ไม่สำเร็จ")
            }
        }
    }

    fun requestSms(regionCode: String, mobileRaw: String, xOffset: Int): JSONObject {
        return try {
            val cap = pendingCaptcha
                ?: return JSONObject().apply {
                    put("ok", false)
                    put("retryPuzzle", true)
                    put("error", "กรุณากดโหลดภาพจิ๊กซอว์ Captcha ก่อน")
                }
            val cfg = getRegion(regionCode.ifBlank { cap.region })
            val mobile = localMobile(mobileRaw, cfg.tel)
            val clampedX = xOffset.coerceIn(0, 263)

            val pointJsonPlain = "{\"x\":$clampedX,\"y\":5}"
            val pointEnc = encryptCaptchaValue(cap.secretKey, pointJsonPlain)
            val ticketEnc = encryptCaptchaValue(cap.secretKey, "${cap.token}---$pointJsonPlain")

            // Step A: Verify puzzle position
            val checkResp = mainCall(
                cfg.code,
                "/support/api/captcha/v1/check/sec",
                linkedMapOf(
                    "captchaType" to "blockPuzzle",
                    "pointJson" to pointEnc,
                    "token" to cap.token
                )
            )
            if (!isSuccess(checkResp)) {
                return JSONObject().apply {
                    put("ok", false)
                    put("retryPuzzle", true)
                    put("error", "ตำแหน่งจิ๊กซอว์ยังไม่ตรง (${extractMsg(checkResp)}) กรุณาโหลดภาพใหม่แล้วลองอีกครั้ง")
                }
            }

            // Step B: Request SMS OTP
            val smsResp = mainCall(
                cfg.code,
                "/support/api/message/verify-code/sms/send-verify-code/sec",
                linkedMapOf(
                    "msgBizCode" to "userLogin",
                    "countryTelCode" to cfg.tel,
                    "mobile" to mobile,
                    "email" to "",
                    "captchaType" to "blockPuzzle",
                    "captchaTicket" to ticketEnc,
                    "captchaRandomStr" to pointEnc,
                    "type" to 1,
                    "sendType" to null
                )
            )
            val smsData = smsResp.optJSONObject("data")
            val vTicket = smsData?.optString("verifyCodeTicket", "") ?: ""
            if (!isSuccess(smsResp) || vTicket.isBlank()) {
                return JSONObject().apply {
                    put("ok", false)
                    put("error", "ส่งรหัส SMS OTP ไม่สำเร็จ: ${extractMsg(smsResp)}")
                }
            }
            verifyCodeTicket = vTicket
            sessionPrefs.edit()
                .putString("pending_verify_ticket", vTicket)
                .putString("pending_verify_region", cfg.code)
                .putString("pending_verify_mobile", mobile)
                .putLong("pending_verify_saved_ms", System.currentTimeMillis())
                .apply()
            JSONObject().apply {
                put("ok", true)
                put("region", cfg.code)
                put("message", "ตรวจสอบจิ๊กซอว์ผ่านแล้ว! GAC ส่งรหัส OTP ไปยัง ${cfg.tel} $mobile เรียบร้อย")
            }
        } catch (e: Exception) {
            Log.e(TAG, "requestSms failed", e)
            JSONObject().apply {
                put("ok", false)
                put("error", e.message ?: "ส่งรหัส OTP ไม่สำเร็จ")
            }
        }
    }

    fun loginSms(regionCode: String, mobileRaw: String, codeRaw: String): JSONObject {
        return try {
            val savedTicketMs = sessionPrefs.getLong("pending_verify_saved_ms", 0L)
            val persistedTicket = if (System.currentTimeMillis() - savedTicketMs < 15 * 60 * 1000L) {
                sessionPrefs.getString("pending_verify_ticket", null)?.takeIf { it.isNotBlank() }
            } else null
            val ticket = verifyCodeTicket ?: persistedTicket
                ?: return JSONObject().apply {
                    put("ok", false)
                    put("error", "กรุณายืนยันจิ๊กซอว์และขอรับรหัส SMS OTP ก่อน")
                }
            val cfg = getRegion(regionCode)
            val mobile = localMobile(mobileRaw, cfg.tel)
            val code = codeRaw.trim()
            if (code.length < 4) {
                return JSONObject().apply {
                    put("ok", false)
                    put("error", "กรุณากรอกรหัส OTP ที่ได้รับจาก SMS")
                }
            }

            // 1. Login with SMS code -> mainToken + mainRefreshToken
            val loginResp = mainCall(
                cfg.code,
                "/iam/api/user/login/code/sec",
                linkedMapOf(
                    "verifyCodeTicket" to ticket,
                    "verifyCode" to code,
                    "type" to 1,
                    "countryTelCode" to cfg.tel,
                    "mobile" to mobile,
                    "email" to "",
                    "protocolList" to listOf("COMMON_PRIVACY_POLICY", "COMMON_USER_AGREEMENT")
                )
            )
            val loginData = loginResp.optJSONObject("data")
            val mainToken = loginData?.optString("token", "") ?: ""
            val mainRefresh = loginData?.optString("refreshToken", "") ?: ""
            if (!isSuccess(loginResp) || mainToken.isBlank()) {
                return JSONObject().apply {
                    put("ok", false)
                    put("error", "รหัส OTP ไม่ถูกต้องหรือหมดอายุ: ${extractMsg(loginResp)}")
                }
            }

            val session = JSONObject().apply {
                put("region", cfg.code)
                put("mobile", "${cfg.tel} $mobile")
                put("mainToken", mainToken)
                put("mainRefreshToken", mainRefresh)
                put("expired", false)
            }

            // 2. Exchange mainToken -> SSO ticket -> IoV session
            establishIovSession(cfg.code, session)

            // 3. Rotate account token once (keeps session alive even if user re-signs official AION app)
            try {
                if (session.optString("mainRefreshToken", "").isNotBlank()) {
                    val rot = mainCall(
                        cfg.code,
                        "/iam/api/user/token/refresh/sec",
                        mapOf("refreshToken" to session.optString("mainRefreshToken", "")),
                        authorization = session.optString("mainToken", "")
                    )
                    val rd = rot.optJSONObject("data")
                    if (isSuccess(rot) && rd != null && rd.optString("token", "").isNotBlank()) {
                        session.put("mainToken", rd.getString("token"))
                        if (rd.optString("refreshToken", "").isNotBlank()) {
                            session.put("mainRefreshToken", rd.getString("refreshToken"))
                        }
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Best-effort main token rotation skipped: ${e.message}")
            }

            // 4. Fetch bound vehicles automatically
            var vehicles = JSONArray()
            try {
                val vehRes = listVehiclesInternal(cfg.code, session.optString("mainToken", ""))
                vehicles = vehRes
                session.put("vehicles", vehicles)
                if (vehicles.length() > 0 && session.optString("vin", "").isBlank()) {
                    var picked = vehicles.getJSONObject(0)
                    for (i in 0 until vehicles.length()) {
                        if (vehicles.getJSONObject(i).optBoolean("isDefault", false)) {
                            picked = vehicles.getJSONObject(i)
                            break
                        }
                    }
                    session.put("vin", picked.optString("vin", ""))
                }
            } catch (e: Exception) {
                Log.w(TAG, "Initial vehicle list failed: ${e.message}")
            }

            saveSessionObj(session)
            verifyCodeTicket = null
            pendingCaptcha = null
            sessionPrefs.edit()
                .remove("pending_verify_ticket")
                .remove("pending_verify_region")
                .remove("pending_verify_mobile")
                .remove("pending_verify_saved_ms")
                .apply()

            JSONObject().apply {
                put("ok", true)
                put("region", cfg.code)
                put("mobile", session.optString("mobile", ""))
                put("vin", session.optString("vin", ""))
                put("vehicles", vehicles)
                put("message", "ล็อกอิน GAC International (${cfg.code}) สำเร็จ! พบรถ ${vehicles.length()} คัน")
            }
        } catch (e: Exception) {
            Log.e(TAG, "loginSms failed", e)
            JSONObject().apply {
                put("ok", false)
                put("error", e.message ?: "ยืนยัน OTP ล้มเหลว")
            }
        }
    }

    private fun establishIovSession(regionCode: String, session: JSONObject) {
        val mainToken = session.optString("mainToken", "")
        if (mainToken.isBlank()) throw IllegalStateException("ไม่มี Account Token")

        val ssoTicketResp = mainCall(
            regionCode,
            "/iam/sso/login/sec",
            mapOf("serviceId" to SSO_SERVICE_ID),
            authorization = mainToken
        )
        val rawData = ssoTicketResp.opt("data")
        val ticket = when (rawData) {
            is String -> rawData
            is JSONObject -> rawData.optString("value", "")
            else -> ""
        }
        if (!isSuccess(ssoTicketResp) || ticket.isBlank()) {
            throw IllegalStateException("แลก SSO Ticket ไม่สำเร็จ: ${extractMsg(ssoTicketResp)}")
        }

        val iovResp = iovCall(regionCode, "/sso/login", mapOf("ticket" to ticket))
        val d = iovResp.optJSONObject("data")
        val iovTok = d?.optString("token", "") ?: ""
        val iovRef = d?.optString("refreshToken", "") ?: ""
        val exp = d?.optLong("expireTime", 0L) ?: 0L
        val rexp = d?.optLong("rexpireTime", 0L) ?: 0L
        if (iovResp.optBoolean("success", true) == false || iovTok.isBlank() || iovRef.isBlank() || exp <= 0L) {
            throw IllegalStateException("เปิดเซสชัน IoV รถยนต์ไม่สำเร็จ: ${extractMsg(iovResp)}")
        }
        session.put("token", iovTok)
        session.put("refreshToken", iovRef)
        session.put("expireTime", exp)
        session.put("rexpireTime", rexp)
        session.put("expired", false)
    }

    private fun ensureIovToken(staleToken: String? = null): JSONObject {
        synchronized(refreshLock) {
            val s = loadSessionObj()
            if (s.optBoolean("expired", false)) {
                throw IllegalStateException("Session หมดอายุแล้ว กรุณาล็อกอินใหม่")
            }
            val now = System.currentTimeMillis()
            val curTok = s.optString("token", "")
            val exp = s.optLong("expireTime", 0L)
            val accessValid = curTok.isNotBlank() && exp > now + 5000L
            if (staleToken == null && accessValid) return s
            if (staleToken != null && curTok != staleToken && accessValid) return s

            val region = s.optString("region", "TH")
            val refTok = s.optString("refreshToken", "")
            val rexp = s.optLong("rexpireTime", 0L)
            if (refTok.isNotBlank() && rexp > now) {
                try {
                    val resp = iovCall(region, "/refresh/token", mapOf("refreshToken" to refTok))
                    val code = resp.optString("code", "")
                    val d = resp.optJSONObject("data")
                    val nt = d?.optString("token", "") ?: ""
                    val nr = d?.optString("refreshToken", "") ?: ""
                    val ne = d?.optLong("expireTime", 0L) ?: 0L
                    val nre = d?.optLong("rexpireTime", 0L) ?: 0L
                    if (code != "ACCOUNT.0015" && nt.isNotBlank() && nr.isNotBlank() && ne > 0L) {
                        s.put("token", nt)
                        s.put("refreshToken", nr)
                        s.put("expireTime", ne)
                        s.put("rexpireTime", nre)
                        s.put("expired", false)
                        saveSessionObj(s)
                        return s
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "IoV refresh failed, attempting account SSO renewal: ${e.message}")
                }
            }

            // Fallback: renew IoV session from saved mainToken
            for (attempt in 0..1) {
                try {
                    establishIovSession(region, s)
                    saveSessionObj(s)
                    return s
                } catch (e: Exception) {
                    if (attempt == 0 && s.optString("mainRefreshToken", "").isNotBlank()) {
                        try {
                            val rot = mainCall(
                                region,
                                "/iam/api/user/token/refresh/sec",
                                mapOf("refreshToken" to s.optString("mainRefreshToken", "")),
                                authorization = s.optString("mainToken", "")
                            )
                            val rd = rot.optJSONObject("data")
                            if (isSuccess(rot) && rd != null && rd.optString("token", "").isNotBlank()) {
                                s.put("mainToken", rd.getString("token"))
                                if (rd.optString("refreshToken", "").isNotBlank()) {
                                    s.put("mainRefreshToken", rd.getString("refreshToken"))
                                }
                                saveSessionObj(s)
                                continue
                            }
                        } catch (_: Exception) {}
                    }
                }
            }

            s.put("token", "")
            s.put("refreshToken", "")
            s.put("expired", true)
            saveSessionObj(s)
            throw IllegalStateException("Session หมดอายุแล้ว กรุณาล็อกอิน GAC ใหม่อีกครั้ง")
        }
    }

    // ==================== Vehicle List & Telemetry ====================

    private fun listVehiclesInternal(regionCode: String, mainToken: String): JSONArray {
        val resp = mainCall(regionCode, "/icv/api/my-vehicle/list/sec", emptyMap(), authorization = mainToken)
        if (!isSuccess(resp)) {
            throw IllegalStateException("ดึงรายชื่อรถไม่สำเร็จ: ${extractMsg(resp)}")
        }
        val d = resp.optJSONObject("data") ?: JSONObject()
        val list = JSONArray()
        val seenVins = HashSet<String>()
        for (bucket in listOf("bindVehicles", "authorizedVehicles", "vehicleList", "list")) {
            val arr = d.optJSONArray(bucket) ?: continue
            for (i in 0 until arr.length()) {
                val rec = arr.optJSONObject(i) ?: continue
                val vin = rec.optString("vin", rec.optString("vinCode", "")).trim()
                if (vin.isBlank() || !seenVins.add(vin)) continue
                list.put(JSONObject().apply {
                    put("vin", vin)
                    put("plate", rec.optString("plateNo", ""))
                    put("model", rec.optString("vehStyleName", rec.optString("vehicleType", "AION")))
                    put("color", rec.optString("vehicleColor", ""))
                    put("imgUrl", rec.optString("vehicleImg", rec.optString("modelImgUrl", "")))
                    put("isDefault", rec.optBoolean("defaultFlag", false))
                })
            }
        }
        return list
    }

    fun listVehicles(): JSONObject {
        return try {
            val s = loadSessionObj()
            val region = s.optString("region", "TH")
            val mainToken = s.optString("mainToken", "")
            if (mainToken.isBlank()) {
                return JSONObject().apply {
                    put("ok", false)
                    put("error", "ยังไม่ได้ล็อกอิน GAC Cloud")
                }
            }
            val arr = listVehiclesInternal(region, mainToken)
            s.put("vehicles", arr)
            if (arr.length() > 0 && s.optString("vin", "").isBlank()) {
                s.put("vin", arr.getJSONObject(0).optString("vin", ""))
            }
            saveSessionObj(s)
            JSONObject().apply {
                put("ok", true)
                put("vehicles", arr)
            }
        } catch (e: Exception) {
            JSONObject().apply {
                put("ok", false)
                put("error", e.message ?: "ไม่สามารถดึงรายชื่อรถได้")
            }
        }
    }

    private fun iovRead(vin: String, path: String, body: Map<String, Any?>): JSONObject {
        var s = ensureIovToken()
        var region = s.optString("region", "TH")
        var usedTok = s.optString("token", "")
        var resp = iovCall(region, path, body, token = usedTok, sensitiveVin = vin)
        if (resp.optString("code", "") == "SDK.GATE.0007") {
            s = ensureIovToken(staleToken = usedTok)
            region = s.optString("region", "TH")
            usedTok = s.optString("token", "")
            resp = iovCall(region, path, body, token = usedTok, sensitiveVin = vin)
        }
        return resp
    }

    private fun firstItem(res: JSONObject, key: String): JSONObject {
        val arr = res.optJSONArray(key) ?: return JSONObject()
        return if (arr.length() > 0) arr.optJSONObject(0) ?: JSONObject() else JSONObject()
    }

    private fun validFlag(obj: JSONObject, flagKey: String): Boolean {
        if (!obj.has(flagKey) || obj.isNull(flagKey)) return true
        val v = obj.opt(flagKey)
        if (v is Boolean) return v
        if (v is Number) return v.toInt() != 0
        return true
    }

    private fun optFiniteDouble(obj: JSONObject, key: String): Double? {
        if (!obj.has(key) || obj.isNull(key)) return null
        val v = obj.optDouble(key, Double.NaN)
        return if (v.isFinite()) v else null
    }

    private fun anyOpen(res: JSONObject, arrayKey: String, subKey: String): Boolean? {
        val arr = res.optJSONArray(arrayKey) ?: return null
        var anyFound = false
        var allZero = true
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            if (!validFlag(item, "${subKey}Flag")) continue
            val mode = if (item.has(subKey) && !item.isNull(subKey)) item.optInt(subKey, -1) else -1
            if (mode < 0) continue
            anyFound = true
            if (mode > 0) return true
            if (mode != 0) allZero = false
        }
        return if (anyFound && allZero) false else null
    }

    fun getStatus(vinArg: String?): JSONObject {
        return try {
            val s = loadSessionObj()
            val vin = (vinArg ?: "").ifBlank { s.optString("vin", "") }.trim()
            if (vin.isBlank()) {
                return JSONObject().apply {
                    put("ok", false)
                    put("error", "ไม่พบหมายเลข VIN ของรถ กรุณาล็อกอินหรือเลือกคันรถ")
                }
            }
            if (vin != s.optString("vin", "")) {
                s.put("vin", vin)
                saveSessionObj(s)
            }

            val resp = iovRead(
                vin,
                "/iov-vehicle-gateway/v1/platform/vehicle/access_gateway/get_vehicle_status",
                mapOf("vin" to vin)
            )
            if (resp.has("success") && !resp.optBoolean("success", true)) {
                val code = resp.opt("code")?.toString() ?: ""
                return JSONObject().apply {
                    put("ok", false)
                    put("error", "GAC ปฏิเสธการอ่านสถานะรถ (${extractMsg(resp)} / code $code)")
                }
            }
            val data = resp.optJSONObject("data")
                ?: throw IllegalStateException("ไม่มี data ในผลลัพธ์สถานะรถ")
            val resultsArr = data.optJSONArray("results")
            if (resultsArr == null || resultsArr.length() == 0) {
                throw IllegalStateException("รถยังไม่ได้ส่งรายงานสถานะ (results empty)")
            }
            val res = resultsArr.getJSONObject(0)

            val drv = firstItem(res, "drivingOverviewAccessors")
            val chg = firstItem(res, "chargingAccessors")
            val cgr = firstItem(res, "chargerAccessors")
            val env = firstItem(res, "environmentAccessors")
            val bat = firstItem(res, "batteryAccessors")
            val pos = firstItem(res, "positionAccessors")
            val air = firstItem(res, "airConditionAccessors")
            val fridge = firstItem(res, "refrigeratorAccessors")

            val rawSoc = optFiniteDouble(drv, "remainElectricityPercentage")
            val socPct = if (rawSoc != null && rawSoc in 0.0..1.0) Math.round(rawSoc * 1000.0) / 10.0 else null
            val rangeKm = if (validFlag(drv, "remainVoyageCourseFlag")) optFiniteDouble(drv, "remainVoyageCourse") else null
            val odometerKm = optFiniteDouble(drv, "totalVoyageCourse")?.takeIf { it > 0.0 }
            val consumptionKwh100 = (
                optFiniteDouble(drv, "averageEnergyConsumption")
                    ?: optFiniteDouble(drv, "avgPowerConsumption")
                    ?: optFiniteDouble(drv, "energyConsumption")
                )?.takeIf { it in 5.0..60.0 }

            val chgStatus = if (chg.has("chargingStatus") && !chg.isNull("chargingStatus")) chg.optInt("chargingStatus", -1) else -1
            val isCharging = when (chgStatus) {
                2 -> true
                0, 1, 4, 7, 23, 27 -> false
                else -> null
            }
            val curA = if (validFlag(chg, "chargingCurrentFlag")) {
                optFiniteDouble(chg, "chargingCurrent")?.takeIf { it >= 0.0 && it < 1638.0 }
            } else null
            val voltV = if (!chg.has("chargingVoltageFlag") || chg.optInt("chargingVoltageFlag", 1) == 1) {
                optFiniteDouble(chg, "chargingVoltage")?.takeIf { it > 0.0 }
            } else null
            val powerKw = if (curA != null && voltV != null) Math.round((voltV * curA / 1000.0) * 100.0) / 100.0 else null
            var estMin = if (validFlag(chg, "estimatedChargedDurationFlag")) {
                optFiniteDouble(chg, "estimatedChargedDuration")?.toInt()
            } else null
            if (estMin != null && (estMin >= 10080 || (estMin > 0 && estMin % 60000 == 0))) {
                estMin /= 60000
            }
            if (estMin != null && (estMin < 0 || estMin >= 10080)) estMin = null

            val cabinTemp = if (validFlag(env, "temperatureInsideCarFlag")) optFiniteDouble(env, "temperatureInsideCar") else null
            val outsideTemp = optFiniteDouble(env, "temperatureOutsideCar")
            val pm25 = optFiniteDouble(env, "pm25")?.takeIf { it >= 0.0 }
            val auxVoltage = optFiniteDouble(bat, "voltage")?.takeIf { it > 0.0 }
            val batTemp = optFiniteDouble(bat, "temperature")

            // Locks & Doors (1..4: FL, FR, RL, RR)
            val doorsArr = res.optJSONArray("doorAccessors")
            var anyUnlocked = false
            val lockedCodes = ArrayList<Int>()
            val doorOpenMap = hashMapOf("fl" to false, "fr" to false, "rl" to false, "rr" to false)
            if (doorsArr != null) {
                for (i in 0 until doorsArr.length()) {
                    val dObj = doorsArr.optJSONObject(i) ?: continue
                    val lk = dObj.optInt("lock", -1)
                    if (lk == 1) anyUnlocked = true
                    if (lk >= 0) lockedCodes.add(lk)
                    val dNum = dObj.optInt("door", -1)
                    val dKey = when (dNum) { 1 -> "fl"; 2 -> "fr"; 3 -> "rl"; 4 -> "rr"; else -> null }
                    if (dKey != null && validFlag(dObj, "openModeFlag")) {
                        val om = dObj.optInt("openMode", -1)
                        if (om > 0) doorOpenMap[dKey] = true
                    }
                }
            }
            val isLocked: Boolean? = when {
                anyUnlocked -> false
                lockedCodes.size == 4 && lockedCodes.all { it == 0 } -> true
                else -> null
            }

            // Trunk / Hood via hatchAccessors (hatch == 1 -> hood, others -> trunk)
            var trunkOpen = false
            var hoodOpen = false
            val hatchArr = res.optJSONArray("hatchAccessors")
            if (hatchArr != null) {
                for (i in 0 until hatchArr.length()) {
                    val hObj = hatchArr.optJSONObject(i) ?: continue
                    val hId = hObj.optInt("hatch", -1)
                    val om = hObj.optInt("openMode", -1)
                    if ((validFlag(hObj, "openModeFlag") || om == 0) && om > 0) {
                        if (hId == 1) hoodOpen = true else trunkOpen = true
                    }
                }
            }

            val winOpen = anyOpen(res, "windowAccessors", "openMode")
            val pluggedIn = when (cgr.optInt("plug", -1)) { 1 -> true; 0 -> false; else -> null }

            // AC
            val comp = optFiniteDouble(air, "enableAirCompressor")
            val fan = optFiniteDouble(air, "windStrength")
            val acOn: Boolean? = if (comp == 1.0 || (fan != null && fan > 0.0)) true else if (comp == 0.0 && fan == 0.0) false else null
            val acTargetTemp = optFiniteDouble(air, "temperature")

            // Fridge
            val fridgeFitted = fridge.length() > 0
            val fridgeModeCode = fridge.optInt("workingMode", -1)
            val fridgeMode = when (fridgeModeCode) {
                1 -> "refrigerate"
                2 -> "heat"
                3 -> "off"
                4 -> "freeze"
                else -> null
            }
            val fridgeTemp = optFiniteDouble(fridge, "refrigeratorTemperature")
            val keepMode = when (fridge.optInt("leavingVehicleStatus", -1)) { 1 -> "timed"; 0 -> "unlimited"; else -> null }
            val keepMin = if (keepMode == "timed") fridge.optInt("surplusTime", -1).takeIf { it >= 0 } else null

            // TPMS (1..4: FL, FR, RL, RR)
            val tpmsObj = JSONObject()
            val tyreArr = res.optJSONArray("tyreAccessors")
            val tyreSlotMap = mapOf(1 to "fl", 2 to "fr", 3 to "rl", 4 to "rr")
            if (tyreArr != null) {
                for (i in 0 until tyreArr.length()) {
                    val tObj = tyreArr.optJSONObject(i) ?: continue
                    val idx = tObj.optInt("tyre", -1)
                    val slot = tyreSlotMap[idx] ?: continue
                    val pOk = !tObj.has("pressureFlag") || tObj.optInt("pressureFlag", 1) == 1
                    val tOk = !tObj.has("temperatureFlag") || tObj.optInt("temperatureFlag", 1) == 1
                    val kpa = if (pOk) optFiniteDouble(tObj, "pressure")?.takeIf { it >= 0.0 } else null
                    val tc = if (tOk) optFiniteDouble(tObj, "temperature") else null
                    val itemOut = JSONObject()
                    if (kpa != null) {
                        itemOut.put("pressureKpa", kpa)
                        itemOut.put("psi", Math.round((kpa * 0.1450377) * 10.0) / 10.0)
                    }
                    if (tc != null) itemOut.put("tempC", Math.round(tc))
                    tpmsObj.put(slot, itemOut)
                }
            }

            val onlineVal = data.opt("online")
            val onlineBool = when (onlineVal) {
                is Boolean -> onlineVal
                is Number -> onlineVal.toInt() == 1
                else -> true
            }

            val statusOut = JSONObject().apply {
                put("vin", vin)
                put("online", onlineBool)
                put("updatedMs", data.optLong("updateTime", System.currentTimeMillis()))
                if (socPct != null) put("soc", socPct)
                if (rangeKm != null) put("rangeKm", Math.round(rangeKm))
                if (odometerKm != null) put("odometerKm", Math.round(odometerKm))
                if (consumptionKwh100 != null) put("consumptionKwh100", Math.round(consumptionKwh100 * 10.0) / 10.0)
                if (isCharging != null) put("isCharging", isCharging)
                if (pluggedIn != null) put("pluggedIn", pluggedIn)
                if (powerKw != null) put("chargePowerKw", powerKw)
                if (voltV != null) put("hvVoltage", voltV)
                if (estMin != null) put("chargeRemainMin", estMin)
                if (batTemp != null) put("batteryTempC", batTemp)
                if (auxVoltage != null) put("auxVoltage", auxVoltage)
                if (cabinTemp != null) put("cabinTempC", cabinTemp)
                if (outsideTemp != null) put("outsideTempC", outsideTemp)
                if (pm25 != null) put("pm25", Math.round(pm25))
                if (isLocked != null) put("isLocked", isLocked)
                put("doors", JSONObject().apply {
                    put("fl", doorOpenMap["fl"] ?: false)
                    put("fr", doorOpenMap["fr"] ?: false)
                    put("rl", doorOpenMap["rl"] ?: false)
                    put("rr", doorOpenMap["rr"] ?: false)
                    put("trunk", trunkOpen)
                    put("hood", hoodOpen)
                })
                if (winOpen != null) put("windowsOpen", winOpen)
                if (acOn != null) put("acOn", acOn)
                if (acTargetTemp != null) put("acTargetTempC", acTargetTemp)
                put("fridgeFitted", fridgeFitted)
                if (fridgeMode != null) put("fridgeMode", fridgeMode)
                if (fridgeTemp != null) put("fridgeTempC", fridgeTemp)
                if (keepMode != null) put("fridgeKeepMode", keepMode)
                if (keepMin != null) put("fridgeKeepMinutes", keepMin)
                put("tpms", tpmsObj)
                optFiniteDouble(pos, "latitude")?.let { put("latitude", it) }
                optFiniteDouble(pos, "longitude")?.let { put("longitude", it) }
            }

            JSONObject().apply {
                put("ok", true)
                put("status", statusOut)
            }
        } catch (e: Exception) {
            Log.e(TAG, "getStatus failed", e)
            JSONObject().apply {
                put("ok", false)
                put("error", e.message ?: "ไม่สามารถดึงสถานะรถจาก GAC ได้")
            }
        }
    }

    // ==================== Remote Commands ====================

    private fun jsonObjectToMap(obj: JSONObject?): Map<String, Any?> {
        if (obj == null) return emptyMap()
        val out = LinkedHashMap<String, Any?>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val v = obj.opt(k)
            out[k] = if (v == JSONObject.NULL) null else v
        }
        return out
    }

    private data class FridgeSpec(
        val modeCode: Int,
        val defaultTemp: Double,
        val minTemp: Double,
        val maxTemp: Double
    )

    fun sendCommand(vinArg: String?, commandName: String, paramsObj: JSONObject?): JSONObject {
        return try {
            val s = ensureIovToken()
            val region = s.optString("region", "TH")
            val tok = s.optString("token", "")
            val vin = (vinArg ?: "").ifBlank { s.optString("vin", "") }.trim()
            if (vin.isBlank()) throw IllegalArgumentException("ไม่พบ VIN สำหรับสั่งงานรถ")

            val pfx = "/iov-vehicle-gateway/v1/platform/vehicle/access_gateway"
            val params = jsonObjectToMap(paramsObj)

            val (path, body) = when (commandName.lowercase(Locale.US)) {
                "lock" -> "$pfx/door/lock" to mapOf("vin" to vin)
                "unlock" -> "$pfx/door/unlock" to mapOf("vin" to vin)
                "tailgate-open" -> "$pfx/hatchback/open" to mapOf("vin" to vin)
                "tailgate-close" -> "$pfx/hatchback/close" to mapOf("vin" to vin)
                "window-open" -> "$pfx/window/open" to mapOf("vin" to vin)
                "window-close" -> "$pfx/window/close" to mapOf("vin" to vin)
                "sunroof-open" -> "$pfx/sunroof/open" to mapOf("vin" to vin)
                "sunroof-close" -> "$pfx/sunroof/close" to mapOf("vin" to vin)
                "flash-on" -> "$pfx/flash/on" to mapOf("vin" to vin)
                "flash-off" -> "$pfx/flash/off" to mapOf("vin" to vin)
                "horn-on" -> "$pfx/horn/on" to mapOf("vin" to vin)
                "horn-off" -> "$pfx/horn/off" to mapOf("vin" to vin)
                "charger-unlock" -> "$pfx/charger/unlock" to mapOf("vin" to vin)
                "aircon-on" -> {
                    val temp = ((params["temperature"] as? Number)?.toDouble() ?: 23.0).coerceIn(18.0, 32.0)
                    val dur = ((params["minutes"] as? Number)?.toInt() ?: 30).coerceIn(5, 60)
                    "$pfx/air_condition/open" to linkedMapOf(
                        "identifier" to linkedMapOf("vin" to vin, "grade" to 2, "duration" to dur),
                        "operations" to listOf(
                            linkedMapOf("enableAutoMode" to 1, "temperature" to temp, "temperatureUnit" to 0)
                        )
                    )
                }
                "aircon-off" -> "$pfx/air_condition/close" to linkedMapOf(
                    "vin" to vin,
                    "operations" to listOf(mapOf("enableAutoMode" to 0))
                )
                "aircon-temperature" -> {
                    val temp = ((params["temperature"] as? Number)?.toDouble() ?: 23.0).coerceIn(18.0, 32.0)
                    "$pfx/air_condition/open" to linkedMapOf(
                        "identifier" to linkedMapOf("vin" to vin, "grade" to 2),
                        "operations" to listOf(
                            linkedMapOf("temperature" to temp, "temperatureUnit" to 0)
                        )
                    )
                }
                "fridge-on" -> {
                    val modeStr = (params["mode"] as? String ?: "refrigerate").lowercase(Locale.US)
                    val spec = when (modeStr) {
                        "heat" -> FridgeSpec(2, 42.0, 35.0, 50.0)
                        "freeze" -> FridgeSpec(4, -12.0, -15.0, -1.0)
                        else -> FridgeSpec(1, 3.0, 0.0, 20.0)
                    }
                    val reqTemp = ((params["temperature"] as? Number)?.toDouble() ?: spec.defaultTemp)
                        .coerceIn(spec.minTemp, spec.maxTemp)
                    val rounded = Math.round(reqTemp).toDouble()
                    "$pfx/refrigerator/open" to linkedMapOf(
                        "identifier" to mapOf("vin" to vin),
                        "operations" to listOf(
                            linkedMapOf(
                                "refrigeratorOperationType" to "on",
                                "workingMode" to spec.modeCode,
                                "refrigeratorTemperature" to rounded
                            )
                        )
                    )
                }
                "fridge-off" -> "$pfx/refrigerator/close" to mapOf("vin" to vin)
                "charge-now" -> "$pfx/charging/reservation" to linkedMapOf(
                    "identifier" to mapOf("vin" to vin),
                    "operations" to listOf(mapOf("chargingMode" to 0))
                )
                else -> throw IllegalArgumentException("ไม่รองรับคำสั่ง $commandName")
            }

            val resp = iovCall(region, path, body, token = tok, sensitiveVin = vin)
            val codeStr = resp.opt("code")?.toString() ?: ""
            if (codeStr == "SDK.GATE.0007") {
                synchronized(refreshLock) {
                    val cur = loadSessionObj()
                    if (cur.optString("token", "") == tok) {
                        cur.put("expireTime", 0L)
                        saveSessionObj(cur)
                    }
                }
                throw IllegalStateException("Token หมดอายุ กรุณากดซิงค์ใหม่อีกครั้ง")
            }

            val explicitlyFalse = resp.has("success") && !resp.optBoolean("success", true)
            val accepted = resp.optBoolean("success", false) ||
                codeStr == "13001" ||
                (codeStr in SUCCESS_CODES && !explicitlyFalse)

            if (!accepted) {
                val hint = if (codeStr == "13005") {
                    " (เงื่อนไขรถไม่ครบ เช่น รถยังไม่ดับเครื่อง/ยังไม่ล็อกประตู หรือแบตเตอรี่ต่ำ)"
                } else ""
                return JSONObject().apply {
                    put("ok", false)
                    put("error", "รถปฏิเสธคำสั่ง (${extractMsg(resp)} / code $codeStr)$hint")
                }
            }

            JSONObject().apply {
                put("ok", true)
                put("command", commandName)
                put("code", codeStr)
                put("message", "ส่งคำสั่ง $commandName ไปยังรถเรียบร้อยแล้ว")
            }
        } catch (e: Exception) {
            Log.e(TAG, "sendCommand($commandName) failed", e)
            JSONObject().apply {
                put("ok", false)
                put("error", e.message ?: "สั่งงานรถไม่สำเร็จ")
            }
        }
    }
}
