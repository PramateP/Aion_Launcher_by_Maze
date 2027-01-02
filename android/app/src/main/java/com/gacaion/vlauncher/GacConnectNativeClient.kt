package com.gacaion.vlauncher

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.ConnectException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException
import java.security.KeyFactory
import java.security.KeyStore
import java.security.SecureRandom
import java.security.interfaces.RSAPrivateCrtKey
import java.security.interfaces.RSAPrivateKey
import java.security.interfaces.RSAPublicKey
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.RSAPublicKeySpec
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.Mac
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec
import javax.net.ssl.SSLException

/**
 * Standalone Native Kotlin implementation of the GAC / AION International connected-car
 * protocol with 1:1 parity to `wattferry/gac-connect` v0.5.0 & `wattferry/ha-gac-connect`.
 *
 * Works completely standalone without requiring the official AION mobile app on the device.
 */
class GacConnectNativeClient(private val context: Context) {

    data class RegionConfig(
        val code: String,
        val mainHost: String,
        val iovHost: String,
        val tel: String,
        val tz: String,
        val profile: String = "intl",
        val labelTh: String = code
    )

    data class Keypair(
        val privateKey: RSAPrivateKey,
        val publicKey: RSAPublicKey
    )

    data class Material(
        val iov: Keypair,
        val main: Keypair,
        val iovResponse: Keypair,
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

    // Typed exceptions mirroring wattferry/gac-connect/errors.py
    open class GacException(message: String, cause: Throwable? = null) : Exception(message, cause)
    class GacNetworkOrResponseException(message: String, cause: Throwable? = null) : GacException(message, cause)
    class GacRateLimitedException(val retryAfterSec: Long, message: String) : GacException(message)
    class GacCaptchaException(message: String) : GacException(message)
    class GacLoginException(message: String, val code: String? = null) : GacException(message)
    class GacAuthExpiredException(message: String) : GacException(message)
    class GacAccountSessionEndedException(message: String, val code: String? = null) : GacException(message)

    companion object {
        private const val TAG = "AionGacNative"
        private const val PREFS_SESSION = "aion_v_gac_session_v2"
        private const val KEY_SESSION_JSON = "session_json"
        private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        private const val KEYSTORE_ALIAS = "aion_v_gac_session_aes_v1"
        private const val ENC_PREFIX = "enc_v1:"
        private const val GCM_TAG_BITS = 128
        private const val MATERIAL_INTL_ASSET = "gac_material.pem"
        private const val MATERIAL_UK_ASSET = "gac_material_uk.pem"

        private const val DEFAULT_APP_VERSION = "2.0.36"
        private const val KEY_CLIENT_APP_VERSION = "client_app_version"
        private const val MAIN_APP_ID = "app-android"
        private const val IOV_VERSION = "v1"
        private const val USER_AGENT = "Dart/3.7 (dart:io)"
        private const val SSO_SERVICE_ID = "AIA-TSP"
        private const val ENV_SEP = "@DS@"
        private const val ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789"

        private const val MIN_REQUEST_GAP_MS = 1000L
        private const val RATE_LIMIT_COOLDOWN_SEC = 60L
        private const val MAX_RATE_LIMIT_COOLDOWN_SEC = 86_400L
        private const val MAX_CHARGE_MINUTES = 7 * 24 * 60
        private const val CURRENT_UNKNOWN_THRESHOLD = 1638.0

        private val REQUEST_BUDGETS = listOf(
            60_000L to 20,
            3_600_000L to 240,
            86_400_000L to 3000
        )
        private val COMMAND_BUDGETS = listOf(
            60_000L to 6,
            3_600_000L to 60
        )

        private val MAIN_FIELDS = listOf("fnc-app-id", "fnc-requestId", "fnc-timestamp")
        private val IOV_FIELDS = listOf("fnc-app-id", "fnc-request-id", "fnc-timestamp", "fnc-version")
        private val SUCCESS_CODES = setOf("0", "0000", "1000", "2000", "13000")
        private val ACCOUNT_TOKEN_EXPIRED = setOf("4402", "4421")
        private const val ACCOUNT_SIGNED_IN_ELSEWHERE = "4423"
        private const val ERR_TOKEN_INVALID = "SDK.GATE.0007"
        private const val ERR_REFRESH_SPENT = "ACCOUNT.0015"
        private val CAPTCHA_ERROR_CODES = setOf("6110", "6111")

        // Confirmed model codes from wattferry/ha-gac-connect/model_names.py
        private val CONFIRMED_MODEL_CODES = mapOf(
            "1" to "AION V"
        )

        private const val SEA_IOV = "sea-public-iov-sdk-access.gac-international.com"
        private const val EU_IOV = "eu-iov-sdk-access.gac-international.com"
        private const val ME_IOV = "me-iov-sdk-access.gac-international.com"
        private const val SA_IOV = "sa-iov-sdk-access.gac-international.com"
        private const val RU_IOV = "ru-iov-sdk-access.gac-international.com"

        // All wattferry LISTED_REGIONS + SEA neighbors + GB (UK profile), TH first
        val REGIONS_LIST: List<RegionConfig> = listOf(
            RegionConfig("TH", "sg-app-api.gac-international.com", SEA_IOV, "+66", "Asia/Bangkok", "intl", "ไทย (TH)"),
            RegionConfig("SG", "sg-app-api.gac-international.com", SEA_IOV, "+65", "Asia/Singapore", "intl", "สิงคโปร์ (SG)"),
            RegionConfig("MY", "sg-app-api.gac-international.com", SEA_IOV, "+60", "Asia/Kuala_Lumpur", "intl", "มาเลเซีย (MY)"),
            RegionConfig("ID", "sg-app-api.gac-international.com", SEA_IOV, "+62", "Asia/Jakarta", "intl", "อินโดนีเซีย (ID)"),
            RegionConfig("PH", "sg-app-api.gac-international.com", SEA_IOV, "+63", "Asia/Manila", "intl", "ฟิลิปปินส์ (PH)"),
            RegionConfig("VN", "sg-app-api.gac-international.com", SEA_IOV, "+84", "Asia/Ho_Chi_Minh", "intl", "เวียดนาม (VN)"),
            RegionConfig("KH", "sg-app-api.gac-international.com", SEA_IOV, "+855", "Asia/Phnom_Penh", "intl", "กัมพูชา (KH)"),
            RegionConfig("HK", "sg-app-api.gac-international.com", SEA_IOV, "+852", "Asia/Hong_Kong", "intl", "ฮ่องกง (HK)"),
            RegionConfig("MO", "sg-app-api.gac-international.com", SEA_IOV, "+853", "Asia/Macau", "intl", "มาเก๊า (MO)"),
            RegionConfig("AU", "nl-app-api.gac-international.com", EU_IOV, "+61", "Australia/Brisbane", "intl", "ออสเตรเลีย (AU)"),
            RegionConfig("NZ", "nl-app-api.gac-international.com", EU_IOV, "+64", "Pacific/Auckland", "intl", "นิวซีแลนด์ (NZ)"),
            RegionConfig("GB", "app-api.aionauto.co.uk", EU_IOV, "+44", "Europe/London", "uk", "สหราชอาณาจักร (GB)"),
            RegionConfig("AE", "sa-app-api.gac-international.com", ME_IOV, "+971", "Asia/Dubai", "intl", "UAE (AE)"),
            RegionConfig("SA", "sa-app-api.gac-international.com", ME_IOV, "+966", "Asia/Riyadh", "intl", "ซาอุดีอาระเบีย (SA)"),
            RegionConfig("KW", "sa-app-api.gac-international.com", ME_IOV, "+965", "Asia/Kuwait", "intl", "คูเวต (KW)"),
            RegionConfig("IL", "nl-app-api.gac-international.com", EU_IOV, "+972", "Asia/Jerusalem", "intl", "อิสราเอล (IL)"),
            RegionConfig("ES", "nl-app-api.gac-international.com", EU_IOV, "+34", "Europe/Madrid", "intl", "สเปน (ES)"),
            RegionConfig("PT", "nl-app-api.gac-international.com", EU_IOV, "+351", "Europe/Lisbon", "intl", "โปรตุเกส (PT)"),
            RegionConfig("GR", "nl-app-api.gac-international.com", EU_IOV, "+30", "Europe/Athens", "intl", "กรีซ (GR)"),
            RegionConfig("FI", "nl-app-api.gac-international.com", EU_IOV, "+358", "Europe/Helsinki", "intl", "ฟินแลนด์ (FI)"),
            RegionConfig("PL", "nl-app-api.gac-international.com", EU_IOV, "+48", "Europe/Warsaw", "intl", "โปแลนด์ (PL)"),
            RegionConfig("BR", "br-app-api.gac-international.com", SA_IOV, "+55", "America/Sao_Paulo", "intl", "บราซิล (BR)"),
            RegionConfig("MX", "br-app-api.gac-international.com", SA_IOV, "+52", "America/Mexico_City", "intl", "เม็กซิโก (MX)"),
            RegionConfig("RU", "ru-app-api.gac-international.com", RU_IOV, "+7", "Europe/Moscow", "intl", "รัสเซีย (RU)")
        )

        private val REGIONS: Map<String, RegionConfig> = REGIONS_LIST.associateBy { it.code }

        // Command result reasons from wattferry/gac-connect/errors.py
        private val RESULT_REASONS: Map<String, String> = mapOf(
            "11018" to "รหัส PIN ควบคุมระยะไกลไม่ถูกต้อง",
            "13002" to "รถรุ่นนี้ไม่รองรับคำสั่งนี้",
            "13003" to "ไม่สามารถสั่งงานได้ในสถานะปัจจุบันของรถ",
            "13004" to "มีคำสั่งก่อนหน้ากำลังทำงานอยู่",
            "13005" to "เงื่อนไขของรถยังไม่ครบสำหรับคำสั่งนี้",
            "13006" to "เงื่อนไขของรถยังไม่ครบสำหรับคำสั่งนี้",
            "13008" to "รถอยู่ในสถานะออฟไลน์",
            "13101" to "รูปแบบคำสั่งไม่ถูกต้อง",
            "13404" to "ตั้งค่าตารางออกเดินทางไม่สำเร็จ",
            "13414" to "มีตารางเวลาที่เหมือนกันอยู่แล้ว",
            "13426" to "ตารางเวลาเต็มแล้ว (สูงสุด 7 รายการ)",
            "13902" to "รถไม่ตอบสนองภายในเวลาที่กำหนด",
            "13903" to "รถยังไม่ได้เปิดสวิตช์",
            "13904" to "ไม่สามารถติดต่อรถได้",
            "13905" to "แรงดันไฟแบตเตอรี่รถผิดปกติ",
            "13906" to "รูปแบบคำสั่งไม่ถูกต้อง",
            "13907" to "มีข้อมูลนี้อยู่แล้ว",
            "15001" to "มีคำสั่งอื่นกำลังทำงานอยู่",
            "15024" to "รถไม่ได้จอดนิ่ง",
            "15030" to "มีประตูหรือฝาท้ายเปิดอยู่",
            "15033" to "ไฟฉุกเฉินเปิดอยู่",
            "15034" to "มีกระจกเปิดอยู่",
            "15042" to "รถไม่ได้อยู่ในเกียร์ P",
            "15043" to "ประตูตู้เย็นเปิดอยู่"
        )

        private val CONDITIONS_13005_TH: Map<String, String> = mapOf(
            "door/lock" to "รถต้องจอดนิ่ง, ปิดประตูทุกบาน, ปิดฝากระโปรงหน้าและฝาท้าย",
            "door/unlock" to "รถต้องจอดนิ่ง",
            "window/open" to "รถต้องจอดนิ่งและดับเครื่อง",
            "window/close" to "รถต้องจอดนิ่งและดับเครื่อง",
            "ventilate_mode/open" to "รถต้องจอดนิ่งและดับเครื่อง",
            "ventilate_mode/close" to "รถต้องจอดนิ่งและดับเครื่อง",
            "hatchback/open" to "รถต้องจอดนิ่ง",
            "hatchback/close" to "รถต้องจอดนิ่ง",
            "horn/on" to "รถต้องจอดนิ่ง",
            "horn/off" to "รถต้องจอดนิ่ง",
            "flash/on" to "รถต้องจอดนิ่งและปิดไฟฉุกเฉิน",
            "flash/off" to "รถต้องจอดนิ่งและปิดไฟฉุกเฉิน",
            "charger/unlock" to "รถต้องจอดนิ่ง",
            "air_condition/open" to "รถต้องจอดนิ่งและดับเครื่อง, ล็อกรถแล้ว และมีระยะทางวิ่งเพียงพอ",
            "air_condition/close" to "รถต้องจอดนิ่ง",
            "battery/pretreatment" to "รถต้องจอดนิ่งและดับเครื่อง และล็อกรถแล้ว",
            "engine/stop" to "รถต้องจอดนิ่งและไม่ได้เปิดเครื่องจากภายในรถ",
            "power/off" to "รถต้องจอดนิ่งและไม่ได้เปิดเครื่องจากภายในรถ"
        )

        private fun safeResultCode(value: Any?): String? {
            if (value == null || value === JSONObject.NULL) return null
            val s = value.toString().trim()
            return if (s.matches(Regex("""^(?:[0-9]{1,8}|[A-Z]{1,12}(?:\.[A-Z]{1,12})?\.[0-9]{1,8})$"""))) s else null
        }

        private fun resolveModelName(raw: String?): String {
            val trimmed = raw?.trim().orEmpty()
            if (trimmed.isEmpty()) return "AION"
            if (trimmed.all { it.isDigit() }) {
                return CONFIRMED_MODEL_CODES[trimmed] ?: "AION ($trimmed)"
            }
            return trimmed
        }
    }

    private val rng = SecureRandom()
    private val requestLock = Any()
    private val refreshLock = Any()
    private val sessionStoreLock = Any()
    private val materialLock = Any()

    private val materialCache = HashMap<String, Material>()
    private val requestTimestamps = ArrayDeque<Long>()
    private val commandTimestamps = ArrayDeque<Long>()

    @Volatile private var pendingCaptcha: PendingCaptcha? = null
    @Volatile private var verifyCodeTicket: String? = null
    @Volatile private var lastRequestAtMs: Long = 0L
    @Volatile private var rateLimitUntilMs: Long = 0L
    @Volatile private var keystoreHealthy: Boolean? = null
    @Volatile private var memorySessionJson: String? = null

    private val sessionPrefs by lazy {
        context.getSharedPreferences(PREFS_SESSION, Context.MODE_PRIVATE)
    }

    fun getSupportedRegions(): List<RegionConfig> = REGIONS_LIST

    fun getRateLimitRemainingSec(): Long =
        ((rateLimitUntilMs - System.currentTimeMillis()) / 1000L).coerceAtLeast(0L)

    fun getRegionInfo(code: String?): RegionConfig {
        val norm = (code ?: "TH").trim().uppercase(Locale.US)
        return REGIONS[norm] ?: REGIONS.getValue("TH")
    }

    private fun loadMaterial(profile: String = "intl"): Material {
        val normProfile = if (profile == "uk") "uk" else "intl"
        materialCache[normProfile]?.let { return it }
        synchronized(materialLock) {
            materialCache[normProfile]?.let { return it }
            val intl = materialCache["intl"] ?: parseMaterialAsset(MATERIAL_INTL_ASSET, null).also {
                materialCache["intl"] = it
            }
            if (normProfile == "intl") return intl
            val uk = parseMaterialAsset(MATERIAL_UK_ASSET, intl)
            materialCache["uk"] = uk
            return uk
        }
    }

    private fun parseMaterialAsset(assetName: String, fallback: Material?): Material {
        val text = context.assets.open(assetName).bufferedReader(Charsets.UTF_8).use { it.readText() }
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

        val mainPem = blocks["main"] ?: throw IllegalStateException("Missing @main key in $assetName")
        val mainKeypair = parseRsaPrivateAndPublic(mainPem)

        val iovKeypair = blocks["iov"]?.let { parseRsaPrivateAndPublic(it) }
            ?: fallback?.iov
            ?: throw IllegalStateException("Missing @iov key in $assetName")

        val iovResponseKeypair = blocks["iov_response"]?.let { parseRsaPrivateAndPublic(it) } ?: iovKeypair

        val iovHmac = meta["iov_hmac"]?.toByteArray(Charsets.UTF_8)
            ?: fallback?.iovHmac
            ?: throw IllegalStateException("Missing iov_hmac in $assetName")

        val mainHmac = (meta["main_hmac"] ?: throw IllegalStateException("Missing main_hmac in $assetName"))
            .toByteArray(Charsets.UTF_8)

        val captchaKey = meta["captcha_key"]?.toByteArray(Charsets.UTF_8)
            ?: fallback?.captchaKey
            ?: ByteArray(0)

        return Material(iovKeypair, mainKeypair, iovResponseKeypair, iovHmac, mainHmac, captchaKey)
    }

    private fun parseRsaPrivateAndPublic(pem: String): Keypair {
        val base64Body = pem
            .replace(Regex("""-----[A-Z ]+-----"""), "")
            .replace(Regex("""\s+"""), "")
        val der = Base64.decode(base64Body, Base64.DEFAULT)
        val kf = KeyFactory.getInstance("RSA")
        val priv = kf.generatePrivate(PKCS8EncodedKeySpec(der)) as RSAPrivateKey
        val crt = priv as? RSAPrivateCrtKey
            ?: throw IllegalStateException("RSA private key is not PKCS#8 CRT format")
        val pub = kf.generatePublic(RSAPublicKeySpec(crt.modulus, crt.publicExponent)) as RSAPublicKey
        return Keypair(priv, pub)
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
     * Exact equivalent of Python `json.dumps(obj, ensure_ascii=False, separators=(",", ":"))`
     * without escaping '/' into '\/'.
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
     * Exact parity with wattferry/gac-connect/auth.py:
     * Splits `secretKey` on `@DS@` WITHOUT trimming whitespace before splitting.
     * Falls back to wrapped captchaKey / raw AES-ECB only when `@DS@` is absent.
     */
    private fun encryptCaptchaValue(secretKey: String, plaintext: String, profile: String): String {
        val plainBytes = plaintext.toByteArray(Charsets.UTF_8)

        // Primary path (exact auth.py behavior): raw key@DS@iv without trimming
        val rawSepIdx = secretKey.indexOf(ENV_SEP)
        if (rawSepIdx > 0) {
            val cKey = secretKey.substring(0, rawSepIdx).toByteArray(Charsets.UTF_8)
            val cIv = secretKey.substring(rawSepIdx + ENV_SEP.length).toByteArray(Charsets.UTF_8)
            return Base64.encodeToString(aesCbcEncrypt(cKey, cIv, plainBytes), Base64.NO_WRAP)
        }

        val matCaptchaKey = try { loadMaterial(profile).captchaKey } catch (_: Exception) { ByteArray(0) }
        if (secretKey.isNotEmpty() && matCaptchaKey.size in setOf(16, 24, 32)) {
            try {
                val decoded = Base64.decode(secretKey, Base64.DEFAULT)
                val unwrapped = String(aesEcbDecrypt(matCaptchaKey, decoded), Charsets.UTF_8)
                val uIdx = unwrapped.indexOf(ENV_SEP)
                if (uIdx > 0) {
                    val cKey = unwrapped.substring(0, uIdx).toByteArray(Charsets.UTF_8)
                    val cIv = unwrapped.substring(uIdx + ENV_SEP.length).toByteArray(Charsets.UTF_8)
                    return Base64.encodeToString(aesCbcEncrypt(cKey, cIv, plainBytes), Base64.NO_WRAP)
                }
                val unwrappedBytes = unwrapped.trim().toByteArray(Charsets.UTF_8)
                if (unwrappedBytes.size in setOf(16, 24, 32)) {
                    return Base64.encodeToString(aesEcbEncrypt(unwrappedBytes, plainBytes), Base64.NO_WRAP)
                }
            } catch (_: Exception) {}
        }

        val rawKeyBytes = secretKey.toByteArray(Charsets.UTF_8)
        if (rawKeyBytes.size in setOf(16, 24, 32)) {
            return Base64.encodeToString(aesEcbEncrypt(rawKeyBytes, plainBytes), Base64.NO_WRAP)
        }
        if (secretKey.isEmpty() && matCaptchaKey.size in setOf(16, 24, 32)) {
            return Base64.encodeToString(aesEcbEncrypt(matCaptchaKey, plainBytes), Base64.NO_WRAP)
        }
        throw GacCaptchaException("Captcha secretKey รูปแบบไม่รองรับ (length=${rawKeyBytes.size})")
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

    // ==================== Rate Limiter & HTTP Transport ====================

    private fun requestId(): String = String.format(Locale.US, "%08d", rng.nextInt(100_000_000))
    private fun nowMsStr(): String = System.currentTimeMillis().toString()

    private fun pruneDeque(dq: ArrayDeque<Long>, now: Long, maxWindowMs: Long) {
        val cutoff = now - maxWindowMs
        while (dq.isNotEmpty() && dq.first() < cutoff) {
            dq.removeFirst()
        }
    }

    private fun checkBudgetsLocked(now: Long, isCommand: Boolean) {
        if (now < rateLimitUntilMs) {
            val waitSec = ((rateLimitUntilMs - now) / 1000L).coerceAtLeast(1L)
            throw GacRateLimitedException(waitSec, "GAC API จำกัดความถี่ชั่วคราว กรุณารอ $waitSec วินาที")
        }
        pruneDeque(requestTimestamps, now, 86_400_000L)
        for ((windowMs, limit) in REQUEST_BUDGETS) {
            val cutoff = now - windowMs
            val count = requestTimestamps.count { it >= cutoff }
            if (count >= limit) {
                val oldest = requestTimestamps.firstOrNull { it >= cutoff } ?: now
                val waitSec = (((oldest + windowMs) - now) / 1000L).coerceAtLeast(1L)
                throw GacRateLimitedException(waitSec, "คำขอเกินโควต้าความปลอดภัย ($limit/${windowMs / 1000}s) กรุณารอ $waitSec วินาที")
            }
        }
        if (isCommand) {
            pruneDeque(commandTimestamps, now, 3_600_000L)
            for ((windowMs, limit) in COMMAND_BUDGETS) {
                val cutoff = now - windowMs
                val count = commandTimestamps.count { it >= cutoff }
                if (count >= limit) {
                    val oldest = commandTimestamps.firstOrNull { it >= cutoff } ?: now
                    val waitSec = (((oldest + windowMs) - now) / 1000L).coerceAtLeast(1L)
                    throw GacRateLimitedException(waitSec, "ส่งคำสั่งรถถี่เกินไป ($limit/${windowMs / 1000}s) กรุณารอ $waitSec วินาที")
                }
            }
        }
    }

    private fun parseRetryAfterSec(header: String?): Long {
        if (header.isNullOrBlank()) return RATE_LIMIT_COOLDOWN_SEC
        val trimmed = header.trim()
        trimmed.toLongOrNull()?.let {
            return it.coerceIn(RATE_LIMIT_COOLDOWN_SEC, MAX_RATE_LIMIT_COOLDOWN_SEC)
        }
        return try {
            val fmt = SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss zzz", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("GMT")
            }
            val parsed = fmt.parse(trimmed) ?: return RATE_LIMIT_COOLDOWN_SEC
            val diffSec = (parsed.time - System.currentTimeMillis()) / 1000L
            diffSec.coerceIn(RATE_LIMIT_COOLDOWN_SEC, MAX_RATE_LIMIT_COOLDOWN_SEC)
        } catch (_: Exception) {
            RATE_LIMIT_COOLDOWN_SEC
        }
    }

    private fun postGateway(
        host: String,
        path: String,
        wrapperJson: String,
        headers: Map<String, String>,
        decryptKey: RSAPrivateKey,
        isCommand: Boolean = false
    ): JSONObject {
        synchronized(requestLock) {
            var now = System.currentTimeMillis()
            checkBudgetsLocked(now, isCommand)
            val sinceLast = now - lastRequestAtMs
            if (sinceLast in 0 until MIN_REQUEST_GAP_MS) {
                try {
                    Thread.sleep(MIN_REQUEST_GAP_MS - sinceLast)
                } catch (_: InterruptedException) {}
                now = System.currentTimeMillis()
                checkBudgetsLocked(now, isCommand)
            }
            lastRequestAtMs = now
            requestTimestamps.addLast(now)
            if (isCommand) commandTimestamps.addLast(now)
        }

        var conn: HttpURLConnection? = null
        try {
            val url = URL("https://$host$path")
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                instanceFollowRedirects = false
                connectTimeout = 20_000
                readTimeout = 20_000
                doOutput = true
            }
            ModernTlsHelper.configure(conn, context)
            for ((k, v) in headers) {
                conn.setRequestProperty(k, v)
            }
            conn.outputStream.use { os ->
                os.write(wrapperJson.toByteArray(Charsets.UTF_8))
            }

            val status = conn.responseCode
            if (status == 429) {
                val waitSec = parseRetryAfterSec(conn.getHeaderField("Retry-After"))
                rateLimitUntilMs = System.currentTimeMillis() + (waitSec * 1000L)
                throw GacRateLimitedException(waitSec, "ส่งคำขอถี่เกินไป กรุณารอ $waitSec วินาทีแล้วลองใหม่")
            }
            if (status in 300..399) {
                Log.w(TAG, "Unexpected redirect HTTP $status from $host$path")
                throw GacNetworkOrResponseException("การตอบกลับจากเซิร์ฟเวอร์ผิดปกติ (HTTP $status)")
            }

            val stream = if (status in 200..299) conn.inputStream else (conn.errorStream ?: conn.inputStream)
            val rawText = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""

            if (status >= 400) {
                var detail = if (status in 500..599) {
                    "เซิร์ฟเวอร์ GAC ขัดข้องชั่วคราว (HTTP $status)"
                } else {
                    "คำขอไม่สำเร็จ (HTTP $status)"
                }
                var logCode = ""
                try {
                    var errObj = JSONObject(rawText)
                    if (errObj.has("encryptData")) {
                        errObj = decryptEnvelope(errObj, decryptKey) ?: errObj
                    }
                    val code = safeResultCode(errObj.opt("code")) ?: ""
                    logCode = code
                    if (code.isNotBlank()) detail = "$detail (รหัส $code)"
                } catch (_: Exception) {}
                Log.w(TAG, "HTTP $status from $host$path code=$logCode")
                throw GacNetworkOrResponseException(detail)
            }

            val outer = try {
                JSONObject(rawText)
            } catch (e: Exception) {
                Log.w(TAG, "Non-JSON response from $host$path", e)
                throw GacNetworkOrResponseException("ข้อมูลตอบกลับจากเซิร์ฟเวอร์ไม่สมบูรณ์ กรุณาลองใหม่อีกครั้ง", e)
            }
            if (outer.has("encryptData") || outer.has("encryptKey")) {
                return decryptEnvelope(outer, decryptKey)
                    ?: run {
                        Log.w(TAG, "Decrypt envelope failed from $host$path")
                        throw GacNetworkOrResponseException("ข้อมูลตอบกลับจากเซิร์ฟเวอร์ไม่สมบูรณ์ กรุณาลองใหม่อีกครั้ง")
                    }
            }
            return outer
        } catch (e: GacException) {
            throw e
        } catch (e: UnknownHostException) {
            Log.w(TAG, "DNS resolution failed for $host", e)
            throw GacNetworkOrResponseException("ไม่พบสัญญาณอินเทอร์เน็ต กรุณาตรวจสอบ Wi-Fi หรือซิมการ์ด", e)
        } catch (e: SocketTimeoutException) {
            Log.w(TAG, "Socket timeout for $host$path", e)
            throw GacNetworkOrResponseException("เซิร์ฟเวอร์ตอบสนองช้าเกินกำหนด กรุณาลองใหม่อีกครั้ง", e)
        } catch (e: ConnectException) {
            Log.w(TAG, "Connect failed for $host$path", e)
            throw GacNetworkOrResponseException("ไม่สามารถเชื่อมต่อเซิร์ฟเวอร์ได้ กรุณาตรวจสอบอินเทอร์เน็ต", e)
        } catch (e: SSLException) {
            val userMsg = if (System.currentTimeMillis() < 1767225600000L) {
                "การเชื่อมต่อปลอดภัยขัดข้อง กรุณาตั้งวันที่และเวลาของเครื่องให้ตรงปัจจุบัน"
            } else {
                "การเชื่อมต่อปลอดภัยขัดข้อง กรุณาตรวจสอบสัญญาณอินเทอร์เน็ตแล้วลองใหม่"
            }
            Log.w(TAG, "TLS handshake failed with $host: ${e.message}", e)
            throw GacNetworkOrResponseException(userMsg, e)
        } catch (e: IOException) {
            Log.w(TAG, "IO failure for $host$path: ${e.message}", e)
            throw GacNetworkOrResponseException("ไม่สามารถเชื่อมต่อเซิร์ฟเวอร์ได้ กรุณาตรวจสอบอินเทอร์เน็ต", e)
        } catch (e: Exception) {
            Log.w(TAG, "Unexpected error for $host$path", e)
            throw GacNetworkOrResponseException("เกิดข้อผิดพลาดในการเชื่อมต่อ กรุณาลองใหม่อีกครั้ง", e)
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
        val cfg = getRegionInfo(regionCode)
        val mat = loadMaterial(cfg.profile)
        val sealed = encryptEnvelope(body, mat.main.publicKey, 32)
        val headers = linkedMapOf(
            "user-agent" to USER_AGENT,
            "fnc-app-type" to "android",
            "locale" to "en",
            "fnc-fnc-os-version-type" to getClientAppVersion(),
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
        return postGateway(cfg.mainHost, "/gateway/v1$path", sealed.wrapperJson, headers, mat.main.privateKey)
    }

    private fun iovCall(
        regionCode: String,
        path: String,
        body: Map<String, Any?>,
        token: String? = null,
        sensitiveVin: String? = null,
        isCommand: Boolean = false
    ): JSONObject {
        val cfg = getRegionInfo(regionCode)
        val mat = loadMaterial(cfg.profile)
        val iovAppId = if (cfg.profile == "uk") "3" else "2"
        val keySize = if (cfg.profile == "uk") 24 else 32
        val sealed = encryptEnvelope(body, mat.iovResponse.publicKey, keySize)
        val headers = linkedMapOf(
            "user-agent" to USER_AGENT,
            "fnc-app-type" to "android",
            "locale" to "en",
            "fnc-fnc-os-version-type" to getClientAppVersion(),
            "fnc-request-id" to requestId(),
            "content-type" to "application/json; charset=utf-8",
            "fnc-version" to IOV_VERSION,
            "fnc-app-id" to iovAppId,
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
        return postGateway(
            cfg.iovHost,
            "/gateway$path",
            sealed.wrapperJson,
            headers,
            mat.iovResponse.privateKey,
            isCommand = isCommand
        )
    }

    // ==================== Session Persistence, Compare-and-Swap & Token Validation ====================

    private fun credentialPair(s: JSONObject): Pair<String, String> =
        s.optString("token", "") to s.optString("refreshToken", "")

    private fun isCompleteIovTokens(d: JSONObject?): Boolean {
        if (d == null) return false
        val tok = d.optString("token", "").trim()
        val ref = d.optString("refreshToken", "").trim()
        val exp = d.optLong("expireTime", 0L)
        val rexp = d.optLong("rexpireTime", 0L)
        return tok.isNotEmpty() && ref.isNotEmpty() && exp > 0L && rexp > 0L
    }

    private fun getOrCreateStorageKey(): SecretKey? {
        if (keystoreHealthy == false) return null
        return try {
            val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
            val existing = ks.getKey(KEYSTORE_ALIAS, null)
            val key = if (existing is SecretKey) {
                existing
            } else {
                val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
                gen.init(
                    KeyGenParameterSpec.Builder(
                        KEYSTORE_ALIAS,
                        KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
                    )
                        .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                        .setKeySize(256)
                        .setRandomizedEncryptionRequired(true)
                        .build()
                )
                gen.generateKey()
            }
            if (keystoreHealthy == null) {
                val probe = "gac_ks_probe_v1"
                val encCipher = Cipher.getInstance("AES/GCM/NoPadding")
                encCipher.init(Cipher.ENCRYPT_MODE, key)
                val probeIv = encCipher.iv
                val probeCt = encCipher.doFinal(probe.toByteArray(Charsets.UTF_8))
                val decCipher = Cipher.getInstance("AES/GCM/NoPadding")
                decCipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, probeIv))
                val decProbe = String(decCipher.doFinal(probeCt), Charsets.UTF_8)
                if (decProbe != probe) {
                    Log.w(TAG, "Android Keystore self-test mismatch; using app-private fallback")
                    keystoreHealthy = false
                    return null
                }
                keystoreHealthy = true
            }
            key
        } catch (t: Throwable) {
            Log.w(TAG, "Android Keystore unavailable (${t.javaClass.simpleName}); using app-private fallback")
            keystoreHealthy = false
            null
        }
    }

    private fun encryptForStorage(plain: String): String {
        if (plain.isEmpty()) return ""
        return try {
            val key = getOrCreateStorageKey() ?: return plain
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key)
            val iv = cipher.iv
            val ct = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
            // Round-trip verification prevents saving unreadable ciphertext on buggy AI Box Keymaster HALs
            val check = Cipher.getInstance("AES/GCM/NoPadding")
            check.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            if (String(check.doFinal(ct), Charsets.UTF_8) != plain) {
                Log.w(TAG, "Keystore round-trip verify failed; falling back to app-private storage")
                keystoreHealthy = false
                return plain
            }
            val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
            val ctB64 = Base64.encodeToString(ct, Base64.NO_WRAP)
            "$ENC_PREFIX$ivB64:$ctB64"
        } catch (t: Throwable) {
            Log.w(TAG, "Keystore encrypt failed (${t.javaClass.simpleName}); falling back to app-private storage")
            keystoreHealthy = false
            plain
        }
    }

    /**
     * Returns (decryptedPlaintext, needsMigration).
     * Legacy plaintext JSON/tickets remain readable and are transparently encrypted on next write.
     */
    private fun decryptFromStorage(stored: String?): Pair<String?, Boolean> {
        if (stored.isNullOrBlank()) return null to false
        if (!stored.startsWith(ENC_PREFIX)) return stored to true
        return try {
            val payload = stored.substring(ENC_PREFIX.length)
            val sep = payload.indexOf(':')
            if (sep <= 0 || sep >= payload.lastIndex) {
                Log.w(TAG, "Stored GAC secret unreadable; requiring fresh auth")
                return null to false
            }
            val iv = Base64.decode(payload.substring(0, sep), Base64.NO_WRAP)
            val ct = Base64.decode(payload.substring(sep + 1), Base64.NO_WRAP)
            val key = getOrCreateStorageKey() ?: return null to false
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(ct), Charsets.UTF_8) to false
        } catch (_: Throwable) {
            Log.w(TAG, "Stored GAC secret unreadable; requiring fresh auth")
            null to false
        }
    }

