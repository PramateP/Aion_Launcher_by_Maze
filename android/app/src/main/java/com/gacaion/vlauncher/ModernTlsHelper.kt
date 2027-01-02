package com.gacaion.vlauncher

import android.content.Context
import android.util.Log
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.Socket
import java.security.KeyStore
import java.security.cert.CertificateException
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory
import javax.net.ssl.TrustManager
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.X509TrustManager

/**
 * Supplemental TLS helper for Android AI Boxes with outdated `/system/etc/security/cacerts`.
 *
 * GAC International rotated `*.gac-international.com` to GlobalSign GCC E46 / Root E46 on
 * Dec 28, 2026 without a legacy cross-sign. Older AI Box firmware lacks GlobalSign Root E46
 * (and sometimes GlobalSign R46/R5 or ISRG Root X1/X2), causing `SSLHandshakeException`.
 *
 * Uses a strict Composite X509TrustManager: system trust anchors first, then the 5 bundled
 * public Root CAs in `res/raw/`. Full X.509 chain, expiry, signature, and HTTPS hostname
 * verification remain strictly enforced (never trust-all).
 */
object ModernTlsHelper {
    private const val TAG = "ModernTls"

    private val BUNDLED_ROOT_RES = intArrayOf(
        R.raw.globalsign_root_e46,
        R.raw.globalsign_root_r46,
        R.raw.globalsign_ecc_root_r5,
        R.raw.isrg_root_x1,
        R.raw.isrg_root_x2
    )

    @Volatile
    private var cachedSocketFactory: SSLSocketFactory? = null

    fun configure(conn: HttpURLConnection, context: Context) {
        if (conn !is HttpsURLConnection) return
        try {
            val sf = getOrCreateSocketFactory(context.applicationContext)
            if (sf != null) {
                conn.sslSocketFactory = sf
            }
        } catch (t: Throwable) {
            Log.w(TAG, "Unable to apply ModernTlsHelper socket factory: ${t.javaClass.simpleName}")
        }
    }

    private fun getOrCreateSocketFactory(appContext: Context): SSLSocketFactory? {
        cachedSocketFactory?.let { return it }
        synchronized(this) {
            cachedSocketFactory?.let { return it }
            return try {
                val systemTm = defaultTrustManager(null)
                val extraTm = loadBundledTrustManager(appContext)
                val compositeTm = CompositeX509TrustManager(systemTm, extraTm)
                val sslContext = SSLContext.getInstance("TLS").apply {
                    init(null, arrayOf<TrustManager>(compositeTm), null)
                }
                val modernFactory = ModernProtocolSocketFactory(sslContext.socketFactory)
                cachedSocketFactory = modernFactory
                modernFactory
            } catch (t: Throwable) {
                Log.w(TAG, "Failed to initialize composite TLS context: ${t.message}")
                null
            }
        }
    }

    private fun defaultTrustManager(keyStore: KeyStore?): X509TrustManager {
        val tmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm())
        tmf.init(keyStore)
        return tmf.trustManagers.filterIsInstance<X509TrustManager>().firstOrNull()
            ?: throw IllegalStateException("No X509TrustManager available")
    }

    private fun loadBundledTrustManager(appContext: Context): X509TrustManager {
        val ks = KeyStore.getInstance(KeyStore.getDefaultType()).apply { load(null, null) }
        val cf = CertificateFactory.getInstance("X.509")
        BUNDLED_ROOT_RES.forEachIndexed { idx, resId ->
            appContext.resources.openRawResource(resId).use { input ->
                val cert = cf.generateCertificate(input)
                ks.setCertificateEntry("bundled_root_$idx", cert)
            }
        }
        return defaultTrustManager(ks)
    }

    private class CompositeX509TrustManager(
        private val primary: X509TrustManager,
        private val supplemental: X509TrustManager
    ) : X509TrustManager {
        override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) {
            primary.checkClientTrusted(chain, authType)
        }

        override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {
            try {
                primary.checkServerTrusted(chain, authType)
            } catch (primaryErr: CertificateException) {
                try {
                    supplemental.checkServerTrusted(chain, authType)
                } catch (_: CertificateException) {
                    throw primaryErr
                }
            }
        }

        override fun getAcceptedIssuers(): Array<X509Certificate> =
            primary.acceptedIssuers + supplemental.acceptedIssuers
    }

    private class ModernProtocolSocketFactory(
        private val delegate: SSLSocketFactory
    ) : SSLSocketFactory() {
        override fun getDefaultCipherSuites(): Array<String> = delegate.defaultCipherSuites
        override fun getSupportedCipherSuites(): Array<String> = delegate.supportedCipherSuites

        override fun createSocket(s: Socket?, host: String?, port: Int, autoClose: Boolean): Socket =
            enableModernProtocols(delegate.createSocket(s, host, port, autoClose))

        override fun createSocket(host: String?, port: Int): Socket =
            enableModernProtocols(delegate.createSocket(host, port))

        override fun createSocket(host: String?, port: Int, localHost: InetAddress?, localPort: Int): Socket =
            enableModernProtocols(delegate.createSocket(host, port, localHost, localPort))

        override fun createSocket(host: InetAddress?, port: Int): Socket =
            enableModernProtocols(delegate.createSocket(host, port))

        override fun createSocket(address: InetAddress?, port: Int, localAddress: InetAddress?, localPort: Int): Socket =
            enableModernProtocols(delegate.createSocket(address, port, localAddress, localPort))

        private fun enableModernProtocols(socket: Socket): Socket {
            if (socket is SSLSocket) {
                val supported = socket.supportedProtocols.toSet()
                val desired = listOf("TLSv1.3", "TLSv1.2").filter { it in supported }
                if (desired.isNotEmpty()) {
                    val merged = (socket.enabledProtocols.toList() + desired).distinct()
                    socket.enabledProtocols = merged.filter { it in supported }.toTypedArray()
                }
            }
            return socket
        }
    }
}
