package com.ORohyu.bookshelf.data

import android.util.Log
import com.ORohyu.bookshelf.data.network.BookApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class BookRepository(
    private val api: BookApi,
    private val dao: BookDao
) {
    // Single lookup path for camera scans, gallery images and manual input
    suspend fun fetchAndSaveByIsbn(isbn: String): Book? {
        return withContext(Dispatchers.IO) {
            val normalizedIsbn = isbn.trim()
            if (normalizedIsbn.isEmpty()) return@withContext null

            try {
                val book = queryBook(normalizedIsbn)
                dao.insertOrUpdate(book)
                book
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                e.printStackTrace()
                val fallbackBook = buildFallbackBook(normalizedIsbn)
                dao.insertOrUpdate(fallbackBook)
                fallbackBook
            }
        }
    }

    private fun buildFallbackBook(isbn: String) = Book(
        isbn = isbn,
        title = "图书-${isbn.takeLast(4)} (真实扫码)",
        authors = "扫码识别作者",
        coverUrl = null,
        totalPages = 300,
        lastReadAt = System.currentTimeMillis()
    )

    // Query Open Library and build a Book without writing to the database
    private suspend fun queryBook(isbn: String): Book {
        val response = api.searchByIsbn("ISBN:$isbn")
        val bookInfo = response.values.firstOrNull()
            ?: throw NoSuchElementException("Book not found for ISBN: $isbn")

        val authors = bookInfo.authors
            ?.mapNotNull { it.name?.takeIf { name -> name.isNotBlank() } }
            ?.joinToString("、")
            ?.takeIf { it.isNotBlank() }

        var coverUrl = (bookInfo.cover?.medium ?: bookInfo.cover?.large)
            ?.trim()
            ?.replace("http://", "https://")
            ?.takeIf { it.isNotBlank() }

        if (coverUrl == null) {
            coverUrl = findCoverBySearch(isbn)
        }

        Log.d("CoverDebug", "ISBN=$isbn, cover URL: $coverUrl")

        return Book(
            isbn = isbn,
            title = bookInfo.title?.takeIf { it.isNotBlank() } ?: "未知书名",
            authors = authors ?: "未知作者",
            coverUrl = coverUrl,
            totalPages = bookInfo.numberOfPages ?: 0,
            lastReadAt = System.currentTimeMillis()
        )
    }

    fun getAllBooks() = dao.getAllBooks()

    fun getBooksByStatus(status: String) = dao.getBooksByStatus(status)

    suspend fun updateBook(book: Book) = withContext(Dispatchers.IO) {
        dao.insertOrUpdate(book)
    }

    suspend fun deleteBook(book: Book) = withContext(Dispatchers.IO) {
        dao.delete(book)
    }

    // Backfill missing covers for existing rows without touching other fields
    suspend fun backfillMissingCovers() = withContext(Dispatchers.IO) {
        dao.getBooksWithoutCover().forEach { book ->
            val cover = findCoverBySearch(book.isbn) ?: return@forEach
            Log.d("CoverDebug", "backfill cover ISBN=${book.isbn}: $cover")
            dao.insertOrUpdate(book.copy(coverUrl = cover))
        }
    }

    private suspend fun findCoverBySearch(isbn: String): String? =
        try {
            api.searchCoverId(isbn)
                .docs
                ?.firstOrNull()
                ?.coverId
                ?.let { "https://covers.openlibrary.org/b/id/$it-M.jpg" }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
}
