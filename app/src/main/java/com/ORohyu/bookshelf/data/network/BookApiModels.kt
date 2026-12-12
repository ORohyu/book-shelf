package com.ORohyu.bookshelf.data.network

// Google Books 返回结构：
// {
//   "totalItems": 1,
//   "items": [
//     { "volumeInfo": {
//         "title": "活着",
//         "authors": ["余华"],
//         "pageCount": 191,
//         "imageLinks": { "thumbnail": "http://books.google.com/books/..." }
//     } }
//   ]
// }
data class BooksResponse(
    val totalItems: Int? = null,
    val items: List<BookItem>? = null
)

data class BookItem(
    val volumeInfo: VolumeInfo? = null
)

data class VolumeInfo(
    val title: String? = null,
    val authors: List<String>? = null,
    val imageLinks: ImageLinks? = null,
    val pageCount: Int? = null
)

data class ImageLinks(
    val thumbnail: String? = null,
    val smallThumbnail: String? = null
)
