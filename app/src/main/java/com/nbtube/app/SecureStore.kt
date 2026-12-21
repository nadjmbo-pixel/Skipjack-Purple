package com.nbtube.app

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Small encrypted key-value store for the Google session. Values are AES-256-GCM
 * encrypted with a key that lives in the Android Keystore (never in app storage), so the
 * cookies on disk are useless without this device's hardware-backed key.
 */
class SecureStore(context: Context, private val name: String) {
    private val prefs = context.getSharedPreferences(name, Context.MODE_PRIVATE)

    fun put(key: String, value: String?) {
        if (value == null) {
            prefs.edit().remove(key).apply()
            return
        }
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val sealed = cipher.iv + cipher.doFinal(value.toByteArray(Charsets.UTF_8))
        prefs.edit().putString(key, Base64.encodeToString(sealed, Base64.NO_WRAP)).apply()
    }

    /** Null if absent, or if it can't be decrypted (e.g. the key was reset) — treated as signed out. */
    fun get(key: String): String? {
        val stored = prefs.getString(key, null) ?: return null
        return runCatching {
            val sealed = Base64.decode(stored, Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(128, sealed, 0, IV_BYTES))
            String(cipher.doFinal(sealed, IV_BYTES, sealed.size - IV_BYTES), Charsets.UTF_8)
        }.getOrElse {
            // Never delete what can't be decrypted right now: the Keystore can be briefly unavailable
            // (a reboot, a data restore). Deleting it here is what signed people out for good.
            AppLog.w("MyTube", "secure store '$name': '$key' couldn't be read back; keeping it", it)
            null
        }
    }

    fun clear() = prefs.edit().clear().apply()

    private fun secretKey(): SecretKey = cachedKey ?: synchronized(this) {
        cachedKey ?: loadSecretKey().also { cachedKey = it }
    }

    private fun loadSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE).apply { load(null) }
        (keyStore.getEntry(ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE).apply {
            init(
                KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .build(),
            )
        }.generateKey()
    }

    private companion object {
        const val KEYSTORE = "AndroidKeyStore"
        const val ALIAS = "skipjack_account"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV_BYTES = 12
        /** Both stores share [ALIAS]; keep the Keystore handle instead of reopening AndroidKeyStore per value. */
        @Volatile var cachedKey: SecretKey? = null
    }
}
