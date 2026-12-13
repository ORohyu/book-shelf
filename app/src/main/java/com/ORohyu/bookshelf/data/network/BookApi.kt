package com.ORohyu.bookshelf.data.network

import retrofit2.http.GET
import retrofit2.http.Query

interface BookApi {
    // 请求地址类似：
    // https://openlibrary.org/api/books?bibkeys=ISBN:9780140328721&format=json&jscmd=data
    @GET("api/books")
    suspend fun searchByIsbn(
        @Query("bibkeys") bibkey: String,
        @Query("format") format: String = "json",
        @Query("jscmd") jscmd: String = "data"
    ): Map<String, OpenLibraryBook>
}