    private fun loadSessionObj(): JSONObject {
        synchronized(sessionStoreLock) {
            val stored = sessionPrefs.getString(KEY_SESSION_JSON, null)
            val (raw, needsMigration) = decryptFromStorage(stored)
            if (!raw.isNullOrBlank()) {
                try {
                    val obj = JSONObject(raw)
                    memorySessionJson = raw
                    if (needsMigration && keystoreHealthy == true) {
                        val enc = encryptForStorage(raw)
                        if (enc != raw) {
                            sessionPrefs.edit().putString(KEY_SESSION_JSON, enc).commit()
                        }
                    }
                    return obj
                } catch (_: Exception) {}
            }
            if (!stored.isNullOrBlank() && stored.startsWith(ENC_PREFIX)) {
                Log.w(TAG, "Clearing unreadable encrypted GAC session blob")
                sessionPrefs.edit().remove(KEY_SESSION_JSON).commit()
                val cached = memorySessionJson
                if (!cached.isNullOrBlank()) {
                    try {
                        val obj = JSONObject(cached)
                        sessionPrefs.edit().putString(KEY_SESSION_JSON, encryptForStorage(cached)).commit()
                        return obj
                    } catch (_: Exception) {}
                }
            }
            return JSONObject().apply {
                put("region", "TH")
                put("expired", false)
            }
        }
    }

