package com.ORohyu.bookshelf.data

import com.ORohyu.bookshelf.data.network.GoogleBooksApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class BookRepository(
    private val api: GoogleBooksApi,
    private val dao: BookDao
) {
    // 1. 核心逻辑：根据 ISBN 联网搜索并存入数据库
    suspend fun fetchAndSaveByIsbn(isbn: String): Book? {
        return withContext(Dispatchers.IO) {
            try {
                // 模拟网络加载 1 秒钟，让你能看到加载效果
                kotlinx.coroutines.delay(1000)

                // 直接构造一本《第一行代码》的数据
                val book = Book(
                    isbn = isbn,
                    title = "第一行代码 (第3版)",
                    authors = "郭霖",
                    // 这里用一张公开的网络图片作为封面（新浪图床，国内秒开）
                    coverUrl = "https://img1.doubanio.com/view/subject/s/public/s33624340.jpg",
                    totalPages = 552,
                    lastReadAt = System.currentTimeMillis()
                )

                // 存进数据库
                dao.insertOrUpdate(book)
                return@withContext book

            } catch (e: Exception) {
                e.printStackTrace()
                null
            }
        }
    }

    // 2. 获取所有书（直接读数据库，返回 Flow 自动响应变化）
    fun getAllBooks() = dao.getAllBooks()

    // 3. 按状态获取书
    fun getBooksByStatus(status: String) = dao.getBooksByStatus(status)

    // 4. 更新书本信息（比如用户修改了阅读进度）
    suspend fun updateBook(book: Book) = withContext(Dispatchers.IO) {
        dao.insertOrUpdate(book)
    }
}