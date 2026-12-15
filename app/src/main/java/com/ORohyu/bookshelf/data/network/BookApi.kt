package com.ORohyu.bookshelf.data.network

import retrofit2.http.GET
import retrofit2.http.Query

interface BookApi {
    // https://openlibrary.org/api/books?bibkeys=ISBN:9780140328721&format=json&jscmd=data
    @GET("api/books")
    suspend fun searchByIsbn(
        @Query("bibkeys") bibkey: String,
        @Query("format") format: String = "json",
        @Query("jscmd") jscmd: String = "data"
    ): Map<String, OpenLibraryBook>

    // https://openlibrary.org/search.json?isbn=xxx&fields=cover_i,first_sentence&limit=1
    @GET("search.json")
    suspend fun searchBookExtras(
        @Query("isbn") isbn: String,
        @Query("fields") fields: String = "cover_i,first_sentence",
        @Query("limit") limit: Int = 1
    ): CoverSearchResponse
}