    private fun saveSessionObj(obj: JSONObject) {
        synchronized(sessionStoreLock) {
            val raw = obj.toString()
            memorySessionJson = raw
            sessionPrefs.edit().putString(KEY_SESSION_JSON, encryptForStorage(raw)).commit()
        }
    }

    /**
     * Compare-and-swap save matching wattferry/gac-connect/session.py:
     * Prevents a background token refresh from overwriting a newer interactive sign-in.
     * Returns the session now authoritative in storage (either `updated` or the newer saved one).
     */
    private fun replaceSessionIfPairMatches(
        expectedPair: Pair<String, String>?,
        updated: JSONObject,
        isSignIn: Boolean = false
    ): JSONObject {
        synchronized(sessionStoreLock) {
            if (!isSignIn && expectedPair != null) {
                val cur = loadSessionObj()
                if (credentialPair(cur) != expectedPair) {
                    Log.i(TAG, "Newer saved credentials replaced stale refresh; adopting newer session")
                    return cur
                }
            }
            val raw = updated.toString()
            memorySessionJson = raw
            sessionPrefs.edit().putString(KEY_SESSION_JSON, encryptForStorage(raw)).commit()
            return updated
        }
    }

    fun clearSession() {
        pendingCaptcha = null
        verifyCodeTicket = null
        synchronized(sessionStoreLock) {
            memorySessionJson = null
            sessionPrefs.edit()
                .remove(KEY_SESSION_JSON)
                .remove("pending_verify_ticket")
                .remove("pending_verify_region")
                .remove("pending_verify_mobile")
                .remove("pending_verify_saved_ms")
                .commit()
        }
    }

