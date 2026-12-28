package com.huanchengfly.tieba.post.utils

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import kotlinx.coroutines.CoroutineScope
import com.huanchengfly.tieba.post.dataStore
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.launch
import java.io.IOException

internal object PrivacyNotice {
    private const val VERSION = 1
    private val acceptedVersion = intPreferencesKey("privacy_notice_version")
    private val currentDecision = MutableStateFlow<Boolean?>(null)
    val decision = currentDecision.asStateFlow()

    fun observe(context: Context, scope: CoroutineScope) {
        scope.launch { decisions(context).collect { currentDecision.value = it } }
    }

    fun acknowledges(version: Int?): Boolean = version != null && version >= VERSION

    fun decisions(context: Context): Flow<Boolean> = context.dataStore.data
        .retryWhen { error, _ ->
            if (error !is IOException) return@retryWhen false
            emit(emptyPreferences())
            delay(1500)
            true
        }
        .map { acknowledges(it[acceptedVersion]) }
        .distinctUntilChanged()

    suspend fun awaitAcceptance() {
        decision.first { it == true }
    }

    suspend fun accept(context: Context) {
        context.dataStore.edit { if (!acknowledges(it[acceptedVersion])) it[acceptedVersion] = VERSION }
    }
}
