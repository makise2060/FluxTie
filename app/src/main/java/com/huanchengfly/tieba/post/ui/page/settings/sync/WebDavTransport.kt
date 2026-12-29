package com.huanchengfly.tieba.post.ui.page.settings.sync

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.Credentials
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okio.Buffer
import okio.ByteString.Companion.encodeUtf8
import java.io.IOException
import java.util.concurrent.TimeUnit

internal enum class WebDavError {
    INVALID_CONFIGURATION,
    UNAUTHORIZED,
    DIRECTORY_MISSING,
    LOCKED,
    NETWORK,
    SERVER,
    REMOTE_BACKUP_MISSING,
    CONFLICT,
    UNSAFE_UPDATE,
    INVALID_DOCUMENT,
    WIFI_REQUIRED,
    ACCOUNT_CHANGED,
    LOCAL_STORAGE,
}

internal class WebDavException(val failure: WebDavError) : IOException(failure.name)

internal class WebDavEndpoint private constructor(
    val baseUrl: HttpUrl,
    private val authorization: String,
) {
    fun request(fileName: String? = null): Request.Builder {
        require(fileName == null || fileName.matches(Regex("[a-z0-9-]+[.]json")))
        val url = if (fileName == null) baseUrl else baseUrl.newBuilder().addPathSegment(fileName).build()
        return Request.Builder()
            .url(url)
            .header("Authorization", authorization)
    }

    companion object {
        fun create(address: String, userName: String, password: String): WebDavEndpoint? {
            val raw = address.trim()
            if (!raw.startsWith("https://", ignoreCase = true) || raw.length > 2048) return null
            if (raw.any { it.isISOControl() || it == '\\' }) return null
            val authority = raw.substringAfter("://").substringBefore('/')
            if ('@' in authority) return null
            val url = raw.toHttpUrlOrNull() ?: return null
            if (url.query != null || url.fragment != null || url.username.isNotEmpty() || url.password.isNotEmpty()) {
                return null
            }
            val user = userName.trim()
            if (user.isBlank() || password.isEmpty() || user.length > 256 || password.length > 1024) return null
            if (user.any { it == ':' || it.isISOControl() } || password.any { it.isISOControl() }) return null
            val directoryUrl = if (url.encodedPath.endsWith('/')) url else url.newBuilder().addPathSegment("").build()
            return WebDavEndpoint(directoryUrl, Credentials.basic(user, password, Charsets.UTF_8))
        }
    }
}

internal enum class WebDavCollection(val suffix: String) {
    FAVORITES("favorites"),
    STICKERS("stickers"),
    SETTINGS("settings"),
}

internal fun webDavFileName(uid: String, collection: WebDavCollection): String {
    if (uid == WebDavScope.LOCAL) {
        require(collection == WebDavCollection.SETTINGS)
        return "fluxtie-local-settings-v1.json"
    }
    require(WebDavScope.isAccount(uid))
    val ownerKey = uid.encodeUtf8().sha256().hex()
    return "fluxtie-$ownerKey-${collection.suffix}-v1.json"
}

internal data class WebDavRemoteFile(val bytes: ByteArray?, val entityTag: String?)

internal interface WebDavTransport {
    suspend fun checkConnection() {}
    suspend fun fetch(fileName: String, maxBytes: Int): WebDavRemoteFile
    suspend fun store(fileName: String, previous: WebDavRemoteFile, payload: ByteArray)
}

