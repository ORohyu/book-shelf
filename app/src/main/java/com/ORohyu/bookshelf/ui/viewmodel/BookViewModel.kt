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

// 笔记历史分隔线，ViewModel 写入和 UI 拆分必须保持一致
const val NOTE_DIVIDER = "-------------------"

// 一条历史笔记：raw 用于删除定位，timestamp 可能为 null（旧数据）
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
        // 启动时静默补齐历史数据里缺失的封面（Room 的 Flow 会自动刷新列表）
        viewModelScope.launch {
            repository.backfillMissingCovers()
        }
    }

    // 所有书籍列表的 Flow
    val allBooks = repository.getAllBooks()

    // 控制加载状态：null 表示空闲，true 表示正在搜索，false 表示搜索结束
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    // 错误提示信息
    private val _errorMsg = MutableStateFlow<String?>(null)
    val errorMsg: StateFlow<String?> = _errorMsg

    // 扫描或输入 ISBN 后调用的方法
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

    // 更新阅读进度
    fun updateProgress(book: Book, newPage: Int) {
        viewModelScope.launch {
            // 这里就是我们之前说的：状态自动流转
            val newStatus = when {
                newPage >= book.totalPages && book.totalPages > 0 -> "已读完"
                newPage > 0 -> "在读"
                else -> book.status
            }
            // 拷贝一个新对象修改数据，然后保存
            val updatedBook = book.copy(
                currentPage = newPage,
                status = newStatus,
                lastReadAt = System.currentTimeMillis()
            )
            repository.updateBook(updatedBook)
        }
    }

    // 追加一条带时间戳的笔记，旧笔记保留在分隔线下方（复用 note 字段，不改表结构）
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

    // 删除一条历史笔记：解析剩余条目后重新拼接回 note 字段
    fun deleteNote(book: Book, entry: NoteEntry) {
        viewModelScope.launch {
            val remaining = parseNoteEntries(book.note).filterNot { it.raw == entry.raw }
            val mergedNote = remaining.joinToString("\n\n$NOTE_DIVIDER\n") { it.raw }
            repository.updateBook(book.copy(note = mergedNote))
        }
    }

    // 删除一本书
    fun deleteBook(book: Book) {
        viewModelScope.launch {
            repository.deleteBook(book)
        }
    }

    // 清除错误信息
    fun clearError() {
        _errorMsg.value = null
    }
}