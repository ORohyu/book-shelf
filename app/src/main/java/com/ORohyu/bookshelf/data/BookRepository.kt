package com.ORohyu.bookshelf.data

import com.ORohyu.bookshelf.data.network.BookApi
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class BookRepository(
    private val api: BookApi,
    private val dao: BookDao
) {
    // 1. 核心逻辑：根据 ISBN 请求 Open Library 并存入数据库，失败时降级为本地数据
    suspend fun fetchAndSaveByIsbn(isbn: String): Book? {
        return withContext(Dispatchers.IO) {
            val normalizedIsbn = isbn.trim()
            if (normalizedIsbn.isEmpty()) return@withContext null

            try {
                // bibkeys 必须带 "ISBN:" 前缀，例如 ISBN:9780140328721
                val response = api.searchByIsbn("ISBN:$normalizedIsbn")
                // 返回 Map 的 key 就是 "ISBN:xxxx"，未命中时为空 Map
                val bookInfo = response.values.firstOrNull()
                    ?: throw NoSuchElementException("未找到该 ISBN 对应的图书")

                val authors = bookInfo.authors
                    ?.mapNotNull { it.name?.takeIf { name -> name.isNotBlank() } }
                    ?.joinToString("、")
                    ?.takeIf { it.isNotBlank() }

                // 清理可能的空格/换行，并统一成 https（Android 默认限制明文流量）
                var coverUrl = (bookInfo.cover?.medium ?: bookInfo.cover?.large)
                    ?.trim()
                    ?.replace("http://", "https://")
                    ?.takeIf { it.isNotBlank() }

                // data 接口没给封面时，再查一次 search.json 的 cover_i 兜底（失败不影响主流程）
                if (coverUrl == null) {
                    coverUrl = findCoverBySearch(normalizedIsbn)
                }

                Log.d("CoverDebug", "ISBN=$normalizedIsbn, 最终拿到的封面URL: $coverUrl")

                val book = Book(
                    isbn = normalizedIsbn,
                    title = bookInfo.title?.takeIf { it.isNotBlank() } ?: "未知书名",
                    authors = authors ?: "未知作者",
                    coverUrl = coverUrl,
                    totalPages = bookInfo.numberOfPages ?: 0,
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

    // 6. 为历史数据里 coverUrl 为空的书籍补齐封面（不改动阅读进度等字段）
    suspend fun backfillMissingCovers() = withContext(Dispatchers.IO) {
        dao.getBooksWithoutCover().forEach { book ->
            val cover = findCoverBySearch(book.isbn) ?: return@forEach
            Log.d("CoverDebug", "补全封面 ISBN=${book.isbn}: $cover")
            dao.insertOrUpdate(book.copy(coverUrl = cover))
        }
    }

    private suspend fun findCoverBySearch(isbn: String): String? =
        runCatching { api.searchCoverId(isbn) }
            .getOrNull()
            ?.docs
            ?.firstOrNull()
            ?.coverId
            ?.let { "https://covers.openlibrary.org/b/id/$it-M.jpg" }
}
