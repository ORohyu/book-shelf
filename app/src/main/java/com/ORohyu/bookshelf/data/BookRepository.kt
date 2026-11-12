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
        // 切换到 IO 线程，避免卡顿主界面
        return withContext(Dispatchers.IO) {
            try {
                // 调用网络接口
                val response = api.searchByIsbn("isbn:$isbn")
                val item = response.items?.firstOrNull()

                if (item != null) {
                    val info = item.volumeInfo
                    // 把网络返回的数据转换成我们的 Book 实体
                    val book = Book(
                        isbn = isbn,
                        title = info.title,
                        authors = info.authors?.joinToString("、") ?: "未知作者",
                        coverUrl = info.imageLinks?.thumbnail,
                        totalPages = info.pageCount ?: 0,
                        lastReadAt = System.currentTimeMillis() // 加入书架时更新一下时间
                    )
                    // 存进本地数据库
                    dao.insertOrUpdate(book)
                    return@withContext book // 返回这本书
                }
                null
            } catch (e: Exception) {
                e.printStackTrace()
                null // 如果网络出错，返回空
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