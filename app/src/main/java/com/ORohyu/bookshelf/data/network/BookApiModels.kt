package com.ORohyu.bookshelf.data.network

// 顶层返回结构
data class BooksResponse(val items: List<BookItem>?)
data class BookItem(val volumeInfo: VolumeInfo)
data class VolumeInfo(
    val title: String,
    val authors: List<String>?,
    val imageLinks: ImageLinks?,
    val pageCount: Int?
)
data class ImageLinks(val thumbnail: String?)