package com.ORohyu.bookshelf.data.network

import retrofit2.http.GET
import retrofit2.http.Query

interface BookApi {
    // 请求地址类似：https://api.vvhan.com/api/book?isbn=9787536692930
    @GET("api/book")
    suspend fun searchByIsbn(@Query("isbn") isbn: String): BookResponse
}
