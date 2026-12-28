package com.huanchengfly.tieba.post.ui.page.settings.sync

import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class WebDavTransportTest {
    private val endpoint = requireNotNull(WebDavEndpoint.create("https://storage.example/dav/", "example", "pass"))
    private val fileName = webDavFileName("101", WebDavCollection.FAVORITES)

    @Test
    fun restrictsCredentialDeliveryToAnExplicitHttpsEndpoint() {
        listOf(
            "http://storage.example/dav/",
            "https://someone:password@storage.example/dav/",
            "https://@storage.example/dav/",
            "https://storage.example/dav/?download=true",
            "https://storage.example/dav/#fragment",
            "https://storage.example\\other.example/dav/",
        ).forEach { assertNull(WebDavEndpoint.create(it, "example", "pass")) }
        assertNull(WebDavEndpoint.create("https://storage.example/", "wrong:user", "pass"))
        assertNull(WebDavEndpoint.create("https://storage.example/", "example", "\u0000pass"))

        val request = endpoint.request(fileName).build()
        assertEquals("https://storage.example/dav/$fileName", request.url.toString())
        assertFalse(request.url.toString().contains("pass"))
        assertNotEquals(fileName, webDavFileName("102", WebDavCollection.FAVORITES))
        assertNotEquals(fileName, webDavFileName("101", WebDavCollection.STICKERS))
    }

    @Test
    fun missingFileUsesExclusiveCreation() = runBlocking {
        val sent = mutableListOf<Request>()
        val transport = transport { request ->
            sent.add(request)
            request.reply(if (request.method == "GET") 404 else 201)
        }
        val remote = transport.fetch(fileName, 1024)
        assertNull(remote.bytes)
        transport.store(fileName, remote, "{}".encodeToByteArray())
        assertEquals(listOf("GET", "PUT"), sent.map { it.method })
        assertEquals("*", sent.last().header("If-None-Match"))
        assertNull(sent.last().header("If-Match"))
    }

    @Test
    fun etagConflictAndWeakTagDoNotCauseAnUnconditionalWrite() = runBlocking {
        val sent = mutableListOf<Request>()
        val transport = transport { request ->
            sent.add(request)
            if (request.method == "GET") request.reply(200, "{}", "\"first\"") else request.reply(412)
        }
        val remote = transport.fetch(fileName, 1024)
        assertArrayEquals("{}".encodeToByteArray(), remote.bytes)
        assertFailure(WebDavError.CONFLICT) { transport.store(fileName, remote, "{ }".encodeToByteArray()) }
        assertEquals("\"first\"", sent.last().header("If-Match"))
        assertFailure(WebDavError.UNSAFE_UPDATE) {
            transport.store(fileName, remote.copy(entityTag = "W/\"weak\""), "{ }".encodeToByteArray())
        }
        assertEquals(2, sent.size)
    }

    @Test
    fun rejectsRedirectAndOversizeBody() = runBlocking {
        var requests = 0
        val redirecting = transport { request ->
            requests++
            request.reply(302).newBuilder().header("Location", "https://other.example/file").build()
        }
        assertFailure(WebDavError.SERVER) { redirecting.fetch(fileName, 1024) }
        assertEquals(1, requests)
        val large = transport { request -> request.reply(200, "0123456789") }
        assertFailure(WebDavError.INVALID_DOCUMENT) { large.fetch(fileName, 4) }
    }

    @Test
    fun normalizesDirectoryPathWithoutChangingExistingFileNames() {
        val noSlash = requireNotNull(WebDavEndpoint.create("https://dav.jianguoyun.com/dav", "example", "pass"))
        assertEquals("https://dav.jianguoyun.com/dav/", noSlash.baseUrl.toString())
        assertEquals(
            "https://dav.jianguoyun.com/dav/$fileName",
            noSlash.request(fileName).build().url.toString(),
        )
        assertNotEquals(
            webDavFileName("101", WebDavCollection.FAVORITES),
            webDavFileName("101", WebDavCollection.SETTINGS),
        )
        assertEquals(
            webDavFileName("101", WebDavCollection.FAVORITES),
            noSlash.request(webDavFileName("101", WebDavCollection.FAVORITES)).build().url.pathSegments.last(),
        )
    }

    @Test
    fun propfindChecksDirectoryReadOnlyWithoutWritingFiles() = runBlocking {
        val sent = mutableListOf<Request>()
        val transport = transport { request ->
            sent.add(request)
            request.reply(207, "<d:multistatus xmlns:d=\"DAV:\"><d:response/></d:multistatus>")
        }
        transport.checkConnection()
        assertEquals(1, sent.size)
        assertEquals("PROPFIND", sent.single().method)
        assertEquals("0", sent.single().header("Depth"))
        assertEquals("https://storage.example/dav/", sent.single().url.toString())
        assertNotNull(sent.single().header("Authorization"))
        assertEquals(0, sent.count { it.method == "PUT" || it.method == "GET" })
    }

    @Test
    fun distinguishesMissingDirectoryCredentialsLockAndConflict() = runBlocking {
        for ((code, expected) in listOf(
            404 to WebDavError.DIRECTORY_MISSING,
            409 to WebDavError.DIRECTORY_MISSING,
            401 to WebDavError.UNAUTHORIZED,
            403 to WebDavError.UNAUTHORIZED,
            423 to WebDavError.LOCKED,
            412 to WebDavError.CONFLICT,
            500 to WebDavError.SERVER,
        )) {
            assertFailure(expected) { transport { it.reply(code) }.checkConnection() }
        }
        assertFailure(WebDavError.LOCKED) { transport { it.reply(423) }.fetch(fileName, 1024) }
        assertFailure(WebDavError.CONFLICT) { transport { it.reply(412) }.fetch(fileName, 1024) }
        assertFailure(WebDavError.DIRECTORY_MISSING) { transport { it.reply(409) }.fetch(fileName, 1024) }
        assertFailure(WebDavError.LOCKED) {
            val locked = transport { request ->
                if (request.method == "PUT") request.reply(423) else request.reply(200, "{}", "\"v1\"")
            }
            val remote = locked.fetch(fileName, 1024)
            locked.store(fileName, remote, "{}".encodeToByteArray())
        }
        val redirected = mutableListOf<Request>()
        assertFailure(WebDavError.SERVER) {
            transport { request ->
                redirected.add(request)
                request.reply(301).newBuilder().header("Location", "https://evil.example/").build()
            }.checkConnection()
        }
        assertEquals(1, redirected.size)
    }

    private suspend fun assertFailure(reason: WebDavError, block: suspend () -> Unit) {
        val failure = runCatching { block() }.exceptionOrNull() as? WebDavException
        assertEquals(reason, failure?.failure)
    }

    private fun transport(reply: (Request) -> Response): HttpWebDavTransport =
        HttpWebDavTransport(endpoint, OkHttpClient.Builder().addInterceptor { reply(it.request()) }.build())

    private fun Request.reply(code: Int, body: String = "", tag: String? = null): Response = Response.Builder()
        .request(this)
        .protocol(Protocol.HTTP_1_1)
        .code(code)
        .message("fixture")
        .body(body.toResponseBody())
        .apply { tag?.let { header("ETag", it) } }
        .build()
}
