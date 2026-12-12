package com.ORohyu.bookshelf.data.network

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object RetrofitClient {
    private const val BASE_URL = "https://www.googleapis.com/"
    private const val TIMEOUT_SECONDS = 3L

    // 断网或弱网时快速失败，避免扫码添加一直卡在 Loading
    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            // callTimeout 兜住 DNS 解析、重定向等零碎耗时，保证整次请求不会超过 3 秒
            .callTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .writeTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .build()
    }

    val api: BookApi by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(BookApi::class.java)
    }
}
