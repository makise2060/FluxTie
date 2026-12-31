package com.huanchengfly.tieba.post.utils

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.huanchengfly.tieba.post.App
import com.huanchengfly.tieba.post.api.TiebaApi
import com.huanchengfly.tieba.post.dataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

object ClientUtils {
    private const val CLIENT_ID = "client_id"
    private const val SAMPLE_ID = "sample_id"
    private const val BAIDU_ID = "baidu_id"
    private const val ACTIVE_TIMESTAMP = "active_timestamp"

    private val clientIdKey by lazy { stringPreferencesKey(CLIENT_ID) }
    private val sampleIdKey by lazy { stringPreferencesKey(SAMPLE_ID) }
    private val baiduIdKey by lazy { stringPreferencesKey(BAIDU_ID) }
    private val activeTimestampKey by lazy { longPreferencesKey(ACTIVE_TIMESTAMP) }

    var clientId: String? = null
    var sampleId: String? = null
    var baiduId: String? = null
    var activeTimestamp: Long = System.currentTimeMillis()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun init(context: Context) {
        val appContext = context.applicationContext
        scope.launch {
            runCatching {
                val preferences = appContext.dataStore.data.first()
                clientId = preferences[clientIdKey]
                sampleId = preferences[sampleIdKey]
                baiduId = preferences[baiduIdKey]
                activeTimestamp = preferences[activeTimestampKey] ?: System.currentTimeMillis()
                sync(appContext)
            }.onFailure { error ->
                android.util.Log.w("ClientUtils", "ClientUtils.init failed", error)
            }
        }
    }

    suspend fun saveBaiduId(context: Context, id: String) {
        baiduId = id
        runCatching {
            context.dataStore.edit {
                it[baiduIdKey] = id
            }
        }
    }

    suspend fun setActiveTimestamp() {
        activeTimestamp = System.currentTimeMillis()
        runCatching {
            App.INSTANCE.dataStore.edit {
                it[activeTimestampKey] = activeTimestamp
            }
        }
    }

    private suspend fun save(context: Context, clientId: String, sampleId: String) {
        context.dataStore.edit {
            it[clientIdKey] = clientId
            it[sampleIdKey] = sampleId
        }
    }

    private suspend fun sync(context: Context) {
        TiebaApi.getInstance()
            .syncFlow(clientId)
            .catch { it.printStackTrace() }
            .collect {
                clientId = it.client.clientId
                sampleId = it.wlConfig.sampleId
                save(context, it.client.clientId, it.wlConfig.sampleId)
            }
    }
}
