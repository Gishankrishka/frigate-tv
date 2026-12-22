package com.frigate.tv.security

import android.content.Context
import android.provider.Settings
import android.util.Base64
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKeys
import com.frigate.tv.util.AppLogger
import java.security.KeyStore
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.io.ByteArrayInputStream
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.X509TrustManager

object SecurityInitializer {

    private const val MASTER_KEY_ALIAS = "frigate_tv_master_key"
    private const val PREF_NAME = "frigate_tv_secure_prefs"

    fun init(context: Context) {
        try {
            // Initialize EncryptedSharedPreferences master key
            val masterKeyAlias = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC)

            // Verify we can access encrypted preferences
            val prefs = EncryptedSharedPreferences.create(
                PREF_NAME,
                masterKeyAlias,
                context,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )

            // Verify master key works
            prefs.edit().putString("security_test", "ok").apply()
            val test = prefs.getString("security_test", "")
            if (test != "ok") {
                throw SecurityException("EncryptedSharedPreferences verification failed")
            }

            AppLogger.d("SecurityInitializer", "Encrypted preferences initialized successfully")

            // Set up default SSL context with system trust
            setupDefaultSSLContext()

        } catch (e: Exception) {
            AppLogger.e("SecurityInitializer", "Failed to initialize security", e)
            throw SecurityException("Security initialization failed", e)
        }
    }

    private fun setupDefaultSSLContext() {
        try {
            val sslContext = SSLContext.getInstance("TLS")
            val tmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm())
            tmf.init(null as KeyStore?)
            sslContext.init(null, tmf.trustManagers, null)
            SSLContext.setDefault(sslContext)
        } catch (e: Exception) {
            AppLogger.w("SecurityInitializer", "Failed to set default SSL context", e)
        }
    }

    fun createEncryptedPreferences(context: Context): android.content.SharedPreferences {
        val masterKeyAlias = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC)
        return EncryptedSharedPreferences.create(
            PREF_NAME,
            masterKeyAlias,
            context,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }
}

class SecureStorageImpl(private val context: Context) : SecureStorage {

    private val prefs by lazy { SecurityInitializer.createEncryptedPreferences(context) }

    override fun getString(key: String, defaultValue: String?): String? {
        return prefs.getString(key, defaultValue)
    }

    override fun putString(key: String, value: String?) {
        prefs.edit().putString(key, value).apply()
    }

    override fun getBoolean(key: String, defaultValue: Boolean): Boolean {
        return prefs.getBoolean(key, defaultValue)
    }

    override fun putBoolean(key: String, value: Boolean) {
        prefs.edit().putBoolean(key, value).apply()
    }

    override fun getInt(key: String, defaultValue: Int): Int {
        return prefs.getInt(key, defaultValue)
    }

    override fun putInt(key: String, value: Int) {
        prefs.edit().putInt(key, value).apply()
    }

    override fun getLong(key: String, defaultValue: Long): Long {
        return prefs.getLong(key, defaultValue)
    }

    override fun putLong(key: String, value: Long) {
        prefs.edit().putLong(key, value).apply()
    }

    override fun remove(key: String) {
        prefs.edit().remove(key).apply()
    }

    override fun clear() {
        prefs.edit().clear().apply()
    }

    override fun contains(key: String): Boolean {
        return prefs.contains(key)
    }

    override fun getAll(): Map<String, Any> {
        return prefs.all
    }
}

interface SecureStorage {
    fun getString(key: String, defaultValue: String?): String?
    fun putString(key: String, value: String?)
    fun getBoolean(key: String, defaultValue: Boolean): Boolean
    fun putBoolean(key: String, value: Boolean)
    fun getInt(key: String, defaultValue: Int): Int
    fun putInt(key: String, value: Int)
    fun getLong(key: String, defaultValue: Long): Long
    fun putLong(key: String, value: Long)
    fun remove(key: String)
    fun clear()
    fun contains(key: String): Boolean
    fun getAll(): Map<String, Any>
}

class CertificatePinner(private val secureStorage: SecureStorage) {

    val pinner: okhttp3.CertificatePinner
        get() {
            val builder = okhttp3.CertificatePinner.Builder()

            // Add system default pins
            // In production, add your Frigate server's certificate pins here
            // Format: "sha256/BASE64_ENCODED_SHA256_FINGERPRINT"

            // Example pins (replace with actual pins for your server)
            // builder.add("frigate.local", "sha256/AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=")

            // Load custom pins from secure storage
            val customPins = secureStorage.getString("cert_pins", "")?.split("|") ?: emptyList()
            for (pin in customPins) {
                val parts = pin.split("/", limit = 2)
                if (parts.size == 2) {
                    builder.add(parts[0], parts[1])
                }
            }

            return builder.build()
        }

    fun addPin(hostname: String, pin: String) {
        val current = secureStorage.getString("cert_pins", "") ?: ""
        val newPin = "$hostname/$pin"
        val pins = if (current.isEmpty()) newPin else "$current|$newPin"
        secureStorage.putString("cert_pins", pins)
    }

    fun removePin(hostname: String) {
        val current = secureStorage.getString("cert_pins", "") ?: ""
        val pins = current.split("|").filter { !it.startsWith("$hostname/") }.joinToString("|")
        secureStorage.putString("cert_pins", pins)
    }

    fun clearPins() {
        secureStorage.remove("cert_pins")
    }

    companion object {
        fun extractPinFromCertificate(cert: X509Certificate): String {
            val pubKey = cert.publicKey.encoded
            val sha256 = java.security.MessageDigest.getInstance("SHA-256").digest(pubKey)
            return "sha256/${Base64.encodeToString(sha256, Base64.NO_WRAP)}"
        }

        fun extractPinFromPem(pemString: String): String {
            val certFactory = CertificateFactory.getInstance("X.509")
            val cert = certFactory.generateCertificate(
                ByteArrayInputStream(pemString.trim().toByteArray())
            ) as X509Certificate
            return extractPinFromCertificate(cert)
        }
    }
}

class BackupAgent : android.app.backup.BackupAgent() {
    override fun onBackup(oldState: android.os.ParcelFileDescriptor?, data: android.os.ParcelFileDescriptor?, newState: android.os.ParcelFileDescriptor?) {
        // No backup - sensitive data should not be backed up
    }

    override fun onRestore(data: android.os.ParcelFileDescriptor?, appVersionCode: Int, newState: android.os.ParcelFileDescriptor?) {
        // No restore
    }
}