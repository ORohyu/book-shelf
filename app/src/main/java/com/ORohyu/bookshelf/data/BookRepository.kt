package com.ORohyu.bookshelf.data

import com.ORohyu.bookshelf.data.network.BookApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class BookRepository(
    private val api: BookApi,
    private val dao: BookDao
) {
    // 1. 核心逻辑：根据 ISBN 请求 Google Books 并存入数据库，失败时降级为本地数据
    suspend fun fetchAndSaveByIsbn(isbn: String): Book? {
        return withContext(Dispatchers.IO) {
            val normalizedIsbn = isbn.trim()
            if (normalizedIsbn.isEmpty()) return@withContext null

            try {
                // Google Books 的查询语法：q=isbn:9787536692930
                val response = api.searchByIsbn("isbn:$normalizedIsbn")
                val volumeInfo = response.items
                    ?.firstOrNull()
                    ?.volumeInfo
                    ?: throw NoSuchElementException("未找到该 ISBN 对应的图书")

                val authors = volumeInfo.authors
                    ?.mapNotNull { it.trim().takeIf(String::isNotEmpty) }
                    ?.joinToString("、")
                    ?.takeIf { it.isNotBlank() }

                val book = Book(
                    isbn = normalizedIsbn,
                    title = volumeInfo.title?.takeIf { it.isNotBlank() } ?: "未知书名",
                    authors = authors ?: "未知作者",
                    // Google 的封面链接可能是 http，Android 会拦截，统一换成 https
                    coverUrl = (volumeInfo.imageLinks?.thumbnail
                        ?: volumeInfo.imageLinks?.smallThumbnail)
                        ?.replace("http://", "https://"),
                    totalPages = volumeInfo.pageCount ?: 0,
                    lastReadAt = System.currentTimeMillis()
                )

                dao.insertOrUpdate(book)
                book
            } catch (e: CancellationException) {
                // 协程被取消（如页面退出）时继续向上抛出，避免误写入降级数据
                throw e
            } catch (e: Exception) {
                e.printStackTrace()

                // 网络异常或 API 无结果时，生成一条占位数据，保证断网也能成功添加
                val fallbackBook = Book(
                    isbn = normalizedIsbn,
                    title = "图书-${normalizedIsbn.takeLast(4)} (真实扫码)",
                    authors = "扫码识别作者",
                    coverUrl = null,
                    totalPages = 300,
                    lastReadAt = System.currentTimeMillis()
                )

                dao.insertOrUpdate(fallbackBook)
                fallbackBook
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

    // 5. 删除一本书（Room 的 Flow 会自动把最新列表推给 UI）
    suspend fun deleteBook(book: Book) = withContext(Dispatchers.IO) {
        dao.delete(book)
    }
}
