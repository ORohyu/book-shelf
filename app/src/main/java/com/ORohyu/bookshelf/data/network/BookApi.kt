package com.ORohyu.bookshelf.data.network

import retrofit2.http.GET
import retrofit2.http.Query

interface BookApi {
    // 请求地址类似：
    // https://www.googleapis.com/books/v1/volumes?q=isbn:9787536692930
    @GET("books/v1/volumes")
    suspend fun searchByIsbn(@Query("q") query: String): BooksResponse
}
