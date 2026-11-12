package com.ORohyu.bookshelf.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "books")
data class Book(
    @PrimaryKey val isbn: String,       // ISBN 作为主键，唯一标识一本书
    val title: String,                  // 书名
    val authors: String,                // 作者
    val coverUrl: String? = null,       // 封面图片链接
    val totalPages: Int = 0,            // 总页数
    val currentPage: Int = 0,           // 当前阅读页码
    val status: String = "想读",         // 状态：想读 / 在读 / 已读完
    val note: String = "",              // 阅读笔记
    val lastReadAt: Long = 0L           // 最后一次阅读的时间戳（用于排序）
)