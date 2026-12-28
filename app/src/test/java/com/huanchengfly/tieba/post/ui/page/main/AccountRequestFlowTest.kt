package com.huanchengfly.tieba.post.ui.page.main

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Test

class AccountRequestFlowTest {
    @Test
    fun switchingAccountCancelsAnInFlightRefreshAndStartsTheNewOne() = runBlocking {
        withTimeout(4_000) {
            val account = MutableStateFlow<String?>("first")
            val pending = CompletableDeferred<Unit>()
            val started = CompletableDeferred<Unit>()
            val cancelled = CompletableDeferred<Unit>()
            val results = Channel<String?>(capacity = Channel.UNLIMITED)
            val job = launch {
                account.latestAccountRequests { uid ->
                    flow {
                        if (uid == "first") {
                            started.complete(Unit)
                            try {
                                pending.await()
                            } finally {
                                cancelled.complete(Unit)
                            }
                        }
                        emit(uid)
                    }
                }.collect { results.send(it) }
            }

            started.await()
            account.value = "second"
            cancelled.await()
            pending.complete(Unit)
            assertEquals("second", results.receive())
            account.value = null
            assertEquals(null, results.receive())
            job.cancel()
        }
    }
}