    fun selectVin(vin: String) {
        val clean = vin.trim()
        if (clean.isBlank()) return
        synchronized(sessionStoreLock) {
            val s = loadSessionObj()
            s.put("vin", clean)
            saveSessionObj(s)
        }
    }

    fun isAuthenticated(): Boolean {
        val s = loadSessionObj()
        if (s.optBoolean("expired", false)) return false
        val hasIov = s.optString("token", "").isNotBlank() && s.optString("refreshToken", "").isNotBlank()
        val hasMain = s.optString("mainToken", "").isNotBlank()
        return hasIov || hasMain
    }

    private fun isVersionOlder(candidate: String, baseline: String): Boolean {
        val cParts = candidate.trim().removePrefix("v").removePrefix("V").split('.')
            .map { Regex("""^\d+""").find(it)?.value?.toIntOrNull() ?: 0 }
        val bParts = baseline.trim().removePrefix("v").removePrefix("V").split('.')
            .map { Regex("""^\d+""").find(it)?.value?.toIntOrNull() ?: 0 }
        val maxLen = maxOf(cParts.size, bParts.size)
        for (i in 0 until maxLen) {
            val c = cParts.getOrElse(i) { 0 }
            val b = bParts.getOrElse(i) { 0 }
            if (c != b) return c < b
        }
        return false
    }

    fun getClientAppVersion(): String {
        val saved = sessionPrefs.getString(KEY_CLIENT_APP_VERSION, null)?.trim().orEmpty()
        if (saved.isBlank() || isVersionOlder(saved, DEFAULT_APP_VERSION)) {
            sessionPrefs.edit().putString(KEY_CLIENT_APP_VERSION, DEFAULT_APP_VERSION).apply()
            return DEFAULT_APP_VERSION
        }
        return saved
    }

    fun setClientAppVersion(version: String) {
        val clean = version.trim().ifBlank { DEFAULT_APP_VERSION }
        sessionPrefs.edit().putString(KEY_CLIENT_APP_VERSION, clean).apply()
    }

    fun getSessionStatusJson(): String {
        val s = loadSessionObj()
        val cfg = getRegionInfo(s.optString("region", "TH"))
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
            put("profile", cfg.profile)
            put("clientAppVersion", getClientAppVersion())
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
        val m = resp.optString("msg", "").trim()
        if (m.isNotEmpty()) return m
        val c = safeResultCode(resp.opt("code")) ?: ""
        return if (c.isNotEmpty()) "code $c" else "Unknown GAC response"
    }

    /**
     * Exact parity with wattferry/gac-connect/phone.py `local_mobile`.
     */
    private fun localMobile(raw: String, countryTel: String): String {
        val compact = raw.replace(Regex("""[\s()\-]"""), "")
        if (!compact.matches(Regex("""^(?:\+|00)?[0-9]+$"""))) {
            throw GacLoginException("กรุณากรอกเบอร์มือถือเป็นตัวเลขเท่านั้น เช่น 0812345678")
        }
        var digits = compact
        val prefix = countryTel.removePrefix("+")
        if (compact.startsWith("+") || compact.startsWith("00")) {
            digits = if (compact.startsWith("+")) compact.substring(1) else compact.substring(2)
            if (!digits.startsWith(prefix)) {
                throw GacLoginException("รหัสประเทศในเบอร์โทรไม่ตรงกับภูมิภาคที่เลือก ($countryTel)")
            }
            digits = digits.substring(prefix.length)
        } else if (countryTel == "+66" && digits.startsWith("66") && digits.length == 11) {
            digits = digits.substring(2)
        }
        digits = digits.trimStart('0')
        if (digits.isEmpty()) {
            throw GacLoginException("เบอร์มือถือว่างเปล่า กรุณากรอกให้ครบถ้วน")
        }
        return digits
    }

    // ==================== 3-Step Interactive Captcha + SMS Login (PuzzleSession Parity) ====================

