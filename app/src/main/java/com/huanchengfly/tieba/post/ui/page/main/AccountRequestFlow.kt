package com.huanchengfly.tieba.post.ui.page.main

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest

@OptIn(ExperimentalCoroutinesApi::class)
internal fun <Change> Flow<String?>.latestAccountRequests(
    requests: (String?) -> Flow<Change>,
): Flow<Change> = distinctUntilChanged().flatMapLatest(requests).buffer(0)
