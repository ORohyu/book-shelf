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

    // 部分版本的 data 接口不返回 cover，用搜索接口的 cover_i 兜底
    // https://openlibrary.org/search.json?isbn=xxx&fields=cover_i&limit=1
    @GET("search.json")
    suspend fun searchCoverId(
        @Query("isbn") isbn: String,
        @Query("fields") fields: String = "cover_i",
        @Query("limit") limit: Int = 1
    ): CoverSearchResponse
}