    private fun captchaJsonFromPending(cap: PendingCaptcha, cfg: RegionConfig): JSONObject {
        return JSONObject().apply {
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
    }

    fun startCaptcha(regionCode: String): JSONObject {
        return try {
            val cfg = getRegionInfo(regionCode)
            val resp = mainCall(cfg.code, "/support/api/captcha/v1/get/sec", mapOf("captchaType" to "blockPuzzle"))
            if (!isSuccess(resp)) {
                Log.w(TAG, "startCaptcha failed on ${cfg.mainHost}: ${extractMsg(resp)}")
                return JSONObject().apply {
                    put("ok", false)
                    put("error", "ไม่สามารถโหลดภาพยืนยันได้ (${extractMsg(resp)}) กรุณาลองใหม่อีกครั้ง")
                }
            }
            val data = resp.optJSONObject("data")
                ?: throw GacNetworkOrResponseException("GAC captcha response ไม่มี data")
            val cap = PendingCaptcha(
                region = cfg.code,
                token = data.getString("token"),
                secretKey = data.getString("secretKey"),
                background = data.getString("originalImageBase64"),
                piece = data.getString("jigsawImageBase64")
            )
            pendingCaptcha = cap
            captchaJsonFromPending(cap, cfg)
        } catch (e: GacRateLimitedException) {
            JSONObject().apply {
                put("ok", false)
                put("rateLimited", true)
                put("retryAfterSec", e.retryAfterSec)
                put("error", e.message)
            }
        } catch (e: Exception) {
            Log.e(TAG, "startCaptcha failed", e)
            JSONObject().apply {
                put("ok", false)
                put("error", e.message ?: "โหลดจิ๊กซอว์ Captcha ไม่สำเร็จ")
            }
        }
    }

    private fun tryFetchFreshCaptchaForRetry(cfg: RegionConfig): JSONObject? {
        val next = startCaptcha(cfg.code)
        return if (next.optBoolean("ok", false)) next else null
    }

    fun requestSms(regionCode: String, mobileRaw: String, xOffset: Int): JSONObject {
        val cfg = getRegionInfo(regionCode.ifBlank { pendingCaptcha?.region ?: "TH" })
        return try {
            val cap = pendingCaptcha
                ?: run {
                    val fresh = tryFetchFreshCaptchaForRetry(cfg)
                    return JSONObject().apply {
                        put("ok", false)
                        put("retryPuzzle", true)
                        if (fresh != null) put("newCaptcha", fresh)
                        put("error", "กรุณาเลื่อนภาพจิ๊กซอว์ชุดใหม่ให้ตรงช่องว่าง แล้วกดส่ง OTP")
                    }
                }
            val mobile = localMobile(mobileRaw, cfg.tel)
            val clampedX = xOffset.coerceIn(0, 263)

            val pointJsonPlain = "{\"x\":$clampedX,\"y\":5}"
            val pointEnc = encryptCaptchaValue(cap.secretKey, pointJsonPlain, cfg.profile)
            val ticketEnc = encryptCaptchaValue(cap.secretKey, "${cap.token}---$pointJsonPlain", cfg.profile)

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
                val fresh = tryFetchFreshCaptchaForRetry(cfg)
                return JSONObject().apply {
                    put("ok", false)
                    put("retryPuzzle", true)
                    if (fresh != null) put("newCaptcha", fresh)
                    put("error", "ตำแหน่งจิ๊กซอว์ยังไม่ตรง (${extractMsg(checkResp)}) — โหลดภาพชุดใหม่ให้แล้ว")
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
            val smsCode = safeResultCode(smsResp.opt("code"))
            val smsData = smsResp.optJSONObject("data")
            val vTicket = smsData?.optString("verifyCodeTicket", "") ?: ""
            if (!isSuccess(smsResp) || vTicket.isBlank()) {
                // If GAC refused due to expired/invalid captcha ticket (6110/6111), refresh puzzle like PuzzleSession
                if (smsCode in CAPTCHA_ERROR_CODES) {
                    val fresh = tryFetchFreshCaptchaForRetry(cfg)
                    return JSONObject().apply {
                        put("ok", false)
                        put("retryPuzzle", true)
                        if (fresh != null) put("newCaptcha", fresh)
                        put("error", "ภาพยืนยันหมดอายุ — โหลดภาพชุดใหม่ให้แล้ว กรุณาเลื่อนใหม่อีกครั้ง")
                    }
                }
                // Otherwise it is a LoginError (e.g. phone not registered or stale client version 1004002015)
                val rawMsg = extractMsg(smsResp)
                val usedVer = getClientAppVersion()
                Log.w(TAG, "requestSms refused: host=${cfg.mainHost} appVer=$usedVer code=$smsCode msg=$rawMsg")
                val isVersionGate = smsCode == "1004002015" || rawMsg.contains("(1001)")
                if (isVersionGate) {
                    pendingCaptcha = null
                    val fresh = tryFetchFreshCaptchaForRetry(cfg)
                    val verHint = "ส่งรหัส SMS OTP ไม่สำเร็จชั่วคราว — โหลดภาพยืนยันชุดใหม่ให้แล้ว " +
                        "กรุณาลองอีกครั้ง (หรือตรวจสอบอัปเดตแอปเป็นเวอร์ชันล่าสุด)"
                    return JSONObject().apply {
                        put("ok", false)
                        put("retryPuzzle", fresh != null)
                        put("versionRefused", true)
                        put("loginRefused", true)
                        if (fresh != null) put("newCaptcha", fresh)
                        put("error", verHint)
                    }
                }
                val extraHint = if (!smsCode.isNullOrBlank()) " (รหัส $smsCode)" else ""
                return JSONObject().apply {
                    put("ok", false)
                    put("retryPuzzle", false)
                    put("loginRefused", true)
                    put("error", "ส่งรหัส SMS OTP ไม่สำเร็จ: $rawMsg$extraHint")
                }
            }
            verifyCodeTicket = vTicket
            sessionPrefs.edit()
                .putString("pending_verify_ticket", encryptForStorage(vTicket))
                .putString("pending_verify_region", cfg.code)
                .putString("pending_verify_mobile", mobile)
                .putLong("pending_verify_saved_ms", System.currentTimeMillis())
                .apply()
            JSONObject().apply {
                put("ok", true)
                put("region", cfg.code)
                put("message", "ตรวจสอบจิ๊กซอว์ผ่านแล้ว! GAC ส่งรหัส OTP ไปยัง ${cfg.tel} $mobile เรียบร้อย")
            }
        } catch (e: GacRateLimitedException) {
            JSONObject().apply {
                put("ok", false)
                put("rateLimited", true)
                put("retryAfterSec", e.retryAfterSec)
                put("error", e.message)
            }
        } catch (e: GacLoginException) {
            JSONObject().apply {
                put("ok", false)
                put("loginRefused", true)
                put("error", e.message ?: "ข้อมูลเบอร์โทรไม่ถูกต้อง")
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
                val (decTicket, _) = decryptFromStorage(sessionPrefs.getString("pending_verify_ticket", null))
                decTicket?.takeIf { it.isNotBlank() }
            } else null
            val ticket = verifyCodeTicket ?: persistedTicket
                ?: return JSONObject().apply {
                    put("ok", false)
                    put("error", "กรุณายืนยันจิ๊กซอว์และขอรับรหัส SMS OTP ก่อน")
                }
            val cfg = getRegionInfo(regionCode)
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

            // 2. Exchange mainToken -> SSO ticket -> IoV session (validates complete token pair)
            establishIovSession(cfg.code, session)

            // 3. Persist new sign-in session unconditionally (sign_in = true)
            replaceSessionIfPairMatches(null, session, isSignIn = true)

            // 4. Best-effort account token rotation (so later phone-app sign-in won't kill IoV session)
            try {
                if (refreshAccountToken(session, expectedPair = credentialPair(session))) {
                    // Updated session already persisted inside refreshAccountToken
                }
            } catch (e: Exception) {
                Log.w(TAG, "Best-effort account token rotation skipped: ${e.message}")
            }

            // 5. Fetch bound vehicles automatically using accountCall
            val latestSession = loadSessionObj().let {
                if (it.optString("mainToken", "").isNotBlank()) it else session
            }
            var vehicles = JSONArray()
            try {
                vehicles = listVehiclesInternal(cfg.code, latestSession)
                latestSession.put("vehicles", vehicles)
                if (vehicles.length() > 0 && latestSession.optString("vin", "").isBlank()) {
                    var picked = vehicles.getJSONObject(0)
                    for (i in 0 until vehicles.length()) {
                        if (vehicles.getJSONObject(i).optBoolean("isDefault", false)) {
                            picked = vehicles.getJSONObject(i)
                            break
                        }
                    }
                    latestSession.put("vin", picked.optString("vin", ""))
                }
                replaceSessionIfPairMatches(credentialPair(latestSession), latestSession, isSignIn = true)
            } catch (e: Exception) {
                Log.w(TAG, "Initial vehicle list failed: ${e.message}")
            }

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
                put("mobile", latestSession.optString("mobile", ""))
                put("vin", latestSession.optString("vin", ""))
                put("vehicles", vehicles)
                put("message", "ล็อกอิน GAC International (${cfg.code}) สำเร็จ! พบรถ ${vehicles.length()} คัน")
            }
        } catch (e: GacRateLimitedException) {
            JSONObject().apply {
                put("ok", false)
                put("rateLimited", true)
                put("retryAfterSec", e.retryAfterSec)
                put("error", e.message)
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
        if (mainToken.isBlank()) throw GacLoginException("ไม่มี Account Token")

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
            val code = safeResultCode(ssoTicketResp.opt("code"))
            throw GacLoginException("แลก SSO Ticket ไม่สำเร็จ: ${extractMsg(ssoTicketResp)}", code)
        }

        val iovResp = iovCall(regionCode, "/sso/login", mapOf("ticket" to ticket))
        val d = iovResp.optJSONObject("data")
        val explicitlyFalse = iovResp.has("success") && !iovResp.optBoolean("success", true)
        if (explicitlyFalse || !isCompleteIovTokens(d)) {
            val code = safeResultCode(iovResp.opt("code"))
            throw GacLoginException("เปิดเซสชัน IoV รถยนต์ไม่สำเร็จ: ${extractMsg(iovResp)}", code)
        }
        session.put("token", d!!.getString("token"))
        session.put("refreshToken", d.getString("refreshToken"))
        session.put("expireTime", d.getLong("expireTime"))
        session.put("rexpireTime", d.getLong("rexpireTime"))
        session.put("expired", false)
    }

    private fun refreshAccountToken(session: JSONObject, expectedPair: Pair<String, String>?): Boolean {
        val region = session.optString("region", "TH")
        val mainTok = session.optString("mainToken", "")
        val mainRef = session.optString("mainRefreshToken", "")
        if (mainTok.isBlank() || mainRef.isBlank()) return false

        val resp = mainCall(
            region,
            "/iam/api/user/token/refresh/sec",
            mapOf("refreshToken" to mainRef),
            authorization = mainTok
        )
        val d = resp.optJSONObject("data")
        val newMainTok = d?.optString("token", "")?.trim().orEmpty()
        if (!isSuccess(resp) || newMainTok.isEmpty()) {
            Log.i(TAG, "Account token refresh refused (code ${safeResultCode(resp.opt("code"))})")
            return false
        }
        val newMainRef = d?.optString("refreshToken", "")?.trim().takeUnless { it.isNullOrEmpty() } ?: mainRef
        session.put("mainToken", newMainTok)
        session.put("mainRefreshToken", newMainRef)
        replaceSessionIfPairMatches(expectedPair, session, isSignIn = false)
        return true
    }

    private fun accountCall(regionCode: String, path: String, body: Map<String, Any?>, session: JSONObject): JSONObject {
        val expectedPair = credentialPair(session)
        var resp = mainCall(regionCode, path, body, authorization = session.optString("mainToken", ""))
        val code = safeResultCode(resp.opt("code"))
        // 4402/4421: expired account token -> refresh once and retry.
        // 4423: signed in on another phone -> NEVER refresh (don't steal session).
        if (code in ACCOUNT_TOKEN_EXPIRED && session.optString("mainRefreshToken", "").isNotBlank()) {
            if (refreshAccountToken(session, expectedPair)) {
                resp = mainCall(regionCode, path, body, authorization = session.optString("mainToken", ""))
            }
        }
        return resp
    }

    private fun renewFromAccount(session: JSONObject, expectedPair: Pair<String, String>): Boolean {
        val region = session.optString("region", "TH")
        if (session.optString("mainToken", "").isBlank() || session.optString("mainRefreshToken", "").isBlank()) {
            return false
        }
        for (attempt in 0..1) {
            try {
                establishIovSession(region, session)
                replaceSessionIfPairMatches(expectedPair, session, isSignIn = false)
                Log.i(TAG, "Renewed IoV session from saved account session")
                return true
            } catch (e: GacLoginException) {
                if (e.code == ACCOUNT_SIGNED_IN_ELSEWHERE) {
                    return false
                }
                if (attempt == 0) {
                    // Network/rate-limit errors propagate out so we don't wipe credentials while offline
                    if (!refreshAccountToken(session, expectedPair)) return false
                } else {
                    return false
                }
            }
        }
        return false
    }

    /**
     * Exact parity with wattferry/gac-connect/client.py `_ensure_token` & `_refresh`:
     * - Transient network/timeout/HTTP 5xx/429 errors NEVER wipe or expire the saved session!
     * - Only `rexpireTime <= now` or `ACCOUNT.0015` triggers `renewFromAccount()`.
     * - Only explicit auth rejection marks `expired = true` via compare-and-swap.
     */
    private fun ensureIovToken(staleToken: String? = null): JSONObject {
        synchronized(refreshLock) {
            val s = loadSessionObj()
            if (s.optBoolean("expired", false)) {
                throw GacAuthExpiredException("Session หมดอายุแล้ว กรุณาล็อกอินใหม่")
            }
            val now = System.currentTimeMillis()
            val curTok = s.optString("token", "")
            val exp = s.optLong("expireTime", 0L)
            val accessValid = curTok.isNotBlank() && exp > now + 5000L
            if (staleToken == null && accessValid) return s
            if (staleToken != null && curTok != staleToken && accessValid) return s

            val expectedPair = credentialPair(s)
            val region = s.optString("region", "TH")
            val refTok = s.optString("refreshToken", "")
            val rexp = s.optLong("rexpireTime", 0L)

            try {
                if (refTok.isBlank() || rexp <= now) {
                    throw GacAuthExpiredException("Refresh token หมดอายุแล้ว")
                }
                val resp = iovCall(region, "/refresh/token", mapOf("refreshToken" to refTok))
                val code = safeResultCode(resp.opt("code"))
                if (code == ERR_REFRESH_SPENT) {
                    throw GacAuthExpiredException("Refresh token ถูกใช้งานแล้วหรือถูกออกจากระบบจากเครื่องอื่น")
                }
                if (resp.has("success") && !resp.optBoolean("success", true)) {
                    throw GacNetworkOrResponseException("GAC ปฏิเสธการต่ออายุ Token (code $code) — คงเซสชันเดิมไว้")
                }
                val d = resp.optJSONObject("data")
                if (!isCompleteIovTokens(d)) {
                    throw GacNetworkOrResponseException("คำตอบต่ออายุ Token ไม่สมบูรณ์ — คงเซสชันเดิมไว้")
                }
                s.put("token", d!!.getString("token"))
                s.put("refreshToken", d.getString("refreshToken"))
                s.put("expireTime", d.getLong("expireTime"))
                s.put("rexpireTime", d.getLong("rexpireTime"))
                s.put("expired", false)
                return replaceSessionIfPairMatches(expectedPair, s, isSignIn = false)
            } catch (e: GacAuthExpiredException) {
                if (renewFromAccount(s, expectedPair)) {
                    return loadSessionObj()
                }
                // Only mark expired after definite auth rejection (never on network/rate-limit error)
                val dead = JSONObject(s.toString()).apply {
                    put("token", "")
                    put("refreshToken", "")
                    remove("expireTime")
                    remove("rexpireTime")
                    put("expired", true)
                }
                val settled = replaceSessionIfPairMatches(expectedPair, dead, isSignIn = false)
                if (!settled.optBoolean("expired", true)) {
                    return settled
                }
                throw GacAuthExpiredException("Session หมดอายุแล้ว กรุณาล็อกอิน GAC ใหม่อีกครั้ง")
            }
        }
    }

    // ==================== Vehicle List & Telemetry (models.py v0.5.0 Parity) ====================

    private fun listVehiclesInternal(regionCode: String, session: JSONObject): JSONArray {
        val resp = accountCall(regionCode, "/icv/api/my-vehicle/list/sec", emptyMap(), session)
        val code = safeResultCode(resp.opt("code"))
        if (!isSuccess(resp)) {
            if (code == ACCOUNT_SIGNED_IN_ELSEWHERE) {
                throw GacAccountSessionEndedException(
                    "บัญชี GAC ถูกล็อกอินบนมือถือเครื่องอื่น (4423) — ข้อมูลสถานะรถยังคงใช้งานต่อได้",
                    code
                )
            }
            if (code in ACCOUNT_TOKEN_EXPIRED) {
                throw GacAccountSessionEndedException(
                    "Account session หมดอายุ (code $code) — ข้อมูลสถานะรถยังคงใช้งานต่อได้",
                    code
                )
            }
            throw GacNetworkOrResponseException("ดึงรายชื่อรถไม่สำเร็จ: ${extractMsg(resp)}")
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
                val rawModel = rec.optString("vehStyleName", rec.optString("vehicleType", "AION"))
                list.put(JSONObject().apply {
                    put("vin", vin)
                    put("plate", rec.optString("plateNo", ""))
                    put("model", resolveModelName(rawModel))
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
            if (s.optString("mainToken", "").isBlank()) {
                return JSONObject().apply {
                    put("ok", false)
                    put("error", "ยังไม่ได้ล็อกอิน GAC Cloud")
                }
            }
            val arr = listVehiclesInternal(region, s)
            s.put("vehicles", arr)
            if (arr.length() > 0 && s.optString("vin", "").isBlank()) {
                s.put("vin", arr.getJSONObject(0).optString("vin", ""))
            }
            replaceSessionIfPairMatches(credentialPair(s), s, isSignIn = false)
            JSONObject().apply {
                put("ok", true)
                put("vehicles", arr)
            }
        } catch (e: GacRateLimitedException) {
            JSONObject().apply {
                put("ok", false)
                put("rateLimited", true)
                put("retryAfterSec", e.retryAfterSec)
                put("error", e.message)
            }
        } catch (e: GacAuthExpiredException) {
            JSONObject().apply {
                put("ok", false)
                put("authExpired", true)
                put("error", e.message ?: "Session หมดอายุ กรุณาล็อกอินใหม่")
            }
        } catch (e: GacAccountSessionEndedException) {
            JSONObject().apply {
                put("ok", false)
                put("authExpired", true)
                put("error", e.message ?: "Account session หมดอายุ")
            }
        } catch (e: Exception) {
            JSONObject().apply {
                put("ok", false)
                put("transient", true)
                put("error", e.message ?: "ไม่สามารถดึงรายชื่อรถได้")
            }
        }
    }

    private fun iovRead(vin: String, path: String, body: Map<String, Any?>): JSONObject {
        var s = ensureIovToken()
        var region = s.optString("region", "TH")
        var usedTok = s.optString("token", "")
        var resp = iovCall(region, path, body, token = usedTok, sensitiveVin = vin)
        if (safeResultCode(resp.opt("code")) == ERR_TOKEN_INVALID) {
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

    private fun optFiniteDouble(obj: JSONObject, key: String): Double? {
        if (!obj.has(key) || obj.isNull(key)) return null
        val v = obj.opt(key)
        if (v is Boolean) return null
        val d = when (v) {
            is Number -> v.toDouble()
            is String -> v.toDoubleOrNull() ?: Double.NaN
            else -> Double.NaN
        }
        return if (d.isFinite()) d else null
    }

    private fun optExactInt(obj: JSONObject, key: String): Int? {
        val d = optFiniteDouble(obj, key) ?: return null
        return if (d == Math.rint(d)) d.toInt() else null
    }

    /** False ONLY for explicit false / 0; missing or other values do not hide a reading (`models.py::_not_invalid`). */
    private fun notInvalid(obj: JSONObject, flagKey: String): Boolean {
        if (!obj.has(flagKey) || obj.isNull(flagKey)) return true
        val v = obj.opt(flagKey)
        if (v is Boolean) return v
        if (v is Number) return v.toDouble() != 0.0
        return true
    }

    /** True if missing, else explicit true / 1 (`models.py::_enabled`). */
    private fun enabledFlag(obj: JSONObject, flagKey: String): Boolean {
        if (!obj.has(flagKey) || obj.isNull(flagKey)) return true
        val v = obj.opt(flagKey)
        if (v is Boolean) return v
        return optExactInt(obj, flagKey) == 1
    }

    private fun anyOpen(res: JSONObject, arrayKey: String, subKey: String): Boolean? {
        val arr = res.optJSONArray(arrayKey) ?: return null
        var anyFound = false
        var allZero = true
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            if (!notInvalid(item, "${subKey}Flag")) continue
            val mode = optExactInt(item, subKey) ?: continue
            anyFound = true
            if (mode > 0) return true
            if (mode != 0) allZero = false
        }
        return if (anyFound && allZero) false else null
    }

    private fun decodeDoorLocks(doorsArr: JSONArray?, modelName: String?): Boolean? {
        if (doorsArr == null || doorsArr.length() == 0) return null
        val byDoor = HashMap<Int, Int?>()
        val codes = ArrayList<Int?>()
        var validFourNumbers = doorsArr.length() == 4
        for (i in 0 until doorsArr.length()) {
            val dObj = doorsArr.optJSONObject(i)
            val lockCode = dObj?.let { optExactInt(it, "lock") }
            codes.add(lockCode)
            val doorNum = dObj?.let { optExactInt(it, "door") }
            if (doorNum == null || doorNum !in 1..4 || byDoor.containsKey(doorNum)) {
                validFourNumbers = false
            } else {
                byDoor[doorNum] = lockCode
            }
        }
        if (codes.any { it == 1 }) return false
        if (!validFourNumbers || byDoor.size != 4) return null
        if (codes.all { it == 0 }) return true
        val normModel = (modelName ?: "").trim().lowercase(Locale.US)
        if (normModel == "aion ut" || normModel.startsWith("aion ut ")) {
            if (byDoor[1] == 0 && byDoor[2] == 0 && byDoor[3] == -1 && byDoor[4] == -1) return true
        }
        return null
    }

    private fun resolveActiveModelName(session: JSONObject, vin: String): String? {
        val arr = session.optJSONArray("vehicles") ?: return null
        for (i in 0 until arr.length()) {
            val v = arr.optJSONObject(i) ?: continue
            if (v.optString("vin", "") == vin) {
                return v.optString("model", "").takeIf { it.isNotBlank() }
            }
        }
        return null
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
                replaceSessionIfPairMatches(credentialPair(s), s, isSignIn = false)
            }

            val resp = iovRead(
                vin,
                "/iov-vehicle-gateway/v1/platform/vehicle/access_gateway/get_vehicle_status",
                mapOf("vin" to vin)
            )
            if (resp.has("success") && !resp.optBoolean("success", true)) {
                val code = safeResultCode(resp.opt("code")) ?: ""
                return JSONObject().apply {
                    put("ok", false)
                    put("error", "GAC ปฏิเสธการอ่านสถานะรถ (${extractMsg(resp)} / code $code)")
                }
            }
            val data = resp.optJSONObject("data")
                ?: throw GacNetworkOrResponseException("ไม่มี data ในผลลัพธ์สถานะรถ")
            val resultsArr = data.optJSONArray("results")
            if (resultsArr == null || resultsArr.length() == 0) {
                throw GacNetworkOrResponseException("รถยังไม่ได้ส่งรายงานสถานะ (results empty)")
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
            val powerAcc = firstItem(res, "powerAccessors")
            val activeModel = resolveActiveModelName(s, vin)

            // SoC 0..1 -> %
            val rawSoc = optFiniteDouble(drv, "remainElectricityPercentage")
            val socPct = if (rawSoc != null && rawSoc in 0.0..1.0) Math.round(rawSoc * 1000.0) / 10.0 else null
            val rangeKm = if (notInvalid(drv, "remainVoyageCourseFlag")) {
                optFiniteDouble(drv, "remainVoyageCourse")?.takeIf { it >= 0.0 }
            } else null
            val odometerKm = optFiniteDouble(drv, "totalVoyageCourse")?.takeIf { it > 0.0 }

            // Exact wattferry models.py field: averageElectricityConsumption (unit code 0 = kWh/100 km)
            val consUnit = if (drv.has("electricityConsumptionUnit") && !drv.isNull("electricityConsumptionUnit")) {
                optExactInt(drv, "electricityConsumptionUnit")
            } else 0
            val consumptionKwh100: Double? = when {
                drv.has("averageElectricityConsumption") -> {
                    if (consUnit == 0) {
                        optFiniteDouble(drv, "averageElectricityConsumption")?.takeIf { it in 0.0..200.0 }
                    } else null
                }
                else -> (
                    optFiniteDouble(drv, "averageEnergyConsumption")
                        ?: optFiniteDouble(drv, "avgPowerConsumption")
                        ?: optFiniteDouble(drv, "energyConsumption")
                    )?.takeIf { it in 0.0..200.0 }
            }

            // Charging (chargingStatus codes from models.py v0.5.0)
            val chgStatus = optExactInt(chg, "chargingStatus") ?: -1
            val isCharging: Boolean? = when (chgStatus) {
                2 -> true
                0, 1, 4, 7, 23, 27 -> false
                else -> null
            }
            val chargeEnded: Boolean? = when (chgStatus) {
                0, 4, 23 -> true
                1, 2, 7, 27 -> false
                else -> null
            }
            val chgModeCode = optExactInt(chg, "chargingMode")
            val chargingMode: String? = when (chgModeCode) {
                0 -> "free"
                1 -> "once"
                2 -> "loop"
                else -> null
            }
            val rawWeekly = optExactInt(chg, "weeklyReservation")
            val chargeWeekly = if (rawWeekly != null && rawWeekly in 0..127) rawWeekly else null
            val rawEndType = optExactInt(chg, "chargingEndType")
            val chargeEndType = if (rawEndType == 0 || rawEndType == 1) rawEndType else null
            val dailyStartRaw = optFiniteDouble(chg, "dailyReservationStartTime")?.toLong()
            val dailyStopRaw = optFiniteDouble(chg, "dailyReservationStopTime")?.toLong()
            val startStruct = chg.optJSONObject("startTime")
            val stopStruct = chg.optJSONObject("stopTime")
            val isNotSetPlaceholder = (dailyStartRaw == 0L && dailyStopRaw == 0L) &&
                (startStruct == null || (optExactInt(startStruct, "hour") == 0 && optExactInt(startStruct, "minute") == 0)) &&
                (stopStruct == null || (optExactInt(stopStruct, "hour") == 0 && optExactInt(stopStruct, "minute") == 0))
            val chargeWindowStart = if (isNotSetPlaceholder) null else parseChargeWindowClock(chg, "startTime", "dailyReservationStartTime")
            val chargeWindowStop = if (isNotSetPlaceholder) null else parseChargeWindowClock(chg, "stopTime", "dailyReservationStopTime")
            val curA = if (notInvalid(chg, "chargingCurrentFlag")) {
                optFiniteDouble(chg, "chargingCurrent")?.takeIf { it >= 0.0 && it < CURRENT_UNKNOWN_THRESHOLD }
            } else null
            val voltV = if (enabledFlag(chg, "chargingVoltageFlag")) {
                optFiniteDouble(chg, "chargingVoltage")?.takeIf { it > 0.0 }
            } else null
            val powerKw = if (curA != null && voltV != null) Math.round((voltV * curA / 1000.0) * 100.0) / 100.0 else null
            var estMin = if (notInvalid(chg, "estimatedChargedDurationFlag")) {
                optFiniteDouble(chg, "estimatedChargedDuration")?.let { Math.round(it).toInt() }
            } else null
            if (estMin != null && (estMin >= MAX_CHARGE_MINUTES || (estMin > 0 && estMin % 60000 == 0))) {
                estMin = Math.round(estMin / 60000.0).toInt()
            }
            if (estMin != null && (estMin < 0 || estMin >= MAX_CHARGE_MINUTES)) estMin = null

            // Environment & Battery
            val cabinTemp = if (notInvalid(env, "temperatureInsideCarFlag")) optFiniteDouble(env, "temperatureInsideCar") else null
            val outsideTemp = optFiniteDouble(env, "temperatureOutsideCar")
            val pm25 = optFiniteDouble(env, "pm25")?.takeIf { it >= 0.0 }
            val auxVoltage = optFiniteDouble(bat, "voltage")?.takeIf { it >= 0.0 }
            val batTemp = optFiniteDouble(bat, "temperature")

            // Power state (powerAccessors.powerMode: 0 off, 1 stationary on, 2 driving/Power Hold)
            val powerMode = optExactInt(powerAcc, "powerMode")
            val powerOn: Boolean? = when (powerMode) {
                0 -> false
                1, 2 -> true
                else -> null
            }

            // Doors & Locks (exact models.py rules)
            val doorsArr = res.optJSONArray("doorAccessors")
            val isLocked = decodeDoorLocks(doorsArr, activeModel)
            val doorOpenMap = hashMapOf("fl" to false, "fr" to false, "rl" to false, "rr" to false)
            if (doorsArr != null) {
                for (i in 0 until doorsArr.length()) {
                    val dObj = doorsArr.optJSONObject(i) ?: continue
                    val dKey = when (optExactInt(dObj, "door")) { 1 -> "fl"; 2 -> "fr"; 3 -> "rl"; 4 -> "rr"; else -> null }
                    if (dKey != null && notInvalid(dObj, "openModeFlag")) {
                        val om = optExactInt(dObj, "openMode")
                        if (om != null && om > 0) doorOpenMap[dKey] = true
                    }
                }
            }

            // Trunk / Hood via hatchAccessors (hatch == 1 -> hood, others -> trunk)
            var trunkOpen = false
            var hoodOpen = false
            val hatchArr = res.optJSONArray("hatchAccessors")
            if (hatchArr != null) {
                for (i in 0 until hatchArr.length()) {
                    val hObj = hatchArr.optJSONObject(i) ?: continue
                    val hId = optExactInt(hObj, "hatch") ?: continue
                    val om = optExactInt(hObj, "openMode") ?: continue
                    if ((notInvalid(hObj, "openModeFlag") || om == 0) && om > 0) {
                        if (hId == 1) hoodOpen = true else trunkOpen = true
                    }
                }
            }

            val winOpen = anyOpen(res, "windowAccessors", "openMode")
            val pluggedIn = when (optExactInt(cgr, "plug")) { 1 -> true; 0 -> false; else -> null }

            // Lights (light 2 = dipped headlights, -1 reads as off)
            var headlightsOn: Boolean? = null
            val lightArr = res.optJSONArray("lightAccessors")
            if (lightArr != null) {
                for (i in 0 until lightArr.length()) {
                    val lObj = lightArr.optJSONObject(i) ?: continue
                    if (optExactInt(lObj, "light") == 2) {
                        headlightsOn = when (optExactInt(lObj, "open")) { 1 -> true; 0, -1 -> false; else -> null }
                        break
                    }
                }
            }

            // Brake fluid alarm
            var brakeFluidLow: Boolean? = null
            val brakeArr = res.optJSONArray("brakeAccessors")
            if (brakeArr != null && brakeArr.length() > 0) {
                var foundList = false
                var alarmFound = false
                for (i in 0 until brakeArr.length()) {
                    val alarms = brakeArr.optJSONObject(i)?.optJSONArray("alarms") ?: continue
                    foundList = true
                    for (j in 0 until alarms.length()) {
                        val reason = alarms.optJSONObject(j)?.let { optExactInt(it, "alarmReason") }
                        if (reason != null && reason > 0) alarmFound = true
                    }
                }
                if (foundList) brakeFluidLow = alarmFound
            }

            // AC (models.py rules)
            val comp = optFiniteDouble(air, "enableAirCompressor")
            val fan = optFiniteDouble(air, "windStrength")
            val knownAc = listOfNotNull(comp?.takeIf { it >= 0.0 }, fan?.takeIf { it >= 0.0 })
            val acOn: Boolean? = when {
                knownAc.isEmpty() -> null
                comp == 1.0 || (fan != null && fan > 0.0) -> true
                knownAc.size == 2 -> false
                else -> null
            }
            val acTargetTemp = optFiniteDouble(air, "temperature")

            // Fridge
            val fridgeFitted = fridge.length() > 0
            val fridgeMode = when (optExactInt(fridge, "workingMode")) {
                1 -> "refrigerate"
                2 -> "heat"
                3 -> "off"
                4 -> "freeze"
                else -> null
            }
            val fridgeTemp = optFiniteDouble(fridge, "refrigeratorTemperature")
            val keepMode = when (optExactInt(fridge, "leavingVehicleStatus")) { 1 -> "timed"; 0 -> "unlimited"; else -> null }
            val keepMin = if (keepMode == "timed") optExactInt(fridge, "surplusTime")?.takeIf { it >= 0 } else null

            // TPMS with duplicate index guard & paired (-1, -1) placeholder handling
            val tpmsObj = JSONObject()
            val tyreArr = res.optJSONArray("tyreAccessors")
            val tyreSlotMap = mapOf(1 to "fl", 2 to "fr", 3 to "rl", 4 to "rr")
            val seenTyres = HashSet<Int>()
            val dupTyres = HashSet<Int>()
            if (tyreArr != null) {
                for (i in 0 until tyreArr.length()) {
                    val tObj = tyreArr.optJSONObject(i) ?: continue
                    val idx = optExactInt(tObj, "tyre") ?: continue
                    if (idx !in 1..4) continue
                    val slot = tyreSlotMap.getValue(idx)
                    if (!seenTyres.add(idx)) {
                        dupTyres.add(idx)
                        tpmsObj.remove(slot)
                        continue
                    }
                    if (idx in dupTyres) continue
                    var kpa = optFiniteDouble(tObj, "pressure")
                    var tc = optFiniteDouble(tObj, "temperature")
                    if (kpa == -1.0 && tc == -1.0) {
                        tc = null
                    }
                    if (!enabledFlag(tObj, "pressureFlag") || (kpa != null && kpa < 0.0)) kpa = null
                    if (!enabledFlag(tObj, "temperatureFlag")) tc = null
                    val itemOut = JSONObject()
                    if (kpa != null) {
                        itemOut.put("pressureKpa", kpa)
                        itemOut.put("psi", Math.round((kpa * 0.1450377) * 10.0) / 10.0)
                        itemOut.put("bar", Math.round((kpa / 100.0) * 100.0) / 100.0)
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
                if (powerOn != null) put("powerOn", powerOn)
                if (powerMode != null) put("powerMode", powerMode)
                if (socPct != null) put("soc", socPct)
                if (rangeKm != null) put("rangeKm", Math.round(rangeKm))
                if (odometerKm != null) put("odometerKm", Math.round(odometerKm))
                if (consumptionKwh100 != null) put("consumptionKwh100", Math.round(consumptionKwh100 * 10.0) / 10.0)
                if (isCharging != null) put("isCharging", isCharging)
                if (chargeEnded != null) put("chargeEnded", chargeEnded)
                if (chargingMode != null) put("chargingMode", chargingMode)
                if (chargeWindowStart != null) put("chargeWindowStart", chargeWindowStart)
                if (chargeWindowStop != null) put("chargeWindowStop", chargeWindowStop)
                if (chargeWeekly != null) put("chargeWeekly", chargeWeekly)
                if (chargeEndType != null) put("chargeEndType", chargeEndType)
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
                if (headlightsOn != null) put("headlightsOn", headlightsOn)
                if (brakeFluidLow != null) put("brakeFluidLow", brakeFluidLow)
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
                optFiniteDouble(pos, "latitude")?.takeIf { it in -90.0..90.0 }?.let { put("latitude", it) }
                optFiniteDouble(pos, "longitude")?.takeIf { it in -180.0..180.0 }?.let { put("longitude", it) }
            }

            JSONObject().apply {
                put("ok", true)
                put("status", statusOut)
            }
        } catch (e: GacAuthExpiredException) {
            JSONObject().apply {
                put("ok", false)
                put("authExpired", true)
                put("error", e.message ?: "Session หมดอายุ กรุณาล็อกอินใหม่")
            }
        } catch (e: GacRateLimitedException) {
            JSONObject().apply {
                put("ok", false)
                put("rateLimited", true)
                put("retryAfterSec", e.retryAfterSec)
                put("error", e.message)
            }
        } catch (e: Exception) {
            Log.e(TAG, "getStatus failed", e)
            JSONObject().apply {
                put("ok", false)
                put("transient", true)
                put("error", e.message ?: "ไม่สามารถดึงสถานะรถจาก GAC ได้")
            }
        }
    }

    // ==================== Charging Schedule Helpers (vehicle.py / models.py Parity) ====================

    private fun parseChargeWindowClock(chg: JSONObject, structKey: String, dailyKey: String): String? {
        val struct = chg.optJSONObject(structKey)
        if (struct != null) {
            val h = optExactInt(struct, "hour")
            val m = optExactInt(struct, "minute")
            if (h != null && m != null && h in 0..23 && m in 0..59) {
                return String.format(Locale.US, "%02d:%02d", h, m)
            }
        }
        val raw = optFiniteDouble(chg, dailyKey)?.toLong() ?: return null
        val twoDaysMs = 2L * 86_400_000L
        if (raw in 0L until twoDaysMs) {
            val h = ((raw / 3_600_000L) % 24L).toInt()
            val m = ((raw / 60_000L) % 60L).toInt()
            return String.format(Locale.US, "%02d:%02d", h, m)
        }
        if (raw in twoDaysMs until 253_402_300_800_000L) {
            val fmt = SimpleDateFormat("HH:mm", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("GMT+8")
            }
            return fmt.format(java.util.Date(raw))
        }
        return null
    }

    private fun buildCalendarStruct(cal: Calendar): Map<String, Any> = linkedMapOf(
        "year" to cal.get(Calendar.YEAR),
        "month" to (cal.get(Calendar.MONTH) + 1),
        "day" to cal.get(Calendar.DAY_OF_MONTH),
        "hour" to cal.get(Calendar.HOUR_OF_DAY),
        "minute" to cal.get(Calendar.MINUTE),
        "second" to 0,
        "millisecond" to 0
    )

    private fun nextScheduleMinute(tz: TimeZone): Calendar =
        Calendar.getInstance(tz).apply {
            add(Calendar.SECOND, 90)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

    /**
     * Exact parity with wattferry/gac-connect/vehicle.py `_next_window`:
     * weekday bitmask uses Mon=1, Tue=2, ..., Sun=64 (0 = one-time any day).
     */
    private fun computeNextChargeWindow(
        sh: Int,
        sm: Int,
        eh: Int,
        em: Int,
        tz: TimeZone,
        weekly: Int,
        openNow: Boolean = true
    ): Pair<Calendar, Calendar> {
        val now = Calendar.getInstance(tz)
        val start = (now.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, sh)
            set(Calendar.MINUTE, sm)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_MONTH, -1)
        }
        repeat(16) {
            val stop = (start.clone() as Calendar).apply {
                set(Calendar.HOUR_OF_DAY, eh)
                set(Calendar.MINUTE, em)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (timeInMillis <= start.timeInMillis) {
                    add(Calendar.DAY_OF_MONTH, 1)
                }
            }
            val pyWeekday = (start.get(Calendar.DAY_OF_WEEK) + 5) % 7 // Calendar.MONDAY(2)->0 .. SUNDAY(1)->6
            val dayMatch = (weekly == 0) || ((weekly and (1 shl pyWeekday)) != 0)
            val timeMatch = if (openNow) stop.timeInMillis > now.timeInMillis else start.timeInMillis > now.timeInMillis
            if (dayMatch && timeMatch) {
                return start to stop
            }
            start.add(Calendar.DAY_OF_MONTH, 1)
        }
        val fallbackStop = (start.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, eh)
            set(Calendar.MINUTE, em)
            if (timeInMillis <= start.timeInMillis) add(Calendar.DAY_OF_MONTH, 1)
        }
        return start to fallbackStop
    }

    // ==================== Remote Commands (commands.py Parity) ====================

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
                            linkedMapOf("enableAutoMode" to 1, "temperature" to Math.round(temp * 2.0) / 2.0, "temperatureUnit" to 0)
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
                            linkedMapOf("temperature" to Math.round(temp * 2.0) / 2.0, "temperatureUnit" to 0)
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
                "charge-schedule-once" -> {
                    val sh = ((params["startHour"] as? Number)?.toInt() ?: 22).coerceIn(0, 23)
                    val sm = ((params["startMinute"] as? Number)?.toInt() ?: 0).coerceIn(0, 59)
                    val eh = ((params["stopHour"] as? Number)?.toInt() ?: 6).coerceIn(0, 23)
                    val em = ((params["stopMinute"] as? Number)?.toInt() ?: 0).coerceIn(0, 59)
                    if (sh == eh && sm == em) {
                        throw IllegalArgumentException("เวลาเริ่มและเวลาหยุดชาร์จต้องไม่ตรงกัน")
                    }
                    val tz = TimeZone.getTimeZone(getRegionInfo(region).tz)
                    val (rawStart, stopCal) = computeNextChargeWindow(sh, sm, eh, em, tz, weekly = 0, openNow = true)
                    val minStart = nextScheduleMinute(tz)
                    val startCal = if (rawStart.timeInMillis >= minStart.timeInMillis) rawStart else minStart
                    if (startCal.timeInMillis >= stopCal.timeInMillis) {
                        throw IllegalArgumentException("ช่วงเวลาสิ้นสุดเร็วกว่าเวลาเริ่มชาร์จ กรุณาเพิ่ม % เป้าหมายหรือขยับเวลาเริ่ม")
                    }
                    "$pfx/charging/reservation" to linkedMapOf(
                        "identifier" to mapOf("vin" to vin),
                        "operations" to listOf(
                            linkedMapOf(
                                "chargingMode" to 1,
                                "chargingEndType" to 0,
                                "startTime" to buildCalendarStruct(startCal),
                                "stopTime" to buildCalendarStruct(stopCal)
                            )
                        )
                    )
                }
                "charge-schedule-loop" -> {
                    val sh = ((params["startHour"] as? Number)?.toInt() ?: 22).coerceIn(0, 23)
                    val sm = ((params["startMinute"] as? Number)?.toInt() ?: 0).coerceIn(0, 59)
                    val eh = ((params["stopHour"] as? Number)?.toInt() ?: 6).coerceIn(0, 23)
                    val em = ((params["stopMinute"] as? Number)?.toInt() ?: 0).coerceIn(0, 59)
                    val weekly = ((params["weekly"] as? Number)?.toInt() ?: 127).coerceIn(1, 127)
                    if (sh == eh && sm == em) {
                        throw IllegalArgumentException("เวลาเริ่มและเวลาหยุดชาร์จต้องไม่ตรงกัน")
                    }
                    val tz = TimeZone.getTimeZone(getRegionInfo(region).tz)
                    val (startCal, stopCal) = computeNextChargeWindow(sh, sm, eh, em, tz, weekly = weekly, openNow = true)
                    val startMs = (sh * 60L + sm) * 60_000L
                    val stopMs = (eh * 60L + em) * 60_000L + if (eh * 60 + em <= sh * 60 + sm) 86_400_000L else 0L
                    "$pfx/charging/reservation" to linkedMapOf(
                        "identifier" to mapOf("vin" to vin),
                        "operations" to listOf(
                            linkedMapOf(
                                "dailyReservationStartTime" to startMs,
                                "dailyReservationStopTime" to stopMs,
                                "weeklyReservation" to weekly,
                                "chargingMode" to 2,
                                "chargingEndType" to 0,
                                "startTime" to buildCalendarStruct(startCal),
                                "stopTime" to buildCalendarStruct(stopCal)
                            )
                        )
                    )
                }
                else -> throw IllegalArgumentException("ไม่รองรับคำสั่ง $commandName")
            }

            // Commands are NEVER auto-retried (a duplicate could double-actuate)
            val resp = iovCall(region, path, body, token = tok, sensitiveVin = vin, isCommand = true)
            val codeStr = safeResultCode(resp.opt("code")) ?: ""
            if (codeStr == ERR_TOKEN_INVALID) {
                synchronized(refreshLock) {
                    val cur = loadSessionObj()
                    if (cur.optString("token", "") == tok) {
                        cur.put("expireTime", 0L)
                        saveSessionObj(cur)
                    }
                }
                throw GacNetworkOrResponseException("Token หมดอายุ กรุณากดซิงค์ใหม่อีกครั้งแล้วสั่งงานใหม่")
            }

            val explicitlyFalse = resp.has("success") && !resp.optBoolean("success", true)
            val accepted = resp.optBoolean("success", false) ||
                codeStr == "13001" ||
                (codeStr in SUCCESS_CODES && !explicitlyFalse)

            if (!accepted) {
                val reason = RESULT_REASONS[codeStr]
                val suffix = path.substringAfter("/access_gateway/", "")
                val hint = if (codeStr == "13005") CONDITIONS_13005_TH[suffix]?.let { " ($it)" } ?: "" else ""
                val detail = if (reason != null) "$reason (code $codeStr)" else "${extractMsg(resp)} / code $codeStr"
                return JSONObject().apply {
                    put("ok", false)
                    put("code", codeStr)
                    put("error", "รถปฏิเสธคำสั่ง: $detail$hint")
                }
            }

            JSONObject().apply {
                put("ok", true)
                put("command", commandName)
                put("code", codeStr)
                put("message", "ส่งคำสั่ง $commandName ไปยังรถเรียบร้อยแล้ว")
            }
        } catch (e: GacAuthExpiredException) {
            JSONObject().apply {
                put("ok", false)
                put("authExpired", true)
                put("error", e.message ?: "Session หมดอายุ กรุณาล็อกอินใหม่")
            }
        } catch (e: GacRateLimitedException) {
            JSONObject().apply {
                put("ok", false)
                put("rateLimited", true)
                put("retryAfterSec", e.retryAfterSec)
                put("error", e.message)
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
