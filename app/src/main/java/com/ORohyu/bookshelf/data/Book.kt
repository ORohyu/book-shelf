package com.ORohyu.bookshelf.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "books")
data class Book(
    @PrimaryKey val isbn: String,
    val title: String,
    val authors: String,
    val coverUrl: String? = null,
    val totalPages: Int = 0,
    val currentPage: Int = 0,
    val status: String = "想读",
    val note: String = "",
    val lastReadAt: Long = 0L,
    val description: String = ""
)