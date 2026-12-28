package com.huanchengfly.tieba.post.ui.page.settings.sync

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

@Serializable
internal class WebDavProfile(
    val address: String,
    val userName: String,
    val password: String,
    val wifiOnly: Boolean = true,
    val automatic: Boolean = false,
    val syncStickers: Boolean = false,
) {
    fun endpoint() = WebDavEndpoint.create(address, userName, password)

    fun matchesFormEndpoint(address: String, userName: String): Boolean =
        this.address == address.trim() && this.userName == userName.trim()

    fun sameConfigurationAs(other: WebDavProfile?): Boolean = other != null &&
        address == other.address && userName == other.userName && password == other.password &&
        wifiOnly == other.wifiOnly && automatic == other.automatic && syncStickers == other.syncStickers
}

internal fun webDavProfileFromForm(
    address: String,
    userName: String,
    password: String,
    wifiOnly: Boolean,
    automatic: Boolean,
    syncStickers: Boolean,
    saved: WebDavProfile?,
): WebDavProfile? {
    val secret = password.ifEmpty { saved?.takeIf { it.matchesFormEndpoint(address, userName) }?.password.orEmpty() }
    return WebDavProfile(address.trim(), userName.trim(), secret, wifiOnly, automatic, syncStickers)
        .takeIf { it.endpoint() != null }
}

internal object WebDavProfiles {
    private const val KEY_ALIAS = "fluxtie_webdav_profile_v1"
    private const val HEADER_VERSION: Byte = 1
    private const val IV_BYTES = 12
    private const val MAX_BYTES = 8192L
    private val lock = Mutex()
    private val revision = MutableStateFlow(0L)
    val revisions = revision.asStateFlow()

    suspend fun read(context: Context, uid: String): WebDavProfile? = lock.withLock {
        withContext(Dispatchers.IO) {
            val saved = profileFile(context, uid)
            if (!saved.baseFile.exists()) return@withContext null
            check(saved.baseFile.length() in (IV_BYTES + 2).toLong()..MAX_BYTES)
            val bytes = saved.readFully()
            check(bytes.size > IV_BYTES + 1 && bytes[0] == HEADER_VERSION)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, secretKey(create = false), GCMParameterSpec(128, bytes, 1, IV_BYTES))
            cipher.updateAAD(ownerData(uid))
            Json.decodeFromString<WebDavProfile>(cipher.doFinal(bytes, IV_BYTES + 1, bytes.size - IV_BYTES - 1).decodeToString())
        }
    }

    suspend fun write(context: Context, uid: String, profile: WebDavProfile) = lock.withLock {
        require(profile.endpoint() != null)
        withContext(Dispatchers.IO) {
            val file = profileFile(context, uid)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, secretKey(create = true))
            cipher.updateAAD(ownerData(uid))
            check(cipher.iv.size == IV_BYTES)
            val payload = byteArrayOf(HEADER_VERSION) + cipher.iv + cipher.doFinal(Json.encodeToString(profile).encodeToByteArray())
            check(payload.size <= MAX_BYTES)
            val stream = file.startWrite()
            try {
                stream.write(payload)
                file.finishWrite(stream)
            } catch (error: Exception) {
                file.failWrite(stream)
                throw error
            }
            revision.update { it + 1 }
        }
    }

    suspend fun clear(context: Context, uid: String) = lock.withLock {
        withContext(Dispatchers.IO) { profileFile(context, uid).delete() }
        revision.update { it + 1 }
    }

    private fun profileFile(context: Context, uid: String): AtomicFile {
        require(uid.length in 1..24 && uid.all { it in '0'..'9' })
        return AtomicFile(File(context.noBackupFilesDir, "webdav/profile-$uid"))
    }

    private fun ownerData(uid: String) = "fluxtie/webdav/v1/$uid".encodeToByteArray()

    private fun secretKey(create: Boolean): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        check(create)
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply {
            init(
                KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .build()
            )
        }.generateKey()
    }
}
