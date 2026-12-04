package com.dawn.aurora.api

import com.dawn.aurora.api.retrofit.NullOnEmptyConverterFactory
import com.dawn.aurora.api.retrofit.adapter.DeferredCallAdapterFactory
import com.dawn.aurora.api.retrofit.converter.gson.GsonConverterFactory
import com.dawn.aurora.api.retrofit.interceptors.CommonHeaderInterceptor
import com.dawn.aurora.api.retrofit.interfaces.LiteApiInterface
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import retrofit2.Retrofit

object LiteApi {
    private val connectionPool = ConnectionPool()

    val instance: LiteApiInterface by lazy {
        Retrofit.Builder()
            .baseUrl("https://github.com/")
            .addCallAdapterFactory(DeferredCallAdapterFactory())
            .addConverterFactory(NullOnEmptyConverterFactory())
            .addConverterFactory(GsonConverterFactory.create())
            .client(OkHttpClient.Builder().apply {
                addInterceptor(
                    CommonHeaderInterceptor(
                        Header.USER_AGENT to { System.getProperty("http.agent") },
                    )
                )
                connectionPool(connectionPool)
            }.build())
            .build()
            .create(LiteApiInterface::class.java)
    }
}