internal class HttpWebDavTransport(
    private val endpoint: WebDavEndpoint,
    client: OkHttpClient = defaultClient,
) : WebDavTransport {
    private val client = client.newBuilder()
        .followRedirects(false)
        .followSslRedirects(false)
        .retryOnConnectionFailure(false)
        .build()

    override suspend fun checkConnection() {
        val body = PROPFIND_BODY.toRequestBody("application/xml; charset=utf-8".toMediaType())
        val request = endpoint.request()
            .header("Depth", "0")
            .header("Content-Type", "application/xml; charset=utf-8")
            .method("PROPFIND", body)
            .build()
        execute(request) { response ->
            when {
                response.code in 200..299 -> Unit
                response.code == 404 || response.code == 409 -> throw WebDavException(WebDavError.DIRECTORY_MISSING)
                else -> throw response.syncFailure()
            }
        }
    }

    override suspend fun fetch(fileName: String, maxBytes: Int): WebDavRemoteFile =
        execute(endpoint.request(fileName).header("Accept", "application/json").get().build()) { response ->
            when (response.code) {
                404 -> WebDavRemoteFile(null, null)
                200 -> {
                    val body = response.body
                    if (body.contentLength() > maxBytes) throw WebDavException(WebDavError.INVALID_DOCUMENT)
                    val buffer = Buffer()
                    val source = body.source()
                    while (buffer.size <= maxBytes) {
                        if (source.read(buffer, (maxBytes.toLong() + 1 - buffer.size).coerceAtMost(8192L)) == -1L) break
                    }
                    if (buffer.size > maxBytes) throw WebDavException(WebDavError.INVALID_DOCUMENT)
                    WebDavRemoteFile(buffer.readByteArray(), response.header("ETag"))
                }

                else -> throw response.syncFailure()
            }
        }

    override suspend fun store(fileName: String, previous: WebDavRemoteFile, payload: ByteArray) {
        currentCoroutineContext().ensureActive()
        val request = endpoint.request(fileName).put(payload.toRequestBody(jsonType))
        if (previous.bytes == null) {
            request.header("If-None-Match", "*")
        } else {
            val tag = previous.entityTag?.takeIf(::isStrongEntityTag)
                ?: throw WebDavException(WebDavError.UNSAFE_UPDATE)
            request.header("If-Match", tag)
        }
        execute(request.build()) { response ->
            if (response.code !in 200..299) throw response.syncFailure()
        }
    }

    private suspend fun <Payload> execute(request: Request, read: (Response) -> Payload): Payload =
        suspendCancellableCoroutine { continuation ->
            val call = client.newCall(request)
            continuation.invokeOnCancellation { call.cancel() }
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, exception: IOException) {
                    if (!continuation.isActive) return
                    if (call.isCanceled()) {
                        continuation.resumeWith(Result.failure(CancellationException("WebDAV request cancelled")))
                    } else {
                        continuation.resumeWith(Result.failure(WebDavException(WebDavError.NETWORK)))
                    }
                }

                override fun onResponse(call: Call, response: Response) {
                    if (!continuation.isActive) {
                        response.close()
                        return
                    }
                    val outcome = runCatching { response.use(read) }.recoverCatching { error ->
                        when {
                            error is CancellationException -> throw error
                            error is WebDavException -> throw error
                            else -> throw WebDavException(WebDavError.NETWORK)
                        }
                    }
                    continuation.resumeWith(outcome)
                }
            })
        }

    private fun Response.syncFailure() = WebDavException(
        when (code) {
            401, 403 -> WebDavError.UNAUTHORIZED
            409 -> WebDavError.DIRECTORY_MISSING
            412 -> WebDavError.CONFLICT
            423 -> WebDavError.LOCKED
            else -> WebDavError.SERVER
        }
    )

    private companion object {
        val jsonType = "application/json; charset=utf-8".toMediaType()
        val defaultClient = OkHttpClient.Builder().callTimeout(35, TimeUnit.SECONDS).build()
        const val PROPFIND_BODY = """<?xml version="1.0" encoding="utf-8"?><d:propfind xmlns:d="DAV:"><d:prop><d:displayname/><d:resourcetype/></d:prop></d:propfind>"""
    }
}

internal fun isStrongEntityTag(value: String): Boolean =
    value.length in 2..256 && value.first() == '"' && value.last() == '"' &&
        value.substring(1, value.lastIndex).none { it == '"' || it.isWhitespace() || it.isISOControl() }
