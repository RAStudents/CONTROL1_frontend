package studio.acmenra.control.core.network.auth

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import kotlinx.serialization.json.Json
import org.koin.core.scope.Scope
import studio.acmenra.control.core.network.model.TokenPair
import java.io.File
import java.io.FileNotFoundException
import java.security.GeneralSecurityException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

internal actual fun Scope.platformTokenStorage(): TokenStorage = AndroidTokenStorage(get<Context>())

private class AndroidTokenStorage(
    context: Context,
) : TokenStorage {
    private val file = AtomicFile(File(context.noBackupFilesDir, "session.gcm"))
    private val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }

    init {
        val legacy = SettingsTokenStorage()
        val previous = legacy.getTokens()
        if (previous != null && getTokens() == null) saveTokens(previous)
        legacy.clear()
    }

    @Synchronized
    override fun getTokens(): TokenPair? {
        val bytes =
            try {
                file.readFully()
            } catch (_: FileNotFoundException) {
                return null
            }
        if (bytes.size <= IV_BYTES) {
            clear()
            return null
        }
        return try {
            val key = keyStore.getKey(KEY_ALIAS, null) as? SecretKey ?: return null
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, bytes, 0, IV_BYTES))
            val plaintext = cipher.doFinal(bytes, IV_BYTES, bytes.size - IV_BYTES)
            Json.decodeFromString<TokenPair>(plaintext.decodeToString()).takeIf { it.isValid() }
        } catch (_: GeneralSecurityException) {
            clear()
            null
        } catch (_: IllegalArgumentException) {
            clear()
            null
        }
    }

    @Synchronized
    override fun saveTokens(tokens: TokenPair) {
        require(tokens.isValid())
        val key = keyStore.getKey(KEY_ALIAS, null) as? SecretKey ?: generateKey()
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        check(cipher.iv.size == IV_BYTES)
        val ciphertext = cipher.doFinal(Json.encodeToString(TokenPair.serializer(), tokens).encodeToByteArray())
        val output = file.startWrite()
        try {
            output.write(cipher.iv)
            output.write(ciphertext)
            file.finishWrite(output)
        } catch (error: Throwable) {
            file.failWrite(output)
            throw error
        }
    }

    @Synchronized
    override fun clear() {
        file.delete()
    }

    private fun generateKey(): SecretKey {
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        val params =
            KeyGenParameterSpec
                .Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build()
        generator.init(params)
        return generator.generateKey()
    }

    private companion object {
        const val KEY_ALIAS = "control.session.aes"
        const val IV_BYTES = 12
        const val TRANSFORMATION = "AES/GCM/NoPadding"
    }
}
