package com.ORohyu.bookshelf.data.network

// {
//   "ISBN:9780140328721": {
//     "title": "Fantastic Mr. Fox",
//     "authors": [{ "name": "Roald Dahl", "url": "..." }],
//     "number_of_pages": 96,
//     "cover": {
//       "small": "https://covers.openlibrary.org/b/id/240727-S.jpg",
//       "medium": "https://covers.openlibrary.org/b/id/240727-M.jpg",
//       "large": "https://covers.openlibrary.org/b/id/240727-L.jpg"
//     }
//   }
// }
data class OpenLibraryBook(
    val title: String? = null,
    val authors: List<OpenLibraryAuthor>? = null,
    val cover: OpenLibraryCover? = null,
    @com.google.gson.annotations.SerializedName("number_of_pages")
    val numberOfPages: Int? = null
)

data class OpenLibraryAuthor(
    val name: String? = null
)

data class OpenLibraryCover(
    val small: String? = null,
    val medium: String? = null,
    val large: String? = null
)

data class CoverSearchResponse(
    val docs: List<CoverSearchDoc>? = null
)

data class CoverSearchDoc(
    @com.google.gson.annotations.SerializedName("cover_i")
    val coverId: Long? = null
)
