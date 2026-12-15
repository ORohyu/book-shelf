package com.ORohyu.bookshelf.data.network

import com.google.gson.JsonElement

data class OpenLibraryBook(
    val title: String? = null,
    val authors: List<OpenLibraryAuthor>? = null,
    val cover: OpenLibraryCover? = null,
    @com.google.gson.annotations.SerializedName("number_of_pages")
    val numberOfPages: Int? = null,
    val excerpts: List<OpenLibraryExcerpt>? = null,
    val notes: JsonElement? = null,
    val subjects: List<OpenLibrarySubject>? = null
)

data class OpenLibraryAuthor(
    val name: String? = null
)

data class OpenLibraryCover(
    val small: String? = null,
    val medium: String? = null,
    val large: String? = null
)

data class OpenLibraryExcerpt(
    val text: String? = null
)

data class OpenLibrarySubject(
    val name: String? = null
)

data class CoverSearchResponse(
    val docs: List<CoverSearchDoc>? = null
)

data class CoverSearchDoc(
    @com.google.gson.annotations.SerializedName("cover_i")
    val coverId: Long? = null,
    @com.google.gson.annotations.SerializedName("first_sentence")
    val firstSentence: JsonElement? = null
)
