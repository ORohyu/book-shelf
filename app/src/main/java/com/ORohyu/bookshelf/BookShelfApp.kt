package com.ORohyu.bookshelf

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class BookShelfApp : Application(), ImageLoaderFactory {

    // 国内/国外图床访问较慢，给 Coil 单独放宽超时（Retrofit 的 3 秒超时不受影响）
    private val imageOkHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    override fun newImageLoader(): ImageLoader =
        ImageLoader.Builder(this)
            .okHttpClient(imageOkHttpClient)
            .crossfade(true)
            .build()
}
