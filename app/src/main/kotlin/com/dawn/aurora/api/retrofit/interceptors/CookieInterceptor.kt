package com.dawn.aurora.api.retrofit.interceptors

import com.dawn.aurora.App
import com.dawn.aurora.utils.ClientUtils
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import okhttp3.Interceptor
import okhttp3.Response

object CookieInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val response = chain.proceed(chain.request())

        val cookies = response.headers("Set-Cookie")
        if (cookies.isNotEmpty()) {
            cookies.forEach {
                val cookieName = it.substringBefore("=")
                val cookieValue = it.substringAfter("=").substringBefore(";")
                if (cookieName.equals(
                        "BAIDUID",
                        ignoreCase = true
                    ) && ClientUtils.baiduId.isNullOrEmpty()
                ) {
                    MainScope().launch {
                        ClientUtils.saveBaiduId(App.INSTANCE, cookieValue)
                    }
                }
            }
        }

        return response
    }
}