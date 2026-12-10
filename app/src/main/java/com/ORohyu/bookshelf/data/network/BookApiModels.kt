package com.ORohyu.bookshelf.data.network

// vvhan 图书查询接口返回结构：
// {"success":true,"data":{"title":"活着","author":"余华","img":"https://...","pages":"191","summary":"..."}}
// 查询失败时可能没有 data 字段，因此 data 允许为空
data class BookResponse(
    val success: Boolean = false,
    val data: BookData? = null
)

data class BookData(
    val title: String? = null,
    val author: String? = null,
    val img: String? = null,
    val pages: String? = null,
    val summary: String? = null
)
