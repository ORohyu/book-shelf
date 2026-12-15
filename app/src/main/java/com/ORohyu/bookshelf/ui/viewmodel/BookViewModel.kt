package com.ORohyu.bookshelf.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ORohyu.bookshelf.data.AppDatabase
import com.ORohyu.bookshelf.data.Book
import com.ORohyu.bookshelf.data.BookRepository
import com.ORohyu.bookshelf.data.network.RetrofitClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

const val NOTE_DIVIDER = "-------------------"

data class NoteEntry(val raw: String, val timestamp: String?, val content: String)

private val NOTE_HEADER_REGEX = Regex("""^【(\d{4}-\d{2}-\d{2} \d{2}:\d{2})】""")

fun parseNoteEntries(note: String): List<NoteEntry> =
    if (note.isBlank()) {
        emptyList()
    } else {
        note.split(NOTE_DIVIDER)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { raw ->
                val match = NOTE_HEADER_REGEX.find(raw)
                val content = if (match != null) raw.removeRange(match.range).trim() else raw
                NoteEntry(raw = raw, timestamp = match?.groupValues?.get(1), content = content)
            }
    }

class BookViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = AppDatabase.getDatabase(application).bookDao()
    private val repository = BookRepository(RetrofitClient.api, dao)

    init {
        viewModelScope.launch {
            repository.backfillMissingCovers()
        }
    }

    val allBooks = repository.getAllBooks()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _errorMsg = MutableStateFlow<String?>(null)
    val errorMsg: StateFlow<String?> = _errorMsg

    fun addBookByIsbn(isbn: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMsg.value = null

            val result = repository.fetchAndSaveByIsbn(isbn)

            if (result == null) {
                _errorMsg.value = "未找到该图书或网络异常，请重试"
            }

            _isLoading.value = false
        }
    }

    fun updateProgress(book: Book, newPage: Int) {
        viewModelScope.launch {
            val newStatus = when {
                newPage >= book.totalPages && book.totalPages > 0 -> "已读完"
                newPage > 0 -> "在读"
                else -> book.status
            }
            val updatedBook = book.copy(
                currentPage = newPage,
                status = newStatus,
                lastReadAt = System.currentTimeMillis()
            )
            repository.updateBook(updatedBook)
        }
    }

    fun appendNote(book: Book, newNote: String) {
        val content = newNote.trim()
        if (content.isEmpty()) return

        viewModelScope.launch {
            val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
            val entry = "【$timestamp】\n$content"
            val mergedNote = if (book.note.isBlank()) {
                entry
            } else {
                "$entry\n\n$NOTE_DIVIDER\n${book.note}"
            }
            repository.updateBook(book.copy(note = mergedNote))
        }
    }

    fun deleteNote(book: Book, entry: NoteEntry) {
        viewModelScope.launch {
            val remaining = parseNoteEntries(book.note).filterNot { it.raw == entry.raw }
            val mergedNote = remaining.joinToString("\n\n$NOTE_DIVIDER\n") { it.raw }
            repository.updateBook(book.copy(note = mergedNote))
        }
    }

    fun deleteBook(book: Book) {
        viewModelScope.launch {
            repository.deleteBook(book)
        }
    }

    fun clearError() {
        _errorMsg.value = null
    }
}